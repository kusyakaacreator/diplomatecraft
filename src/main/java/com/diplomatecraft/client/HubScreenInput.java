package com.diplomatecraft.client;

import com.diplomatecraft.DiplomateCraft;
import com.diplomatecraft.network.ModNetworkV11;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = DiplomateCraft.MOD_ID, value = Dist.CLIENT)
public final class HubScreenInput {
    private static KeyMapping openHub;

    @Mod.EventBusSubscriber(modid = DiplomateCraft.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Registration {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            openHub = new KeyMapping("key.diplomatecraft.open_hub", GLFW.GLFW_KEY_H, "key.categories.diplomatecraft");
            event.register(openHub);
        }

        private Registration() {}
    }

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        if (openHub == null || !openHub.consumeClick()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null) return;
        ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("SYNC_WORLD", "", "", 0, minecraft.player.blockPosition()));
        minecraft.setScreen(new DiplomateHubScreen());
    }

    private HubScreenInput() {}
}
