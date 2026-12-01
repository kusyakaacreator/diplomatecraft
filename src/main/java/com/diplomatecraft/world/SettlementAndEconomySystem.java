package com.diplomatecraft.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.*;

public class SettlementAndEconomySystem {

    public enum SettlementType {
        VILLAGE("village"),
        CITY("city"),
        CAPITAL("capital");

        private final String id;

        SettlementType(String id) {
            this.id = id;
        }

        public String getTranslationKey() {
            return "settlement.type.diplomatecraft." + id;
        }
    }

    public static class Settlement {
        public final UUID id;
        public String name;
        public SettlementType type;
        public BlockPos centerPos;
        public boolean parliamentBuilt;

        public Settlement(UUID id, String name, SettlementType type, BlockPos centerPos, boolean parliamentBuilt) {
            this.id = id;
            this.name = name;
            this.type = type;
            this.centerPos = centerPos;
            this.parliamentBuilt = parliamentBuilt;
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("Id", id);
            tag.putString("Name", name);
            tag.putString("Type", type.name());
            tag.putInt("X", centerPos.getX());
            tag.putInt("Y", centerPos.getY());
            tag.putInt("Z", centerPos.getZ());
            tag.putBoolean("ParliamentBuilt", parliamentBuilt);
            return tag;
        }

        public static Settlement load(CompoundTag tag) {
            return new Settlement(
                    tag.getUUID("Id"),
                    tag.getString("Name"),
                    SettlementType.valueOf(tag.getString("Type")),
                    new BlockPos(tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z")),
                    tag.getBoolean("ParliamentBuilt")
            );
        }
    }

    private final List<Settlement> settlements = new ArrayList<>();
    private double gdp = 100.0;        // ВВП (в условных млрд)
    private int economyHealth = 65;    // Состояние экономики 0..100%
    private int newsIntervalTicks = 4800; // Раз в 4 минуты (20 тиков * 60 * 4)
    private int tickCounter = 0;
    private final Random random = new Random();

    public Settlement registerOrUpdateSettlement(String name, SettlementType type, BlockPos pos) {
        for (Settlement s : settlements) {
            if (s.centerPos.closerThan(pos, 96)) {
                s.name = name;
                s.type = type;
                return s;
            }
        }
        Settlement created = new Settlement(UUID.randomUUID(), name, type, pos, false);
        settlements.add(created);
        recalculateBaseGdp();
        return created;
    }

    public boolean makeCapital(ServerLevel level, UUID settlementId) {
        Optional<Settlement> targetOpt = settlements.stream().filter(s -> s.id.equals(settlementId)).findFirst();
        if (targetOpt.isEmpty()) return false;

        for (Settlement s : settlements) {
            if (s.type == SettlementType.CAPITAL && !s.id.equals(settlementId)) {
                s.type = SettlementType.CITY;
            }
        }

        Settlement capital = targetOpt.get();
        capital.type = SettlementType.CAPITAL;

        if (!capital.parliamentBuilt) {
            placeParliamentStructure(level, capital.centerPos);
            capital.parliamentBuilt = true;
        }
        adjustEconomy(5.0, 4);
        return true;
    }

    private void placeParliamentStructure(ServerLevel level, BlockPos center) {
        ResourceLocation templateId = new ResourceLocation("diplomatecraft", "parliament");
        Optional<StructureTemplate> templateOpt = level.getStructureManager().get(templateId);
        if (templateOpt.isEmpty()) return;

        BlockPos placePos = center.offset(14, 0, 14);
        int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, placePos.getX(), placePos.getZ());
        BlockPos finalPos = new BlockPos(placePos.getX(), surfaceY, placePos.getZ());

        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setMirror(Mirror.NONE)
                .setRotation(Rotation.NONE)
                .setIgnoreEntities(false);

        templateOpt.get().placeInWorld(level, finalPos, finalPos, settings, level.random, 2);
    }

    public void adjustEconomy(double gdpDelta, int healthDelta) {
        this.gdp = Math.max(1.0, Math.round((this.gdp + gdpDelta) * 10.0) / 10.0);
        this.economyHealth = Math.max(0, Math.min(100, this.economyHealth + healthDelta));
    }

    private void recalculateBaseGdp() {
        double bonus = 0.0;
        for (Settlement s : settlements) {
            bonus += switch (s.type) {
                case VILLAGE -> 5.0;
                case CITY -> 15.0;
                case CAPITAL -> 30.0;
            };
        }
        this.gdp = Math.max(this.gdp, 100.0 + bonus);
    }

    public void tickNews(MinecraftServer server, int publicUnrest) {
        tickCounter++;
        if (tickCounter < newsIntervalTicks) return;
        tickCounter = 0;

        String sourceName = settlements.isEmpty()
                ? "news.diplomatecraft.default_region"
                : settlements.get(random.nextInt(settlements.size())).name;

        String newsKey;
        if (economyHealth < 35) {
            newsKey = "news.diplomatecraft.economy_drop";
        } else if (publicUnrest > 65) {
            newsKey = "news.diplomatecraft.unrest_high";
        } else if (economyHealth > 75) {
            newsKey = "news.diplomatecraft.economy_growth";
        } else {
            newsKey = "news.diplomatecraft.general_update";
        }

        Component msg = Component.translatable(
                newsKey,
                sourceName,
                String.format(Locale.US, "%.1f", gdp),
                economyHealth
        );
        server.getPlayerList().broadcastSystemMessage(msg, false);
    }

    public List<Settlement> getSettlements() {
        return Collections.unmodifiableList(settlements);
    }

    public double getGdp() {
        return gdp;
    }

    public int getEconomyHealth() {
        return economyHealth;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("GDP", gdp);
        tag.putInt("EconomyHealth", economyHealth);
        tag.putInt("TickCounter", tickCounter);

        ListTag list = new ListTag();
        for (Settlement s : settlements) {
            list.add(s.save());
        }
        tag.put("Settlements", list);
        return tag;
    }

    public void load(CompoundTag tag) {
        settlements.clear();
        gdp = tag.contains("GDP") ? tag.getDouble("GDP") : 100.0;
        economyHealth = tag.contains("EconomyHealth") ? tag.getInt("EconomyHealth") : 65;
        tickCounter = tag.getInt("TickCounter");

        ListTag list = tag.getList("Settlements", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            settlements.add(Settlement.load(list.getCompound(i)));
        }
    }
}