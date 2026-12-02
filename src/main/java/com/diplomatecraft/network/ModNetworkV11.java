package com.diplomatecraft.network;

import com.diplomatecraft.client.ClientWorldV11Cache;
import com.diplomatecraft.election.ElectionSystem;
import com.diplomatecraft.election.ElectionType;
import com.diplomatecraft.flag.FlagManager;
import com.diplomatecraft.government.CabinetSystem;
import com.diplomatecraft.legislation.LegislationSystem;
import com.diplomatecraft.legislation.VoteChoice;
import com.diplomatecraft.politics.AlliancePathSystem;
import com.diplomatecraft.politics.Ideology;
import com.diplomatecraft.politics.PoliticsSystem;
import com.diplomatecraft.world.DiplomateWorldData;
import com.diplomatecraft.world.SettlementAndEconomySystem;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public class ModNetworkV11 {
    private static final String PROTOCOL = "1.1.0";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("diplomatecraft", "v1_1_channel"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
    private static int packetId;
    private static int nextId() { return packetId++; }

    public static void register() {
        CHANNEL.registerMessage(nextId(), ActionPacket.class, ActionPacket::encode, ActionPacket::decode, ActionPacket::handle);
        CHANNEL.registerMessage(nextId(), SyncWorldV11Packet.class, SyncWorldV11Packet::encode, SyncWorldV11Packet::decode, SyncWorldV11Packet::handle);
    }
    public static void sendToServer(ActionPacket packet) { CHANNEL.sendToServer(packet); }
    public static void syncToPlayer(ServerPlayer player, DiplomateWorldData data) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncWorldV11Packet(data.save(), FlagManager.getCustomFlagFiles()));
    }
    public static void syncToAll(DiplomateWorldData data) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), new SyncWorldV11Packet(data.save(), FlagManager.getCustomFlagFiles()));
    }

    /** All state-changing actions are executed on the server thread and validated against server data. */
    public static class ActionPacket {
        public final String action, arg1, arg2;
        public final int intArg;
        public final BlockPos posArg;
        public ActionPacket(String action, String arg1, String arg2, int intArg, BlockPos posArg) {
            this.action = action; this.arg1 = arg1; this.arg2 = arg2; this.intArg = intArg; this.posArg = posArg;
        }
        public static void encode(ActionPacket pkt, FriendlyByteBuf buf) {
            buf.writeUtf(pkt.action); buf.writeUtf(pkt.arg1); buf.writeUtf(pkt.arg2); buf.writeInt(pkt.intArg); buf.writeBlockPos(pkt.posArg);
        }
        public static ActionPacket decode(FriendlyByteBuf buf) {
            return new ActionPacket(buf.readUtf(64), buf.readUtf(256), buf.readUtf(512), buf.readInt(), buf.readBlockPos());
        }
        public static void handle(ActionPacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
            NetworkEvent.Context ctx = ctxSupplier.get();
            ctx.enqueueWork(() -> {
                ServerPlayer sender = ctx.getSender();
                if (sender == null || sender.server == null) return;
                DiplomateWorldData data = DiplomateWorldData.get(sender.server);
                if (pkt.action.equals("SYNC_WORLD")) {
                    syncToPlayer(sender, data);
                    return;
                }
                ElectionSystem elections = data.getElections();
                LegislationSystem legislation = data.getLegislation();
                PoliticsSystem politics = data.getPolitics();
                SettlementAndEconomySystem economy = data.getSettlementsAndEconomy();
                CabinetSystem cabinet = data.getCabinet();
                try {
                    switch (pkt.action) {
                        case "NOMINATE_PRESIDENT" -> { if (!data.getWarAndRegime().areElectionsCancelled()) elections.nominateCandidate(ElectionType.PRESIDENT, sender.getStringUUID(), sender.getName().getString(), politics.getRulingPartyName()); }
                        case "VOTE_PRESIDENT" -> { if (!data.getWarAndRegime().areElectionsCancelled()) elections.castVote(ElectionType.PRESIDENT, sender.getStringUUID(), pkt.arg1); }
                        case "FINISH_PRESIDENT_ELECTION" -> elections.finishAndCountVotes(ElectionType.PRESIDENT);
                        case "REPEAT_PRESIDENT_ELECTION" -> {
                            if (!data.getWarAndRegime().areElectionsCancelled()) {
                                elections.startRepeatElection(ElectionType.PRESIDENT);
                                Component btn = Component.translatable("chat.diplomatecraft.campaign.start_button").setStyle(Style.EMPTY.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/diplomatecraft campaign")));
                                sender.sendSystemMessage(btn);
                            }
                        }
                        case "CREATE_BILL" -> legislation.createBill(pkt.arg1, pkt.arg2, sender.getName().getString());
                        case "VOTE_BILL" -> legislation.vote(UUID.fromString(pkt.arg1), sender.getStringUUID(), VoteChoice.valueOf(pkt.arg2));
                        case "TALLY_BILL" -> legislation.tallyVotes(UUID.fromString(pkt.arg1));
                        case "SIGN_BILL" -> { if (legislation.signByPresident(UUID.fromString(pkt.arg1))) { economy.adjustEconomy(pkt.intArg, pkt.intArg / 2); politics.adjustPartyRating(politics.getRulingPartyName(), pkt.intArg >= 0 ? 4 : -6); if (pkt.intArg < 0) politics.adjustPublicUnrest(8); } }
                        case "VETO_BILL" -> legislation.vetoByPresident(UUID.fromString(pkt.arg1));
                        case "RECONSIDER_BILL" -> legislation.sendToReconsideration(UUID.fromString(pkt.arg1));
                        case "SET_IDEOLOGY" -> politics.setPartyIdeology(pkt.arg1, Ideology.fromId(pkt.arg2));
                        case "SET_COUNTRY_PATH" -> AlliancePathSystem.Path.fromId(pkt.arg1)
                                .ifPresent(data.getAlliancePaths()::selectCourse);
                        case "TAKE_INTEGRATION_DECISION" -> AlliancePathSystem.Decision.fromId(pkt.arg1)
                                .ifPresent(data.getAlliancePaths()::takeDecision);
                        case "SET_PARTY_PATH" -> {
                            if (politics.getPartyIdeologies().containsKey(pkt.arg1)
                                    || pkt.arg1.equals(politics.getRulingPartyName())) {
                                AlliancePathSystem.Path.fromId(pkt.arg2).ifPresent(path ->
                                        data.getAlliancePaths().setPartyCourse(pkt.arg1, path));
                            }
                        }
                        case "CREATE_COALITION" -> politics.createCoalition(pkt.arg1, pkt.arg2);
                        case "INVITE_COALITION" -> politics.inviteToCoalition(UUID.fromString(pkt.arg1), pkt.arg2);
                        case "RESPOND_COALITION" -> politics.respondToInvite(UUID.fromString(pkt.arg1), pkt.arg2, pkt.intArg == 1);
                        case "DISSOLVE_COALITION" -> politics.dissolveCoalition(UUID.fromString(pkt.arg1));
                        case "SWITCH_RULING_COALITION" -> politics.switchRulingCoalition(UUID.fromString(pkt.arg1));
                        case "START_RALLY" -> politics.startRally(pkt.arg1, pkt.arg2, sender.level().getGameTime());
                        case "START_POLITICAL_GAME" -> data.getPoliticalGames().startNewPoliticalGame(Math.max(4, Math.min(32, pkt.intArg)), List.of(politics.getRulingPartyName().isEmpty() ? "Union Bloc" : politics.getRulingPartyName()));
                        case "REGISTER_SETTLEMENT" -> economy.registerOrUpdateSettlement(pkt.arg1, SettlementAndEconomySystem.SettlementType.valueOf(pkt.arg2), pkt.posArg);
                        case "MAKE_CAPITAL" -> economy.makeCapital(sender.serverLevel(), UUID.fromString(pkt.arg1));
                        case "APPOINT_MINISTER" -> {
                            CabinetSystem.Role role = CabinetSystem.Role.valueOf(pkt.arg1);
                            boolean ok = cabinet.appointMinister(role, UUID.fromString(pkt.arg2));
                            sender.sendSystemMessage(Component.translatable(ok ? "message.diplomatecraft.cabinet.appointed" : "message.diplomatecraft.cabinet.failed"));
                        }
                        case "PROPOSE_PRIME_MINISTER" -> {
                            boolean ok = cabinet.proposePrimeMinister(UUID.fromString(pkt.arg1));
                            sender.sendSystemMessage(Component.translatable(ok ? "message.diplomatecraft.cabinet.pm_proposed" : "message.diplomatecraft.cabinet.failed"));
                        }
                        case "VOTE_PRIME_MINISTER" -> {
                            boolean ok = cabinet.votePrimeMinister(sender.getUUID(), Boolean.parseBoolean(pkt.arg1), sender.server.getPlayerList().getPlayerCount());
                            sender.sendSystemMessage(Component.translatable(ok ? "message.diplomatecraft.cabinet.vote_registered" : "message.diplomatecraft.cabinet.vote_failed"));
                        }
                        case "REFRESH_FLAGS" -> FlagManager.reloadCustomFlags();
                        default -> { }
                    }
                } catch (IllegalArgumentException ignored) {
                    sender.sendSystemMessage(Component.translatable("message.diplomatecraft.cabinet.failed"));
                }
                data.setDirty();
                syncToAll(data);
            });
            ctx.setPacketHandled(true);
        }
    }

    public static class SyncWorldV11Packet {
        public final CompoundTag worldDataTag;
        public final List<String> customFlags;
        public SyncWorldV11Packet(CompoundTag worldDataTag, List<String> customFlags) { this.worldDataTag = worldDataTag; this.customFlags = customFlags; }
        public static void encode(SyncWorldV11Packet pkt, FriendlyByteBuf buf) {
            buf.writeNbt(pkt.worldDataTag); buf.writeInt(pkt.customFlags.size()); for (String flag : pkt.customFlags) buf.writeUtf(flag);
        }
        public static SyncWorldV11Packet decode(FriendlyByteBuf buf) {
            CompoundTag tag = buf.readNbt(); int size = Math.max(0, Math.min(4096, buf.readInt()));
            java.util.ArrayList<String> flags = new java.util.ArrayList<>(size);
            for (int i = 0; i < size; i++) flags.add(buf.readUtf(256));
            return new SyncWorldV11Packet(tag != null ? tag : new CompoundTag(), flags);
        }
        public static void handle(SyncWorldV11Packet pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
            NetworkEvent.Context ctx = ctxSupplier.get(); ctx.enqueueWork(() -> ClientWorldV11Cache.update(pkt.worldDataTag, pkt.customFlags)); ctx.setPacketHandled(true);
        }
    }
}
