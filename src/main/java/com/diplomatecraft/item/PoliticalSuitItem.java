package com.diplomatecraft.item;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.function.Consumer;

public class PoliticalSuitItem extends ArmorItem {

    public enum SuitVariant {
        BLACK_RED("black_red"),
        BLACK_GREEN("black_green"),
        BLACK_BLACK("black_black"),
        BLACK_GRAY("black_gray"),
        BLACK_PURPLE("black_purple"),
        GRAY_RED("gray_red"),
        GRAY_GREEN("gray_green"),
        GRAY_BLACK("gray_black"),
        GRAY_GRAY("gray_gray"),
        GRAY_PURPLE("gray_purple");

        private final String id;

        SuitVariant(String id) {
            this.id = id;
        }

        public String getId() {
            return id;
        }

        public static SuitVariant fromId(String value) {
            if (value == null) return BLACK_RED;
            String norm = value.trim().toLowerCase(Locale.ROOT);
            for (SuitVariant v : values()) {
                if (v.id.equals(norm) || v.name().equalsIgnoreCase(norm)) {
                    return v;
                }
            }
            return BLACK_RED;
        }
    }

    private final SuitVariant variant;

    public PoliticalSuitItem(ArmorMaterial material, SuitVariant variant, Properties properties) {
        super(material, Type.CHESTPLATE, properties);
        this.variant = variant;
    }

    public SuitVariant getVariant() {
        return variant;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        // Один предмет покрывает весь костюм (пиджак + брюки + галстук), не трогая голову и кисти/руки
        return "diplomatecraft:textures/models/armor/suit_" + variant.getId() + ".png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private FullSuitModel cachedModel;

            @Override
            public @NotNull HumanoidModel<?> getHumanoidArmorModel(LivingEntity livingEntity,
                                                                    ItemStack itemStack,
                                                                    EquipmentSlot equipmentSlot,
                                                                    HumanoidModel<?> original) {
                if (cachedModel == null) {
                    cachedModel = new FullSuitModel(FullSuitModel.createBodyLayer().bakeRoot());
                }
                // Копируем позы тела и ног; голову и руки оставляем видимыми/неперекрытыми
                cachedModel.body.copyFrom(original.body);
                cachedModel.leftLeg.copyFrom(original.leftLeg);
                cachedModel.rightLeg.copyFrom(original.rightLeg);
                cachedModel.leftArm.copyFrom(original.leftArm);
                cachedModel.rightArm.copyFrom(original.rightArm);
                cachedModel.head.visible = false;
                cachedModel.hat.visible = false;
                return cachedModel;
            }
        });
    }

    public static class FullSuitModel extends HumanoidModel<LivingEntity> {
        public FullSuitModel(ModelPart root) {
            super(root);
        }

        public static LayerDefinition createBodyLayer() {
            MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
            PartDefinition root = mesh.getRoot();

            // Пиджак и галстук на торсе
            root.addOrReplaceChild("body", CubeListBuilder.create()
                    .texOffs(16, 16)
                    .addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.28F)),
                    PartPose.ZERO);

            // Рукава пиджака (короткие/прилегающие, кисти и ладони открыты)
            root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                    .texOffs(40, 16)
                    .addBox(-3.0F, -2.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(0.22F)),
                    PartPose.offset(-5.0F, 2.0F, 0.0F));

            root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                    .texOffs(40, 16).mirror()
                    .addBox(-1.0F, -2.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(0.22F)),
                    PartPose.offset(5.0F, 2.0F, 0.0F));

            // Брюки костюма (цельный костюм из одного слота нагрудника)
            root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                    .texOffs(0, 16)
                    .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.24F)),
                    PartPose.offset(-1.9F, 12.0F, 0.0F));

            root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                    .texOffs(0, 16).mirror()
                    .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.24F)),
                    PartPose.offset(1.9F, 12.0F, 0.0F));

            return LayerDefinition.create(mesh, 64, 32);
        }
    }
}