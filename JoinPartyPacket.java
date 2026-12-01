package com.diplomatecraft.network;

import com.diplomatecraft.party.PartyService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** Client -> server: join the party with the given id. */
public record JoinPartyPacket(UUID partyId) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(partyId);
    }

    public static JoinPartyPacket decode(FriendlyByteBuf buf) {
        return new JoinPartyPacket(buf.readUUID());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                PartyService.joinParty(player, partyId);
            }
        });
        context.setPacketHandled(true);
    }
}
