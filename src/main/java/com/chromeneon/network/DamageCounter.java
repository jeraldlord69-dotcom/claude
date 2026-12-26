package com.chromeneon.network;

import com.chromeneon.ChromeNeon;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;

/** Tells players how much every hit of theirs really did, after armour and everything else. */
public final class DamageCounter {
    /** What kind of hit it was. */
    public static final int NORMAL = 0, STRONG = 1, LAST = 2;
    private static final ResourceKey<DamageType> BLEEDING = ResourceKey.create(Registries.DAMAGE_TYPE, ChromeNeon.id("bleeding"));

    /** The hit that is being worked out right now is a headshot or a critical hit. */
    public static boolean strong;
    private static ServerPlayer critical;
    private static int criticalAt;

    public static void listen() {
        CriticalHitEvent.BUS.addListener((CriticalHitEvent event) -> {
            if (!event.isVanillaCritical() || !(event.getEntity() instanceof ServerPlayer player)) return;
            critical = player;
            criticalAt = player.tickCount;
        });
    }

    private static LivingEntity luckyHit;

    /** A Limbic System made this hit count for more. */
    public static void lucky(ServerPlayer player, LivingEntity victim) { luckyHit = victim; }

    public static void count(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        Entity by = event.getSource().getEntity();
        // Bleeding has no attacker of its own, so it counts for whoever hurt this mob last
        if (by == null && event.getSource().is(BLEEDING)) by = victim.getLastHurtByPlayer();
        if (!(by instanceof ServerPlayer player) || by == victim) return;
        boolean crit = strong || luckyHit == victim || critical == player && criticalAt == player.tickCount && event.getSource().getDirectEntity() == player;
        luckyHit = null;
        Network.damage(player, victim, event.getAmount(), event.getAmount() >= victim.getHealth() ? LAST : crit ? STRONG : NORMAL);
    }

    private DamageCounter() {}
}
