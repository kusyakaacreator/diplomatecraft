package com.diplomatecraft.network;

import com.diplomatecraft.party.PartyService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: create a party with the given name. */
public record CreatePartyPacket(String name) {
    private static final int MAX_PACKET_NAME = 64;

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(name.length() > MAX_PACKET_NAME ? name.substring(0, MAX_PACKET_NAME) : name, MAX_PACKET_NAME);
    }

    public static CreatePartyPacket decode(FriendlyByteBuf buf) {
        return new CreatePartyPacket(buf.readUtf(MAX_PACKET_NAME));
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                PartyService.createParty(player, name);
            }
        });
        context.setPacketHandled(true);
    }
}
