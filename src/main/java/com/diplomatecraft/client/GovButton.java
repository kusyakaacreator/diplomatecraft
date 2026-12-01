package com.diplomatecraft.client;

import com.diplomatecraft.DiplomateCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * DiplomateCraft-styled button with normal, hovered and disabled states.
 * Buttons that are at least 20px high use the sprite sheet, small buttons (scroll arrows) are drawn procedurally.
 */
public class GovButton extends Button {
    public enum Arrow { NONE, UP, DOWN }

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(DiplomateCraft.MOD_ID, "textures/gui/buttons.png");

    private final Arrow arrow;

    public GovButton(int x, int y, int width, int height, Component message, OnPress onPress) {
        this(x, y, width, height, message, onPress, Arrow.NONE);
    }

    public GovButton(int x, int y, int width, int height, Component message, OnPress onPress, Arrow arrow) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.arrow = arrow;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        boolean hovered = this.isHoveredOrFocused();
        int x = getX();
        int y = getY();

        if (height >= 20) {
            int v = !active ? 40 : (hovered ? 20 : 0);
            int half = width / 2;
            g.blit(TEXTURE, x, y, 0, v, half, 20, 256, 64);
            g.blit(TEXTURE, x + half, y, 200 - (width - half), v, width - half, 20, 256, 64);

            int color = !active ? 0xFF8A8F99 : (hovered ? 0xFFFFE9A8 : 0xFFFFFFFF);
            g.drawCenteredString(Minecraft.getInstance().font, getMessage(),
                    x + width / 2, y + (height - 8) / 2, color);
        } else {
            int border = !active ? 0xFF4A505C : (hovered ? 0xFFECCE7D : 0xFFC9A44C);
            int fill = !active ? 0xFF262B36 : (hovered ? 0xFF2E4A7A : 0xFF1F3354);
            g.fill(x, y, x + width, y + height, border);
            g.fill(x + 1, y + 1, x + width - 1, y + height - 1, fill);

            int ac = !active ? 0xFF6B7280 : 0xFFF2E6B8;
            int cx = x + width / 2;
            int cy = y + height / 2;
            for (int i = 0; i < 4; i++) {
                if (arrow == Arrow.UP) {
                    g.fill(cx - i, cy - 2 + i, cx + i + 1, cy - 1 + i, ac);
                } else if (arrow == Arrow.DOWN) {
                    g.fill(cx - i, cy + 1 - i, cx + i + 1, cy + 2 - i, ac);
                }
            }
        }
    }
}
