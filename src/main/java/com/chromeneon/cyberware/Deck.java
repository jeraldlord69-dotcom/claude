package com.chromeneon.cyberware;

import com.chromeneon.mob.Fixer;
import com.chromeneon.mob.SecurityDrone;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.SmartAim;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;

/** Runs the hacks of a Cyberdeck, and keeps them going on whoever they were used on. Server only, apart from the aiming. */
public final class Deck {
    private static final float CONE = 7; // degrees around your crosshair

    /** A hack at work on someone. */
    private static final class Running {
        final ServerPlayer by;
        final LivingEntity on;
        final Hack hack;
        final float power;
        int left, jumps;

        Running(ServerPlayer by, LivingEntity on, Hack hack, float power, int left, int jumps) {
            this.by = by;
            this.on = on;
            this.hack = hack;
            this.power = power;
            this.left = left;
            this.jumps = jumps;
        }
    }
    private static final List<Running> RUNNING = new ArrayList<>();

    private Deck() {}

    /** Who a hack would hit. Your screen and the server use the same rule. */
    public static LivingEntity target(Player player, Tier deck) {
        LivingEntity found = SmartAim.find(player, player.getYRot(), player.getXRot(), Stats.deckReach(deck), CONE);
        return found instanceof Fixer ? null : found;
    }

