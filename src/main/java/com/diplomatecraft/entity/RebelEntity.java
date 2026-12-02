package com.diplomatecraft.entity;

import com.diplomatecraft.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.Level;

public class RebelEntity extends PathfinderMob implements RangedAttackMob, CombatAnimatedMob {
    private static final EntityDataAccessor<Integer> SKIN_VARIANT =
            SynchedEntityData.defineId(RebelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SHOOTING_TICKS =
            SynchedEntityData.defineId(RebelEntity.class, EntityDataSerializers.INT);

    public RebelEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        if (!level.isClientSide) {
            entityData.set(SKIN_VARIANT, random.nextInt(9));
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.ASSAULT_RIFLE.get()));
        }
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SKIN_VARIANT, 0);
        entityData.define(SHOOTING_TICKS, 0);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 22.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    public int getSkinVariant() {
        return entityData.get(SKIN_VARIANT);
    }

    @Override
    public boolean isShootingAnimation() {
        return entityData.get(SHOOTING_TICKS) > 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && entityData.get(SHOOTING_TICKS) > 0) {
            entityData.set(SHOOTING_TICKS, entityData.get(SHOOTING_TICKS) - 1);
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        net.minecraft.world.entity.MobSpawnType reason, SpawnGroupData data,
                                        CompoundTag tag) {
        SpawnGroupData spawnData = super.finalizeSpawn(level, difficulty, reason, data, tag);
        entityData.set(SKIN_VARIANT, random.nextInt(9));
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.ASSAULT_RIFLE.get()));
        return spawnData;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SkinVariant", getSkinVariant());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("SkinVariant")) entityData.set(SKIN_VARIANT, Math.floorMod(tag.getInt("SkinVariant"), 9));
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.ASSAULT_RIFLE.get()));
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0D, 20, 30, 18.0F));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.95D));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, SoldierEntity.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                target -> target instanceof Player player && getTags().contains("diplomatecraft_intervention_enemy")
                        && !player.isCreative() && !player.isSpectator()));
    }

    @Override
    public void performRangedAttack(net.minecraft.world.entity.LivingEntity target, float distanceFactor) {
        if (!(level() instanceof ServerLevel serverLevel)) return;
        entityData.set(SHOOTING_TICKS, 5);
        Arrow bullet = new Arrow(level(), this);
        double dx = target.getX() - getX();
        double dy = target.getY(0.65D) - bullet.getY();
        double dz = target.getZ() - getZ();
        bullet.shoot(dx, dy, dz, 2.8F, 2.0F);
        bullet.setBaseDamage(4.0D);
        serverLevel.addFreshEntity(bullet);
        level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.CROSSBOW_SHOOT,
                net.minecraft.sounds.SoundSource.HOSTILE, 0.8F, 1.4F);
    }
}
