package com.diplomatecraft.client;

import com.diplomatecraft.network.ModNetworkV11;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Setup menu for the bot simulation, opened by using the Political Game Setup item. */
public final class PoliticalGameSetupScreen extends Screen {
    private static final int MIN_SEATS=120, MAX_SEATS=350;
    private static final String[] ROLES={"president","prime_minister"};
    private int seats=200, roleIndex;
    public PoliticalGameSetupScreen(){super(Component.translatable("screen.diplomatecraft.game_setup.title"));}
    @Override protected void init(){
        int cx=width/2, top=height/2-58;
        addRenderableWidget(Button.builder(Component.literal("‹"),b->changeSeats(-10)).bounds(cx-100,top+44,24,20).build());
        addRenderableWidget(Button.builder(Component.literal("›"),b->changeSeats(10)).bounds(cx+76,top+44,24,20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.diplomatecraft.game_setup.role."+ROLES[roleIndex]),b->{roleIndex=(roleIndex+1)%ROLES.length;init();}).bounds(cx-100,top+12,200,20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.diplomatecraft.game_setup.start"),b->startGame()).bounds(cx-100,top+78,200,20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"),b->onClose()).bounds(cx-100,top+104,200,20).build());
    }
    private void changeSeats(int amount){seats=Math.max(MIN_SEATS,Math.min(MAX_SEATS,seats+amount));init();}
    private void startGame(){
        if(minecraft!=null&&minecraft.player!=null) minecraft.player.connection.sendCommand("diplomatecraft game start "+ROLES[roleIndex]+" "+seats);
        onClose();
    }
    @Override public void render(GuiGraphics g,int mx,int my,float pt){renderBackground(g);super.render(g,mx,my,pt);int cx=width/2,top=height/2-58;g.drawCenteredString(font,title,cx,top-18,0xFFECCE7D);g.drawCenteredString(font,Component.translatable("screen.diplomatecraft.game_setup.seats",seats),cx,top+49,0xFFFFFFFF);g.drawCenteredString(font,Component.translatable("screen.diplomatecraft.game_setup.hint"),cx,top+68,0xFFB8C4D9);}
    @Override public boolean isPauseScreen(){return false;}
}
