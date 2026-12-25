package com.chromeneon.client;

import com.chromeneon.client.screen.Neon;
import com.chromeneon.client.screen.Neon.Type;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.network.DamageCounter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;

/** The damage counter next to whoever you hit: every hit pops up, and the number beside it adds them all together. */
public final class DamageHud {
    private static final int WHITE = 0xFFF4F8FF, STRONG = 0xFFFFD94A, LAST = 0xFFFF4D5E;
    private static final long STAYS = 2600, RISES = 750, TOGETHER = 90; // in milliseconds
    private static final int MOST = 12;

    private static final class Hit {
        float amount;
        int kind;
        final long at;

        Hit(float amount, int kind, long at) {
            this.amount = amount;
            this.kind = kind;
            this.at = at;
        }
    }

    private static final class Counter {
        final List<Hit> hits = new ArrayList<>();
        Vec3 feet = Vec3.ZERO;
        float tall = 1.8F, wide = 0.6F, total, shown;
        int count, kind;
        long last;
    }

    private static final Map<Integer, Counter> COUNTERS = new LinkedHashMap<>();
    private static long drawnAt;

    private DamageHud() {}

    /** News from the server: one of your hits did this much. */
    public static void receive(int target, float amount, int kind) {
        var level = Minecraft.getInstance().level;
        if (level == null || !ClientConfig.DAMAGE_COUNTER.get()) return;
        var mob = level.getEntity(target);
        long now = Util.getMillis();
        Counter counter = COUNTERS.get(target);
        if (counter == null) {
            if (mob == null) return;
            if (COUNTERS.size() >= MOST) COUNTERS.remove(COUNTERS.keySet().iterator().next());
            COUNTERS.put(target, counter = new Counter());
        }
        if (mob != null) follow(counter, mob.position(), mob.getBbWidth(), mob.getBbHeight());
        counter.total += amount;
        counter.kind = kind;
        Hit newest = counter.hits.isEmpty() ? null : counter.hits.getLast();
        if (newest != null && now - newest.at < TOGETHER) { // all pellets of one shot count as one hit
            newest.amount += amount;
            newest.kind = Math.max(newest.kind, kind);
        } else {
            counter.hits.add(new Hit(amount, kind, now));
            counter.count++;
        }
        counter.last = now;
    }

    private static void follow(Counter counter, Vec3 feet, float wide, float tall) {
        counter.feet = feet;
        counter.wide = wide;
        counter.tall = tall;
    }

    static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
        if (COUNTERS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        long now = Util.getMillis();
        float step = Math.min(200, now - drawnAt) / 1000F, partial = delta.getGameTimeDeltaPartialTick(false);
        drawnAt = now;
        if (mc.level == null || mc.player == null) {
            COUNTERS.clear();
            return;
        }
        COUNTERS.values().removeIf(counter -> now - counter.last > STAYS);
        COUNTERS.forEach((id, counter) -> {
            var mob = mc.level.getEntity(id);
            if (mob != null) follow(counter, mob.getPosition(partial), mob.getBbWidth(), mob.getBbHeight());
            counter.hits.removeIf(hit -> now - hit.at > RISES);
            counter.shown = counter.count < 2 ? counter.total : Neon.ease(counter.shown, counter.total, 16, step);
            if (Math.abs(counter.shown - counter.total) < 0.06F) counter.shown = counter.total;
            draw(g, mc, counter, now);
        });
    }

    private static void draw(GuiGraphicsExtractor g, Minecraft mc, Counter counter, long now) {
        var camera = mc.gameRenderer.mainCamera();
        Vec3 middle = counter.feet.add(0, counter.tall * 0.72, 0);
        // Beside the mob from where you stand, whatever way it faces
        Vec3 away = middle.subtract(camera.position()), side = new Vec3(-away.z, 0, away.x);
        double far = away.length();
        if (far < 0.3 || side.lengthSqr() < 1.0E-6) return;
        Vec3 at = mc.gameRenderer.projectPointToScreen(middle.add(side.normalize().scale(counter.wide * 0.5 + 0.12)));
        if (at.z > 1 || at.z < -1 || Math.abs(at.x) > 1.05 || Math.abs(at.y) > 1.05) return;
        float x = (float) (at.x + 1) / 2 * g.guiWidth() + 3, y = (float) (1 - at.y) / 2 * g.guiHeight();
        long since = now - counter.last;
        boolean calm = ClientConfig.calm();
        float fade = Math.clamp((STAYS - since) / 500F, 0, 1), pop = calm ? 0 : Math.max(0, 1 - since / 130F), size = (float) Math.clamp(1.15 - far * 0.014, 0.7, 1.1) * (1 + 0.35F * pop);
        int colour = counter.kind == DamageCounter.LAST ? LAST : counter.kind == DamageCounter.STRONG && since < 700 ? STRONG : WHITE;
        String total = number(counter.shown);
        // Never off the edge of the screen, or under it
        x = Math.min(x, g.guiWidth() - Neon.width(Type.HUGE, total) * size - 4);
        y = Math.clamp(y, 24, g.guiHeight() - 60);
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size);
        Neon.light(g, Neon.width(Type.HUGE, total) / 2F, 1, 15, Neon.fade(colour == WHITE ? 0xFF060910 : colour, (colour == WHITE ? 0.45F : 0.35F) * fade));
        Neon.shadowed(g, Type.HUGE, Component.literal(total), 0, -8, Neon.fade(colour, fade));
        g.pose().popMatrix();
        if (counter.count < 2) return;
        // The last few hits float up from the total
        for (Hit hit : counter.hits) {
            float t = (now - hit.at) / (float) RISES, rise = 1 - (1 - t) * (1 - t);
            int tint = hit.kind == DamageCounter.LAST ? LAST : hit.kind == DamageCounter.STRONG ? STRONG : 0xFFB8C8E0;
            Neon.shadowed(g, Type.TITLE, Component.literal("+" + number(hit.amount)), x + 1, y - 14 * size - 8 - rise * 16, Neon.fade(tint, Math.min(1, (1 - t) * 2.5F)));
        }
    }

    /** One figure after the point, unless it is a whole number or a big one. */
    private static String number(float value) {
        float rounded = Math.round(value * 10) / 10F;
        return rounded >= 100 || rounded == (int) rounded ? String.valueOf(Math.round(rounded)) : String.valueOf(rounded);
    }
}
