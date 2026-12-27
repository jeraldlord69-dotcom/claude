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
    float strength; // how far the last attack had recharged, from 0 to 1
    private LivingEntity prey;
    private int leaping;

    Combat(Cyberware body) { this.body = body; }

    private record Fitted(Tier legs, Tier ankles, Tier gorilla, Tier mantis, Tier wire, boolean kilnFists, boolean kilnLegs, float edge, ServerPlayer player) {}

    /** Your implanted arms, if you have any. */
    private ImplantType arms() {
        for (ImplantType type : new ImplantType[] {ImplantType.GORILLA_ARMS, ImplantType.MANTIS_BLADES, ImplantType.MONOWIRE, ImplantType.KILN_FISTS}) if (body.tier(type) != null) return type;
        return null;
    }
    private float edge() { return arms() == null ? 1 : body.edge(arms()); }

    /** The tier of these arms if they can be used right now: fitted, with an empty hand, and for blades also out. */
    private Tier ready(ServerPlayer player, ImplantType type) {
        return !player.getMainHandItem().isEmpty() || type == ImplantType.MANTIS_BLADES && !body.bladesOut ? null : body.tier(type);
    }

    void tick(ServerPlayer player) {
        Tier legs = body.tier(ImplantType.REINFORCED_TENDONS), gorilla = ready(player, ImplantType.GORILLA_ARMS), mantis = ready(player, ImplantType.MANTIS_BLADES);
        Tier ankles = body.tier(ImplantType.FORTIFIED_ANKLES), wire = ready(player, ImplantType.MONOWIRE);
        boolean kiln = ready(player, ImplantType.KILN_FISTS) != null, striders = body.tier(ImplantType.KILN_STRIDERS) != null;
        Fitted now = new Fitted(legs, ankles, gorilla, mantis, wire, kiln, striders, edge(), player);
        if (!Objects.equals(now, fitted)) {
            fitted = now;
            set(player, Attributes.SAFE_FALL_DISTANCE, LEGS, legs != null ? Stats.softLanding(legs) : ankles != null ? Stats.leapLanding(ankles) : striders ? Stats.KILN_STEP_LANDING : 0);
            set(player, Attributes.STEP_HEIGHT, LEGS, striders ? 0.5 : 0);
            double damage = kiln ? Stats.KILN_PUNCH : gorilla != null ? Stats.punchDamage(gorilla) : mantis != null ? Stats.bladeDamage(mantis) : wire != null ? Stats.wireDamage(wire) : 1;
            if (damage > 1) damage *= now.edge;
            double speed = kiln ? Stats.KILN_SPEED : gorilla != null ? Stats.punchSpeed(gorilla) : mantis != null ? Stats.bladeSpeed(mantis) : wire != null ? Stats.wireSpeed(wire) : 4;
            set(player, Attributes.ATTACK_DAMAGE, ARMS, damage - 1); // a bare fist does 1 damage, 4 times a second
            set(player, Attributes.ATTACK_SPEED, ARMS, speed - 4);
            set(player, Attributes.ATTACK_KNOCKBACK, ARMS, kiln ? Stats.KILN_KNOCKBACK : gorilla == null ? 0 : Stats.punchKnockback(gorilla));
            set(player, Attributes.ENTITY_INTERACTION_RANGE, ARMS, kiln ? Stats.KILN_REACH : mantis != null ? Stats.BLADE_REACH : wire != null ? Stats.wireReach(wire) : 0);
        }
        if (prey != null) chase(player, mantis);
        if (striders) stomp(player);
    }

    private static void set(ServerPlayer player, Holder<Attribute> attribute, Identifier id, double extra) {
        var value = player.getAttribute(attribute);
        if (value == null) return;
        if (extra == 0) value.removeModifier(id);
        else value.addOrUpdateTransientModifier(new AttributeModifier(id, extra, AttributeModifier.Operation.ADD_VALUE));
    }

    /** Punches and cuts come from both arms in turn. */
    void leftPunch(ServerPlayer player) {
        if (ready(player, ImplantType.GORILLA_ARMS) == null && ready(player, ImplantType.MANTIS_BLADES) == null && ready(player, ImplantType.MONOWIRE) == null && ready(player, ImplantType.KILN_FISTS) == null) return;
        player.resetLastActionTime();
        player.swing(InteractionHand.OFF_HAND, SwingAnimation.DEFAULT, false);
        player.resetAttackStrengthTicker();
    }

    // ---- What happens after a hit ------------------------------------------------------------------------------------

    private void hit(ServerPlayer player, LivingEntity target) {
        if (strength < 0.9F) return;
        Tier gorilla = ready(player, ImplantType.GORILLA_ARMS), mantis = ready(player, ImplantType.MANTIS_BLADES), wire = ready(player, ImplantType.MONOWIRE);
        Vec3 middle = target.position().add(0, target.getBbHeight() * 0.55, 0);
        ImplantType arms = arms();
        float edge = edge();
        if (arms != null && ready(player, arms) != null && body.has(arms, Augment.BLOOD_EDGE)) Cyberware.pay(player, Augment.BLOOD_PRICE);
        if (ready(player, ImplantType.KILN_FISTS) != null) {
            Cyberware.play(player, ModSounds.KILN_PUNCH.get(), 1);
            Burst.spawn(player.level(), Burst.Kind.PUNCH, Tier.COPPER, middle, player.getYRot(), player.getXRot());
            player.level().sendParticles(ParticleTypes.FLAME, middle.x, middle.y, middle.z, 14, 0.2, 0.2, 0.2, 0.09);
            target.igniteForSeconds(Stats.KILN_BURN);
            wave(player, target, Stats.KILN_WAVE, Stats.KILN_PUNCH * 0.45F * edge, Stats.KILN_KNOCKBACK);
        } else if (gorilla != null) {
            Cyberware.play(player, ModSounds.GORILLA_PUNCH.get(), 0.9F);
            Burst.spawn(player.level(), Burst.Kind.PUNCH, gorilla, middle, player.getYRot(), player.getXRot());
            wave(player, target, Stats.waveReach(gorilla), Stats.punchDamage(gorilla) * Stats.WAVE_SHARE * edge, Stats.punchKnockback(gorilla));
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

    private void wave(ServerPlayer player, LivingEntity target, float reach, float damage, float push) {
        DamageSource source = player.damageSources().playerAttack(player);
        spreading = true;
        try {
            for (LivingEntity near : player.level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(reach, 0.5, reach))) {
                if (near == target || !Quiet.mayHurt(player, near) || near.distanceTo(target) > reach + near.getBbWidth()) continue;
                if (!near.hurtServer(player.level(), source, damage)) continue;
                float yaw = player.getYRot() * Mth.DEG_TO_RAD;
                near.knockback(push * 0.5F, Mth.sin(yaw), -Mth.cos(yaw), source, damage);
            }
        } finally {
            spreading = false;
        }
    }

    // ---- The Kiln Frame, and rockets ---------------------------------------------------------------------------------

    private double fallen; // how far the player was falling a moment ago

    /** With the striders, a long fall ends in a shockwave. */
    private void stomp(ServerPlayer player) {
        if (player.onGround() && fallen > 3 && !player.isInWater()) {
            float power = (float) Math.min(16, 3 + fallen * 0.9);
            Cyberware.play(player, ModSounds.PSYCHO_SLAM.get(), 0.9F);
            Burst.spawn(player.level(), Burst.Kind.SLAM, Tier.COPPER, player.position().add(0, 0.1, 0), player.getYRot(), 0);
            around(player, 4, power, 0.8, false);
        }
        fallen = player.onGround() ? 0 : player.fallDistance;
    }

    /** Opens the furnace: fire in every direction. */
    void furnace(ServerPlayer player) {
        if (body.waiting(ImplantType.KILN_HEART) > 0 || body.psychosis) return;
        body.rest(ImplantType.KILN_HEART, Tier.NETHERITE);
        body.used(player, ImplantType.KILN_HEART);
        body.adjustHumanity(player, -5);
        Cyberware.play(player, ModSounds.KILN_BLAST.get(), 1.2F);
        Burst.spawn(player.level(), Burst.Kind.FURNACE, Tier.COPPER, player.position().add(0, 0.9, 0), player.getYRot(), 0);
        player.level().sendParticles(ParticleTypes.FLAME, player.getX(), player.getY(0.5), player.getZ(), 90, 0.4, 0.4, 0.4, 0.35);
        around(player, Stats.KILN_BLAST_REACH, Stats.KILN_BLAST, 1.6, true);
        body.quiet.reveal(player);
    }

    private void around(ServerPlayer player, float reach, float damage, double push, boolean fire) {
        DamageSource source = player.damageSources().playerAttack(player);
        spreading = true;
        try {
            for (LivingEntity near : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach, 1.5, reach))) {
                double far = near.distanceTo(player);
                if (!Quiet.mayHurt(player, near) || far > reach + near.getBbWidth() * 0.5 || !player.hasLineOfSight(near)) continue;
                if (fire) near.igniteForSeconds(6);
                near.damageCooldownTime = 0;
                if (near.hurtServer(player.level(), source, (float) (damage * (1 - 0.4 * Math.min(1, far / reach))))) near.knockback(push, player.getX() - near.getX(), player.getZ() - near.getZ(), source, damage);
            }
        } finally {
            spreading = false;
        }
    }

    /** The arms on your back pick the closest enemy in reach, with no help from you. */
    void secondPair(ServerPlayer player) {
        if (player.isSpectator() || !player.isAlive()) return;
        LivingEntity prey = null;
        for (LivingEntity near : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(Stats.ROOK_REACH, 1.5, Stats.ROOK_REACH))) {
            if (!Quiet.mayHurt(player, near) || !com.chromeneon.weapon.SmartAim.isEnemy(near) || near.distanceTo(player) > Stats.ROOK_REACH + near.getBbWidth() * 0.5 || !player.hasLineOfSight(near)) continue;
            if (prey == null || near.distanceToSqr(player) < prey.distanceToSqr(player)) prey = near;
        }
        if (prey == null) return;
        body.rest(ImplantType.ROOK_ARMS, Tier.NETHERITE);
        float edge = body.edge(ImplantType.ROOK_ARMS);
        if (body.has(ImplantType.ROOK_ARMS, Augment.BLOOD_EDGE)) Cyberware.pay(player, Augment.BLOOD_PRICE);
        Vec3 way = prey.position().subtract(player.position());
        float yaw = (float) (net.minecraft.util.Mth.atan2(-way.x, way.z) * net.minecraft.util.Mth.RAD_TO_DEG);
        Burst.spawn(player.level(), Burst.Kind.ARMS, Tier.IRON, player.position().add(0, 1.2, 0), yaw, 0);
        Cyberware.play(player, ModSounds.KATANA_CUT.get(), 0.7F);
        spreading = true; // not a punch of your own, so nothing that follows one
        try {
            prey.damageCooldownTime = 0;
            prey.hurtServer(player.level(), player.damageSources().playerAttack(player), Stats.ROOK_CUT * edge);
            prey.damageCooldownTime = 0;
        } finally {
            spreading = false;
        }
    }

    void rocket(ServerPlayer player) {
        Tier tier = ready(player, ImplantType.PROJECTILE_LAUNCHER);
        if (tier == null || body.waiting(ImplantType.PROJECTILE_LAUNCHER) > 0) return;
        int rest = Math.round(body.fullRest(ImplantType.PROJECTILE_LAUNCHER, tier) * (body.skills.has(Perk.DOOMLAUNCHER) ? 0.8F : 1));
        body.rest(ImplantType.PROJECTILE_LAUNCHER, body.skills.perk.spareRocket(rest) ? 10 : rest);
        body.used(player, ImplantType.PROJECTILE_LAUNCHER);
        boolean big = body.has(ImplantType.PROJECTILE_LAUNCHER, Augment.BIG_WARHEAD);
        Vec3 look = player.getLookAngle(), side = Vec3.directionFromRotation(0, player.getYRot() + 90).scale(player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? 0.32 : -0.32);
        com.chromeneon.weapon.Rocket.fire(player, player.getEyePosition().add(look.scale(0.7)).add(side).add(0, -0.25, 0), look.scale(24).subtract(side).add(0, 0.6, 0), 1.7F, Stats.rocketDamage(tier) * body.edge(ImplantType.PROJECTILE_LAUNCHER) * (big ? Augment.WARHEAD_POWER : 1), Stats.rocketBlast(tier) + (big ? Augment.WARHEAD_BLAST : 0), tier);
        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        Cyberware.play(player, ModSounds.ROCKET_FIRE.get(), 1);
        body.quiet.reveal(player);
    }

    // ---- Leaping with Mantis Blades ----------------------------------------------------------------------------------

    boolean leap(ServerPlayer player, int id) {
        Tier tier = ready(player, ImplantType.MANTIS_BLADES);
        if (tier == null) return lunge(player, id);
        if (tier == null || body.leapWait > 0 || player.isPassenger() || player.isSpectator() || !player.isAlive()) return false;
        if (!(player.level().getEntity(id) instanceof LivingEntity target) || target == player || !target.isAlive() || target.isSpectator()) return false;
        if (player.distanceTo(target) > Stats.leapRange(tier) + 2 || !player.hasLineOfSight(target)) return false;
        body.leapWait = body.leapRest();
        body.used(player, ImplantType.MANTIS_BLADES);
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

    /** Flash and Thunderclap: with any other blade, a cut at someone a little too far away takes you there. */
    private boolean lunge(ServerPlayer player, int id) {
        Perks perk = body.skills.perk;
        if (!body.skills.has(Perk.FLASH_AND_THUNDERCLAP) || perk.holding(player) != Perks.Way.BLADE || perk.stamina < 15 || prey != null || player.isPassenger() || player.isSpectator() || !player.isAlive()) return false;
        if (!(player.level().getEntity(id) instanceof LivingEntity target) || !Quiet.mayHurt(player, target) || target.distanceTo(player) > LUNGE + 1 || !player.hasLineOfSight(target)) return false;
        prey = target;
        leaping = 12;
        lunging = true;
        perk.stamina -= 15;
        perk.dashed = 0;
        Vec3 way = target.position().subtract(player.position());
        double far = way.horizontalDistance(), push = Math.max(0, far - 1) / 3.6;
        player.setDeltaMovement(way.x / Math.max(far, 0.01) * push, Math.clamp(way.y / 5 + 0.16, 0.1, 0.6), way.z / Math.max(far, 0.01) * push);
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
        player.resetFallDistance();
        Cyberware.play(player, ModSounds.MANTIS_LEAP.get(), 0.6F);
        return true;
    }
    public static final float LUNGE = 7;
    private boolean lunging;

    /** Follows a leap until the blades reach their target. */
    private void chase(ServerPlayer player, Tier tier) {
        if (tier == null && !lunging || --leaping <= 0 || !prey.isAlive() || prey.level() != player.level() || !player.isAlive()) {
            prey = null;
            lunging = false;
            return;
        }
        player.resetFallDistance();
        if (prey.getBoundingBox().distanceToSqr(player.getEyePosition()) > 2.6 * 2.6) return;
        LivingEntity target = prey;
        prey = null;
        strength = 1;
        for (InteractionHand hand : InteractionHand.values()) if (hand == InteractionHand.MAIN_HAND || !lunging) player.swing(hand, SwingAnimation.DEFAULT, true);
        target.hurtServer(player.level(), player.damageSources().playerAttack(player), lunging ? (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) : Stats.bladeDamage(tier) * edge() * Stats.LEAP_BONUS);
        lunging = false;
        player.setDeltaMovement(player.getDeltaMovement().multiply(0.1, 0.3, 0.1));
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
    }

    public static void listen() {
        AttackEntityEvent.BUS.addListener((AttackEntityEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                Cyberware body = Cyberware.of(player);
                body.combat.strength = player.getAttackStrengthScale(0.5F);
                body.skills.perk.swings(player, body.combat.strength);
            }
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
