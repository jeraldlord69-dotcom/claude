package com.chromeneon.client.screen;

import com.chromeneon.ChromeNeon;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.menu.ChairMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;

/** The Ripperdoc Chair screen: a scan of your body, your vital signs, and which implant slots are free. */
public class ChairScreen extends AbstractContainerScreen<ChairMenu> {
    private static final Identifier BACKGROUND = ChromeNeon.id("textures/gui/ripperdoc_chair.png");
    private static final int BODY_X = 10, BODY_Y = 24, BODY_WIDTH = 84, BODY_HEIGHT = 156;
    /** Name of each implant slot, and the point on the body picture it belongs to. */
    private static final Object[][] SLOTS = {{"eyes", 52, 41}, {"nerves", 52, 70}, {"arms", 74, 92}, {"legs", 60, 148}};
    private final long opened = Util.getMillis();

    public ChairScreen(ChairMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 236, 190);
        titleLabelX = 10;
        titleLabelY = 8;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        g.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, imageWidth * 2, imageHeight * 2, 512, 512);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g) {
        float seconds = (Util.getMillis() - opened) / 1000F;
        g.text(font, title, titleLabelX, titleLabelY, Neon.CYAN, false);

        int sweep = (int) (BODY_HEIGHT * (0.5F - 0.5F * Mth.cos(seconds * 1.6F)));
        g.fillGradient(BODY_X, BODY_Y + Math.max(0, sweep - 18), BODY_X + BODY_WIDTH, BODY_Y + sweep, 0x0018F0E0, 0x5018F0E0);
        g.fill(BODY_X, BODY_Y + sweep, BODY_X + BODY_WIDTH, BODY_Y + sweep + 1, 0xC0C8FFFF);

        for (int i = 0; i < SLOTS.length; i++) {
            if (seconds < 0.25F + i * 0.16F) break; // slots appear one after another
            int y = 25 + i * 27, px = (int) SLOTS[i][1], py = (int) SLOTS[i][2], mid = y + 12;
            boolean blink = ClientConfig.REDUCE_FLASHING.get() || (int) (seconds * 2 + i) % 2 == 0;
            g.fill(px - 1, py - 1, px + 2, py + 2, blink ? Neon.MAGENTA : 0xFF7A2048);
            g.fill(px + 2, py, 99, py + 1, 0x80FF2E88);
            g.fill(98, Math.min(py, mid), 99, Math.max(py, mid) + 1, 0x80FF2E88);
            g.fill(99, mid, 104, mid + 1, 0x80FF2E88);
            Neon.label(g, Component.translatable("gui.chromeneon.chair.slot." + SLOTS[i][0]).getString(), 130, y + 3, 94, Neon.TEXT);
            Neon.label(g, Component.translatable("gui.chromeneon.chair.empty").getString(), 130, y + 14, 94, Neon.DIM);
        }

        var player = minecraft.player;
        if (player == null) return;
        vital(g, 0, "health", Mth.ceil(player.getHealth()) + "/" + Mth.ceil(player.getMaxHealth()), player.getHealth() / player.getMaxHealth(), Neon.RED);
        vital(g, 1, "food", player.getFoodData().getFoodLevel() + "/20", player.getFoodData().getFoodLevel() / 20F, Neon.YELLOW);
        vital(g, 2, "armour", player.getArmorValue() + "/20", player.getArmorValue() / 20F, Neon.CYAN);
    }

    private void vital(GuiGraphicsExtractor g, int row, String key, String value, float full, int colour) {
        int y = 139 + row * 14;
        Neon.label(g, Component.translatable("gui.chromeneon.chair." + key).getString(), 107, y, 44, Neon.DIM);
        g.fill(150, y + 1, 190, y + 7, Neon.DARK);
        g.fill(151, y + 2, 151 + (int) (38 * Math.clamp(full, 0, 1)), y + 6, colour);
        g.text(font, value, 226 - font.width(value), y, Neon.TEXT, false);
    }
}
