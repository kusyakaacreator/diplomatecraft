package com.diplomatecraft.command;

import com.diplomatecraft.war.WarCampaignSystem;
import com.diplomatecraft.world.DiplomateWorldData;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;

@Mod.EventBusSubscriber(modid = "diplomatecraft")
public final class WarCommands {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("diplomatecraft").then(Commands.literal("war")
                .then(Commands.literal("status").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    WarCampaignSystem war = DiplomateWorldData.get(player.server).getWarCampaign();
                    ctx.getSource().sendSuccess(() -> Component.translatable(
                            "message.diplomatecraft.war.status",
                            Component.translatable(war.getStatus().getTranslationKey()),
                            Component.translatable(war.getCountry() == null
                                    ? "war.country.diplomatecraft.none" : war.getCountry().getTranslationKey()),
                            Component.translatable(war.getTarget() == null
                                    ? "war.target.diplomatecraft.none" : war.getTarget().getTranslationKey()),
                            war.getObjectiveIndex(), war.getMilitaryStrength(), Math.round(war.getMilitaryFunds()),
                            war.getPoliticalPower(), war.getLastVoteFor(), war.getLastVoteAgainst()), false);
                    return 1;
                }))
                .then(Commands.literal("country").then(Commands.argument("country", StringArgumentType.word()).executes(ctx -> {
                    WarCampaignSystem.Country country = WarCampaignSystem.parseCountry(
                            StringArgumentType.getString(ctx, "country").toUpperCase(Locale.ROOT));
                    if (country == null) return failure(ctx.getSource(), "message.diplomatecraft.war.country_invalid");
                    return respond(ctx.getSource(), getWar(ctx.getSource()).selectCountry(country));
                })))
                .then(Commands.literal("law").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    var data = DiplomateWorldData.get(player.server);
                    int seats = data.getPoliticalGames().isGameActive() ? data.getPoliticalGames().getParliamentSeats() : 200;
                    boolean tyranny = data.getWarAndRegime().getRegime() == com.diplomatecraft.war.CivilWarAndRegimeSystem.RegimeType.TYRANNY;
                    return respond(ctx.getSource(), data.getWarCampaign().passWarPowersLaw(
                            seats, data.getPolitics().getPublicUnrest(), tyranny));
                }))
                .then(Commands.literal("budget").then(Commands.argument("percent", IntegerArgumentType.integer(1, 50)).executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    var data = DiplomateWorldData.get(player.server);
                    int seats = data.getPoliticalGames().isGameActive() ? data.getPoliticalGames().getParliamentSeats() : 200;
                    boolean tyranny = data.getWarAndRegime().getRegime() == com.diplomatecraft.war.CivilWarAndRegimeSystem.RegimeType.TYRANNY;
                    return respond(ctx.getSource(), data.getWarCampaign().passDefenseBudget(
                            IntegerArgumentType.getInteger(ctx, "percent"), seats, data.getPolitics().getPublicUnrest(),
                            data.getSettlementsAndEconomy().getGdp(), tyranny));
                })))
                .then(Commands.literal("conscription").then(Commands.argument("type", StringArgumentType.word()).executes(ctx -> {
                    WarCampaignSystem.Conscription type = WarCampaignSystem.parseConscription(
                            StringArgumentType.getString(ctx, "type").toUpperCase(Locale.ROOT));
                    if (type == null) return failure(ctx.getSource(), "message.diplomatecraft.war.conscription_invalid");
                    return respond(ctx.getSource(), getWar(ctx.getSource()).chooseConscription(type));
                })))
                .then(Commands.literal("propaganda").executes(ctx ->
                        respond(ctx.getSource(), getWar(ctx.getSource()).runPropagandaCampaign())))
                .then(Commands.literal("observers").executes(ctx ->
                        respond(ctx.getSource(), getWar(ctx.getSource()).inviteForeignObservers())))
                .then(Commands.literal("target").then(Commands.argument("target", StringArgumentType.word()).executes(ctx -> {
                    WarCampaignSystem.Target target = WarCampaignSystem.parseTarget(
                            StringArgumentType.getString(ctx, "target").toUpperCase(Locale.ROOT));
                    if (target == null) return failure(ctx.getSource(), "message.diplomatecraft.war.target_invalid");
                    return respond(ctx.getSource(), getWar(ctx.getSource()).selectTarget(target));
                })))
                .then(Commands.literal("declare").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    WarCampaignSystem war = getWar(ctx.getSource());
                    var site = com.diplomatecraft.war.BattleMapGenerator.findSafeSite(
                            player.serverLevel(), player.blockPosition().offset(128, 0, 0));
                    if (site == null) return failure(ctx.getSource(), "message.diplomatecraft.war.map_site_unavailable");
                    int result = respond(ctx.getSource(), war.declareWar());
                    if (result > 0) {
                        var map = com.diplomatecraft.war.BattleMapGenerator.generate(
                                player.serverLevel(), site, war.getTarget(), 4);
                        ctx.getSource().getServer().getPlayerList().broadcastSystemMessage(
                                Component.translatable("message.diplomatecraft.war.declared_broadcast",
                                        Component.translatable(war.getTarget().getTranslationKey())), false);
                        ctx.getSource().sendSuccess(() -> Component.translatable(
                                "message.diplomatecraft.war.map_generated",
                                map.center().getX(), map.center().getY(), map.center().getZ()), false);
                        for (int i = 0; i < map.objectives().size(); i++) {
                            var point = map.objectives().get(i);
                            final int objectiveIndex = i;
                            ctx.getSource().sendSuccess(() -> Component.translatable(
                                    "message.diplomatecraft.war.map_objective",
                                    Component.translatable(war.getTarget().getObjectiveTranslationKey(objectiveIndex)),
                                    point.getX(), point.getY(), point.getZ()), false);
                        }
                    }
                    return result;
                }))
                .then(Commands.literal("negotiations")
                        .then(Commands.literal("peace").executes(ctx -> respondNegotiations(ctx.getSource(), false)))
                        .then(Commands.literal("continue").executes(ctx -> respondNegotiations(ctx.getSource(), true))))
                .then(Commands.literal("referendum")
                        .executes(ctx -> respondReferendum(ctx.getSource(), false))
                        .then(Commands.literal("rig").executes(ctx -> respondReferendum(ctx.getSource(), true))))
                .then(Commands.literal("territory").then(Commands.argument("outcome", StringArgumentType.word()).executes(ctx -> {
                    String requestedOutcome = StringArgumentType.getString(ctx, "outcome").toUpperCase(Locale.ROOT);
                    WarCampaignSystem.TerritoryOutcome outcome = switch (requestedOutcome) {
                        case "ANNEX" -> WarCampaignSystem.TerritoryOutcome.ANNEXED;
                        case "PUPPET" -> WarCampaignSystem.TerritoryOutcome.PUPPET;
                        default -> null;
                    };
                    if (outcome == null) return failure(ctx.getSource(), "message.diplomatecraft.war.outcome_invalid");
                    return respond(ctx.getSource(), getWar(ctx.getSource()).chooseTerritoryOutcome(outcome));
                })))));
    }

    private static WarCampaignSystem getWar(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        return DiplomateWorldData.get(source.getPlayerOrException().server).getWarCampaign();
    }

    private static int respondNegotiations(CommandSourceStack source, boolean continueWar) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        var data = DiplomateWorldData.get(player.server);
        return respond(source, data.getWarCampaign().resolveNegotiations(continueWar, data.getPolitics(), data.getSettlementsAndEconomy()));
    }

    private static int respondReferendum(CommandSourceStack source, boolean rig) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        var data = DiplomateWorldData.get(player.server);
        return respond(source, data.getWarCampaign().holdReferendum(rig, data.getPolitics()));
    }

    private static int respond(CommandSourceStack source, WarCampaignSystem.Result result) {
        DiplomateWorldData.get(source.getServer()).setDirty();
        if (!result.success()) return failure(source, result.translationKey());
        source.sendSuccess(() -> Component.translatable(result.translationKey(), result.arguments()), true);
        return 1;
    }

    private static int failure(CommandSourceStack source, String translationKey) {
        source.sendFailure(Component.translatable(translationKey));
        return 0;
    }

    private WarCommands() {}
}
