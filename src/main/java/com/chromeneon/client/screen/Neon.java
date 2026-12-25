package com.chromeneon.client.screen;

import com.chromeneon.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;

/** The shared look of the mod's screens: colours, and a button drawn in that style. */
public final class Neon {
    public static final int CYAN = 0xFF18F0E0, MAGENTA = 0xFFFF2E88, YELLOW = 0xFFF8EE2A, RED = 0xFFFF4058,
            TEXT = 0xFFE4F2FF, DIM = 0xFF7C8AA8, DARK = 0xFF0A0E18, PANEL = 0xFF121828;

    private Neon() {}

    /** Text cut short with dots if it doesn't fit. */
    static void label(GuiGraphicsExtractor g, String text, int x, int y, int width, int colour) {
        var font = Minecraft.getInstance().font;
        float squeeze = squeeze(text, width);
        int room = (int) (width / squeeze);
        if (font.width(text) > room) text = font.plainSubstrByWidth(text, room - font.width("..")) + "..";
        g.pose().pushMatrix();
        g.pose().translate(x, y + (1 - squeeze) * 4);
        g.pose().scale(squeeze);
        g.text(font, text, 0, 0, colour, false);
        g.pose().popMatrix();
    }

    /** Long names are drawn a little smaller before they are cut. */
    private static float squeeze(String text, int width) {
        return Math.max(0.75F, Math.min(1, width / (float) Math.max(1, Minecraft.getInstance().font.width(text))));
    }

    /** How wide a label turns out, for lining it up on the right. */
    static int labelWidth(String text, int width) {
        return Math.min(width, Math.round(Minecraft.getInstance().font.width(text) * squeeze(text, width)));
    }

    abstract static class Button extends AbstractButton {
        Button(int x, int y, int width, int height, Component message) {
            super(x, y, width, height, message);
        }

        abstract void pressed();

        @Override public void onPress(InputWithModifiers input) { pressed(); }
        @Override protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }

        @Override
        public void playDownSound(SoundManager sounds) {
            sounds.play(SimpleSoundInstance.forUI(ModSounds.UI_CLICK.getHolder().orElseThrow(), 1, 0.4F));
        }
    }
}
