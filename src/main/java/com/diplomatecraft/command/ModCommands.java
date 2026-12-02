package com.diplomatecraft.command;

import com.diplomatecraft.games.PoliticalGamesSystem;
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

import java.util.List;
import java.util.Locale;

@Mod.EventBusSubscriber(modid="diplomatecraft")
public final class ModCommands {
    @SubscribeEvent public static void onRegisterCommands(RegisterCommandsEvent event){
        CommandDispatcher<CommandSourceStack> dispatcher=event.getDispatcher();
        dispatcher.register(Commands.literal("remover").then(Commands.literal("skin").executes(ctx->{
            ServerPlayer player=ctx.getSource().getPlayerOrException();
            boolean removed=DiplomateWorldData.get(player.server).getWarAndRegime().removePlayerForcedSkin(player.getUUID());
            if(removed){DiplomateWorldData.get(player.server).setDirty();ctx.getSource().sendSuccess(()->Component.translatable("command.diplomatecraft.remover_skin.success"),false);}
            else ctx.getSource().sendFailure(Component.translatable("command.diplomatecraft.remover_skin.none"));
            return 1;
        })));
        dispatcher.register(Commands.literal("diplomatecraft").then(Commands.literal("game")
                .then(Commands.literal("start").then(Commands.argument("role",StringArgumentType.word())
                        .then(Commands.argument("seats",IntegerArgumentType.integer(120,350)).executes(ctx->{
                            ServerPlayer player=ctx.getSource().getPlayerOrException();
                            String roleName=StringArgumentType.getString(ctx,"role").toUpperCase(Locale.ROOT);
                            PoliticalGamesSystem.PlayerRole role;
                            try{role=PoliticalGamesSystem.PlayerRole.valueOf(roleName);}catch(IllegalArgumentException ex){ctx.getSource().sendFailure(Component.translatable("message.diplomatecraft.game.invalid_role"));return 0;}
                            int seats=IntegerArgumentType.getInteger(ctx,"seats");
                            DiplomateWorldData data=DiplomateWorldData.get(player.server);
                            PoliticalGamesSystem game=data.getPoliticalGames(); game.configure(role,seats);
                            game.startConfiguredGame(List.of(data.getPolitics().getRulingPartyName()));
                            data.setDirty();
                            ctx.getSource().sendSuccess(()->Component.translatable("message.diplomatecraft.game.started",seats,Component.translatable("screen.diplomatecraft.game_setup.role."+role.name().toLowerCase(Locale.ROOT))),true);
                            return 1;
                        }))))
                .then(Commands.literal("stop").executes(ctx->{
                    ServerPlayer player=ctx.getSource().getPlayerOrException();
                    DiplomateWorldData data=DiplomateWorldData.get(player.server);data.getPoliticalGames().stopPoliticalGame();data.setDirty();
                    ctx.getSource().sendSuccess(()->Component.translatable("message.diplomatecraft.game.stopped"),true);return 1;
                }))));
    }
    private ModCommands(){}
}
