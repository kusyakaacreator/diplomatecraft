package com.diplomatecraft;

import com.diplomatecraft.flag.FlagManager;
import com.diplomatecraft.flag.ModFlagRegistry;
import com.diplomatecraft.network.ModNetwork;
import com.diplomatecraft.network.ModNetworkV11;
import com.diplomatecraft.registry.*;
import com.diplomatecraft.world.DiplomateWorldData;
import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(DiplomateCraft.MOD_ID)
public class DiplomateCraft {
    public static final String MOD_ID = "diplomatecraft";
    public static final Logger LOGGER = LogUtils.getLogger();

    public DiplomateCraft() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.register(modBus);
        ModItems.register(modBus);
        ModMenus.register(modBus);
        ModEntities.register(modBus);
        ModFlagRegistry.register(modBus);
        ModCreativeTabs.register(modBus);
        modBus.addListener(this::commonSetup);
        MinecraftForge.EVENT_BUS.addListener(this::onServerTick);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerJoin);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ModNetwork.register();
            ModNetworkV11.register();
            FlagManager.reloadCustomFlags();
        });
        LOGGER.info("DiplomateCraft 1.1.0 initialized");
    }

    private void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer() == null) return;
        DiplomateWorldData data = DiplomateWorldData.get(event.getServer());
        data.getSettlementsAndEconomy().tickNews(event.getServer(), data.getPolitics().getPublicUnrest());
        data.getWarAndRegime().decrementDictatorshipTicks(1);
        data.getGovernmentEvents().tick(event.getServer(), data.getPolitics(), data.getCabinet());
    }

    private void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp) {
            ModNetworkV11.syncToPlayer(sp, DiplomateWorldData.get(sp.server));
        }
    }
}
