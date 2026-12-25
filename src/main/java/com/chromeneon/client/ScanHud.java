package com.chromeneon.client;

import com.chromeneon.ChromeNeon;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.cyberware.Stats;
import com.chromeneon.entity.ScanPulse;
import com.chromeneon.registry.ModSounds;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** The scanner readout: a radar and target list that appear on screen while your own scan is running. */
public final class ScanHud {
    private static final Identifier RADAR = ChromeNeon.id("textures/gui/radar.png");
    private static final int CYAN = 0x18F0E0, RED = 0xFF3050, YELLOW = 0xF8EE2A, DARK = 0x05080F;
    private static final int LIST_ROWS = 5;
    private static ScanPulse pulse;

    private ScanHud() {}

    static void start(ScanPulse started) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || started.ownerId() != mc.player.getId()) return;
        pulse = started;
        if (!ClientConfig.SCREEN_EFFECTS.get()) {
            int count = started.targets.size();
            mc.player.sendOverlayMessage(count == 0 ? Component.translatable("item.chromeneon.datashard.clear")
                    : Component.translatable("item.chromeneon.datashard.hostiles", count));
        }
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

        int cx = 52 - (int) ((1 - open) * 70), cy = 52; // top left, clear of the chat
        radar(g, mc, cx, cy, 34, age, partial, alpha);
        list(g, mc, cx - 34, cy + 42, age, alpha);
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

    /** The round radar. Up is the way you are looking. */
    private static void radar(GuiGraphicsExtractor g, Minecraft mc, int cx, int cy, int size, float age, float partial, float alpha) {
        g.blit(GuiPipeline.TEXTURED, RADAR, cx - size, cy - size, 0, 0, size * 2, size * 2, 128, 128, 128, 128, argb(0xFFFFFF, alpha));
        float reach = pulse.radius(age) / pulse.range();
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        for (int i = 0; i < 9; i++) { // sweeping hand with a fading tail
            g.pose().pushMatrix();
            g.pose().rotate(age * 0.22F - i * 0.07F);
            g.fill(0, -(int) (size * 0.9F), 1, 0, argb(CYAN, alpha * 0.55F * (1 - i / 9F)));
            g.pose().popMatrix();
        }
        g.pose().popMatrix();
        float yaw = mc.player.getViewYRot(partial) * Mth.DEG_TO_RAD, cos = Mth.cos(yaw), sin = Mth.sin(yaw);
        for (var target : pulse.targets) {
            if (target.distance() / pulse.range() > reach || !target.mob().isAlive()) continue;
            var to = target.mob().getPosition(partial).subtract(mc.player.getPosition(partial));
            float x = (float) -(to.x * cos + to.z * sin), y = (float) (to.x * sin - to.z * cos), far = Mth.sqrt(x * x + y * y);
            float k = size * 0.88F / Math.max(pulse.range(), far);
            int bx = cx + Math.round(x * k), by = cy + Math.round(y * k);
            float hit = age - pulse.arrival(target.distance()), ping = Math.clamp(hit / 8, 0, 1);
            int r = 2 + (int) (ping * 5);
            if (ping < 1) g.outline(bx - r, by - r, r * 2 + 1, r * 2 + 1, argb(RED, alpha * (1 - ping)));
            g.fill(bx - 1, by - 1, bx + 2, by + 2, argb(RED, alpha));
        }
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, argb(0xFFFFFF, alpha));
    }

    private static void list(GuiGraphicsExtractor g, Minecraft mc, int x, int y, float age, float alpha) {
        int found = 0;
        for (var t : pulse.targets) if (age >= pulse.arrival(t.distance())) found++;
        boolean done = age >= ScanPulse.CHARGE + ScanPulse.TRAVEL;
        Component title = found > 0 ? Component.translatable("hud.chromeneon.scan.hostiles", found)
                : Component.translatable(done ? "hud.chromeneon.scan.clear" : "hud.chromeneon.scan.running");
        int colour = found > 0 ? RED : done ? CYAN : YELLOW;
        int width = Math.max(96, mc.font.width(title) + 12);
        g.fill(x, y, x + width, y + 13, argb(DARK, alpha * 0.72F));
        g.fill(x, y, x + 2, y + 13, argb(colour, alpha));
        g.text(mc.font, title, x + 7, y + 3, argb(colour, alpha), false);
        int row = 0;
        for (var t : pulse.targets) {
            float shown = Math.clamp((age - pulse.arrival(t.distance())) / 4, 0, 1);
            if (shown <= 0) continue;
            if (row == LIST_ROWS) {
                g.text(mc.font, Component.translatable("hud.chromeneon.scan.more", found - LIST_ROWS), x + 7, y + 17 + row * 12, argb(0xB8C4D8, alpha), false);
                break;
            }
            int top = y + 15 + row * 12, slide = (int) ((1 - ease(shown)) * 24);
            boolean dead = !t.mob().isAlive();
            String far = dead ? "--" : Math.round(t.mob().distanceTo(mc.player)) + "m";
            int nameWidth = width - 16 - mc.font.width(far);
            String name = mc.font.plainSubstrByWidth(t.mob().getType().getDescription().getString(), nameWidth);
            float a = alpha * shown * (dead ? 0.45F : 1);
            g.fill(x - slide, top, x + width - slide, top + 11, argb(DARK, a * 0.6F));
            g.text(mc.font, name, x + 7 - slide, top + 2, argb(0xE8F4FF, a), false);
            g.text(mc.font, far, x + width - 5 - mc.font.width(far) - slide, top + 2, argb(CYAN, a), false);
            if (pulse.tier().number() >= Stats.HEALTH_TIER) { // better eyes also read how much health is left
                float health = dead ? 0 : Math.clamp(t.mob().getHealth() / t.mob().getMaxHealth(), 0, 1);
                g.fill(x - slide, top + 11, x + (int) (width * health) - slide, top + 12, argb(RED, a));
            }
            row++;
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
