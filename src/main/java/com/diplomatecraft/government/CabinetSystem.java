package com.diplomatecraft.government;

import com.diplomatecraft.politics.Portraits;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/** Persistent cabinet, minister candidates and parliamentary approval for prime ministers. */
public final class CabinetSystem {
    public static final int MINISTER_COST = 250;
    public static final int PRIME_MINISTER_COST = 300;

    public enum Role {
        FINANCE("finance"), DEFENCE("defence"), INTERIOR("interior"), FOREIGN_AFFAIRS("foreign_affairs"), PRIME_MINISTER("prime_minister");
        private final String id;
        Role(String id) { this.id = id; }
        public String id() { return id; }
        public boolean isPrimeMinister() { return this == PRIME_MINISTER; }
    }

    public enum Gender { MALE, FEMALE }

    public static final class Candidate {
        public final UUID id;
        public final String name;
        public final String portrait;
        public final Gender gender;
        public final int competence;
        public final int integrity;
        public final int loyalty;

        private Candidate(UUID id, String name, Gender gender, int competence, int integrity, int loyalty) {
            this(id, name, gender, competence, integrity, loyalty, "");
        }

        private Candidate(UUID id, String name, Gender gender, int competence, int integrity, int loyalty, String portrait) {
            this.id = id;
            this.name = name;
            this.gender = gender;
            this.portrait = Portraits.restore(portrait, id, gender == Gender.FEMALE);
            this.competence = competence;
            this.integrity = integrity;
            this.loyalty = loyalty;
        }

        private CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("Id", id);
            tag.putString("Name", name);
            tag.putString("Gender", gender.name());
            tag.putString("Portrait", portrait);
            tag.putInt("Competence", competence);
            tag.putInt("Integrity", integrity);
            tag.putInt("Loyalty", loyalty);
            return tag;
        }

