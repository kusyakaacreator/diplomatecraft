package com.diplomatecraft.client;

import com.diplomatecraft.DiplomateCraft;
import com.diplomatecraft.menu.PoliticalRegistryMenu;
import com.diplomatecraft.network.CreatePartyPacket;
import com.diplomatecraft.network.JoinPartyPacket;
import com.diplomatecraft.network.LeavePartyPacket;
import com.diplomatecraft.network.ModNetwork;
import com.diplomatecraft.party.PartyData;
import com.diplomatecraft.party.PartyInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.UUID;

/** GUI of the Political Registry. All actions are sent to the server; the screen only displays server data. */
public class PoliticalRegistryScreen extends AbstractContainerScreen<PoliticalRegistryMenu> {
    private static final ResourceLocation BACKGROUND =
            new ResourceLocation(DiplomateCraft.MOD_ID, "textures/gui/registry.png");

    // translation keys
    private static final String K_PARTIES = "gui.diplomatecraft.registry.parties";
    private static final String K_YOUR_PARTY = "gui.diplomatecraft.registry.your_party";
    private static final String K_NO_PARTIES = "gui.diplomatecraft.registry.no_parties";
    private static final String K_NO_PARTY = "gui.diplomatecraft.registry.no_party";
    private static final String K_LEADER = "gui.diplomatecraft.registry.leader";
    private static final String K_MEMBERS = "gui.diplomatecraft.registry.members";
    private static final String K_MORE = "gui.diplomatecraft.registry.more_members";
    private static final String K_NAME_HINT = "gui.diplomatecraft.registry.name_hint";
    private static final String K_CREATE = "gui.diplomatecraft.registry.create";
    private static final String K_JOIN = "gui.diplomatecraft.registry.join";
    private static final String K_LEAVE = "gui.diplomatecraft.registry.leave";
    private static final String K_READY = "gui.diplomatecraft.registry.ready";

    // layout (relative to the top-left corner of the GUI)
    private static final int LIST_X = 8;
    private static final int LIST_Y = 36;
    private static final int LIST_W = 124;
    private static final int ROW_H = 20;
    private static final int VISIBLE_ROWS = 6;
    private static final int TRACK_X = 134;
    private static final int INFO_X = 150;
    private static final int INFO_Y = 36;
    private static final int INFO_W = 98;
    private static final int INFO_H = 120;

    // colors
    private static final int GOLD = 0xFFECCE7D;
    private static final int NAVY = 0xFF14213D;
    private static final int TEXT_MUTED = 0xFF5A5A5A;
    private static final int TEXT_LEADER = 0xFF8C6A1E;

    private EditBox nameBox;
    private GovButton createButton;
    private GovButton joinButton;
    private GovButton leaveButton;
    private GovButton upButton;
    private GovButton downButton;

    private int scroll = 0;
    private UUID selectedId = null;

    public PoliticalRegistryScreen(PoliticalRegistryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 232;
    }

    @Override
    protected void init() {
        super.init();
        int l = leftPos;
        int t = topPos;

        nameBox = new EditBox(font, l + 12, t + 168, 128, 10, Component.translatable(K_NAME_HINT));
        nameBox.setBordered(false);
        nameBox.setMaxLength(PartyData.MAX_NAME_LENGTH);
        nameBox.setTextColor(0xFFFFFFFF);
        nameBox.setHint(Component.translatable(K_NAME_HINT).withStyle(ChatFormatting.GRAY));
        addRenderableWidget(nameBox);

        createButton = addRenderableWidget(new GovButton(l + 150, t + 162, 98, 20,
                Component.translatable(K_CREATE), b -> onCreate()));
        joinButton = addRenderableWidget(new GovButton(l + 8, t + 188, 118, 20,
                Component.translatable(K_JOIN), b -> onJoin()));
        leaveButton = addRenderableWidget(new GovButton(l + 130, t + 188, 118, 20,
                Component.translatable(K_LEAVE), b -> onLeave()));
        upButton = addRenderableWidget(new GovButton(l + TRACK_X, t + LIST_Y, 10, 10,
                Component.empty(), b -> scrollBy(-1), GovButton.Arrow.UP));
        downButton = addRenderableWidget(new GovButton(l + TRACK_X, t + LIST_Y + 110, 10, 10,
                Component.empty(), b -> scrollBy(1), GovButton.Arrow.DOWN));
    }

