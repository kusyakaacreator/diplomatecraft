package com.diplomatecraft.client;

import com.diplomatecraft.war.CivilWarAndRegimeSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CampaignPromisesScreen extends Screen {

    private final List<CivilWarAndRegimeSystem.CampaignPromise> offers;
    private final Set<String> selectedIds = new HashSet<>();

    public CampaignPromisesScreen(List<CivilWarAndRegimeSystem.CampaignPromise> offers) {
        super(Component.translatable("screen.diplomatecraft.campaign.title"));
        this.offers = offers;
    }

    @Override
    protected void init() {
        clearWidgets();
        int x = 24;
        int y = 34;

        for (int i = 0; i < offers.size(); i++) {
            CivilWarAndRegimeSystem.CampaignPromise p = offers.get(i);
            boolean picked = selectedIds.contains(p.id());
            Button btn = Button.builder(
                    Component.translatable(
                            picked ? "button.diplomatecraft.promise.selected" : "button.diplomatecraft.promise.select",
                            Component.translatable(p.titleKey()),
                            p.supportBonus()
                    ),
                    b -> {
                        if (selectedIds.contains(p.id())) {
                            selectedIds.remove(p.id());
                        } else {
                            selectedIds.add(p.id());
                        }
                        init();
                    }
            ).bounds(x, y + i * 22, 340, 18).build();
            addRenderableWidget(btn);
        }

        addRenderableWidget(Button.builder(
                Component.translatable("button.diplomatecraft.campaign.confirm", selectedIds.size()),
                b -> onClose()
        ).bounds(x, height - 32, 220, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawString(font, title, 24, 14, 0xFFFFFF, false);
        graphics.drawString(font, Component.translatable("info.diplomatecraft.campaign.hint"), 24, 24, 0xBBBBBB, false);

        int descX = 376;
        int descY = 34;
        for (int i = 0; i < offers.size(); i++) {
            CivilWarAndRegimeSystem.CampaignPromise p = offers.get(i);
            graphics.drawString(font, Component.translatable(p.descKey()), descX, descY + i * 22 + 4, 0xE8E8E8, false);
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}