package com.diplomatecraft.party;

import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Read-only snapshot of a party that is sent to clients. The leader is always the first member name. */
public record PartyInfo(UUID id, String name, UUID leaderId, String leaderName, List<String> memberNames) {
    private static final int MAX_STRING = 64;

    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(id);
        buf.writeUtf(name, MAX_STRING);
        buf.writeUUID(leaderId);
        buf.writeUtf(leaderName, MAX_STRING);
        buf.writeVarInt(memberNames.size());
        for (String member : memberNames) {
            buf.writeUtf(member, MAX_STRING);
        }
    }

    public static PartyInfo read(FriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        String name = buf.readUtf(MAX_STRING);
        UUID leaderId = buf.readUUID();
        String leaderName = buf.readUtf(MAX_STRING);
        int count = buf.readVarInt();
        List<String> members = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            members.add(buf.readUtf(MAX_STRING));
        }
        return new PartyInfo(id, name, leaderId, leaderName, List.copyOf(members));
    }
}
