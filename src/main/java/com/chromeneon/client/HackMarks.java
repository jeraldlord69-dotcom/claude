package com.chromeneon.client;

import com.chromeneon.client.screen.Neon;
import com.chromeneon.client.screen.Shape;
import com.chromeneon.cyberware.Hack;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Shows which quickhacks work on whom: a coloured outline, and small signs above their head that run out. */
public final class HackMarks {
    private static final int SIZE = 12, MOST = 24, PING = 0xFF3FE0D4;

    private record Mark(int from, int until, boolean coming) {}
    private static final Map<Integer, EnumMap<Hack, Mark>> MARKS = new HashMap<>();
    private static final Map<Integer, Integer> PINGED = new HashMap<>();
    private static int now; // in ticks

    private HackMarks() {}

    /** News from the server. A time of 0 means it is over. */
    public static void receive(int target, int hack, int time) {
        if (hack < 0 || hack >= Hack.values().length) return;
        Hack which = Hack.values()[hack];
        if (time > 0) MARKS.computeIfAbsent(target, id -> new EnumMap<>(Hack.class)).put(which, new Mark(now, now + time, false));
        else if (time < 0) MARKS.computeIfAbsent(target, id -> new EnumMap<>(Hack.class)).put(which, new Mark(now, now - time, true));
        else if (MARKS.containsKey(target)) MARKS.get(target).remove(which);
    }

    public static void pinged(int[] who, int time) { for (int id : who) PINGED.put(id, now + time); }

    static void tick() {
        now++;
        if (Minecraft.getInstance().level == null) {
            MARKS.clear();
            PINGED.clear();
            return;
        }
        MARKS.values().removeIf(marks -> {
            marks.values().removeIf(mark -> mark.until <= now);
            return marks.isEmpty();
        });
        PINGED.values().removeIf(until -> until <= now);
    }

    /** What a quickhack would cost right now, as far as your own game can tell. */
    static int price(com.chromeneon.cyberware.Cyberware body, Hack hack, net.minecraft.world.entity.LivingEntity target) {
        var marks = target == null ? null : MARKS.get(target.getId());
        boolean affected = marks != null && marks.values().stream().anyMatch(mark -> !mark.coming);
        return body.skills.perk.price(hack, target, affected, target != null && PINGED.containsKey(target.getId()), 0, false);
    }

    /** The outline of someone who is hacked or was found by a Ping, or 0. */
    static int outline(Entity entity) {
        if (!MARKS.isEmpty()) {
            var marks = MARKS.get(entity.getId());
            if (marks != null && !entity.isInvisible() && entity != Minecraft.getInstance().player) {
                Hack best = null;
                for (var mark : marks.entrySet()) if (!mark.getValue().coming) best = mark.getKey(); // the strongest group comes last
                if (best != null) return best == Hack.BLACKWALL_GATEWAY ? 0xFFFF1030 : 0xFF000000 | best.group.colour;
            }
        }
        return !PINGED.isEmpty() && PINGED.containsKey(entity.getId()) ? PING : 0;
    }

    /** How much of a hack on yourself is left, from 0 to 1. */
    static float mine(Hack hack, float partial) {
        var player = Minecraft.getInstance().player;
        var marks = player == null ? null : MARKS.get(player.getId());
        var mark = marks == null ? null : marks.get(hack);
        return mark == null ? 0 : Math.clamp((mark.until - now - partial) / (mark.until - mark.from), 0, 1);
    }

    static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (MARKS.isEmpty() || mc.level == null || mc.player == null) return;
        float partial = delta.getGameTimeDeltaPartialTick(false);
        int drawn = 0;
        for (var entry : MARKS.entrySet()) {
            Entity mob = mc.level.getEntity(entry.getKey());
            if (mob == null || mob == mc.player || drawn >= MOST) continue;
            Vec3 head = mob.getPosition(partial).add(0, mob.getBbHeight() + 0.45, 0);
            double far = head.distanceTo(mc.gameRenderer.mainCamera().position());
            if (far > 40) continue;
            Vec3 at = mc.gameRenderer.projectPointToScreen(head);
            if (at.z > 1 || at.z < -1 || Math.abs(at.x) > 1.05 || Math.abs(at.y) > 1.05) continue;
            float size = (float) Math.clamp(1.25 - far * 0.022, 0.55, 1.15), x = (float) (at.x + 1) / 2 * g.guiWidth(), y = (float) (1 - at.y) / 2 * g.guiHeight();
            g.pose().pushMatrix();
            g.pose().translate(x, y);
            g.pose().scale(size);
            float left = -(entry.getValue().size() * (SIZE + 2) - 2) / 2F;
            for (var mark : entry.getValue().entrySet()) {
                int colour = 0xFF000000 | mark.getKey().group.colour;
                boolean coming = mark.getValue().coming;
                float full = Math.clamp((mark.getValue().until - now - partial) / (mark.getValue().until - mark.getValue().from), 0, 1), pop = Math.max(0, 1 - (now + partial - mark.getValue().from) / 5F);
                Neon.frame(g, Neon.Frame.CHIP, left, -SIZE, SIZE, SIZE, 0xD80B0F19, Neon.mix(colour, 0xFFFFFFFF, pop), Neon.fade(colour, 0.25F + 0.5F * pop));
                if (coming) { // it fills up from below until it is through
                    full = 1 - full;
                    Neon.box(g, left + 1, -1 - (SIZE - 2) * full, SIZE - 2, (SIZE - 2) * full, Neon.fade(colour, 0.35F));
                }
                Neon.shape(g, sign(mark.getKey()), left + 2, -SIZE + 2, SIZE - 4, SIZE - 4, coming ? Neon.fade(colour, 0.6F) : colour);
                Neon.box(g, left + 1, 1, (SIZE - 2) * full, 1, colour);
                left += SIZE + 2;
            }
            g.pose().popMatrix();
            drawn++;
        }
    }

    /** The little picture of a quickhack. */
    public static Shape sign(Hack hack) { return Shape.valueOf("HACK_" + hack.name()); }
}
