package com.chromeneon.cyberware;

import com.chromeneon.ChromeNeon;
import com.chromeneon.entity.Burst;
import com.chromeneon.registry.ModEffects;
import com.chromeneon.registry.ModSounds;
import java.util.Objects;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * Fighting with implanted arms. They only work with an empty main hand: the game's own attack does the hitting,
 * with better numbers, and this adds what comes after a hit. Runs on the server.
 */
public final class Combat {
    private static final Identifier ARMS = ChromeNeon.id("arms"), LEGS = ChromeNeon.id("legs");
    private static boolean spreading; // while a shockwave does its damage, so it can't start another one

    private final Cyberware body;
    private Object fitted; // which numbers the player has now
    private float strength; // how far the last attack had recharged, from 0 to 1
    private LivingEntity prey;
    private int leaping;

    Combat(Cyberware body) { this.body = body; }

    private record Fitted(Tier legs, Tier ankles, Tier gorilla, Tier mantis, Tier wire, ServerPlayer player) {}

    /** The tier of these arms if they can be used right now: fitted, with an empty hand, and for blades also out. */
    private Tier ready(ServerPlayer player, ImplantType type) {
        return !player.getMainHandItem().isEmpty() || type == ImplantType.MANTIS_BLADES && !body.bladesOut ? null : body.tier(type);
    }

    void tick(ServerPlayer player) {
        Tier legs = body.tier(ImplantType.REINFORCED_TENDONS), gorilla = ready(player, ImplantType.GORILLA_ARMS), mantis = ready(player, ImplantType.MANTIS_BLADES);
        Tier ankles = body.tier(ImplantType.FORTIFIED_ANKLES), wire = ready(player, ImplantType.MONOWIRE);
        Fitted now = new Fitted(legs, ankles, gorilla, mantis, wire, player);
        if (!Objects.equals(now, fitted)) {
            fitted = now;
            set(player, Attributes.SAFE_FALL_DISTANCE, LEGS, legs != null ? Stats.softLanding(legs) : ankles != null ? Stats.leapLanding(ankles) : 0);
            double damage = gorilla != null ? Stats.punchDamage(gorilla) : mantis != null ? Stats.bladeDamage(mantis) : wire != null ? Stats.wireDamage(wire) : 1;
            double speed = gorilla != null ? Stats.punchSpeed(gorilla) : mantis != null ? Stats.bladeSpeed(mantis) : wire != null ? Stats.wireSpeed(wire) : 4;
            set(player, Attributes.ATTACK_DAMAGE, ARMS, damage - 1); // a bare fist does 1 damage, 4 times a second
            set(player, Attributes.ATTACK_SPEED, ARMS, speed - 4);
            set(player, Attributes.ATTACK_KNOCKBACK, ARMS, gorilla == null ? 0 : Stats.punchKnockback(gorilla));
            set(player, Attributes.ENTITY_INTERACTION_RANGE, ARMS, mantis != null ? Stats.BLADE_REACH : wire != null ? Stats.wireReach(wire) : 0);
        }
        if (prey != null) chase(player, mantis);
    }

    private static void set(ServerPlayer player, Holder<Attribute> attribute, Identifier id, double extra) {
        var value = player.getAttribute(attribute);
        if (value == null) return;
        if (extra == 0) value.removeModifier(id);
        else value.addOrUpdateTransientModifier(new AttributeModifier(id, extra, AttributeModifier.Operation.ADD_VALUE));
    }

    /** Punches and cuts come from both arms in turn. */
    void leftPunch(ServerPlayer player) {
        if (ready(player, ImplantType.GORILLA_ARMS) == null && ready(player, ImplantType.MANTIS_BLADES) == null && ready(player, ImplantType.MONOWIRE) == null) return;
        player.resetLastActionTime();
        player.swing(InteractionHand.OFF_HAND, SwingAnimation.DEFAULT, false);
        player.resetAttackStrengthTicker();
    }

    // ---- What happens after a hit ------------------------------------------------------------------------------------

    private void hit(ServerPlayer player, LivingEntity target) {
        if (strength < 0.9F) return;
        Tier gorilla = ready(player, ImplantType.GORILLA_ARMS), mantis = ready(player, ImplantType.MANTIS_BLADES), wire = ready(player, ImplantType.MONOWIRE);
        Vec3 middle = target.position().add(0, target.getBbHeight() * 0.55, 0);
        if (gorilla != null) {
            Cyberware.play(player, ModSounds.GORILLA_PUNCH.get(), 0.9F);
            Burst.spawn(player.level(), Burst.Kind.PUNCH, gorilla, middle, player.getYRot(), player.getXRot());
            shockwave(player, target, gorilla);
        } else if (mantis != null) {
            Cyberware.play(player, ModSounds.MANTIS_CUT.get(), 0.7F);
            Vec3 front = middle.subtract(player.getLookAngle().scale(target.getBbWidth() * 0.5 + 0.35)); // not hidden inside the target
            Burst.spawn(player.level(), Burst.Kind.CUT, mantis, front, player.getYRot(), player.getXRot());
            target.addEffect(new MobEffectInstance(ModEffects.BLEEDING.getHolder().orElseThrow(), Stats.bleedTime(mantis) + 1, 0, false, false, true), player);
        } else if (wire != null) {
            Cyberware.play(player, ModSounds.WIRE_HIT.get(), 0.7F);
            sparks(player, middle);
            sweep(player, target, wire);
        }
    }

