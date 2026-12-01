package com.diplomatecraft.politics;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.*;

public class PoliticsSystem {

    public static class Coalition {
        public final UUID id;
        public String name;
        public final List<String> members = new ArrayList<>();
        public final Set<String> pendingInvites = new HashSet<>();

        public Coalition(UUID id, String name, String founderParty) {
            this.id = id;
            this.name = name;
            if (founderParty != null && !founderParty.isBlank()) {
                this.members.add(founderParty);
            }
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("Id", id);
            tag.putString("Name", name);

            ListTag mList = new ListTag();
            for (String m : members) {
                CompoundTag mt = new CompoundTag();
                mt.putString("Party", m);
                mList.add(mt);
            }
            tag.put("Members", mList);

            ListTag invList = new ListTag();
            for (String inv : pendingInvites) {
                CompoundTag it = new CompoundTag();
                it.putString("Party", inv);
                invList.add(it);
            }
            tag.put("Invites", invList);
            return tag;
        }

        public static Coalition load(CompoundTag tag) {
            Coalition c = new Coalition(tag.getUUID("Id"), tag.getString("Name"), "");
            c.members.clear();
            ListTag mList = tag.getList("Members", Tag.TAG_COMPOUND);
            for (int i = 0; i < mList.size(); i++) {
                c.members.add(mList.getCompound(i).getString("Party"));
            }
            ListTag invList = tag.getList("Invites", Tag.TAG_COMPOUND);
            for (int i = 0; i < invList.size(); i++) {
                c.pendingInvites.add(invList.getCompound(i).getString("Party"));
            }
            return c;
        }
    }

    public static class Rally {
        public final UUID id;
        public final String reason;
        public final String relatedBillTitle;
        public final long createdGameTime;

        public Rally(UUID id, String reason, String relatedBillTitle, long createdGameTime) {
            this.id = id;
            this.reason = reason;
            this.relatedBillTitle = relatedBillTitle;
            this.createdGameTime = createdGameTime;
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("Id", id);
            tag.putString("Reason", reason);
            tag.putString("Bill", relatedBillTitle);
            tag.putLong("Time", createdGameTime);
            return tag;
        }

        public static Rally load(CompoundTag tag) {
            return new Rally(
                    tag.getUUID("Id"),
                    tag.getString("Reason"),
                    tag.getString("Bill"),
                    tag.getLong("Time")
            );
        }
    }

    private final Map<String, Integer> partyRatings = new LinkedHashMap<>();
    private final Map<String, Ideology> partyIdeologies = new LinkedHashMap<>();
    private final List<Coalition> coalitions = new ArrayList<>();
    private UUID rulingCoalitionId = null;
    private String rulingPartyName = "";
    private int publicUnrest = 15; // 0..100%
    private final List<Rally> activeRallies = new ArrayList<>();

    public void registerOrUpdateParty(String partyName, Ideology ideology, int initialRating) {
        partyIdeologies.putIfAbsent(partyName, ideology);
        partyRatings.putIfAbsent(partyName, clampPercent(initialRating));
        if (rulingPartyName.isEmpty()) {
            rulingPartyName = partyName;
        }
    }

    public int getPartyRating(String partyName) {
        return partyRatings.getOrDefault(partyName, 50);
    }

    public void adjustPartyRating(String partyName, int delta) {
        int current = getPartyRating(partyName);
        partyRatings.put(partyName, clampPercent(current + delta));
    }

    public Ideology getPartyIdeology(String partyName) {
        return partyIdeologies.getOrDefault(partyName, Ideology.DEMOCRACY);
    }

    public void setPartyIdeology(String partyName, Ideology ideology) {
        partyIdeologies.put(partyName, ideology);
    }

    public int getPublicUnrest() {
        return publicUnrest;
    }

    public void adjustPublicUnrest(int delta) {
        publicUnrest = clampPercent(publicUnrest + delta);
    }

    public Coalition createCoalition(String name, String founderParty) {
        Coalition coalition = new Coalition(UUID.randomUUID(), name, founderParty);
        coalitions.add(coalition);
        if (rulingCoalitionId == null) {
            rulingCoalitionId = coalition.id;
        }
        return coalition;
    }

    public boolean inviteToCoalition(UUID coalitionId, String partyName) {
        return findCoalition(coalitionId).map(c -> {
            if (c.members.contains(partyName)) return false;
            c.pendingInvites.add(partyName);
            return true;
        }).orElse(false);
    }

