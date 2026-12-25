package com.chromeneon.client.screen;

import com.chromeneon.ChromeNeon;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.registry.ModSounds;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/**
 * The shared look of the mod's screens: colours, lettering, and smooth shapes from the interface sheet.
 * Shapes on the sheet are white, so each one can be drawn in any colour. All colours are 0xAARRGGBB.
 */
public final class Neon {
    public static final int CYAN = 0xFF2EE6DA, MAGENTA = 0xFFFF3D8B, YELLOW = 0xFFFCE83A, RED = 0xFFFF4D5E, GREEN = 0xFF63E88A,
            TEXT = 0xFFEAF3FC, DIM = 0xFF8593AC, FAINT = 0xFF46526A, GLASS = 0xF20B0F19, WELL = 0xFF141B2A;
    private static final Identifier SHEET = ChromeNeon.id("textures/gui/ui.png"), DIAL = ChromeNeon.id("textures/gui/cyberware_ring.png"), STYLE = ChromeNeon.id("neon");

    /** A box in three layers: its inside, its thin edge, and the soft light around it. */
    public enum Frame {
        /** Large, with two cut corners. */ PANEL(Shape.PANEL, Shape.PANEL_EDGE, Shape.PANEL_GLOW),
        /** Small, with two cut corners. */ CHIP(Shape.CHIP, Shape.CHIP_EDGE, Shape.CHIP_GLOW),
        /** Plain, for items. */ SLOT(Shape.SLOT, Shape.SLOT_EDGE, Shape.SLOT_GLOW);

        final Shape fill, edge, glow;

        Frame(Shape fill, Shape edge, Shape glow) {
            this.fill = fill;
            this.edge = edge;
            this.glow = glow;
        }
    }

    /** The sizes of lettering. Each has its own set of letters for every interface scale, so it is always sharp. */
    public enum Type {
        SMALL, BODY, TITLE, BIG, HUGE;

        private final FontDescription[] sizes = new FontDescription[9];

        private FontDescription font() {
            int scale = Math.clamp(Minecraft.getInstance().getWindow().getGuiScale(), 1, 8);
            if (sizes[scale] == null) sizes[scale] = new FontDescription.Resource(ChromeNeon.id("ui_" + name().toLowerCase(java.util.Locale.ROOT) + "_" + scale));
            return sizes[scale];
        }
    }

    private Neon() {}

    // ---- Shapes ----

    public static int fade(int colour, float alpha) {
        return Math.clamp((int) ((colour >>> 24) * alpha), 0, 255) << 24 | colour & 0xFFFFFF;
    }

    public static int mix(int from, int to, float t) {
        return (int) Mth.lerp(t, from >>> 24, to >>> 24) << 24 | (int) Mth.lerp(t, from >> 16 & 255, to >> 16 & 255) << 16 | (int) Mth.lerp(t, from >> 8 & 255, to >> 8 & 255) << 8 | (int) Mth.lerp(t, from & 255, to & 255);
    }

    private static void part(GuiGraphicsExtractor g, float u, float v, float uw, float vh, float x, float y, float w, float h, int colour) {
        if (w <= 0 || h <= 0 || colour >>> 24 < 2) return;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(w / 16, h / 16);
        g.blit(GuiPipeline.TEXTURED, SHEET, 0, 0, u, v, 16, 16, Math.round(uw), Math.round(vh), Shape.SHEET, Shape.SHEET, colour);
        g.pose().popMatrix();
    }

    /** One shape, stretched to fit. */
    public static void shape(GuiGraphicsExtractor g, Shape s, float x, float y, float w, float h, int colour) {
        part(g, s.u, s.v, s.w, s.h, x, y, w, h, colour);
    }

    /** One shape turned around its middle, in radians. */
    public static void turned(GuiGraphicsExtractor g, Shape s, float middleX, float middleY, float w, float h, float angle, int colour) {
        g.pose().pushMatrix();
        g.pose().translate(middleX, middleY);
        g.pose().rotate(angle);
        shape(g, s, -w / 2, -h / 2, w, h, colour);
        g.pose().popMatrix();
    }

