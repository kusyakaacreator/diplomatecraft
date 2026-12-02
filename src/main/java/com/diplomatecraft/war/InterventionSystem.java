package com.diplomatecraft.war;

import com.diplomatecraft.entity.RebelEntity;
import com.diplomatecraft.world.DiplomateWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class InterventionSystem {
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION,
            new ResourceLocation("diplomatecraft", "intervention"));
    private static final int OFFER_INTERVAL = 10 * 60;
    private static final int DELAY_SECONDS = 10 * 60;
    private static final int PENALTY_INTERVAL = 5 * 60;
    private static final int CAPTURE_SECONDS = 30;

    public enum Country {
        CAMBODIA(true), INDONESIA(true), MYANMAR(true), MALI(false), MOROCCO(false),
        BURKINA_FASO(false), SYRIA(false), LEBANON(false), YEMEN(false),
        COLOMBIA(true), VENEZUELA(true), ECUADOR(true);

        private final boolean tropical;
        Country(boolean tropical) { this.tropical = tropical; }
        public String key() { return "intervention.diplomatecraft.country." + name().toLowerCase(Locale.ROOT); }
        public boolean tropical() { return tropical; }
    }

    private static final class Point {
        private final BlockPos position;
        private int progress;
        private boolean captured;
        private Point(BlockPos position) { this.position = position; }
    }

    private record ReturnLocation(ResourceLocation dimension, double x, double y, double z, float yaw, float pitch) {}
    private Country offer;
    private Country active;
    private int offerTimer;
    private int offerAttempts;
    private int elapsedSeconds;
    private int sequence;
    private long treasury;
    private final Map<Country, Integer> relations = new EnumMap<>(Country.class);
    private final Map<UUID, ReturnLocation> returnLocations = new HashMap<>();
    private final List<Point> points = new ArrayList<>();

    public Country getOffer() { return offer; }
    public Country getActive() { return active; }
    public long getTreasury() { return treasury; }
    public int getRelations(Country country) { return relations.getOrDefault(country, 0); }
    public int getCapturedCount() { return (int) points.stream().filter(point -> point.captured).count(); }
    public int getElapsedSeconds() { return elapsedSeconds; }
    public List<BlockPos> getUncapturedPoints() {
        return points.stream().filter(point -> !point.captured).map(point -> point.position).toList();
    }

    /** Called once per second while at least one player is online. */
    public void tick(MinecraftServer server, DiplomateWorldData data) {
        if (active == null) {
            if (offer == null && ++offerTimer >= OFFER_INTERVAL) {
                offerTimer = 0;
                offerAttempts++;
                if (offerAttempts >= 3 || server.overworld().random.nextInt(3) == 0) {
                    offerAttempts = 0;
                    Country[] countries = Country.values();
                    offer = countries[server.overworld().random.nextInt(countries.length)];
                    var message = Component.translatable("intervention.diplomatecraft.offer",
                            Component.translatable(offer.key()),
                            Component.translatable("intervention.diplomatecraft.request." + offer.name().toLowerCase(Locale.ROOT)));
                    message.append(Component.literal(" [").append(Component.translatable("intervention.diplomatecraft.accept"))
                            .append("]").withStyle(style -> style.withClickEvent(new ClickEvent(
                                    ClickEvent.Action.RUN_COMMAND, "/diplomatecraft intervention accept"))));
                    server.getPlayerList().broadcastSystemMessage(message, false);
                }
            }
            return;
        }

        ServerLevel level = server.getLevel(DIMENSION);
        if (level == null) return;
        elapsedSeconds++;
        if (elapsedSeconds >= DELAY_SECONDS && (elapsedSeconds - DELAY_SECONDS) % PENALTY_INTERVAL == 0) {
            String rulingParty = data.getPolitics().getRulingPartyName();
            if (!rulingParty.isBlank()) {
                data.getPolitics().adjustPartyRating(rulingParty, -5);
                server.getPlayerList().broadcastSystemMessage(Component.translatable("intervention.diplomatecraft.delayed"), false);
            }
        }
        for (int i = 0; i < points.size(); i++) {
            Point point = points.get(i);
            if (point.captured) continue;
            boolean present = level.players().stream().anyMatch(player -> player.isAlive() && !player.isSpectator()
                    && player.blockPosition().distSqr(point.position) <= 64);
            boolean contested = !level.getEntitiesOfClass(RebelEntity.class, new AABB(point.position).inflate(8),
                    enemy -> enemy.isAlive() && enemy.getTags().contains("diplomatecraft_intervention_enemy")).isEmpty();
            point.progress = present && !contested ? point.progress + 1 : 0;
            if (point.progress >= CAPTURE_SECONDS) {
                point.captured = true;
                server.getPlayerList().broadcastSystemMessage(Component.translatable(
                        "intervention.diplomatecraft.captured", i + 1, getCapturedCount()), false);
            }
        }
        if (getCapturedCount() == 5) {
            Country completed = active;
            treasury += 1000;
            relations.put(completed, Math.min(100, getRelations(completed) + 10));
            active = null;
            points.clear();
            offerTimer = 0;
            server.getPlayerList().broadcastSystemMessage(Component.translatable(
                    "intervention.diplomatecraft.success", Component.translatable(completed.key()), 1000,
                    getRelations(completed)), false);
        }
    }

    public boolean accept(ServerPlayer player, ServerLevel level) {
        if (offer == null || active != null || returnLocations.containsKey(player.getUUID())
                || player.serverLevel().dimension().equals(DIMENSION)) return false;
        int x = sequence * 512;
        if (sequence >= 50_000) return false;
        BlockPos center = new BlockPos(x, 80, 0);
        BattleMapGenerator.GeneratedMap map = BattleMapGenerator.generateIntervention(level, center, offer.tropical());
        points.clear();
        for (BlockPos pos : map.objectives()) points.add(new Point(pos));
        sequence++;
        active = offer;
        offer = null;
        elapsedSeconds = 0;
        return join(player, level);
    }

    public boolean join(ServerPlayer player, ServerLevel level) {
        if (active == null || points.size() != 5 || returnLocations.containsKey(player.getUUID())
                || player.serverLevel().dimension().equals(DIMENSION)) return false;
        returnLocations.put(player.getUUID(), new ReturnLocation(player.serverLevel().dimension().location(),
                player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot()));
        BlockPos center = points.get(4).position.offset(0, 0, 6);
        player.teleportTo(level, center.getX() - 28.5, center.getY(), center.getZ() + 28.5,
                player.getYRot(), player.getXRot());
        return true;
    }

    public boolean returnPlayer(ServerPlayer player) {
        ReturnLocation location = returnLocations.get(player.getUUID());
        if (location == null) return false;
        ServerLevel level = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, location.dimension));
        if (level == null) return false;
        player.teleportTo(level, location.x, location.y, location.z, location.yaw, location.pitch);
        returnLocations.remove(player.getUUID());
        return true;
    }

    public boolean decline() {
        if (offer == null) return false;
        offer = null;
        offerTimer = 0;
        return true;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (offer != null) tag.putString("Offer", offer.name());
        if (active != null) tag.putString("Active", active.name());
        tag.putInt("OfferTimer", offerTimer);
        tag.putInt("OfferAttempts", offerAttempts);
        tag.putInt("ElapsedSeconds", elapsedSeconds);
        tag.putInt("Sequence", sequence);
        tag.putLong("Treasury", treasury);
        ListTag pointTags = new ListTag();
        for (Point point : points) {
            CompoundTag entry = new CompoundTag();
            entry.putLong("Pos", point.position.asLong());
            entry.putInt("Progress", point.progress);
            entry.putBoolean("Captured", point.captured);
            pointTags.add(entry);
        }
        tag.put("Points", pointTags);
        ListTag relationTags = new ListTag();
        for (var entry : relations.entrySet()) {
            CompoundTag relation = new CompoundTag();
            relation.putString("Country", entry.getKey().name());
            relation.putInt("Score", entry.getValue());
            relationTags.add(relation);
        }
        tag.put("Relations", relationTags);
        ListTag returns = new ListTag();
        for (var entry : returnLocations.entrySet()) {
            CompoundTag location = new CompoundTag();
            location.putUUID("Player", entry.getKey());
            location.putString("Dimension", entry.getValue().dimension.toString());
            location.putDouble("X", entry.getValue().x);
            location.putDouble("Y", entry.getValue().y);
            location.putDouble("Z", entry.getValue().z);
            location.putFloat("Yaw", entry.getValue().yaw);
            location.putFloat("Pitch", entry.getValue().pitch);
            returns.add(location);
        }
        tag.put("Returns", returns);
        return tag;
    }

    public void load(CompoundTag tag) {
        offer = readCountry(tag.getString("Offer"));
        active = readCountry(tag.getString("Active"));
        offerTimer = Math.max(0, tag.getInt("OfferTimer"));
        offerAttempts = Math.max(0, Math.min(2, tag.getInt("OfferAttempts")));
        elapsedSeconds = Math.max(0, tag.getInt("ElapsedSeconds"));
        sequence = Math.max(0, tag.getInt("Sequence"));
        treasury = Math.max(0, tag.getLong("Treasury"));
        points.clear();
        ListTag pointTags = tag.getList("Points", Tag.TAG_COMPOUND);
        for (int i = 0; i < pointTags.size(); i++) {
            CompoundTag entry = pointTags.getCompound(i);
            Point point = new Point(BlockPos.of(entry.getLong("Pos")));
            point.progress = Math.max(0, Math.min(CAPTURE_SECONDS, entry.getInt("Progress")));
            point.captured = entry.getBoolean("Captured");
            points.add(point);
        }
        relations.clear();
        ListTag relationTags = tag.getList("Relations", Tag.TAG_COMPOUND);
        for (int i = 0; i < relationTags.size(); i++) {
            CompoundTag entry = relationTags.getCompound(i);
            Country country = readCountry(entry.getString("Country"));
            if (country != null) relations.put(country, Math.max(-100, Math.min(100, entry.getInt("Score"))));
        }
        returnLocations.clear();
        ListTag returns = tag.getList("Returns", Tag.TAG_COMPOUND);
        for (int i = 0; i < returns.size(); i++) {
            CompoundTag entry = returns.getCompound(i);
            ResourceLocation dimension = ResourceLocation.tryParse(entry.getString("Dimension"));
            if (entry.hasUUID("Player") && dimension != null) returnLocations.put(entry.getUUID("Player"),
                    new ReturnLocation(dimension, entry.getDouble("X"), entry.getDouble("Y"), entry.getDouble("Z"),
                            entry.getFloat("Yaw"), entry.getFloat("Pitch")));
        }
    }

    private static Country readCountry(String value) {
        try { return Country.valueOf(value); }
        catch (IllegalArgumentException ex) { return null; }
    }
}
