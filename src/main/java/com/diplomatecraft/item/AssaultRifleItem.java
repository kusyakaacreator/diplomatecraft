package com.diplomatecraft.item;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class AssaultRifleItem extends Item {
    private final int cooldownTicks;
    private final float damage;
    private final float velocity;
    private final float inaccuracy;

    public AssaultRifleItem(Properties properties) {
        this(properties, 5, 6.5F, 3.6F, 1.5F);
    }

    public AssaultRifleItem(Properties properties, int cooldownTicks, float damage, float velocity, float inaccuracy) {
        super(properties);
        this.cooldownTicks = cooldownTicks;
        this.damage = damage;
        this.velocity = velocity;
        this.inaccuracy = inaccuracy;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.getCooldowns().addCooldown(this, cooldownTicks);

        if (!level.isClientSide) {
            RifleBullet bullet = new RifleBullet(level, player, damage);
            Vec3 look = player.getLookAngle();
            bullet.setPos(player.getX(), player.getEyeY() - 0.1D, player.getZ());
            bullet.shoot(look.x, look.y, look.z, velocity, inaccuracy);
            level.addFreshEntity(bullet);

            level.playSound(null, player.blockPosition(), SoundEvents.CROSSBOW_SHOOT,
                    SoundSource.PLAYERS, 0.9F, 1.35F);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public static class RifleBullet extends Snowball {
        private final float damage;

        public RifleBullet(Level level, Player shooter, float damage) {
            super(level, shooter);
            this.damage = damage;
        }

        @Override
        protected void onHitEntity(EntityHitResult result) {
            super.onHitEntity(result);
            if (!this.level().isClientSide && getOwner() instanceof Player shooter) {
                result.getEntity().hurt(this.damageSources().playerAttack(shooter), damage);
            }
        }
    }
}