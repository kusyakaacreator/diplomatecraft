package com.diplomatecraft.client.renderer;

import com.diplomatecraft.client.model.CombatHumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.PathfinderMob;

public abstract class ArmedHumanoidRenderer<T extends PathfinderMob> extends HumanoidMobRenderer<T, CombatHumanoidModel<T>> {
    protected ArmedHumanoidRenderer(EntityRendererProvider.Context context) {
        super(context, new CombatHumanoidModel<>(context.getModelSet().bakeLayer(ModelLayers.PLAYER)), 0.5F);
        addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    protected abstract int getSkinVariant(T entity);
    protected abstract int getSkinCount();
    protected abstract String getSkinPrefix();

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        int variant = Math.floorMod(getSkinVariant(entity), getSkinCount()) + 1;
        return new ResourceLocation("diplomatecraft",
                "textures/entity/" + getSkinPrefix() + "_" + variant + ".png");
    }
}