    /** Says whether it did anything. */
    static boolean hack(ServerPlayer player, Cyberware body) {
        Tier deck = body.tier(ImplantType.CYBERDECK);
        if (deck == null || body.psychosis) return false;
        Hack hack = Hack.of(body.hack, deck);
        LivingEntity target = target(player, deck);
        if (target == null || body.ram < hack.ram) {
            Cyberware.play(player, ModSounds.HACK_FAIL.get(), 0.6F);
            player.sendOverlayMessage(Component.translatable(target == null ? "hud.chromeneon.hack.nobody" : "hud.chromeneon.hack.ram", hack.title()).withColor(0xFF4D5E));
            return false;
        }
        body.ram -= hack.ram;
        if (body.has(ImplantType.CYBERDECK, Augment.HOT_WIRE)) Cyberware.pay(player, Augment.HOT_PRICE);
        float power = Stats.deckPower(deck);
        ServerLevel level = player.level();
        Cyberware.play(player, ModSounds.HACK.get(), 0.8F);
        line(level, player.getEyePosition().add(0, -0.3, 0), SmartAim.middle(target));
        switch (hack) {
            case OVERHEAT -> start(player, target, hack, power, 100, 0);
            case SHORT_CIRCUIT -> {
                boolean machine = target instanceof SecurityDrone;
                hurt(player, target, 6 * power * (machine ? 2 : 1));
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 4, false, false, false), player);
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1, false, false, false), player);
                puff(level, target, ParticleTypes.ELECTRIC_SPARK, 26, 0.5);
            }
            case REBOOT_OPTICS -> {
                int time = Math.round(100 * power);
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, time, 0, false, false, false), player);
                start(player, target, hack, power, time, 0);
                puff(level, target, ParticleTypes.GLOW_SQUID_INK, 14, 0.05);
            }
            case CONTAGION -> start(player, target, hack, power, 100, 2 + Math.round(power));
            case CYBERPSYCHOSIS -> {
                start(player, target, hack, power, 240, 0);
                puff(level, target, ParticleTypes.CRIMSON_SPORE, 30, 0.1);
            }
        }
        body.quiet.reveal(player);
        com.chromeneon.mob.Jobs.did(player, com.chromeneon.mob.Job.Kind.HACKS, 1);
        return true;
    }

    private static void start(ServerPlayer by, LivingEntity on, Hack hack, float power, int time, int jumps) {
        RUNNING.removeIf(r -> r.on == on && r.hack == hack);
        RUNNING.add(new Running(by, on, hack, power, time, jumps));
    }

    private static void hurt(ServerPlayer by, LivingEntity on, float amount) {
        on.damageCooldownTime = 0; // a hack doesn't get in the way of your other hits
        on.hurtServer(by.level(), new DamageSource(by.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.LIGHTNING_BOLT), by), amount);
        on.damageCooldownTime = 0;
    }

    private static void puff(ServerLevel level, LivingEntity at, ParticleOptions what, int count, double speed) {
        level.sendParticles(what, at.getX(), at.getY(0.55), at.getZ(), count, at.getBbWidth() * 0.35, at.getBbHeight() * 0.25, at.getBbWidth() * 0.35, speed);
    }

    private static void line(ServerLevel level, Vec3 from, Vec3 to) {
        int steps = (int) Math.min(40, from.distanceTo(to) * 2);
        for (int i = 2; i < steps; i++) {
            Vec3 at = from.lerp(to, i / (double) steps);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 1, 0.02, 0.02, 0.02, 0);
        }
    }

    /** Whether this one can't see anyone right now. */
    public static boolean blinded(LivingEntity mob) {
        for (Running r : RUNNING) if (r.on == mob && r.hack == Hack.REBOOT_OPTICS) return true;
        return false;
    }

    /** Whether this one attacks its own side right now. */
    public static boolean turned(LivingEntity mob) {
        for (Running r : RUNNING) if (r.on == mob && r.hack == Hack.CYBERPSYCHOSIS) return true;
        return false;
    }

    private static void tick(Running r) {
        r.left--;
        ServerLevel level = r.by.level();
        switch (r.hack) {
            case OVERHEAT -> {
                r.on.igniteForTicks(10);
                if (r.left % 20 == 10) hurt(r.by, r.on, 1.4F * r.power);
                if (r.left % 4 == 0) puff(level, r.on, ParticleTypes.SMALL_FLAME, 3, 0.02);
            }
            case REBOOT_OPTICS -> {
                if (r.on instanceof Mob mob && mob.getTarget() != null) mob.setTarget(null);
                if (r.left % 5 == 0) puff(level, r.on, ParticleTypes.GLOW, 2, 0.02);
            }
            case CONTAGION -> {
                if (r.left % 20 == 10) hurt(r.by, r.on, 1.2F * r.power);
                if (r.left % 5 == 0) puff(level, r.on, ParticleTypes.ITEM_SLIME, 3, 0.02);
                if (r.left != 80 || r.jumps <= 0) return;
                for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, r.on.getBoundingBox().inflate(6))) {
                    if (near == r.on || r.jumps <= 0 || !Quiet.mayHurt(r.by, near) || !SmartAim.isEnemy(near) || RUNNING.stream().anyMatch(o -> o.on == near && o.hack == Hack.CONTAGION)) continue;
                    line(level, SmartAim.middle(r.on), SmartAim.middle(near));
                    RUNNING.add(new Running(r.by, near, Hack.CONTAGION, r.power, 100, --r.jumps));
                }
            }
            case CYBERPSYCHOSIS -> {
                if (r.left % 6 == 0) puff(level, r.on, ParticleTypes.CRIMSON_SPORE, 2, 0.02);
                if (r.left % 10 != 0 || !(r.on instanceof Mob mob)) return;
                LivingEntity prey = null;
                for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(14))) {
                    if (near != mob && near instanceof Mob && SmartAim.isEnemy(near) && near.isAlive() && (prey == null || mob.distanceToSqr(near) < mob.distanceToSqr(prey))) prey = near;
                }
                mob.setTarget(prey);
                if (prey instanceof Mob other && other.getTarget() == null) other.setTarget(mob);
            }
            default -> {}
        }
    }

    static void listen() {
        TickEvent.ServerTickEvent.Post.BUS.addListener((TickEvent.ServerTickEvent.Post event) -> {
            if (RUNNING.isEmpty()) return;
            for (Running r : List.copyOf(RUNNING)) {
                if (r.left <= 0 || !r.on.isAlive() || r.on.isRemoved() || r.by.isRemoved() || r.by.level() != r.on.level()) RUNNING.remove(r);
                else tick(r);
            }
        });
    }
}
