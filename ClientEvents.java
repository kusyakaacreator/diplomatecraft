package com.diplomatecraft.client;

import com.diplomatecraft.DiplomateCraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DiplomateCraft.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {

    /** Forget cached party data when leaving a world or server. */
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientPartyState.clear();
    }

    private ClientEvents() {}
}