    public boolean respondToInvite(UUID coalitionId, String partyName, boolean accept) {
        return findCoalition(coalitionId).map(c -> {
            if (!c.pendingInvites.remove(partyName)) return false;
            if (accept && !c.members.contains(partyName)) {
                c.members.add(partyName);
            }
            return true;
        }).orElse(false);
    }

    public boolean dissolveCoalition(UUID coalitionId) {
        boolean removed = coalitions.removeIf(c -> c.id.equals(coalitionId));
        if (removed && coalitionId.equals(rulingCoalitionId)) {
            rulingCoalitionId = coalitions.isEmpty() ? null : coalitions.get(0).id;
        }
        return removed;
    }

    public boolean switchRulingCoalition(UUID coalitionId) {
        if (findCoalition(coalitionId).isEmpty()) return false;
        rulingCoalitionId = coalitionId;
        Coalition c = findCoalition(coalitionId).get();
        if (!c.members.isEmpty()) {
            rulingPartyName = c.members.get(0);
        }
        return true;
    }

    public void setRulingPartyName(String partyName) {
        this.rulingPartyName = partyName;
    }

    public String getRulingPartyName() {
        return rulingPartyName;
    }

    public Optional<Coalition> getRulingCoalition() {
        if (rulingCoalitionId == null) return Optional.empty();
        return findCoalition(rulingCoalitionId);
    }

    public List<Coalition> getCoalitions() {
        return Collections.unmodifiableList(coalitions);
    }

    public List<String> getOppositionParties(Collection<String> allParties) {
        Set<String> inGov = new HashSet<>();
        if (!rulingPartyName.isEmpty()) inGov.add(rulingPartyName);
        getRulingCoalition().ifPresent(c -> inGov.addAll(c.members));

        List<String> opposition = new ArrayList<>();
        for (String p : allParties) {
            if (!inGov.contains(p)) opposition.add(p);
        }
        return opposition;
    }

    public Rally startRally(String reason, String relatedBillTitle, long gameTime) {
        Rally rally = new Rally(UUID.randomUUID(), reason, relatedBillTitle, gameTime);
        activeRallies.add(rally);
        adjustPublicUnrest(10);
        return rally;
    }

    public List<Rally> getActiveRallies() {
        return Collections.unmodifiableList(activeRallies);
    }

    private Optional<Coalition> findCoalition(UUID id) {
        return coalitions.stream().filter(c -> c.id.equals(id)).findFirst();
    }

    private static int clampPercent(int value) {
        return Math.max(0, Math.min(100, value));
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Unrest", publicUnrest);
        tag.putString("RulingParty", rulingPartyName);
        if (rulingCoalitionId != null) tag.putUUID("RulingCoalition", rulingCoalitionId);

        ListTag rList = new ListTag();
        for (Map.Entry<String, Integer> entry : partyRatings.entrySet()) {
            CompoundTag pt = new CompoundTag();
            pt.putString("Party", entry.getKey());
            pt.putInt("Rating", entry.getValue());
            pt.putString("Ideology", partyIdeologies.getOrDefault(entry.getKey(), Ideology.DEMOCRACY).name());
            rList.add(pt);
        }
        tag.put("PartiesMeta", rList);

        ListTag cList = new ListTag();
        for (Coalition c : coalitions) cList.add(c.save());
        tag.put("Coalitions", cList);

        ListTag rallyList = new ListTag();
        for (Rally r : activeRallies) rallyList.add(r.save());
        tag.put("Rallies", rallyList);
        return tag;
    }

    public void load(CompoundTag tag) {
        partyRatings.clear();
        partyIdeologies.clear();
        coalitions.clear();
        activeRallies.clear();

        publicUnrest = tag.getInt("Unrest");
        rulingPartyName = tag.getString("RulingParty");
        rulingCoalitionId = tag.hasUUID("RulingCoalition") ? tag.getUUID("RulingCoalition") : null;

        ListTag rList = tag.getList("PartiesMeta", Tag.TAG_COMPOUND);
        for (int i = 0; i < rList.size(); i++) {
            CompoundTag pt = rList.getCompound(i);
            String party = pt.getString("Party");
            partyRatings.put(party, pt.getInt("Rating"));
            partyIdeologies.put(party, Ideology.fromId(pt.getString("Ideology")));
        }

        ListTag cList = tag.getList("Coalitions", Tag.TAG_COMPOUND);
        for (int i = 0; i < cList.size(); i++) {
            coalitions.add(Coalition.load(cList.getCompound(i)));
        }

        ListTag rallyList = tag.getList("Rallies", Tag.TAG_COMPOUND);
        for (int i = 0; i < rallyList.size(); i++) {
            activeRallies.add(Rally.load(rallyList.getCompound(i)));
        }
    }
}