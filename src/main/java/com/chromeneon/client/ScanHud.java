package com.chromeneon.client;

import com.chromeneon.config.ClientConfig;
import com.chromeneon.entity.ScanPulse;
import com.chromeneon.registry.ModSounds;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** The look of your own scan on screen: corner brackets, a line of light, a short glitch and sounds as the wave finds enemies. */
public final class ScanHud {
    private static final int CYAN = 0x18F0E0;
    private static ScanPulse pulse;

    private ScanHud() {}

    static void start(ScanPulse started) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || started.ownerId() != mc.player.getId()) return;
        pulse = started;
        int count = started.targets.size();
        mc.player.sendOverlayMessage(count == 0 ? Component.translatable("hud.chromeneon.scan.clear").withColor(CYAN) : Component.translatable("hud.chromeneon.scan.found", count).withColor(0xFF5A70));
    }

    /** Plays a short blip as the wave reaches each hostile, or a soft tone if there were none. */
    static void tick(ScanPulse ticking) {
        Minecraft mc = Minecraft.getInstance();
        if (ticking != pulse || mc.player == null || mc.level == null) return;
        int blips = 0;
        for (var target : pulse.targets) {
            if (Mth.ceil(pulse.arrival(target.distance())) == pulse.tickCount && blips++ == 0) {
                mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(), ModSounds.DATASHARD_LOCK.get(),
                        SoundSource.PLAYERS, 0.6F, 0.9F + 0.3F * (1 - target.distance() / pulse.range()), false);
            }
        }
        if (pulse.targets.isEmpty() && pulse.tickCount == ScanPulse.CHARGE + ScanPulse.TRAVEL) {
            mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(), ModSounds.DATASHARD_CLEAR.get(),
                    SoundSource.PLAYERS, 0.5F, 1, false);
        }
    }

    private static float age(float partial) {
        return pulse == null || pulse.isRemoved() ? -1 : pulse.tickCount + partial;
    }

    /** A short zoom kick as the wave leaves. */
    static float zoom(float partial) {
        float t = age(partial) - ScanPulse.CHARGE;
        if (t < 0 || t > 9 || ClientConfig.calm() || !ClientConfig.SCREEN_EFFECTS.get()) return 0;
        return 6 * Mth.sin(Mth.PI * Mth.sqrt(t / 9));
    }

    static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        float partial = delta.getGameTimeDeltaPartialTick(false), age = age(partial);
        if (age < 0 || mc.player == null || !ClientConfig.SCREEN_EFFECTS.get()) return;
        boolean calm = ClientConfig.calm();
        float open = ease(age / 6), close = Math.clamp((pulse.life() - age) / 8, 0, 1), alpha = Math.min(open, close);
        if (alpha <= 0.02F) return;
        int w = g.guiWidth(), h = g.guiHeight();

        frame(g, w, h, open, alpha, age, calm);
        if (!calm && age >= ScanPulse.CHARGE && age < ScanPulse.CHARGE + 5) glitch(g, w, h, (int) age, 1 - (age - ScanPulse.CHARGE) / 5);
    }

    private static float ease(float t) {
        t = Math.clamp(t, 0, 1);
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    private static int argb(int rgb, float alpha) {
        return Math.clamp((int) (alpha * 255), 0, 255) << 24 | rgb;
    }

    /** Corner brackets, edge glow and one line sweeping down the screen. */
    private static void frame(GuiGraphicsExtractor g, int w, int h, float open, float alpha, float age, boolean calm) {
        int in = 8 + (int) ((1 - open) * 40), len = 26, c = argb(CYAN, alpha * 0.85F);
        for (int side = 0; side < 4; side++) {
            boolean right = (side & 1) == 1, low = side > 1;
            int x = right ? w - in : in, y = low ? h - in - 40 : in; // the lower ones stay above the hotbar and the implant readout
            g.fill(right ? x - len : x, low ? y - 2 : y, right ? x : x + len, low ? y : y + 2, c);
            g.fill(right ? x - 2 : x, low ? y - len : y, right ? x : x + 2, low ? y : y + len, c);
        }
        float glow = alpha * Math.clamp(1 - (age - ScanPulse.CHARGE) / 26, 0, 1) * 0.30F;
        g.fillGradient(0, 0, w, h / 5, argb(CYAN, glow), argb(CYAN, 0));
        g.fillGradient(0, h - h / 5, w, h, argb(CYAN, 0), argb(CYAN, glow));
        float sweep = (age - ScanPulse.CHARGE) / ScanPulse.TRAVEL;
        if (sweep > 0 && sweep < 1) {
            int y = (int) (h * sweep);
            g.fillGradient(0, y - 26, w, y, argb(CYAN, 0), argb(CYAN, 0.16F * alpha));
            g.fill(0, y, w, y + 1, argb(0xC8FFFF, 0.6F * alpha));
        }
    }

    /** A few torn strips of colour for a quarter of a second. Off when "reduce flashing" is on. */
    private static void glitch(GuiGraphicsExtractor g, int w, int h, int frame, float strength) {
        for (int i = 0; i < 9; i++) {
            float a = Mth.frac(Mth.sin(i * 12.9F + frame * 4.1F) * 43758.5F), b = Mth.frac(Mth.sin(i * 78.2F + frame * 9.7F) * 24634.6F);
            int y = (int) (a * h), x = (int) (b * w * 0.7F), len = (int) (w * (0.08F + 0.3F * Mth.frac(a * 17)));
            int tall = 1 + (int) (b * 4);
            g.fill(x, y, x + len, y + tall, argb(i % 2 == 0 ? 0xFF2E88 : CYAN, 0.38F * strength));
            g.fill(x + 6, y + tall, x + len + 6, y + tall + 1, argb(0xFFFFFF, 0.25F * strength));
        }
    }
}
