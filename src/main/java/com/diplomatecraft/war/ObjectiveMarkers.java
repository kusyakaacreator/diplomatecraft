package com.diplomatecraft.war;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.joml.Vector3f;

import java.util.Collection;

public final class ObjectiveMarkers {
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1.0F, 0.05F, 0.05F), 2.0F);

    public static void show(ServerLevel level, Collection<BlockPos> points) {
        for (ServerPlayer player : level.players()) {
            for (BlockPos point : points) {
                double dx = player.getX() - (point.getX() + 0.5);
                double dz = player.getZ() - (point.getZ() + 0.5);
                double distanceSquared = dx * dx + dz * dz;
                if (distanceSquared <= 25 || distanceSquared > 256 * 256) continue;
                double x = point.getX() + 0.5;
                double z = point.getZ() + 0.5;
                double y = point.getY() + 18;
                for (int i = 0; i <= 5; i++) {
                    level.sendParticles(player, RED, true, x + (i - 2.5) * 0.5, y + i * 0.5, z, 1, 0, 0, 0, 0);
                    level.sendParticles(player, RED, true, x - (i - 2.5) * 0.5, y + i * 0.5, z, 1, 0, 0, 0, 0);
                }
            }
        }
    }

    private ObjectiveMarkers() {}
}