    private static void sparks(ServerPlayer player, Vec3 at) { player.level().sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 5, 0.12, 0.2, 0.12, 0.25); }

    /** The wire cuts through everything in front of you, all the way out to its end. */
    private void sweep(ServerPlayer player, LivingEntity target, Tier tier) {
        double reach = 3 + Stats.wireReach(tier);
        Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
        DamageSource source = player.damageSources().playerAttack(player);
        spreading = true;
        try {
            for (LivingEntity near : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach, 1.5, reach))) {
                if (near == target || !Quiet.mayHurt(player, near) || near.distanceTo(player) > reach + near.getBbWidth() * 0.5) continue;
                Vec3 way = near.position().subtract(player.position()).multiply(1, 0, 1);
                if (way.lengthSqr() > 0.6 && way.normalize().dot(look) < Math.cos(Math.toRadians(Stats.WIRE_ARC)) || !player.hasLineOfSight(near)) continue;
                if (near.hurtServer(player.level(), source, (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) * Stats.WIRE_SHARE)) sparks(player, near.position().add(0, near.getBbHeight() * 0.55, 0));
            }
        } finally {
            spreading = false;
        }
    }

    private void shockwave(ServerPlayer player, LivingEntity target, Tier tier) {
        float reach = Stats.waveReach(tier), damage = Stats.punchDamage(tier) * Stats.WAVE_SHARE;
        DamageSource source = player.damageSources().playerAttack(player);
        spreading = true;
        try {
            for (LivingEntity near : player.level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(reach, 0.5, reach))) {
                if (near == target || !Quiet.mayHurt(player, near) || near.distanceTo(target) > reach + near.getBbWidth()) continue;
                if (!near.hurtServer(player.level(), source, damage)) continue;
                float yaw = player.getYRot() * Mth.DEG_TO_RAD;
                near.knockback(Stats.punchKnockback(tier) * 0.5F, Mth.sin(yaw), -Mth.cos(yaw), source, damage);
            }
        } finally {
            spreading = false;
        }
    }

    // ---- Leaping with Mantis Blades ----------------------------------------------------------------------------------

    boolean leap(ServerPlayer player, int id) {
        Tier tier = ready(player, ImplantType.MANTIS_BLADES);
        if (tier == null || body.leapWait > 0 || player.isPassenger() || player.isSpectator() || !player.isAlive()) return false;
        if (!(player.level().getEntity(id) instanceof LivingEntity target) || target == player || !target.isAlive() || target.isSpectator()) return false;
        if (player.distanceTo(target) > Stats.leapRange(tier) + 2 || !player.hasLineOfSight(target)) return false;
        body.leapWait = Stats.leapCooldown(tier);
        prey = target;
        leaping = 18;
        // The game takes off 9% of your speed every tick in the air, so this covers the distance in about 6 ticks
        Vec3 way = target.position().subtract(player.position());
        double far = way.horizontalDistance(), push = Math.max(0, far - 1) / 4.9, up = Math.clamp((way.y + 1.6) / 6, 0.22, 0.9);
        player.setDeltaMovement(way.x / Math.max(far, 0.01) * push, up, way.z / Math.max(far, 0.01) * push);
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
        player.resetFallDistance();
        Cyberware.play(player, ModSounds.MANTIS_LEAP.get(), 0.9F);
        Burst.spawn(player.level(), Burst.Kind.LEAP, tier, player.position().add(0, 0.9, 0), player.getYRot(), player.getXRot());
        return true;
    }

    /** Follows a leap until the blades reach their target. */
    private void chase(ServerPlayer player, Tier tier) {
        if (tier == null || --leaping <= 0 || !prey.isAlive() || prey.level() != player.level() || !player.isAlive()) {
            prey = null;
            return;
        }
        player.resetFallDistance();
        if (prey.getBoundingBox().distanceToSqr(player.getEyePosition()) > 2.6 * 2.6) return;
        LivingEntity target = prey;
        prey = null;
        strength = 1;
        for (InteractionHand hand : InteractionHand.values()) player.swing(hand, SwingAnimation.DEFAULT, true);
        target.hurtServer(player.level(), player.damageSources().playerAttack(player), Stats.bladeDamage(tier) * Stats.LEAP_BONUS);
        player.setDeltaMovement(player.getDeltaMovement().multiply(0.1, 0.3, 0.1));
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
    }

    public static void listen() {
        AttackEntityEvent.BUS.addListener((AttackEntityEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) Cyberware.of(player).combat.strength = player.getAttackStrengthScale(0.5F);
        });
        LivingDamageEvent.BUS.addListener((LivingDamageEvent event) -> {
            if (spreading || event.getAmount() <= 0 || !event.getSource().is(DamageTypes.PLAYER_ATTACK)) return;
            if (event.getSource().getDirectEntity() instanceof ServerPlayer player && event.getEntity() != player) Cyberware.of(player).combat.hit(player, event.getEntity());
        });
        // Digging is counted on both sides, so both sides slow it down
        PlayerEvent.BreakSpeed.BUS.addListener((PlayerEvent.BreakSpeed event) -> {
            float speed = TimeSlow.speed(event.getEntity());
            if (speed < 1) event.setNewSpeed(event.getNewSpeed() * speed);
        });
    }
}
