package com.diplomatecraft.party;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Persistent storage and all rules of the party system. Saved in the overworld data folder,
 * so it survives world and server restarts. Only used on the server thread.
 */
public class PartyData extends SavedData {
    public static final String STORAGE_NAME = "diplomatecraft_parties";
    public static final int DATA_VERSION = 1;
    public static final int MIN_NAME_LENGTH = 3;
    public static final int MAX_NAME_LENGTH = 24;

    private static final Pattern NAME_PATTERN = Pattern.compile("^[\\p{L}\\p{N}][\\p{L}\\p{N} .'_-]*$");

    private final Map<UUID, Party> parties = new LinkedHashMap<>();
    /** player id -> party id. Guarantees that a player is in at most one party. */
    private final Map<UUID, UUID> memberships = new HashMap<>();

    public static PartyData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(PartyData::load, PartyData::new, STORAGE_NAME);
    }

    // ---------- queries ----------

    @Nullable
    public UUID getPartyIdOf(UUID playerId) {
        return memberships.get(playerId);
    }

    public List<PartyInfo> snapshot() {
        List<Party> sorted = new ArrayList<>(parties.values());
        sorted.sort(Comparator.comparing(p -> p.getName().toLowerCase(Locale.ROOT)));
        List<PartyInfo> result = new ArrayList<>(sorted.size());
        for (Party party : sorted) {
            result.add(party.toInfo());
        }
        return result;
    }

    // ---------- actions ----------

    public PartyOutcome createParty(UUID playerId, String playerName, String rawName) {
        if (memberships.containsKey(playerId)) {
            return PartyOutcome.of(PartyResult.ALREADY_IN_PARTY);
        }
        String name = normalizeName(rawName);
        PartyResult invalid = validateName(name);
        if (invalid != null) {
            return PartyOutcome.of(invalid);
        }
        if (isNameTaken(name)) {
            return PartyOutcome.of(PartyResult.NAME_TAKEN);
        }
        Party party = Party.create(name, playerId, playerName);
        parties.put(party.getId(), party);
        memberships.put(playerId, party.getId());
        setDirty();
        return PartyOutcome.of(PartyResult.CREATED, name);
    }

    public PartyOutcome joinParty(UUID playerId, String playerName, UUID partyId) {
        if (memberships.containsKey(playerId)) {
            return PartyOutcome.of(PartyResult.ALREADY_IN_PARTY);
        }
        Party party = parties.get(partyId);
        if (party == null) {
            return PartyOutcome.of(PartyResult.PARTY_NOT_FOUND);
        }
        party.addMember(playerId, playerName);
        memberships.put(playerId, party.getId());
        setDirty();
        return PartyOutcome.of(PartyResult.JOINED, party.getName());
    }

    public PartyOutcome leaveParty(UUID playerId) {
        UUID partyId = memberships.get(playerId);
        Party party = partyId == null ? null : parties.get(partyId);
        if (party == null) {
            memberships.remove(playerId);
            return PartyOutcome.of(PartyResult.NOT_IN_PARTY);
        }
        party.removeMember(playerId);
        memberships.remove(playerId);
        setDirty();

        if (party.isEmpty()) {
            parties.remove(party.getId());
            return PartyOutcome.of(PartyResult.DISBANDED, party.getName());
        }
        if (party.getLeaderId().equals(playerId)) {
            UUID newLeader = party.firstMemberId();
            party.setLeader(newLeader);
            return PartyOutcome.of(PartyResult.LEADERSHIP_TRANSFERRED, party.getName(), party.getMemberName(newLeader));
        }
        return PartyOutcome.of(PartyResult.LEFT, party.getName());
    }

    /** Keeps the stored player name up to date (players can change their Minecraft name). */
    public void refreshPlayerName(UUID playerId, String playerName) {
        UUID partyId = memberships.get(playerId);
        Party party = partyId == null ? null : parties.get(partyId);
        if (party != null && party.updateMemberName(playerId, playerName)) {
            setDirty();
        }
    }

    // ---------- name rules ----------

    public static String normalizeName(String raw) {
        return raw == null ? "" : raw.trim().replaceAll("\\s+", " ");
    }

    /** Returns an error result, or null if the (already normalized) name is valid. */
    @Nullable
    public static PartyResult validateName(String name) {
        if (name.isEmpty()) {
            return PartyResult.NAME_EMPTY;
        }
        if (name.length() < MIN_NAME_LENGTH || name.length() > MAX_NAME_LENGTH) {
            return PartyResult.NAME_LENGTH;
        }
        if (!NAME_PATTERN.matcher(name).matches()) {
            return PartyResult.NAME_CHARS;
        }
        return null;
    }

    private boolean isNameTaken(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        for (Party party : parties.values()) {
            if (party.getName().toLowerCase(Locale.ROOT).equals(key)) {
                return true;
            }
        }
        return false;
    }

    // ---------- persistence ----------

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("DataVersion", DATA_VERSION);
        ListTag list = new ListTag();
        for (Party party : parties.values()) {
            list.add(party.save());
        }
        tag.put("Parties", list);
        return tag;
    }

    public static PartyData load(CompoundTag tag) {
        PartyData data = new PartyData();
        ListTag list = tag.getList("Parties", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            Party party = Party.load(list.getCompound(i));
            if (party == null || data.parties.containsKey(party.getId())) {
                continue;
            }
            // Repair corrupted data: a player may only be in one party.
            for (UUID memberId : party.memberIds()) {
                if (data.memberships.containsKey(memberId)) {
                    party.removeMember(memberId);
                }
            }
            if (party.isEmpty()) {
                continue;
            }
            if (!party.isMember(party.getLeaderId())) {
                party.setLeader(party.firstMemberId());
            }
            data.parties.put(party.getId(), party);
            for (UUID memberId : party.memberIds()) {
                data.memberships.put(memberId, party.getId());
            }
        }
        return data;
    }
}
