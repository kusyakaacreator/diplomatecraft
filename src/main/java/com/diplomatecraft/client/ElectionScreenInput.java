package com.diplomatecraft.client;

import com.diplomatecraft.DiplomateCraft;
import com.diplomatecraft.election.ElectionType;
import com.diplomatecraft.network.ModNetworkV11;
import com.diplomatecraft.world.DiplomateWorldData;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid=DiplomateCraft.MOD_ID,value=Dist.CLIENT)
public final class ElectionScreenInput {
    private static KeyMapping openElectionKey;
    private ElectionScreenInput(){}
    @Mod.EventBusSubscriber(modid=DiplomateCraft.MOD_ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
    public static final class Registration {
        @SubscribeEvent public static void register(RegisterKeyMappingsEvent event){openElectionKey=new KeyMapping("key.diplomatecraft.open_election",GLFW.GLFW_KEY_UNKNOWN,"key.categories.diplomatecraft");event.register(openElectionKey);}
        private Registration(){}
    }
    @SubscribeEvent public static void onKeyInput(InputEvent.Key event){
        if(openElectionKey==null||!openElectionKey.consumeClick())return;
        Minecraft minecraft=Minecraft.getInstance();if(minecraft.player==null)return;
        DiplomateWorldData data=ClientWorldV11Cache.getData();
        ElectionType type=data.getPoliticalGames().getPlayerRole()==com.diplomatecraft.games.PoliticalGamesSystem.PlayerRole.PRIME_MINISTER?ElectionType.PRIME_MINISTER:ElectionType.PRESIDENT;
        minecraft.setScreen(new ElectionScreen(type));
    }
}
