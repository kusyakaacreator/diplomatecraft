package com.diplomatecraft.politics;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Persistent, two-sided party relationships. Ideological distance provides a starting point,
 * while remembered incidents can independently improve or damage relations.
 */
public final class PartyRelationsSystem {
    public static final int MIN_RELATION = -100;
    public static final int MAX_RELATION = 100;
    private static final int MAX_REASONS = 8;

    public enum Cause {
        IDEOLOGICAL, POLICY_DISPUTE, HISTORICAL_RIVALRY, LEADERSHIP_CLASH,
        BROKEN_AGREEMENT, SCANDAL, ELECTION_COMPETITION, COOPERATION, CUSTOM
    }

    public static final class Relation {
        private final String partyA;
        private final String partyB;
        private int score;
        private final List<Cause> causes = new ArrayList<>();
        private String latestNote = "";
        private long updatedAt;

        private Relation(String partyA, String partyB, int score) {
            this.partyA = partyA;
            this.partyB = partyB;
            this.score = clamp(score);
        }
        public String partyA() { return partyA; }
        public String partyB() { return partyB; }
        /** -100 is open hostility, 0 is neutral, +100 is a durable alliance. */
        public int score() { return score; }
        public List<Cause> causes() { return List.copyOf(causes); }
        public String latestNote() { return latestNote; }
        public long updatedAt() { return updatedAt; }
        public String statusId() {
            if (score <= -70) return "hostile";
            if (score <= -30) return "tense";
            if (score >= 70) return "allied";
            if (score >= 30) return "friendly";
            return "neutral";
        }
        private CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("PartyA", partyA); tag.putString("PartyB", partyB);
            tag.putInt("Score", score); tag.putString("Note", latestNote); tag.putLong("UpdatedAt", updatedAt);
            ListTag list = new ListTag();
            for (Cause cause : causes) list.add(net.minecraft.nbt.StringTag.valueOf(cause.name()));
            tag.put("Causes", list); return tag;
        }
        private static Relation load(CompoundTag tag) {
            Relation relation = new Relation(tag.getString("PartyA"), tag.getString("PartyB"), tag.getInt("Score"));
            relation.latestNote = tag.getString("Note"); relation.updatedAt = tag.getLong("UpdatedAt");
            ListTag list = tag.getList("Causes", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) {
                try { relation.addCause(Cause.valueOf(list.getString(i))); }
                catch (IllegalArgumentException ignored) { relation.addCause(Cause.CUSTOM); }
            }
            return relation;
        }
        private void addCause(Cause cause) {
            if (!causes.contains(cause)) causes.add(cause);
            while (causes.size() > MAX_REASONS) causes.remove(0);
        }
    }

    private final Map<String, Ideology> ideologies = new LinkedHashMap<>();
    private final Map<String, Relation> relations = new LinkedHashMap<>();

    /** Register a party and establish ideology-based starting relations with existing parties. */
    public void registerParty(String partyName, Ideology ideology, long gameTime) {
        String party = normalize(partyName);
        if (party.isEmpty()) return;
        Ideology safeIdeology = ideology == null ? Ideology.DEMOCRACY : ideology;
        Ideology previous = ideologies.put(party, safeIdeology);
        if (previous != null) return;
        for (Map.Entry<String, Ideology> other : ideologies.entrySet()) {
            if (other.getKey().equals(party)) continue;
            Relation relation = getOrCreate(party, other.getKey(), ideologicalBaseline(safeIdeology, other.getValue()));
            if (ideologicalBaseline(safeIdeology, other.getValue()) <= -30) {
                relation.addCause(Cause.IDEOLOGICAL);
                relation.latestNote = "relation.diplomatecraft.cause.ideological";
                relation.updatedAt = gameTime;
            }
        }
    }

    /** Add multiple parties; duplicate names are ignored case-insensitively. */
    public void registerParties(Map<String, Ideology> parties, long gameTime) {
        if (parties == null) return;
        parties.forEach((name, ideology) -> registerParty(name, ideology, gameTime));
    }

    public Optional<Relation> getRelation(String first, String second) {
        if (first == null || second == null || normalize(first).equalsIgnoreCase(normalize(second))) return Optional.empty();
        return Optional.ofNullable(relations.get(key(first, second)));
    }

    public List<Relation> getRelationsFor(String party) {
        String normalized = normalize(party);
        List<Relation> result = new ArrayList<>();
        for (Relation relation : relations.values()) {
            if (relation.partyA.equalsIgnoreCase(normalized) || relation.partyB.equalsIgnoreCase(normalized)) result.add(relation);
        }
        result.sort(Comparator.comparingInt(Relation::score));
        return Collections.unmodifiableList(result);
    }

    public List<Relation> snapshot() {
        List<Relation> result = new ArrayList<>(relations.values());
        result.sort(Comparator.comparing((Relation r) -> r.partyA.toLowerCase(Locale.ROOT))
                .thenComparing(r -> r.partyB.toLowerCase(Locale.ROOT)));
        return Collections.unmodifiableList(result);
    }

    /** Record a political event with its own cause; the note should be a localization key. */
    public boolean recordEvent(String first, String second, Cause cause, int relationDelta, String note, long gameTime) {
        String a = normalize(first), b = normalize(second);
        if (a.isEmpty() || b.isEmpty() || a.equalsIgnoreCase(b) || cause == null) return false;
        Relation relation = getOrCreate(a, b, 0);
        relation.score = clamp(relation.score + relationDelta);
        relation.addCause(cause);
        relation.latestNote = note == null ? "" : note.substring(0, Math.min(256, note.length()));
        relation.updatedAt = gameTime;
        return true;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag parties = new ListTag();
        for (Map.Entry<String, Ideology> entry : ideologies.entrySet()) {
            CompoundTag row = new CompoundTag(); row.putString("Name", entry.getKey()); row.putString("Ideology", entry.getValue().name()); parties.add(row);
        }
        tag.put("Parties", parties);
        ListTag entries = new ListTag(); for (Relation relation : relations.values()) entries.add(relation.save());
        tag.put("Relations", entries);
        return tag;
    }

    public void load(CompoundTag tag) {
        ideologies.clear(); relations.clear();
        ListTag parties = tag.getList("Parties", Tag.TAG_COMPOUND);
        for (int i = 0; i < parties.size(); i++) {
            CompoundTag row = parties.getCompound(i); String name = normalize(row.getString("Name"));
            if (name.isEmpty()) continue;
            ideologies.put(name, Ideology.fromId(row.getString("Ideology")));
        }
        ListTag entries = tag.getList("Relations", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            Relation relation = Relation.load(entries.getCompound(i));
            if (!relation.partyA.isBlank() && !relation.partyB.isBlank() && !relation.partyA.equalsIgnoreCase(relation.partyB)) {
                relations.put(key(relation.partyA, relation.partyB), relation);
            }
        }
    }

    private Relation getOrCreate(String first, String second, int initialScore) {
        String k = key(first, second);
        Relation relation = relations.get(k);
        if (relation == null) {
            boolean ordered = first.compareToIgnoreCase(second) <= 0;
            relation = new Relation(ordered ? normalize(first) : normalize(second), ordered ? normalize(second) : normalize(first), initialScore);
            relations.put(k, relation);
        }
        return relation;
    }

    private static int ideologicalBaseline(Ideology a, Ideology b) {
        if (a == b) return 18;
        if ((a == Ideology.COMMUNISM && (b == Ideology.NATIONALISM || b == Ideology.CONSERVATISM))
                || (b == Ideology.COMMUNISM && (a == Ideology.NATIONALISM || a == Ideology.CONSERVATISM))) return -48;
        if ((a == Ideology.SOCIALISM || a == Ideology.SOCIAL_DEMOCRACY)
                && (b == Ideology.NATIONALISM || b == Ideology.CONSERVATISM)
                || (b == Ideology.SOCIALISM || b == Ideology.SOCIAL_DEMOCRACY)
                && (a == Ideology.NATIONALISM || a == Ideology.CONSERVATISM)) return -24;
        if ((a == Ideology.LIBERALISM || a == Ideology.SOCIAL_LIBERALISM)
                && (b == Ideology.COMMUNISM || b == Ideology.NATIONALISM)
                || (b == Ideology.LIBERALISM || b == Ideology.SOCIAL_LIBERALISM)
                && (a == Ideology.COMMUNISM || a == Ideology.NATIONALISM)) return -12;
        return 2;
    }

    private static String key(String first, String second) {
        String a = normalize(first).toLowerCase(Locale.ROOT), b = normalize(second).toLowerCase(Locale.ROOT);
        return a.compareTo(b) <= 0 ? a + "\u0000" + b : b + "\u0000" + a;
    }
    private static String normalize(String value) { return value == null ? "" : value.trim().replaceAll("\\s+", " "); }
    private static int clamp(int value) { return Math.max(MIN_RELATION, Math.min(MAX_RELATION, value)); }
}
