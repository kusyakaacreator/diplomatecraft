package com.diplomatecraft.election;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.*;

public class ElectionSystem {

    public static class Candidate {
        public final String id;        // UUID игрока или сгенерированного персонажа
        public final String displayName;
        public final String partyName;
        public int votes;

        public Candidate(String id, String displayName, String partyName, int votes) {
            this.id = id;
            this.displayName = displayName;
            this.partyName = partyName;
            this.votes = votes;
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("Id", id);
            tag.putString("Name", displayName);
            tag.putString("Party", partyName);
            tag.putInt("Votes", votes);
            return tag;
        }

        public static Candidate load(CompoundTag tag) {
            return new Candidate(
                    tag.getString("Id"),
                    tag.getString("Name"),
                    tag.getString("Party"),
                    tag.getInt("Votes")
            );
        }
    }

    public static class Election {
        public final UUID electionId;
        public final ElectionType type;
        public boolean open;
        public String winnerId = "";
        public String winnerName = "";
        public final List<Candidate> candidates = new ArrayList<>();
        public final Set<String> voterIds = new HashSet<>(); // защита от дублирования голосов

        public Election(UUID electionId, ElectionType type, boolean open) {
            this.electionId = electionId;
            this.type = type;
            this.open = open;
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("ElectionId", electionId);
            tag.putString("Type", type.name());
            tag.putBoolean("Open", open);
            tag.putString("WinnerId", winnerId);
            tag.putString("WinnerName", winnerName);

            ListTag candList = new ListTag();
            for (Candidate c : candidates) {
                candList.add(c.save());
            }
            tag.put("Candidates", candList);

            ListTag votersList = new ListTag();
            for (String v : voterIds) {
                votersList.add(StringTag.valueOf(v));
            }
            tag.put("Voters", votersList);
            return tag;
        }

        public static Election load(CompoundTag tag) {
            Election e = new Election(
                    tag.getUUID("ElectionId"),
                    ElectionType.valueOf(tag.getString("Type")),
                    tag.getBoolean("Open")
            );
            e.open = tag.getBoolean("Open");
            e.winnerId = tag.getString("WinnerId");
            e.winnerName = tag.getString("WinnerName");

            ListTag candList = tag.getList("Candidates", Tag.TAG_COMPOUND);
            for (int i = 0; i < candList.size(); i++) {
                e.candidates.add(Candidate.load(candList.getCompound(i)));
            }

            ListTag votersList = tag.getList("Voters", Tag.TAG_STRING);
            for (int i = 0; i < votersList.size(); i++) {
                e.voterIds.add(votersList.getString(i));
            }
            return e;
        }
    }

    private Election presidentElection;
    private Election primeMinisterElection;
    private String currentPresidentName = "";
    private String currentPrimeMinisterName = "";

    public Election getOrCreateElection(ElectionType type) {
        if (type == ElectionType.PRESIDENT) {
            if (presidentElection == null) {
                presidentElection = new Election(UUID.randomUUID(), ElectionType.PRESIDENT, true);
            }
            return presidentElection;
        } else {
            if (primeMinisterElection == null) {
                primeMinisterElection = new Election(UUID.randomUUID(), ElectionType.PRIME_MINISTER, true);
            }
            return primeMinisterElection;
        }
    }

    public boolean nominateCandidate(ElectionType type, String candidateId, String name, String partyName) {
        Election election = getOrCreateElection(type);
        if (!election.open || candidateId == null || candidateId.isBlank()) return false;
        for (Candidate c : election.candidates) {
            if (c.id.equals(candidateId)) return false; // уже выдвинут
        }
        election.candidates.add(new Candidate(candidateId, name, partyName, 0));
        return true;
    }

    public boolean castVote(ElectionType type, String voterId, String candidateId) {
        Election election = getOrCreateElection(type);
        if (!election.open || voterId == null || voterId.isBlank()) return false;
        if (election.voterIds.contains(voterId)) return false; // защита от повторного голосования

        for (Candidate c : election.candidates) {
            if (c.id.equals(candidateId)) {
                c.votes++;
                election.voterIds.add(voterId);
                return true;
            }
        }
        return false;
    }

    public Optional<Candidate> finishAndCountVotes(ElectionType type) {
        Election election = getOrCreateElection(type);
        election.open = false;

        Candidate best = null;
        for (Candidate c : election.candidates) {
            if (best == null || c.votes > best.votes) {
                best = c;
            }
        }

        if (best != null) {
            election.winnerId = best.id;
            election.winnerName = best.displayName;
            if (type == ElectionType.PRESIDENT) {
                currentPresidentName = best.displayName;
            } else {
                currentPrimeMinisterName = best.displayName;
            }
            return Optional.of(best);
        }
        return Optional.empty();
    }

    public Election startRepeatElection(ElectionType type) {
        Election fresh = new Election(UUID.randomUUID(), type, true);
        if (type == ElectionType.PRESIDENT) {
            presidentElection = fresh;
        } else {
            primeMinisterElection = fresh;
        }
        return fresh;
    }

    public String getCurrentPresidentName() {
        return currentPresidentName;
    }

    public String getCurrentPrimeMinisterName() {
        return currentPrimeMinisterName;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("President", currentPresidentName);
        tag.putString("PrimeMinister", currentPrimeMinisterName);
        if (presidentElection != null) tag.put("PresElection", presidentElection.save());
        if (primeMinisterElection != null) tag.put("PmElection", primeMinisterElection.save());
        return tag;
    }

    public void load(CompoundTag tag) {
        currentPresidentName = tag.getString("President");
        currentPrimeMinisterName = tag.getString("PrimeMinister");
        if (tag.contains("PresElection")) presidentElection = Election.load(tag.getCompound("PresElection"));
        if (tag.contains("PmElection")) primeMinisterElection = Election.load(tag.getCompound("PmElection"));
    }
}