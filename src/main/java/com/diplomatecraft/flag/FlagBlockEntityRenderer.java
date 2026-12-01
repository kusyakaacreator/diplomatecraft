package com.diplomatecraft.flag;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

public class FlagBlockEntityRenderer implements BlockEntityRenderer<FlagBlock.FlagBlockEntity> {

    public FlagBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public void render(FlagBlock.FlagBlockEntity entity, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        double time = (entity.getLevel() != null ? entity.getLevel().getGameTime() : 0) + partialTick;
        ResourceLocation texture = resolveFlagTexture(entity.getFlagId());
        renderFlagPoleAndWavingCloth(poseStack, buffer, texture, time, packedLight);
    }

    public static void renderFlagPoleAndWavingCloth(PoseStack poseStack, MultiBufferSource buffer,
                                                    ResourceLocation flagTexture, double time, int light) {
        poseStack.pushPose();

        // Стойка и древко (в стиле приложенного рендера)
        VertexConsumer poleConsumer = buffer.getBuffer(RenderType.entitySolid(
                new ResourceLocation("diplomatecraft", "textures/block/flag_pole.png")
        ));
        Matrix4f mat = poseStack.last().pose();
        addBox(poleConsumer, mat, 0.30F, 0.0F, 0.30F, 0.70F, 0.10F, 0.70F, light); // основание
        addBox(poleConsumer, mat, 0.44F, 0.10F, 0.44F, 0.56F, 2.15F, 0.56F, light); // древко
        addBox(poleConsumer, mat, 0.40F, 2.15F, 0.40F, 0.60F, 2.25F, 0.60F, light); // навершие

        // Развевающееся полотнище из 6 сегментов
        VertexConsumer clothConsumer = buffer.getBuffer(RenderType.entityCutoutNoCull(flagTexture));
        Matrix4f clothMat = poseStack.last().pose();
        int segments = 6;
        float width = 0.90F;
        float segW = width / segments;
        float topY = 2.00F;
        float botY = 1.25F;
        float baseX = 0.56F;
        float baseZ = 0.50F;

        for (int i = 0; i < segments; i++) {
            float x0 = baseX + i * segW;
            float x1 = x0 + segW;
            float z0 = baseZ + (float) (Math.sin(time * 0.16D - i * 0.75D) * 0.045D * (i + 1) / segments);
            float z1 = baseZ + (float) (Math.sin(time * 0.16D - (i + 1) * 0.75D) * 0.045D * (i + 2) / segments);
            float u0 = (float) i / segments;
            float u1 = (float) (i + 1) / segments;

            // Передняя сторона полотнища
            clothConsumer.vertex(clothMat, x0, topY, z0).color(255, 255, 255, 255).uv(u0, 0.0F)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 0, 1).endVertex();
            clothConsumer.vertex(clothMat, x0, botY, z0).color(255, 255, 255, 255).uv(u0, 1.0F)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 0, 1).endVertex();
            clothConsumer.vertex(clothMat, x1, botY, z1).color(255, 255, 255, 255).uv(u1, 1.0F)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 0, 1).endVertex();
            clothConsumer.vertex(clothMat, x1, topY, z1).color(255, 255, 255, 255).uv(u1, 0.0F)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 0, 1).endVertex();

            // Задняя сторона полотнища
            clothConsumer.vertex(clothMat, x1, topY, z1).color(255, 255, 255, 255).uv(u1, 0.0F)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 0, -1).endVertex();
            clothConsumer.vertex(clothMat, x1, botY, z1).color(255, 255, 255, 255).uv(u1, 1.0F)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 0, -1).endVertex();
            clothConsumer.vertex(clothMat, x0, botY, z0).color(255, 255, 255, 255).uv(u0, 1.0F)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 0, -1).endVertex();
            clothConsumer.vertex(clothMat, x0, topY, z0).color(255, 255, 255, 255).uv(u0, 0.0F)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 0, -1).endVertex();
        }

        poseStack.popPose();
    }

    private static void addBox(VertexConsumer vc, Matrix4f m, float x0, float y0, float z0,
                               float x1, float y1, float z1, int light) {
        // Верх и бока блока древка/основания
        vc.vertex(m, x0, y1, z0).color(255, 255, 255, 255).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 1, 0).endVertex();
        vc.vertex(m, x0, y1, z1).color(255, 255, 255, 255).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 1, 0).endVertex();
        vc.vertex(m, x1, y1, z1).color(255, 255, 255, 255).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 1, 0).endVertex();
        vc.vertex(m, x1, y1, z0).color(255, 255, 255, 255).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 1, 0).endVertex();

        vc.vertex(m, x0, y1, z1).color(255, 255, 255, 255).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 0, 1).endVertex();
        vc.vertex(m, x0, y0, z1).color(255, 255, 255, 255).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 0, 1).endVertex();
        vc.vertex(m, x1, y0, z1).color(255, 255, 255, 255).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 0, 1).endVertex();
        vc.vertex(m, x1, y1, z1).color(255, 255, 255, 255).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 0, 1).endVertex();
    }

    public static ResourceLocation resolveFlagTexture(String flagId) {
        if (flagId != null && flagId.startsWith("custom:")) {
            // Загружается в DynamicTexture на клиенте по ключу diplomatecraft:custom_flag_<name>
            String cleanName = flagId.substring("custom:".length()).toLowerCase().replaceAll("[^a-z0-9_.-]", "_");
            return new ResourceLocation("diplomatecraft", "custom_flag_" + cleanName);
        }
        String code = (flagId != null && flagId.startsWith("builtin:"))
                ? flagId.substring("builtin:".length())
                : "ukraine";
        return new ResourceLocation("diplomatecraft", "textures/flag/" + code + ".png");
    }
}