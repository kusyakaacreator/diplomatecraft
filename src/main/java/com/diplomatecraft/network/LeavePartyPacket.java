package com.diplomatecraft.network;

import com.diplomatecraft.party.PartyService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: leave the current party. */
public record LeavePartyPacket() {
    public void encode(FriendlyByteBuf buf) {
        // no data
    }

    public static LeavePartyPacket decode(FriendlyByteBuf buf) {
        return new LeavePartyPacket();
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                PartyService.leaveParty(player);
            }
        });
        context.setPacketHandled(true);
    }
}
