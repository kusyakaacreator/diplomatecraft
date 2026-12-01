package com.diplomatecraft.party;

import com.diplomatecraft.menu.PoliticalRegistryMenu;
import com.diplomatecraft.network.ModNetwork;
import com.diplomatecraft.network.SyncPartiesPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;
import java.util.UUID;

/**
 * Server-side entry point for player actions. Every action is validated here:
 * the player must have the Political Registry open and be close enough to it.
 */
public final class PartyService {

    public static void createParty(ServerPlayer player, String name) {
        if (!canUseRegistry(player)) {
            return;
        }
        PartyData data = prepare(player);
        finish(player, data, data.createParty(player.getUUID(), playerName(player), name));
    }

    public static void joinParty(ServerPlayer player, UUID partyId) {
        if (!canUseRegistry(player)) {
            return;
        }
        PartyData data = prepare(player);
        finish(player, data, data.joinParty(player.getUUID(), playerName(player), partyId));
    }

    public static void leaveParty(ServerPlayer player) {
        if (!canUseRegistry(player)) {
            return;
        }
        PartyData data = prepare(player);
        finish(player, data, data.leaveParty(player.getUUID()));
    }

    /** Sends the current party list to one player together with an optional status message. */
    public static void sendSync(ServerPlayer player, String messageKey, List<String> messageArgs) {
        PartyData data = PartyData.get(player.server);
        data.refreshPlayerName(player.getUUID(), playerName(player));
        send(player, data, messageKey, messageArgs);
    }

    private static boolean canUseRegistry(ServerPlayer player) {
        return player.containerMenu instanceof PoliticalRegistryMenu menu && menu.stillValid(player);
    }

    private static PartyData prepare(ServerPlayer player) {
        PartyData data = PartyData.get(player.server);
        data.refreshPlayerName(player.getUUID(), playerName(player));
        return data;
    }

    private static void finish(ServerPlayer actor, PartyData data, PartyOutcome outcome) {
        if (outcome.result().isSuccess()) {
            // Everyone else who currently has the registry open sees the change immediately.
            for (ServerPlayer other : actor.server.getPlayerList().getPlayers()) {
                if (other != actor && other.containerMenu instanceof PoliticalRegistryMenu) {
                    send(other, data, "", List.of());
                }
            }
        }
        send(actor, data, outcome.result().messageKey(), outcome.args());
    }

    private static void send(ServerPlayer player, PartyData data, String messageKey, List<String> messageArgs) {
        SyncPartiesPacket packet = new SyncPartiesPacket(
                data.snapshot(), data.getPartyIdOf(player.getUUID()), messageKey, messageArgs);
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    private static String playerName(ServerPlayer player) {
        return player.getGameProfile().getName();
    }

    private PartyService() {}
}