        private static Candidate load(CompoundTag tag) {
            Gender gender;
            try { gender = Gender.valueOf(tag.getString("Gender")); }
            catch (IllegalArgumentException ex) { gender = Gender.MALE; }
            return new Candidate(tag.hasUUID("Id") ? tag.getUUID("Id") : UUID.randomUUID(),
                    tag.getString("Name"), gender, clamp(tag.getInt("Competence")),
                    clamp(tag.getInt("Integrity")), clamp(tag.getInt("Loyalty")), tag.getString("Portrait"));
        }
    }

    private static final String[] MALE_NAMES = {"Александр Иванов", "Дмитрий Смирнов", "Максим Кузнецов", "Илья Новиков", "Артём Соколов", "Михаил Фёдоров", "James Miller", "William Carter", "David Harris", "Robert Clark"};
    private static final String[] FEMALE_NAMES = {"Анна Петрова", "Мария Волкова", "Елена Морозова", "София Орлова", "Дарья Павлова", "Виктория Лебедева", "Emily Walker", "Sarah Thompson", "Olivia Baker", "Grace Mitchell"};

    private final Map<Role, List<Candidate>> candidates = new EnumMap<>(Role.class);
    private final Map<Role, Candidate> cabinet = new EnumMap<>(Role.class);
    private final Map<UUID, Boolean> pendingVotes = new HashMap<>();
    private final Random random = new Random();
    private int politicalPoints = 1500;
    private UUID pendingPrimeMinister;

    public CabinetSystem() { initialize(); }

    private void initialize() {
        if (!cabinet.isEmpty()) return;
        for (Role role : Role.values()) {
            List<Candidate> options = generateCandidates();
            candidates.put(role, options);
            cabinet.put(role, options.get(0)); // стартовый кабинет назначается бесплатно
        }
    }

    private List<Candidate> generateCandidates() {
        List<Candidate> generated = new ArrayList<>(3);
        Set<String> used = new HashSet<>();
        while (generated.size() < 3) {
            Gender gender = random.nextBoolean() ? Gender.MALE : Gender.FEMALE;
            String[] pool = gender == Gender.FEMALE ? FEMALE_NAMES : MALE_NAMES;
            String name = pool[random.nextInt(pool.length)];
            if (!used.add(name)) continue;
            generated.add(new Candidate(UUID.randomUUID(), name, gender,
                    35 + random.nextInt(66), 35 + random.nextInt(66), 35 + random.nextInt(66)));
        }
        return generated;
    }

    public List<Candidate> getCandidates(Role role) {
        initialize();
        return List.copyOf(candidates.getOrDefault(role, List.of()));
    }

    public Candidate getMinister(Role role) {
        initialize();
        return cabinet.get(role);
    }

    public int getPoliticalPoints() { return politicalPoints; }
    public UUID getPendingPrimeMinister() { return pendingPrimeMinister; }

    public boolean appointMinister(Role role, UUID candidateId) {
        initialize();
        if (role == null || role.isPrimeMinister() || politicalPoints < MINISTER_COST) return false;
        Candidate chosen = findCandidate(role, candidateId);
        if (chosen == null) return false;
        cabinet.put(role, chosen);
        politicalPoints -= MINISTER_COST;
        candidates.put(role, generateCandidates());
        return true;
    }

    public boolean proposePrimeMinister(UUID candidateId) {
        initialize();
        if (politicalPoints < PRIME_MINISTER_COST || findCandidate(Role.PRIME_MINISTER, candidateId) == null) return false;
        pendingPrimeMinister = candidateId;
        pendingVotes.clear();
        return true;
    }

    /** Each player has one vote; a proposal resolves once a majority of the parliament has voted. */
    public boolean votePrimeMinister(UUID voterId, boolean approve, int parliamentSize) {
        if (pendingPrimeMinister == null || voterId == null || pendingVotes.containsKey(voterId)) return false;
        pendingVotes.put(voterId, approve);
        int quorum = Math.max(1, parliamentSize / 2 + 1);
        if (pendingVotes.size() < quorum) return true;
        long yes = pendingVotes.values().stream().filter(Boolean::booleanValue).count();
        Candidate chosen = findCandidate(Role.PRIME_MINISTER, pendingPrimeMinister);
        if (yes >= quorum && chosen != null && politicalPoints >= PRIME_MINISTER_COST) {
            cabinet.put(Role.PRIME_MINISTER, chosen);
            politicalPoints -= PRIME_MINISTER_COST;
            candidates.put(Role.PRIME_MINISTER, generateCandidates());
        }
        pendingPrimeMinister = null;
        pendingVotes.clear();
        return true;
    }

    private Candidate findCandidate(Role role, UUID id) {
        if (id == null) return null;
        return candidates.getOrDefault(role, List.of()).stream().filter(c -> c.id.equals(id)).findFirst().orElse(null);
    }

    public CompoundTag save() {
        initialize();
        CompoundTag tag = new CompoundTag();
        tag.putInt("PoliticalPoints", politicalPoints);
        if (pendingPrimeMinister != null) tag.putUUID("PendingPrimeMinister", pendingPrimeMinister);
        ListTag cabinetList = new ListTag();
        for (Map.Entry<Role, Candidate> entry : cabinet.entrySet()) {
            CompoundTag row = new CompoundTag(); row.putString("Role", entry.getKey().name()); row.put("Person", entry.getValue().save()); cabinetList.add(row);
        }
        tag.put("Cabinet", cabinetList);
        ListTag candidateList = new ListTag();
        for (Map.Entry<Role, List<Candidate>> entry : candidates.entrySet()) for (Candidate candidate : entry.getValue()) {
            CompoundTag row = new CompoundTag(); row.putString("Role", entry.getKey().name()); row.put("Person", candidate.save()); candidateList.add(row);
        }
        tag.put("Candidates", candidateList);
        ListTag votes = new ListTag();
        for (Map.Entry<UUID, Boolean> entry : pendingVotes.entrySet()) {
            CompoundTag vote = new CompoundTag(); vote.putUUID("Player", entry.getKey()); vote.putBoolean("Approve", entry.getValue()); votes.add(vote);
        }
        tag.put("PendingVotes", votes);
        return tag;
    }

    public void load(CompoundTag tag) {
        candidates.clear(); cabinet.clear(); pendingVotes.clear();
        politicalPoints = Math.max(0, tag.contains("PoliticalPoints") ? tag.getInt("PoliticalPoints") : 1500);
        pendingPrimeMinister = tag.hasUUID("PendingPrimeMinister") ? tag.getUUID("PendingPrimeMinister") : null;
        ListTag cabinetList = tag.getList("Cabinet", Tag.TAG_COMPOUND);
        for (int i = 0; i < cabinetList.size(); i++) {
            CompoundTag row = cabinetList.getCompound(i);
            try { cabinet.put(Role.valueOf(row.getString("Role")), Candidate.load(row.getCompound("Person"))); }
            catch (IllegalArgumentException ignored) { }
        }
        ListTag candidateList = tag.getList("Candidates", Tag.TAG_COMPOUND);
        for (int i = 0; i < candidateList.size(); i++) {
            CompoundTag row = candidateList.getCompound(i);
            try { candidates.computeIfAbsent(Role.valueOf(row.getString("Role")), r -> new ArrayList<>()).add(Candidate.load(row.getCompound("Person"))); }
            catch (IllegalArgumentException ignored) { }
        }
        ListTag votes = tag.getList("PendingVotes", Tag.TAG_COMPOUND);
        for (int i = 0; i < votes.size(); i++) {
            CompoundTag vote = votes.getCompound(i);
            if (vote.hasUUID("Player")) pendingVotes.put(vote.getUUID("Player"), vote.getBoolean("Approve"));
        }
        initialize();
        for (Role role : Role.values()) candidates.computeIfAbsent(role, r -> generateCandidates());
    }

    private static int clamp(int value) { return Math.max(0, Math.min(100, value)); }
}
