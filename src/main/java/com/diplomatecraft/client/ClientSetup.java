package com.diplomatecraft.client;

import com.diplomatecraft.DiplomateCraft;
import com.diplomatecraft.flag.FlagBlockEntityRenderer;
import com.diplomatecraft.flag.ModFlagRegistry;
import com.diplomatecraft.registry.ModEntities;
import com.diplomatecraft.registry.ModMenus;
import com.diplomatecraft.registry.ModItems;
import com.diplomatecraft.client.renderer.RebelRenderer;
import com.diplomatecraft.client.renderer.SoldierRenderer;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid=DiplomateCraft.MOD_ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class ClientSetup {
    @SubscribeEvent public static void onClientSetup(FMLClientSetupEvent event){event.enqueueWork(()->{MenuScreens.register(ModMenus.POLITICAL_REGISTRY.get(),PoliticalRegistryScreen::new);});}
    @SubscribeEvent public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event){
        event.registerBlockEntityRenderer(ModFlagRegistry.FLAG_BLOCK_ENTITY.get(),FlagBlockEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.SOLDIER.get(),SoldierRenderer::new);
        event.registerEntityRenderer(ModEntities.REBEL.get(),RebelRenderer::new);
    }
    private ClientSetup(){}
}
