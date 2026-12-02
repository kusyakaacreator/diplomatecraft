package com.diplomatecraft.client;

import com.diplomatecraft.DiplomateCraft;
import com.diplomatecraft.network.ModNetworkV11;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.common.util.Lazy;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid=DiplomateCraft.MOD_ID,value=Dist.CLIENT)
public final class PoliticalGameSetupInput {
    private PoliticalGameSetupInput(){}
    private static final Lazy<KeyMapping> OPEN_SETUP=Lazy.of(()->new KeyMapping("key.diplomatecraft.open_game_setup",GLFW.GLFW_KEY_UNKNOWN,"key.categories.diplomatecraft"));

    @Mod.EventBusSubscriber(modid=DiplomateCraft.MOD_ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
    public static final class Registration {
        @SubscribeEvent public static void registerKeys(RegisterKeyMappingsEvent event){event.register(OPEN_SETUP.get());}
        private Registration(){}
    }
    @SubscribeEvent public static void onKeyInput(InputEvent.Key event){
        if(OPEN_SETUP.get().consumeClick()&&Minecraft.getInstance().player!=null)Minecraft.getInstance().setScreen(new PoliticalGameSetupScreen());
    }
}
