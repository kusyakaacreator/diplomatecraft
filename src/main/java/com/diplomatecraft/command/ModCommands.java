package com.diplomatecraft.command;

import com.diplomatecraft.world.DiplomateWorldData;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "diplomatecraft")
public class ModCommands {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(Commands.literal("remover")
                .then(Commands.literal("skin")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            DiplomateWorldData data = DiplomateWorldData.get(player.server);

                            boolean removed = data.getWarAndRegime().removePlayerForcedSkin(player.getUUID());
                            if (removed) {
                                data.setDirty();
                                // Здесь вызывается ваш пакет синхронизации скинов клиентам:
                                // ModNetwork.sendToAll(new SyncForcedSkinsPacket(...));
                                ctx.getSource().sendSuccess(
                                        () -> Component.translatable("command.diplomatecraft.remover_skin.success"),
                                        false
                                );
                            } else {
                                ctx.getSource().sendFailure(
                                        Component.translatable("command.diplomatecraft.remover_skin.none")
                                );
                            }
                            return 1;
                        })
                )
        );
    }
}