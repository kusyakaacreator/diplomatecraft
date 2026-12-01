package com.diplomatecraft.network;

import com.diplomatecraft.DiplomateCraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class ModNetwork {
    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DiplomateCraft.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals);

    private static int nextId = 0;

    public static void register() {
        CHANNEL.registerMessage(nextId++, CreatePartyPacket.class,
                CreatePartyPacket::encode, CreatePartyPacket::decode, CreatePartyPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, JoinPartyPacket.class,
                JoinPartyPacket::encode, JoinPartyPacket::decode, JoinPartyPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, LeavePartyPacket.class,
                LeavePartyPacket::encode, LeavePartyPacket::decode, LeavePartyPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, SyncPartiesPacket.class,
                SyncPartiesPacket::encode, SyncPartiesPacket::decode, SyncPartiesPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    private ModNetwork() {}
}
