package com.diplomatecraft.client.renderer;

import com.diplomatecraft.entity.RebelEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class RebelRenderer extends ArmedHumanoidRenderer<RebelEntity> {
    public RebelRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override protected int getSkinVariant(RebelEntity entity) { return entity.getSkinVariant(); }
    @Override protected int getSkinCount() { return 9; }
    @Override protected String getSkinPrefix() { return "terrorist"; }
}