    /** A shape whose corners keep their size while the rest stretches. */
    private static void stretched(GuiGraphicsExtractor g, Shape s, float x, float y, float w, float h, int colour) {
        float edge = s.edge * Shape.DETAIL, corner = Math.min(s.edge, Math.min(w, h) / 2);
        float[] us = {s.u, s.u + edge, s.u + s.w - edge}, uw = {edge, s.w - 2 * edge, edge}, vs = {s.v, s.v + edge, s.v + s.h - edge}, vh = {edge, s.h - 2 * edge, edge};
        float[] xs = {x, x + corner, x + w - corner}, ws = {corner, w - 2 * corner, corner}, ys = {y, y + corner, y + h - corner}, hs = {corner, h - 2 * corner, corner};
        for (int row = 0; row < 3; row++) for (int col = 0; col < 3; col++) part(g, us[col], vs[row], uw[col], vh[row], xs[col], ys[row], ws[col], hs[row], colour);
    }

    /** Any layer can be left out with a colour of 0. */
    public static void frame(GuiGraphicsExtractor g, Frame frame, float x, float y, float w, float h, int fill, int edge, int glow) {
        if (glow >>> 24 > 1) stretched(g, frame.glow, x - 12, y - 12, w + 24, h + 24, glow);
        if (fill >>> 24 > 1) stretched(g, frame.fill, x, y, w, h, fill);
        if (edge >>> 24 > 1) stretched(g, frame.edge, x, y, w, h, edge);
    }

    /** A plain box that may start and end between two interface pixels. */
    public static void box(GuiGraphicsExtractor g, float x, float y, float w, float h, int colour) {
        part(g, Shape.SOLID.u + 4, Shape.SOLID.v + 4, 8, 8, x, y, w, h, colour);
    }

    /** Colour that fades out to the right, or to the left. */
    public static void fadeRight(GuiGraphicsExtractor g, float x, float y, float w, float h, int colour) {
        shape(g, Shape.FADE, x, y, w, h, colour);
    }

    public static void fadeLeft(GuiGraphicsExtractor g, float x, float y, float w, float h, int colour) {
        turned(g, Shape.FADE, x + w / 2, y + h / 2, w, h, Mth.PI, colour);
    }

    /** Colour that fades out upwards. */
    public static void fadeUp(GuiGraphicsExtractor g, float x, float y, float w, float h, int colour) {
        turned(g, Shape.SHADE, x + w / 2, y + h / 2, w, h, Mth.PI, colour);
    }

    /** Soft round light. */
    public static void light(GuiGraphicsExtractor g, float x, float y, float radius, int colour) {
        shape(g, Shape.RADIAL, x - radius, y - radius, radius * 2, radius * 2, colour);
    }

