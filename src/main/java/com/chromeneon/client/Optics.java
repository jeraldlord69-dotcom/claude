package com.chromeneon.client;

import com.chromeneon.cyberware.Cyberware;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;

/** Kiroshi Optics always outline the enemies around you, also behind walls. Only you see it, and it costs nothing. */
public final class Optics {
    private static final int RED = 0xFFFF2440, BRIGHT = 0xFFFF4C60; // the brighter one makes up for the darker picture while time is slowed
    private static int colour = RED;
    private static float range; // 0 without the implant

    private Optics() {}

    static void tick() {
        range = Minecraft.getInstance().player == null ? 0 : Cyberware.shown.outlines();
        colour = ScreenEffects.isSlowed() ? BRIGHT : RED;
    }

    /** The outline colour for this mob, or 0 for none. Runs for every mob in view, so the cheap checks come first. */
    public static int outline(Entity entity) {
        int hacked = HackMarks.outline(entity);
        if (hacked != 0) return hacked;
        if (range == 0 || !(entity instanceof Enemy)) return 0;
        var player = Minecraft.getInstance().player;
        if (player == null || player.distanceToSqr(entity) > range * range) return 0;
        return entity instanceof LivingEntity mob && mob.isAlive() && !mob.isInvisibleTo(player) ? colour : 0;
    }
}
