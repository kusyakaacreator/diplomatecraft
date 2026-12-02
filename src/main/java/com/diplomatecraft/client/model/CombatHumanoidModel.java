package com.diplomatecraft.client.model;

import com.diplomatecraft.entity.CombatAnimatedMob;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.PathfinderMob;

public class CombatHumanoidModel<T extends PathfinderMob> extends HumanoidModel<T> {
    public CombatHumanoidModel(ModelPart root) {
        super(root);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        if (entity.getTarget() != null) {
            rightArm.xRot = -1.35F;
            leftArm.xRot = -1.15F;
            rightArm.yRot = -0.12F;
            leftArm.yRot = 0.18F;
            rightArm.zRot = 0.04F;
            leftArm.zRot = -0.08F;
            if (entity instanceof CombatAnimatedMob combatMob && combatMob.isShootingAnimation()) {
                rightArm.xRot += 0.12F;
                leftArm.xRot += 0.04F;
            }
        }
        if (entity.deathTime > 0) {
            float fall = Math.min(1.0F, entity.deathTime / 20.0F);
            body.zRot = fall * 1.1F;
            head.zRot = -fall * 0.2F;
            rightArm.zRot = -fall * 0.8F;
            leftArm.zRot = fall * 0.8F;
            rightLeg.xRot = fall * 0.8F;
            leftLeg.xRot = fall * 1.0F;
        }
    }
}