    @Override
    public void resize(net.minecraft.client.Minecraft minecraft, int width, int height) {
        String text = nameBox == null ? "" : nameBox.getValue();
        super.resize(minecraft, width, height);
        nameBox.setValue(text);
    }

    // ---------- actions ----------

    private void onCreate() {
        String name = nameBox.getValue();
        if (!name.isBlank()) {
            ModNetwork.CHANNEL.sendToServer(new CreatePartyPacket(name));
        }
    }

    private void onJoin() {
        if (selectedId != null) {
            ModNetwork.CHANNEL.sendToServer(new JoinPartyPacket(selectedId));
        }
    }

    private void onLeave() {
        ModNetwork.CHANNEL.sendToServer(new LeavePartyPacket());
    }

    private int maxScroll() {
        return Math.max(0, ClientPartyState.parties().size() - VISIBLE_ROWS);
    }

    private void scrollBy(int delta) {
        scroll = Mth.clamp(scroll + delta, 0, maxScroll());
    }

    private void updateState() {
        List<PartyInfo> parties = ClientPartyState.parties();
        scroll = Mth.clamp(scroll, 0, maxScroll());
        if (selectedId != null && parties.stream().noneMatch(p -> p.id().equals(selectedId))) {
            selectedId = null;
        }
        boolean inParty = ClientPartyState.myPartyId() != null;
        createButton.active = !inParty && !nameBox.getValue().isBlank();
        joinButton.active = !inParty && selectedId != null;
        leaveButton.active = inParty;
        upButton.active = scroll > 0;
        downButton.active = scroll < maxScroll();
    }

    // ---------- input ----------

