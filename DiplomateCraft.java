package com.diplomatecraft;

import com.diplomatecraft.registry.ModBlocks;
import com.diplomatecraft.registry.ModCreativeTabs;
import com.diplomatecraft.registry.ModItems;
import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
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
        ModCreativeTabs.register(modBus);

        LOGGER.info("DiplomateCraft 1.0.0 initialized");
    }
}
