package com.diplomatecraft.party;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** A political party. Members are kept in join order (UUID -> last known player name). */
public class Party {
    private final UUID id;
    private final String name;
    private final long createdAt;
    private final LinkedHashMap<UUID, String> members = new LinkedHashMap<>();
    private UUID leaderId;

    private Party(UUID id, String name, UUID leaderId, long createdAt) {
        this.id = id;
        this.name = name;
        this.leaderId = leaderId;
        this.createdAt = createdAt;
    }

    public static Party create(String name, UUID leaderId, String leaderName) {
        Party party = new Party(UUID.randomUUID(), name, leaderId, System.currentTimeMillis());
        party.members.put(leaderId, leaderName);
        return party;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public UUID getLeaderId() {
        return leaderId;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public String getMemberName(UUID playerId) {
        return members.getOrDefault(playerId, "?");
    }

    public boolean isMember(UUID playerId) {
        return members.containsKey(playerId);
    }

    /** Copy of the member ids, safe to iterate while removing members. */
    public List<UUID> memberIds() {
        return new ArrayList<>(members.keySet());
    }

    public boolean isEmpty() {
        return members.isEmpty();
    }

    public void addMember(UUID playerId, String playerName) {
        members.put(playerId, playerName);
    }

    public void removeMember(UUID playerId) {
        members.remove(playerId);
    }

    public void setLeader(UUID playerId) {
        this.leaderId = playerId;
    }

    /** The member who joined earliest. The party must not be empty. */
    public UUID firstMemberId() {
        return members.keySet().iterator().next();
    }

    /** Updates a stored player name. Returns true if it changed. */
    public boolean updateMemberName(UUID playerId, String playerName) {
        String old = members.get(playerId);
        if (old == null || old.equals(playerName)) {
            return false;
        }
        members.put(playerId, playerName);
        return true;
    }

    public PartyInfo toInfo() {
        String leaderName = getMemberName(leaderId);
        List<String> names = new ArrayList<>();
        names.add(leaderName);
        for (Map.Entry<UUID, String> entry : members.entrySet()) {
            if (!entry.getKey().equals(leaderId)) {
                names.add(entry.getValue());
            }
        }
        return new PartyInfo(id, name, leaderId, leaderName, List.copyOf(names));
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);
        tag.putString("Name", name);
        tag.putUUID("Leader", leaderId);
        tag.putLong("CreatedAt", createdAt);
        ListTag list = new ListTag();
        for (Map.Entry<UUID, String> entry : members.entrySet()) {
            CompoundTag member = new CompoundTag();
            member.putUUID("Id", entry.getKey());
            member.putString("Name", entry.getValue());
            list.add(member);
        }
        tag.put("Members", list);
        return tag;
    }

    @Nullable
    public static Party load(CompoundTag tag) {
        if (!tag.hasUUID("Id") || !tag.hasUUID("Leader")) {
            return null;
        }
        String name = tag.getString("Name");
        if (name.isBlank()) {
            return null;
        }
        Party party = new Party(tag.getUUID("Id"), name, tag.getUUID("Leader"), tag.getLong("CreatedAt"));
        ListTag list = tag.getList("Members", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag member = list.getCompound(i);
            if (member.hasUUID("Id")) {
                party.members.put(member.getUUID("Id"), member.getString("Name"));
            }
        }
        return party;
    }
}