    private static boolean inside(int px, int py, int x, int y, int w, int h) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int rx = (int) mouseX - leftPos;
            int ry = (int) mouseY - topPos;
            if (inside(rx, ry, LIST_X, LIST_Y, LIST_W, VISIBLE_ROWS * ROW_H)) {
                int index = scroll + (ry - LIST_Y) / ROW_H;
                List<PartyInfo> parties = ClientPartyState.parties();
                if (index >= 0 && index < parties.size()) {
                    selectedId = parties.get(index).id();
                    minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                }
                return true;
            }
            if (inside(rx, ry, 8, 164, 136, 16) && !nameBox.isMouseOver(mouseX, mouseY)) {
                setFocused(nameBox);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int rx = (int) mouseX - leftPos;
        int ry = (int) mouseY - topPos;
        if (inside(rx, ry, LIST_X, LIST_Y, LIST_W + 12, VISIBLE_ROWS * ROW_H)) {
            scrollBy(delta > 0 ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (nameBox.isFocused()) {
            // Typing must never trigger the "close inventory" key.
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                updateState();
                if (createButton.active) {
                    onCreate();
                }
                return true;
            }
            nameBox.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    // ---------- rendering ----------

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        updateState();
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        int rx = mouseX - leftPos;
        int ry = mouseY - topPos;

        g.drawCenteredString(font, title, imageWidth / 2, 7, GOLD);
        g.drawString(font, Component.translatable(K_PARTIES), LIST_X, 25, GOLD, false);
        g.drawString(font, Component.translatable(K_YOUR_PARTY), INFO_X, 25, GOLD, false);

        renderList(g, rx, ry);
        renderInfoPanel(g);
        renderStatus(g);
    }

    private void renderList(GuiGraphics g, int rx, int ry) {
        List<PartyInfo> parties = ClientPartyState.parties();
        UUID mine = ClientPartyState.myPartyId();

        if (parties.isEmpty()) {
            int y = LIST_Y + 6;
            for (FormattedCharSequence line : font.split(Component.translatable(K_NO_PARTIES), LIST_W - 12)) {
                g.drawString(font, line, LIST_X + 6, y, TEXT_MUTED, false);
                y += 10;
            }
            return;
        }

        for (int i = 0; i < VISIBLE_ROWS; i++) {
            int index = scroll + i;
            if (index >= parties.size()) {
                break;
            }
            PartyInfo party = parties.get(index);
            int rowY = LIST_Y + i * ROW_H;

            if (party.id().equals(selectedId)) {
                g.fill(LIST_X, rowY, LIST_X + LIST_W, rowY + ROW_H - 1, 0x66C9A44C);
            } else if (inside(rx, ry, LIST_X, rowY, LIST_W, ROW_H)) {
                g.fill(LIST_X, rowY, LIST_X + LIST_W, rowY + ROW_H - 1, 0x22000000);
            }
            g.fill(LIST_X, rowY + ROW_H - 1, LIST_X + LIST_W, rowY + ROW_H, 0x33000000);
            if (party.id().equals(mine)) {
                g.fill(LIST_X, rowY, LIST_X + 2, rowY + ROW_H - 1, NAVY);
            }

            String name = font.plainSubstrByWidth(party.name(), LIST_W - 12);
            g.drawString(font, name, LIST_X + 6, rowY + 2, NAVY, false);
            String leader = font.plainSubstrByWidth(
                    Component.translatable(K_LEADER, party.leaderName()).getString(), LIST_W - 12);
            g.drawString(font, leader, LIST_X + 6, rowY + 11, TEXT_MUTED, false);
        }

        // scroll thumb
        int trackTop = LIST_Y + 12;
        int trackH = LIST_Y + 108 - trackTop;
        int max = maxScroll();
        if (max > 0) {
            int thumbH = Math.max(10, trackH * VISIBLE_ROWS / parties.size());
            int thumbY = trackTop + (trackH - thumbH) * scroll / max;
            g.fill(TRACK_X + 2, thumbY, TRACK_X + 8, thumbY + thumbH, 0xFFC9A44C);
        }
    }

    private void renderInfoPanel(GuiGraphics g) {
        int x = INFO_X + 5;
        int y = INFO_Y + 5;
        int w = INFO_W - 10;
        PartyInfo mine = ClientPartyState.myParty();

        if (mine == null) {
            for (FormattedCharSequence line : font.split(Component.translatable(K_NO_PARTY), w)) {
                g.drawString(font, line, x, y, TEXT_MUTED, false);
                y += 10;
            }
            return;
        }

        List<FormattedCharSequence> nameLines =
                font.split(Component.literal(mine.name()).withStyle(ChatFormatting.BOLD), w);
        for (int i = 0; i < Math.min(2, nameLines.size()); i++) {
            g.drawString(font, nameLines.get(i), x, y, NAVY, false);
            y += 10;
        }
        y += 2;
        g.fill(x, y, x + w, y + 1, 0x55000000);
        y += 4;

        for (FormattedCharSequence line : font.split(Component.translatable(K_LEADER, mine.leaderName()), w)) {
            g.drawString(font, line, x, y, TEXT_LEADER, false);
            y += 10;
        }
        g.drawString(font, Component.translatable(K_MEMBERS, mine.memberNames().size()), x, y, NAVY, false);
        y += 13;

        int limit = INFO_Y + INFO_H - 20;
        List<String> names = mine.memberNames();
        int shown = 0;
        for (String member : names) {
            if (y > limit) {
                break;
            }
            boolean leader = shown == 0;
            g.drawString(font, "\u2022 " + font.plainSubstrByWidth(member, w - 8), x, y,
                    leader ? TEXT_LEADER : NAVY, false);
            y += 10;
            shown++;
        }
        if (shown < names.size()) {
            g.drawString(font, Component.translatable(K_MORE, names.size() - shown), x, y, TEXT_MUTED, false);
        }
    }

    private void renderStatus(GuiGraphics g) {
        String key = ClientPartyState.messageKey();
        String text;
        int color;
        if (key.isEmpty()) {
            text = Component.translatable(K_READY).getString();
            color = 0xFFB8C4D9;
        } else {
            text = Component.translatable(key, ClientPartyState.messageArgs().toArray()).getString();
            color = key.startsWith("error.") ? 0xFFFF7B7B : 0xFF86E09A;
        }
        g.drawCenteredString(font, font.plainSubstrByWidth(text, 232), imageWidth / 2, 218, color);
    }
}
