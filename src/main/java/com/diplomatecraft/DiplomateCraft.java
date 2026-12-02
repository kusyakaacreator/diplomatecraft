package com.diplomatecraft;

import com.diplomatecraft.flag.FlagManager;
import com.diplomatecraft.flag.ModFlagRegistry;
import com.diplomatecraft.network.ModNetwork;
import com.diplomatecraft.network.ModNetworkV11;
import com.diplomatecraft.registry.*;
import com.diplomatecraft.war.CivilWarAndRegimeSystem;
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
        if (!event.getServer().getPlayerList().getPlayers().isEmpty() && event.getServer().getTickCount() % 20 == 0) {
            data.getInterventions().tick(event.getServer(), data);
            data.setDirty();
        }
        if (event.getServer().getTickCount() % 10 == 0) {
            if (data.getWarAndRegime().isCivilWarActive()) {
                com.diplomatecraft.war.ObjectiveMarkers.show(event.getServer().overworld(),
                        data.getWarAndRegime().getCapturePoints().values());
            }
            var interventionLevel = event.getServer().getLevel(com.diplomatecraft.war.InterventionSystem.DIMENSION);
            if (interventionLevel != null && data.getInterventions().getActive() != null) {
                com.diplomatecraft.war.ObjectiveMarkers.show(interventionLevel,
                        data.getInterventions().getUncapturedPoints());
            }
        }
        var civilWar = data.getWarAndRegime();
        if (civilWar.isCivilWarActive()) {
            for (CivilWarAndRegimeSystem.CivilWarUpdate update : civilWar.tickCivilWar(event.getServer())) {
                net.minecraft.network.chat.Component message;
                if (update.translationKey().endsWith("point_captured")) {
                    message = net.minecraft.network.chat.Component.translatable(update.translationKey(),
                            net.minecraft.network.chat.Component.translatable(update.pointKey()),
                            update.position().getX(), update.position().getY(), update.position().getZ(),
                            net.minecraft.network.chat.Component.translatable(update.side().getTranslationKey()));
                } else if (update.translationKey().endsWith("stage_started")) {
                    message = net.minecraft.network.chat.Component.translatable(update.translationKey(), update.stage());
                } else {
                    message = net.minecraft.network.chat.Component.translatable(update.translationKey(),
                            net.minecraft.network.chat.Component.translatable(update.side().getTranslationKey()));
                }
                event.getServer().getPlayerList().broadcastSystemMessage(message, false);
                if (update.translationKey().endsWith("stage_started")) {
                    for (var point : civilWar.getCapturePoints().entrySet()) {
                        event.getServer().getPlayerList().broadcastSystemMessage(
                                net.minecraft.network.chat.Component.translatable(
                                        "message.diplomatecraft.civil_war.point_location",
                                        net.minecraft.network.chat.Component.translatable(
                                                "civil_war.point.diplomatecraft." + point.getKey()),
                                        point.getValue().getX(), point.getValue().getY(), point.getValue().getZ()), false);
                    }
                }
            }
            data.setDirty();
        }
        var war = data.getWarCampaign();
        if (war.getStatus() == com.diplomatecraft.war.WarCampaignSystem.Status.ACTIVE) {
            for (var update : war.tick(data.getSettlementsAndEconomy(), data.getPolitics())) {
                event.getServer().getPlayerList().broadcastSystemMessage(
                        net.minecraft.network.chat.Component.translatable(update.translationKey(),
                                net.minecraft.network.chat.Component.translatable(update.detailTranslationKey())), false);
            }
            data.setDirty();
        }
    }

    private void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp) {
            ModNetworkV11.syncToPlayer(sp, DiplomateWorldData.get(sp.server));
        }
    }
}
