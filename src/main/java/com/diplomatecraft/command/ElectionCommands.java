package com.diplomatecraft.command;

import com.diplomatecraft.election.ElectionSystem;
import com.diplomatecraft.election.ElectionType;
import com.diplomatecraft.games.PoliticalGamesSystem;
import com.diplomatecraft.network.ModNetworkV11;
import com.diplomatecraft.world.DiplomateWorldData;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Mod.EventBusSubscriber(modid="diplomatecraft")
public final class ElectionCommands {
    @SubscribeEvent public static void register(RegisterCommandsEvent event){
        CommandDispatcher<CommandSourceStack> d=event.getDispatcher();
        d.register(Commands.literal("diplomatecraft").then(Commands.literal("elections").then(Commands.literal("start").executes(ctx->{
            ServerPlayer starter=ctx.getSource().getPlayerOrException();DiplomateWorldData data=DiplomateWorldData.get(starter.server);
            ElectionType type=data.getPoliticalGames().getPlayerRole()==PoliticalGamesSystem.PlayerRole.PRIME_MINISTER?ElectionType.PRIME_MINISTER:ElectionType.PRESIDENT;
            List<ElectionSystem.Candidate> candidates=new ArrayList<>();
            for(ServerPlayer player:starter.server.getPlayerList().getPlayers()){
                String party=data.getPolitics().getRulingPartyName();if(party==null||party.isBlank())party="Independent";
                candidates.add(new ElectionSystem.Candidate(player.getStringUUID(),player.getGameProfile().getName(),party,0,50+data.getPolitics().getPartyRating(party)));
            }
            if(data.getPoliticalGames().isGameActive())for(PoliticalGamesSystem.PoliticalCharacter character:data.getPoliticalGames().getCharacters()){
                if(candidates.size()>=12)break;
                candidates.add(new ElectionSystem.Candidate("bot:"+character.id,character.getFullName(),character.partyName,0,50+data.getPolitics().getPartyRating(character.partyName)));
            }
            if(candidates.size()<2){ctx.getSource().sendFailure(Component.translatable("message.diplomatecraft.election.need_candidates"));return 0;}
            if(!data.getElections().startElection(type,candidates)){ctx.getSource().sendFailure(Component.translatable("message.diplomatecraft.election.already_open"));return 0;}
            data.setDirty();starter.server.getPlayerList().broadcastSystemMessage(Component.translatable("message.diplomatecraft.election.begin"),false);ModNetworkV11.syncToAll(data);return 1;
        }))));
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event){
        if(event.phase!=TickEvent.Phase.END||event.getServer()==null)return;
        DiplomateWorldData data=DiplomateWorldData.get(event.getServer());List<ElectionSystem.ElectionUpdate> updates=data.getElections().tick();
        if(updates.isEmpty())return;data.setDirty();
        for(ElectionSystem.ElectionUpdate update:updates){
            if(update.kind()==ElectionSystem.UpdateKind.RUNOFF_STARTED)event.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("message.diplomatecraft.election.runoff"),false);
            else if(update.kind()==ElectionSystem.UpdateKind.FINISHED)event.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("message.diplomatecraft.election.finished",update.winnerName()),false);
        }
        ModNetworkV11.syncToAll(data);
    }
    private ElectionCommands(){}
}