    /** A thin measuring ring, slowly turning. */
    static void dial(GuiGraphicsExtractor g, float x, float y, float size, float angle, int colour) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().rotate(angle);
        g.pose().scale(size / 96);
        g.blit(GuiPipeline.TEXTURED, DIAL, -48, -48, 0, 0, 96, 96, 96, 96, colour);
        g.pose().popMatrix();
    }

    /** A straight line at any angle, smooth along its edges. */
    public static void line(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float width, int colour) {
        float dx = x1 - x0, dy = y1 - y0, length = Mth.sqrt(dx * dx + dy * dy);
        if (length < 0.01F) return;
        g.pose().pushMatrix();
        g.pose().translate(x0, y0);
        g.pose().rotate((float) Math.atan2(dy, dx));
        part(g, Shape.LINE.u + 8, Shape.LINE.v, 16, 16, 0, -width, length, width * 2, colour);
        g.pose().popMatrix();
    }

    // ---- Lettering ----

    /** The mod's own letters cover western languages. Anything else falls back to the game's font. */
    private static boolean covered(String text) {
        for (int i = 0; i < text.length(); i++) if (text.charAt(i) > 0xFF && "–—‘’“”…€™‹›•".indexOf(text.charAt(i)) < 0) return false;
        return true;
    }

    public static Component styled(Type type, Component text) {
        return covered(text.getString()) ? text.copy().withStyle(style -> style.withFont(type.font())) : text;
    }

    /** The game draws a heavy shadow behind descriptions, which only blurs letters this fine. */
    private static Component plain(Type type, Component text) { return styled(type, text).copy().withStyle(style -> style.withShadowColor(0)); }

    private static Component styled(Type type, String text) { return styled(type, Component.literal(text)); }
    private static Font font() { return Minecraft.getInstance().font; }

    public static int width(Type type, Component text) { return font().width(styled(type, text)); }
    public static int width(Type type, String text) { return font().width(styled(type, text)); }

    /** Letters start on a whole screen pixel, which keeps them crisp. */
    private static void place(GuiGraphicsExtractor g, FormattedCharSequence text, float x, float y, int colour, boolean shadow) {
        float scale = Minecraft.getInstance().getWindow().getGuiScale();
        g.pose().pushMatrix();
        g.pose().translate(Math.round(x * scale) / scale, Math.round(y * scale) / scale);
        if (shadow) {
            g.pose().translate(1 / scale, 1 / scale);
            g.text(font(), text, 0, 0, fade(0xFF000000, (colour >>> 24) / 300F), false);
            g.pose().translate(-1 / scale, -1 / scale);
        }
        g.text(font(), text, 0, 0, colour, false);
        g.pose().popMatrix();
    }

    public static void text(GuiGraphicsExtractor g, Type type, Component text, float x, float y, int colour) { place(g, styled(type, text).getVisualOrderText(), x, y, colour, false); }
    public static void text(GuiGraphicsExtractor g, Type type, String text, float x, float y, int colour) { text(g, type, Component.literal(text), x, y, colour); }
    /** With a thin dark shadow, for reading it over the world or a picture. */
    public static void shadowed(GuiGraphicsExtractor g, Type type, Component text, float x, float y, int colour) { place(g, styled(type, text).getVisualOrderText(), x, y, colour, true); }

    public static void centred(GuiGraphicsExtractor g, Type type, Component text, float middle, float y, int colour) { text(g, type, text, middle - width(type, text) / 2F, y, colour); }

    public static List<FormattedCharSequence> split(Type type, Component text, int width) { return font().split(styled(type, text), width); }
    public static void text(GuiGraphicsExtractor g, FormattedCharSequence line, float x, float y, int colour) { place(g, line, x, y, colour, false); }

    /** A name that has to fit: first in smaller letters, then cut short. Returns how wide it came out. */
    public static int fitted(GuiGraphicsExtractor g, Type type, String text, float x, float y, int room, int colour, boolean right) {
        if (width(type, text) > room && type != Type.SMALL) {
            type = Type.SMALL;
            y += 0.5F;
        }
        if (width(type, text) > room) {
            while (text.length() > 1 && width(type, text + "…") > room) text = text.substring(0, text.length() - 1).stripTrailing();
            text += "…";
        }
        int wide = width(type, text);
        text(g, type, text, right ? x - wide : x, y, colour);
        return wide;
    }

    /** A short note beside the mouse, in the mod's own box. */
    static void tip(GuiGraphicsExtractor g, Component... lines) {
        g.setComponentTooltipForNextFrame(font(), java.util.Arrays.stream(lines).map(line -> plain(Type.BODY, line)).toList(), g.mouseX(), g.mouseY(), STYLE);
    }

    /** Puts an item's description in the mod's lettering, with its name a little stronger. */
    public static void restyle(List<Component> description) {
        for (int i = 0; i < description.size(); i++) description.set(i, plain(i == 0 ? Type.TITLE : Type.BODY, description.get(i)));
    }

    // ---- Movement ----

    /** Moves a value towards its goal by the same feel at any frame rate. */
    public static float ease(float now, float goal, float speed, float seconds) {
        float next = now + (goal - now) * (1 - (float) Math.exp(-speed * seconds));
        return Math.abs(goal - next) < 0.002F ? goal : next;
    }

    public static float seconds() { return Util.getMillis() % 3600000 / 1000F; }

    /** A slow pulse between low and 1. Stands still when flashing is reduced. */
    public static float pulse(float low) {
        return ClientConfig.calm() ? (1 + low) / 2 : low + (1 - low) * (0.5F + 0.5F * Mth.sin(seconds() * 3.2F));
    }

    /** A button that eases its light in and out as you point at it. */
    abstract static class Button extends AbstractButton {
        private long drawn;
        /** How strongly it is lit, from 0 to 1. */
        protected float lit;

        Button(int x, int y, int width, int height, Component message) {
            super(x, y, width, height, message);
        }

        abstract void pressed();

        /** Call once for each frame. */
        protected void light(boolean on) {
            long now = Util.getMillis();
            lit = drawn == 0 ? 0 : ease(lit, on ? 1 : 0, 16, Math.min(0.1F, (now - drawn) / 1000F));
            drawn = now;
        }

        @Override public void onPress(InputWithModifiers input) { pressed(); }
        @Override protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }

        @Override
        public void playDownSound(SoundManager sounds) {
            sounds.play(SimpleSoundInstance.forUI(ModSounds.UI_CLICK.getHolder().orElseThrow(), 1, 0.4F));
        }
    }
}
