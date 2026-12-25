package com.chromeneon.client;

import com.chromeneon.client.screen.Neon;
import com.chromeneon.client.screen.Shape;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.cyberware.Stats;
import com.chromeneon.entity.ScanPulse;
import com.chromeneon.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The look of your own scan on screen: corner brackets, a line of light, a short glitch and sounds as the wave finds enemies. */
public final class ScanHud {
    private static final int CYAN = 0x2EE6DA, ENEMY = 0xFF4458, MOST_TAGS = 12;
    private static ScanPulse pulse;

    private ScanHud() {}

    static void start(ScanPulse started) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || started.ownerId() != mc.player.getId()) return;
        pulse = started;
        int count = started.targets.size();
        mc.player.sendOverlayMessage(Neon.styled(Neon.Type.TITLE, count == 0 ? Component.translatable("hud.chromeneon.scan.clear").withColor(CYAN) : Component.translatable("hud.chromeneon.scan.found", count).withColor(0xFF7080)));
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
        if (age < 0 || mc.player == null) return;
        tags(g, mc, partial, age);
        if (!ClientConfig.SCREEN_EFFECTS.get()) return;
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
        float in = 10 + (1 - open) * 40, size = 26;
        for (int i = 0; i < 4; i++) { // the lower ones stay above the hotbar and the implant readout
            float x = i == 0 || i == 3 ? in + size / 2 : w - in - size / 2, y = i < 2 ? in + size / 2 : h - in - 42 - size / 2;
            Neon.turned(g, Shape.BRACKET, x, y, size, size, i * Mth.HALF_PI, argb(CYAN, alpha * 0.9F));
            Neon.shape(g, Shape.DOT, x - 1.5F, y - 1.5F, 3, 3, argb(CYAN, alpha * 0.5F));
        }
        float glow = alpha * Math.clamp(1 - (age - ScanPulse.CHARGE) / 26, 0, 1) * 0.28F;
        g.fillGradient(0, 0, w, h / 5, argb(CYAN, glow), argb(CYAN, 0));
        g.fillGradient(0, h - h / 5, w, h, argb(CYAN, 0), argb(CYAN, glow));
        float sweep = (age - ScanPulse.CHARGE) / ScanPulse.TRAVEL;
        if (sweep > 0 && sweep < 1) {
            float y = h * sweep;
            Neon.fadeUp(g, 0, y - 34, w, 34, argb(CYAN, 0.20F * alpha));
            Neon.box(g, 0, y, w, 0.75F, argb(0xC8FFFF, 0.8F * alpha));
        }
    }

    /** A name plate for each enemy found: name, distance and (from tier 3) health, joined to the enemy by a thin line. Shows through walls, like the outline. */
    private static void tags(GuiGraphicsExtractor g, Minecraft mc, float partial, float age) {
        var camera = mc.gameRenderer.mainCamera();
        Vec3 eye = camera.position();
        boolean health = pulse.tier().number() >= Stats.HEALTH_TIER;
        int w = g.guiWidth(), h = g.guiHeight(), count = 0;
        List<float[]> taken = new ArrayList<>();
        for (var target : pulse.targets) {
            float since = age - pulse.arrival(target.distance()), fade = Math.min(ease(since / 6), Math.clamp((pulse.life() - age) / 10, 0, 1));
            if (since < 0 || fade < 0.03F || !target.mob().isAlive()) continue;
            Vec3 head = target.mob().getPosition(partial).add(0, target.mob().getBbHeight() + 0.25, 0);
            Vec3 at = mc.gameRenderer.projectPointToScreen(head);
            if (at.z > 1 || at.z < -1 || Math.abs(at.x) > 1.1 || Math.abs(at.y) > 1.1) continue; // behind you or out of sight
            if (++count > MOST_TAGS) break;
            String name = target.mob().getDisplayName().getString(), away = Math.round(head.distanceTo(eye)) + " m";
            int nameWide = Neon.width(Neon.Type.BODY, name), awayWide = Neon.width(Neon.Type.SMALL, away);
            float wide = nameWide + awayWide + 13, tall = health ? 15.5F : 12.5F, px = (float) (at.x + 1) / 2 * w, py = (float) (1 - at.y) / 2 * h;
            float x = Math.clamp(px - wide / 2, 2, Math.max(2, w - wide - 2)), y = Math.max(2, py - 9 - tall - (1 - ease(since / 6)) * 6);
            for (float[] other : taken) if (Math.abs(other[0] - x) < (other[2] + wide) / 2 + 2 && Math.abs(other[1] - y) < tall + 1) y = Math.max(2, other[1] - tall - 2); // plates never cover each other
            taken.add(new float[] {x, y, wide});
            Neon.line(g, px, y + tall, px, py, 0.75F, argb(ENEMY, 0.8F * fade));
            Neon.shape(g, Shape.DOT, px - 1.25F, py - 1.25F, 2.5F, 2.5F, argb(ENEMY, fade));
            Neon.frame(g, Neon.Frame.CHIP, x, y, wide, tall, argb(0x0D0810, 0.86F * fade), argb(ENEMY, 0.75F * fade), argb(ENEMY, 0.18F * fade));
            Neon.text(g, Neon.Type.BODY, name, x + 5, y + 2.5F, argb(0xFFF0F2, fade));
            Neon.text(g, Neon.Type.SMALL, away, x + wide - 5 - awayWide, y + 3, argb(CYAN, fade));
            if (!health) continue;
            float left = Math.clamp(target.mob().getHealth() / target.mob().getMaxHealth(), 0, 1);
            Neon.box(g, x + 5, y + tall - 3.25F, wide - 7, 1.25F, argb(0x4A1420, fade));
            Neon.box(g, x + 5, y + tall - 3.25F, (wide - 7) * left, 1.25F, argb(ENEMY, fade));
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
