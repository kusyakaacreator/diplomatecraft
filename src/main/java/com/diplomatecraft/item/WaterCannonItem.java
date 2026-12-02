package com.diplomatecraft.item;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

public class WaterCannonItem extends Item {
    private static final double RANGE = 18.0D;
    private static final double STREAM_RADIUS = 1.15D;
    private static final int COOLDOWN_TICKS = 30;

    public WaterCannonItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.diplomatecraft.water_cannon.desc"));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        Vec3 start = player.getEyePosition();
        Vec3 direction = player.getLookAngle().normalize();
        Vec3 desiredEnd = start.add(direction.scale(RANGE));
        BlockHitResult blockHit = level.clip(new ClipContext(start, desiredEnd,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 end = blockHit.getType() == HitResult.Type.MISS ? desiredEnd : blockHit.getLocation();

        if (level instanceof ServerLevel serverLevel) {
            double distance = start.distanceTo(end);
            int particleSteps = Math.max(1, (int) (distance * 2.0D));
            for (int i = 1; i <= particleSteps; i++) {
                Vec3 point = start.add(direction.scale(distance * i / particleSteps));
                serverLevel.sendParticles(ParticleTypes.SPLASH, point.x, point.y, point.z,
                        2, 0.08D, 0.08D, 0.08D, 0.01D);
            }

            AABB bounds = new AABB(start, end).inflate(STREAM_RADIUS);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, bounds,
                    entity -> entity.isAlive() && entity != player)) {
                Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
                Vec3 offset = center.subtract(start);
                double alongStream = offset.dot(direction);
                if (alongStream < 0.0D || alongStream > distance) continue;
                Vec3 nearestPoint = start.add(direction.scale(alongStream));
                if (center.distanceToSqr(nearestPoint) > STREAM_RADIUS * STREAM_RADIUS) continue;

                Vec3 push = target.position().subtract(player.position());
                if (push.lengthSqr() > 0.0D) {
                    push = push.normalize();
                    target.push(push.x * 0.9D, 0.28D, push.z * 0.9D);
                }
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, true));
            }
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.GENERIC_SPLASH,
                    SoundSource.PLAYERS, 0.8F, 0.8F + level.random.nextFloat() * 0.2F);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
