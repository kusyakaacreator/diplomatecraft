package com.diplomatecraft.client.renderer;

import com.diplomatecraft.entity.SoldierEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class SoldierRenderer extends ArmedHumanoidRenderer<SoldierEntity> {
    public SoldierRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override protected int getSkinVariant(SoldierEntity entity) { return entity.getSkinVariant(); }
    @Override protected int getSkinCount() { return 4; }
    @Override protected String getSkinPrefix() { return "soldier"; }
}
