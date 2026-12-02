package com.diplomatecraft.war;

import com.diplomatecraft.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import java.util.ArrayList;
import java.util.List;

public final class BattleMapGenerator {
    public record GeneratedMap(BlockPos center, java.util.List<BlockPos> objectives) {}

    public static GeneratedMap generateIntervention(ServerLevel level, BlockPos center, boolean tropical) {
        var ground = tropical ? Blocks.GRASS_BLOCK : Blocks.SANDSTONE;
        var wall = tropical ? Blocks.JUNGLE_PLANKS : Blocks.SANDSTONE;
        for (int x = -32; x <= 32; x++) {
            for (int z = -32; z <= 32; z++) {
                level.setBlock(center.offset(x, -1, z), ground.defaultBlockState(), 3);
                if (Math.abs(x) == 32 || Math.abs(z) == 32) {
                    level.setBlock(center.offset(x, 0, z),
                            (tropical ? Blocks.OAK_FENCE : Blocks.SANDSTONE_WALL).defaultBlockState(), 3);
                }
            }
        }
        makeRoad(level, center.offset(0, 0, -30), center.offset(0, 0, 30));
        makeRoad(level, center.offset(-30, 0, 0), center.offset(30, 0, 0));
        int[][] sites = {{-20, -20}, {20, -20}, {-20, 20}, {20, 20}, {0, 0}};
        List<BlockPos> objectives = new ArrayList<>();
        for (int[] site : sites) {
            BlockPos house = center.offset(site[0], 0, site[1]);
            buildHouse(level, house, wall);
            BlockPos point = house.offset(0, 0, -6);
            objectives.add(point);
            spawn(level, ModEntities.REBEL.get(), point.getX() - 3, point.getZ(), true);
            spawn(level, ModEntities.REBEL.get(), point.getX() + 3, point.getZ(), true);
        }
        for (int x : new int[]{-27, 27}) {
            for (int z : new int[]{-9, 9}) {
                if (tropical) {
                    for (int y = 0; y < 5; y++) set(level, center.getX() + x, center.getY() + y, center.getZ() + z, Blocks.JUNGLE_LOG);
                    for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                        if (Math.abs(dx) + Math.abs(dz) <= 3) set(level, center.getX() + x + dx, center.getY() + 5, center.getZ() + z + dz, Blocks.JUNGLE_LEAVES);
                    }
                } else {
                    level.setBlock(center.offset(x, -1, z), Blocks.SAND.defaultBlockState(), 3);
                    for (int y = 0; y < 3; y++) set(level, center.getX() + x, center.getY() + y, center.getZ() + z, Blocks.CACTUS);
                }
            }
        }
        for (int i = 0; i < 4; i++) {
            spawn(level, ModEntities.SOLDIER.get(), center.getX() - 30 + i * 2, center.getZ() + 29);
        }
        return new GeneratedMap(center, List.copyOf(objectives));
    }

    public static BlockPos findSafeSite(ServerLevel level, BlockPos near) {
        int[][] offsets = {{0, 0}, {0, 64}, {0, -64}, {64, 0}, {-64, 0}, {0, 128}, {0, -128}, {128, 0}, {-128, 0}};
        for (int[] offset : offsets) {
            BlockPos candidate = near.offset(offset[0], 0, offset[1]);
            if (isSafeSite(level, candidate)) return candidate;
        }
        return null;
    }

    private static boolean isSafeSite(ServerLevel level, BlockPos center) {
        for (int x = -28; x <= 28; x += 2) {
            for (int z = -28; z <= 28; z += 2) {
                int worldX = center.getX() + x;
                int worldZ = center.getZ() + z;
                int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, worldX, worldZ);
                BlockState surface = level.getBlockState(new BlockPos(worldX, surfaceY - 1, worldZ));
                if (!isNaturalSurface(surface)) return false;
                for (int y = surfaceY; y <= surfaceY + 6; y++) {
                    BlockPos pos = new BlockPos(worldX, y, worldZ);
                    if (level.getBlockEntity(pos) != null) return false;
                    if (y > surfaceY && level.getBlockState(pos).isSolidRender(level, pos)) return false;
                }
            }
        }
        return true;
    }

    private static boolean isNaturalSurface(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT) || state.is(Blocks.STONE)
                || state.is(Blocks.GRAVEL) || state.is(Blocks.SAND) || state.is(Blocks.RED_SAND)
                || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.PODZOL) || state.is(Blocks.MYCELIUM)
                || state.is(Blocks.ROOTED_DIRT) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.CLAY);
    }

    public static GeneratedMap generate(ServerLevel level, BlockPos near, WarCampaignSystem.Target target, int soldiersPerSide) {
        int x = near.getX();
        int z = near.getZ();
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos center = new BlockPos(x, y, z);
        BlockPos west = center.offset(-14, 0, -8);
        BlockPos east = center.offset(14, 0, -8);
        BlockPos admin = center.offset(0, 0, 12);

        makeRoad(level, center.offset(0, 0, -24), center.offset(0, 0, 24));
        makeRoad(level, center.offset(-24, 0, -8), center.offset(24, 0, -8));
        buildHouse(level, west, Blocks.COBBLESTONE);
        buildHouse(level, east, Blocks.STONE_BRICKS);
        buildHouse(level, admin, Blocks.BRICKS);
        buildCover(level, center.offset(-5, 0, 2));
        buildCover(level, center.offset(5, 0, 2));
        java.util.List<BlockPos> objectivePositions = new java.util.ArrayList<>();
        if (target != null) {
            for (int i = 0; i < target.objectives().size(); i++) {
                String objective = target.objectives().get(i).toLowerCase(java.util.Locale.ROOT);
                BlockPos objectivePos = center.offset((i % 2 == 0 ? -18 : 18), 0, -22 + i * 7);
                objectivePositions.add(objectivePos);
                if (objective.contains("airfield")) {
                    buildAirfield(level, objectivePos);
                } else {
                    buildHouse(level, objectivePos, objective.contains("village") ? Blocks.OAK_PLANKS : Blocks.STONE_BRICKS);
                }
            }
        }

        int count = Math.max(1, Math.min(8, soldiersPerSide));
        for (int i = 0; i < count; i++) {
            int offset = (i - (count - 1) / 2) * 2;
            spawn(level, ModEntities.SOLDIER.get(), center.getX() - 20 + offset, center.getZ() + 18);
            spawn(level, ModEntities.REBEL.get(), center.getX() + 20 + offset, center.getZ() + 18);
        }
        return new GeneratedMap(center, java.util.List.copyOf(objectivePositions));
    }

    private static void buildAirfield(ServerLevel level, BlockPos center) {
        for (int x = -4; x <= 4; x++) {
            for (int z = -8; z <= 8; z++) {
                int worldX = center.getX() + x;
                int worldZ = center.getZ() + z;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, worldX, worldZ);
                level.setBlock(new BlockPos(worldX, y - 1, worldZ), Blocks.GRAVEL.defaultBlockState(), 3);
                clearVegetation(level, worldX, y, worldZ);
            }
        }
        buildHouse(level, center.offset(0, 0, -11), Blocks.STONE_BRICKS);
    }

    private static void makeRoad(ServerLevel level, BlockPos from, BlockPos to) {
        int minX = Math.min(from.getX(), to.getX());
        int maxX = Math.max(from.getX(), to.getX());
        int minZ = Math.min(from.getZ(), to.getZ());
        int maxZ = Math.max(from.getZ(), to.getZ());
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (from.getX() != to.getX() && from.getZ() != to.getZ()) continue;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                level.setBlock(new BlockPos(x, y - 1, z), Blocks.GRAVEL.defaultBlockState(), 3);
                clearVegetation(level, x, y, z);
            }
        }
    }

    private static void buildHouse(ServerLevel level, BlockPos ground, net.minecraft.world.level.block.Block wall) {
        int x0 = ground.getX() - 4;
        int z0 = ground.getZ() - 4;
        int y0 = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ground.getX(), ground.getZ());
        for (int x = x0; x <= x0 + 8; x++) {
            for (int z = z0; z <= z0 + 8; z++) {
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                level.setBlock(new BlockPos(x, y - 1, z), Blocks.COBBLESTONE.defaultBlockState(), 3);
                clearVegetation(level, x, y, z);
            }
        }
        for (int y = y0; y < y0 + 4; y++) {
            for (int edge = 0; edge <= 8; edge++) {
                set(level, x0 + edge, y, z0, wall);
                set(level, x0 + edge, y, z0 + 8, wall);
                set(level, x0, y, z0 + edge, wall);
                set(level, x0 + 8, y, z0 + edge, wall);
            }
        }
        for (int x = x0 - 1; x <= x0 + 9; x++) {
            for (int z = z0 - 1; z <= z0 + 9; z++) {
                set(level, x, y0 + 4, z, Blocks.OAK_PLANKS);
            }
        }
        set(level, ground.getX(), y0, z0, Blocks.AIR);
        set(level, ground.getX(), y0 + 1, z0, Blocks.AIR);
        set(level, x0 + 2, y0 + 2, z0, Blocks.GLASS_PANE);
        set(level, x0 + 6, y0 + 2, z0, Blocks.GLASS_PANE);
        set(level, x0 + 2, y0 + 2, z0 + 8, Blocks.GLASS_PANE);
        set(level, x0 + 6, y0 + 2, z0 + 8, Blocks.GLASS_PANE);
        set(level, x0, y0 + 2, z0 + 2, Blocks.GLASS_PANE);
        set(level, x0 + 8, y0 + 2, z0 + 6, Blocks.GLASS_PANE);
    }

    private static void buildCover(ServerLevel level, BlockPos ground) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ground.getX(), ground.getZ());
        for (int x = -2; x <= 2; x++) {
            for (int z = -1; z <= 1; z++) {
                if (Math.abs(x) == 2 || Math.abs(z) == 1) set(level, ground.getX() + x, y, ground.getZ() + z, Blocks.SANDSTONE);
            }
        }
    }

    private static void clearVegetation(ServerLevel level, int x, int y, int z) {
        for (int height = y; height < y + 5; height++) {
            BlockPos pos = new BlockPos(x, height, z);
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && !state.isSolidRender(level, pos) && level.getBlockEntity(pos) == null) {
                level.destroyBlock(pos, false);
            }
        }
    }

    private static void set(ServerLevel level, int x, int y, int z, net.minecraft.world.level.block.Block block) {
        level.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), 3);
    }

    private static void spawn(ServerLevel level, EntityType<? extends PathfinderMob> type, double x, double z) {
        spawn(level, type, x, z, false);
    }

    private static void spawn(ServerLevel level, EntityType<? extends PathfinderMob> type, double x, double z, boolean interventionEnemy) {
        PathfinderMob entity = type.create(level);
        if (entity == null) return;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) x, (int) z);
        entity.moveTo(x + 0.5D, y, z + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        entity.finalizeSpawn(level, level.getCurrentDifficultyAt(entity.blockPosition()), MobSpawnType.COMMAND, null, null);
        if (interventionEnemy) entity.addTag("diplomatecraft_intervention_enemy");
        entity.setPersistenceRequired();
        level.addFreshEntity(entity);
    }

    private BattleMapGenerator() {}
}
