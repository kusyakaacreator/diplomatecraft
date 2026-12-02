package com.diplomatecraft.client;

import com.diplomatecraft.election.ElectionSystem;
import com.diplomatecraft.election.ElectionType;
import com.diplomatecraft.network.ModNetworkV11;
import com.diplomatecraft.world.DiplomateWorldData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Live poll window with proportional pie chart and player voting controls. */
public final class ElectionScreen extends Screen {
    private final ElectionType type;
    public ElectionScreen(ElectionType type){super(Component.translatable("screen.diplomatecraft.election.title"));this.type=type;}
    @Override protected void init(){
        clearWidgets();DiplomateWorldData data=ClientWorldV11Cache.getData();ElectionSystem.Election election=data.getElections().getOrCreateElection(type);
        int left=12, row=height/2-64;
        if(!election.open){addRenderableWidget(Button.builder(Component.translatable("screen.diplomatecraft.election.start"),b->{if(minecraft!=null&&minecraft.player!=null)minecraft.player.connection.sendCommand("diplomatecraft elections start");}).bounds(left,row,148,20).build());return;}
        for(int i=0;i<Math.min(8,election.candidates.size());i++){
            ElectionSystem.Candidate candidate=election.candidates.get(i);
            addRenderableWidget(Button.builder(Component.translatable("screen.diplomatecraft.election.vote",candidate.displayName),b->ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket(type==ElectionType.PRESIDENT?"VOTE_PRESIDENT":"VOTE_PRIME_MINISTER",candidate.id,"",0,minecraft.player.blockPosition()))).bounds(left,row+i*22,150,18).build());
        }
    }
    @Override public void tick(){super.tick();if(minecraft!=null&&minecraft.player!=null){ElectionSystem.Election election=ClientWorldV11Cache.getData().getElections().getOrCreateElection(type);if(!election.open){init();}}}
    @Override public void render(GuiGraphics g,int mx,int my,float pt){
        renderBackground(g);super.render(g,mx,my,pt);
        DiplomateWorldData data=ClientWorldV11Cache.getData();ElectionSystem.Election e=data.getElections().getOrCreateElection(type);
        int cx=width/2, cy=height/2, radius=Math.min(74,Math.max(42,height/6));
        g.drawCenteredString(font,title,cx,12,0xFFFFFF);
        if(!e.open&&e.winnerName.isEmpty()){g.drawCenteredString(font,Component.translatable("screen.diplomatecraft.election.start_hint"),cx,height/2-8,0xE0E0E0);return;}
        if(!e.open){g.drawCenteredString(font,Component.translatable("screen.diplomatecraft.election.winner",e.winnerName),cx,30,0xFFECCE7D);}
        else g.drawCenteredString(font,Component.translatable(e.round==2?"screen.diplomatecraft.election.runoff":"screen.diplomatecraft.election.in_progress",Math.max(0,e.ticksRemaining/20)),cx,30,0xFFECCE7D);
        List<ElectionSystem.Candidate> candidates=e.candidates;int total=candidates.stream().mapToInt(c->c.votes).sum();
        drawPie(g,candidates,total,cx,cy,radius);
        int y=cy-radius;for(int i=0;i<candidates.size();i++){
            ElectionSystem.Candidate c=candidates.get(i);int pct=total==0?0:c.votes*100/total;int color=color(i);
            g.fill(12,y+2,20,y+10,color);g.drawString(font,Component.literal(c.displayName+" — "+c.partyName),25,y,0xFFFFFF,false);y+=14;
        }
        int right=width-156;g.drawString(font,Component.translatable("screen.diplomatecraft.election.results"),right,cy-radius,0xFFFFFF,false);
        y=cy-radius+16;ElectionSystem.Candidate leader=null;
        for(int i=0;i<candidates.size();i++){ElectionSystem.Candidate c=candidates.get(i);if(leader==null||c.votes>leader.votes)leader=c;int pct=total==0?0:c.votes*100/total;g.drawString(font,Component.literal(c.displayName+": "+pct+"%"),right,y,color(i),false);y+=14;}
        if(leader!=null)g.drawString(font,Component.translatable("screen.diplomatecraft.election.leader",leader.displayName),right,Math.min(height-20,y+8),0xFFECCE7D,false);
    }
    private void drawPie(GuiGraphics g,List<ElectionSystem.Candidate> candidates,int total,int cx,int cy,int radius){
        if(candidates.isEmpty())return;
        int[] votes=candidates.stream().mapToInt(c->c.votes).toArray();
        for(int dx=-radius;dx<=radius;dx++)for(int dy=-radius;dy<=radius;dy++){
            if(dx*dx+dy*dy>radius*radius)continue;
            double angle=Math.atan2(dy,dx);if(angle<0)angle+=Math.PI*2;
            double fraction=angle/(Math.PI*2);int index=0;
            if(total>0){double accumulated=0;for(int i=0;i<votes.length;i++){accumulated+=(double)votes[i]/total;if(fraction<=accumulated||i==votes.length-1){index=i;break;}}}
            g.fill(cx+dx,cy+dy,cx+dx+1,cy+dy+1,total==0?0xFF777777:color(index));
        }
    }
    private static int color(int index){int[] colors={0xFF49A6FF,0xFFFFC542,0xFFE65B5B,0xFF58C98D,0xFFB36BE0,0xFFFF8B4A,0xFF54D4D4,0xFFE57BA8};return colors[index%colors.length];}
    @Override public boolean isPauseScreen(){return false;}
}
