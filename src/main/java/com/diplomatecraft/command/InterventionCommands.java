package com.diplomatecraft.command;

import com.diplomatecraft.war.InterventionSystem;
import com.diplomatecraft.world.DiplomateWorldData;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;

@Mod.EventBusSubscriber(modid = "diplomatecraft")
public final class InterventionCommands {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("diplomatecraft").then(Commands.literal("intervention")
                .then(Commands.literal("status").executes(ctx -> {
                    var state = DiplomateWorldData.get(ctx.getSource().getServer()).getInterventions();
                    var country = state.getActive() != null ? state.getActive() : state.getOffer();
                    ctx.getSource().sendSuccess(() -> Component.translatable("intervention.diplomatecraft.status",
                            Component.translatable(country == null ? "intervention.diplomatecraft.none" : country.key()),
                            state.getCapturedCount(), state.getElapsedSeconds(), state.getTreasury()), false);
                    return 1;
                }))
                .then(Commands.literal("relations").then(Commands.argument("country", StringArgumentType.word()).executes(ctx -> {
                    InterventionSystem.Country country;
                    try {
                        country = InterventionSystem.Country.valueOf(StringArgumentType.getString(ctx, "country").toUpperCase(Locale.ROOT));
                    } catch (IllegalArgumentException ex) {
                        return fail(ctx.getSource(), "intervention.diplomatecraft.invalid_country");
                    }
                    var state = DiplomateWorldData.get(ctx.getSource().getServer()).getInterventions();
                    ctx.getSource().sendSuccess(() -> Component.translatable("intervention.diplomatecraft.relations",
                            Component.translatable(country.key()), state.getRelations(country)), false);
                    return 1;
                })))
                .then(Commands.literal("accept").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    var data = DiplomateWorldData.get(player.server);
                    ServerLevel level = player.server.getLevel(InterventionSystem.DIMENSION);
                    if (level == null) return fail(ctx.getSource(), "intervention.diplomatecraft.dimension_unavailable");
                    if (!data.getInterventions().accept(player, level)) return fail(ctx.getSource(), "intervention.diplomatecraft.accept_failed");
                    data.setDirty();
                    player.server.getPlayerList().broadcastSystemMessage(Component.translatable("intervention.diplomatecraft.started",
                            Component.translatable(data.getInterventions().getActive().key())), false);
                    return 1;
                }))
                .then(Commands.literal("join").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    var data = DiplomateWorldData.get(player.server);
                    ServerLevel level = player.server.getLevel(InterventionSystem.DIMENSION);
                    if (level == null) return fail(ctx.getSource(), "intervention.diplomatecraft.dimension_unavailable");
                    if (!data.getInterventions().join(player, level)) return fail(ctx.getSource(), "intervention.diplomatecraft.join_failed");
                    data.setDirty();
                    ctx.getSource().sendSuccess(() -> Component.translatable("intervention.diplomatecraft.joined"), false);
                    return 1;
                }))
                .then(Commands.literal("return").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    var data = DiplomateWorldData.get(player.server);
                    if (!data.getInterventions().returnPlayer(player)) return fail(ctx.getSource(), "intervention.diplomatecraft.return_failed");
                    data.setDirty();
                    ctx.getSource().sendSuccess(() -> Component.translatable("intervention.diplomatecraft.returned"), false);
                    return 1;
                }))
                .then(Commands.literal("decline").executes(ctx -> {
                    var data = DiplomateWorldData.get(ctx.getSource().getServer());
                    if (!data.getInterventions().decline()) return fail(ctx.getSource(), "intervention.diplomatecraft.no_offer");
                    data.setDirty();
                    ctx.getSource().sendSuccess(() -> Component.translatable("intervention.diplomatecraft.declined"), true);
                    return 1;
                }))));
    }

    private static int fail(CommandSourceStack source, String key) {
        source.sendFailure(Component.translatable(key));
        return 0;
    }

    private InterventionCommands() {}
}
