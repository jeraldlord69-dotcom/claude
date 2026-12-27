package com.chromeneon.cyberware;

import com.chromeneon.ChromeNeon;
import com.chromeneon.entity.Burst;
import com.chromeneon.entity.TimeField;
import com.chromeneon.network.DamageCounter;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.SmartAim;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * The implants you don't fight with yourself: in the brain, heart, blood, nerves, skin and bones.
 * Most of them only change a number, or wait for the right moment. Runs on the server.
 */
public final class Quiet {
    private static final Identifier BONES = ChromeNeon.id("titanium_bones"), SKIN = ChromeNeon.id("subdermal_armor"), MARROW = ChromeNeon.id("dense_marrow"), RAGE = ChromeNeon.id("berserk"), RUSH = ChromeNeon.id("adreno_trigger"), ROTORS = ChromeNeon.id("microrotors"), PAWS = ChromeNeon.id("lynx_paws"),
            LUNGS = ChromeNeon.id("synthetic_lungs"), JOINTS = ChromeNeon.id("spring_joints"), DIG = ChromeNeon.id("tyrosine_injector"), RUN = ChromeNeon.id("ligament_system"), AUGMENTS = ChromeNeon.id("augments");
    private static final TagKey<EntityType<?>> CHROMED = TagKey.create(Registries.ENTITY_TYPE, ChromeNeon.id("has_chrome"));
    private static final ResourceKey<DamageType> PAIN = ResourceKey.create(Registries.DAMAGE_TYPE, ChromeNeon.id("painducer"));
    static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE, ChromeNeon.id("resists_slowed_time"));
    private static boolean shocking; // while a shock does its damage, so two players can't shock each other forever

    private final Cyberware body;
    private Object fitted;
    private int age, lastFight = -1000;
    private final Map<Holder<MobEffect>, Integer> cleaned = new HashMap<>(); // how long each bad effect may still last

    Quiet(Cyberware body) { this.body = body; }

    private record Fitted(Tier bones, Tier skin, Tier marrow, boolean rage, boolean rush, Tier rotors, Tier paws, Tier lungs, Tier joints, Tier dig, Tier run, float speed, float armor, float health, float inSkin, float inBones, float elsewhere, ServerPlayer player) {}

    // ---- Every tick --------------------------------------------------------------------------------------------------

    void tick(ServerPlayer player) {
        age++;
        Tier rage = body.tier(ImplantType.BERSERK), pump = body.tier(ImplantType.BLOOD_PUMP);
        if (body.rageLeft > 0 && rage != null) {
            body.rageLeft--;
            body.adjustHumanity(player, -Stats.rageCost(rage) / (float) body.rageTime());
            if (age % 4 == 0) player.level().sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY(0.6), player.getZ(), 3, 0.3, 0.5, 0.3, 0.02);
            if (body.rageLeft == 0) endRage(player, rage);
        }
        if (body.left(ImplantType.BLOOD_PUMP) > 0 && pump != null) player.heal(Stats.pumpHeal(pump) * body.healing(ImplantType.BLOOD_PUMP) / Stats.PUMP_TIME);
        if (body.left(ImplantType.OPTICAL_CAMO) == 1) Cyberware.play(player, ModSounds.CAMO_OFF.get(), 0.6F);
        fit(player);
        watch(player);
        ache(player);
        breathe(player);
        if (body.tier(ImplantType.KILN_HEART) != null && player.isOnFire()) player.clearFire();
        if (body.tier(ImplantType.ROOK_ARMS) != null && body.waiting(ImplantType.ROOK_ARMS) == 0 && age % 3 == 0 && !body.psychosis) body.combat.secondPair(player);
        Tier filter = body.tier(ImplantType.DETOXIFIER);
        if (filter != null) detox(player, filter);
        else if (!cleaned.isEmpty()) cleaned.clear();
    }

    private void fit(ServerPlayer player) {
        Tier bones = body.tier(ImplantType.TITANIUM_BONES), skin = body.tier(ImplantType.SUBDERMAL_ARMOR), marrow = body.tier(ImplantType.DENSE_MARROW), rage = body.tier(ImplantType.BERSERK), rush = body.tier(ImplantType.ADRENO_TRIGGER);
        boolean raging = rage != null && body.rageLeft > 0, rushing = rush != null && body.left(ImplantType.ADRENO_TRIGGER) > 0;
        Fitted now = new Fitted(bones, skin, marrow, raging, rushing, body.tier(ImplantType.MICROROTORS), body.tier(ImplantType.LYNX_PAWS),
                body.tier(ImplantType.SYNTHETIC_LUNGS), body.tier(ImplantType.SPRING_JOINTS), body.tier(ImplantType.TYROSINE_INJECTOR), body.tier(ImplantType.LIGAMENT_SYSTEM),
                body.count(Augment.LIGHT_FRAME) * Augment.FRAME_SPEED + body.count(Augment.LIGHT_STEP) * Augment.STEP_SPEED + body.count(Augment.HEAVY_PLATE) * Augment.PLATE_SPEED,
                body.count(Augment.HEAVY_PLATE) * Augment.PLATE_ARMOR + body.count(Augment.BACKING_PLATE) * Augment.BACKING_ARMOR,
                body.count(Augment.LIGHT_FRAME) * Augment.FRAME_HEALTH + body.count(Augment.BLOOD_DEBT) * Augment.DEBT_HEALTH + body.count(Augment.WARM_BLOOD) * Augment.BLOOD_HEALTH, body.skills.perk.power(ImplantType.SUBDERMAL_ARMOR), body.skills.perk.power(ImplantType.TITANIUM_BONES), body.skills.perk.power(ImplantType.MICROROTORS), player);
        if (Objects.equals(now, fitted)) return;
        fitted = now;
        // Saved with the player, unlike the others: the game cuts your health down to the usual 20 when it loads you
        var health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health != null && bones != null) health.addOrReplacePermanentModifier(new AttributeModifier(BONES, Stats.bonesHealth(bones) * now.inBones, Operation.ADD_VALUE));
        else if (health != null) health.removeModifier(BONES);
        if (health != null && now.health != 0) health.addOrReplacePermanentModifier(new AttributeModifier(AUGMENTS, now.health, Operation.ADD_VALUE));
        else if (health != null) health.removeModifier(AUGMENTS);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
        set(player, Attributes.ARMOR, AUGMENTS, now.armor, Operation.ADD_VALUE);
        set(player, Attributes.MOVEMENT_SPEED, AUGMENTS, now.speed, Operation.ADD_MULTIPLIED_BASE);
        set(player, Attributes.OXYGEN_BONUS, LUNGS, now.lungs == null ? 0 : Stats.lungsAir(now.lungs), Operation.ADD_VALUE);
        set(player, Attributes.KNOCKBACK_RESISTANCE, JOINTS, now.joints == null ? 0 : Stats.jointsStand(now.joints), Operation.ADD_VALUE);
        set(player, Attributes.FALL_DAMAGE_MULTIPLIER, JOINTS, now.joints == null ? 0 : -Stats.jointsFall(now.joints), Operation.ADD_MULTIPLIED_TOTAL);
        set(player, Attributes.BLOCK_BREAK_SPEED, DIG, now.dig == null ? 0 : Stats.tyrosineDig(now.dig), Operation.ADD_MULTIPLIED_BASE);
        set(player, Attributes.MOVEMENT_SPEED, RUN, now.run == null ? 0 : Stats.ligamentSpeed(now.run) * now.elsewhere, Operation.ADD_MULTIPLIED_BASE);
        set(player, Attributes.STEP_HEIGHT, RUN, now.run != null && now.run.number() >= Stats.LIGAMENT_STEP_TIER ? 0.5 : 0, Operation.ADD_VALUE);
        set(player, Attributes.ARMOR, SKIN, skin == null ? 0 : Stats.skinArmor(skin) * now.inSkin, Operation.ADD_VALUE);
        set(player, Attributes.ARMOR_TOUGHNESS, SKIN, skin == null ? 0 : Stats.skinToughness(skin) * now.inSkin, Operation.ADD_VALUE);
        set(player, Attributes.ATTACK_DAMAGE, MARROW, marrow == null ? 0 : Stats.marrowPower(marrow) * now.inBones, Operation.ADD_MULTIPLIED_TOTAL);
        set(player, Attributes.ATTACK_DAMAGE, RAGE, raging ? Stats.ragePower(rage) : 0, Operation.ADD_MULTIPLIED_TOTAL);
        set(player, Attributes.KNOCKBACK_RESISTANCE, RAGE, raging ? 0.5 : 0, Operation.ADD_VALUE);
        set(player, Attributes.ATTACK_SPEED, ROTORS, now.rotors == null ? 0 : Stats.rotorsSpeed(now.rotors) * now.elsewhere, Operation.ADD_MULTIPLIED_TOTAL);
        set(player, Attributes.SNEAKING_SPEED, PAWS, now.paws == null ? 0 : Stats.lynxSneak(now.paws), Operation.ADD_VALUE);
        set(player, Attributes.MOVEMENT_SPEED, RUSH, rushing ? Stats.adrenoSpeed(rush) : 0, Operation.ADD_MULTIPLIED_BASE);
    }

    private static void set(ServerPlayer player, Holder<Attribute> attribute, Identifier id, double extra, Operation how) {
        var value = player.getAttribute(attribute);
        if (value == null) return;
        if (extra == 0) value.removeModifier(id);
        else value.addOrUpdateTransientModifier(new AttributeModifier(id, extra, how));
    }

    /** The Biomonitor heals you by itself when things get bad, and Self-ICE throws out the first bad effect. */
    private void watch(ServerPlayer player) {
        Tier monitor = body.tier(ImplantType.BIOMONITOR);
        if (monitor != null && body.waiting(ImplantType.BIOMONITOR) == 0 && player.isAlive() && player.getHealth() <= player.getMaxHealth() * Stats.MONITOR_BELOW) {
            body.rest(ImplantType.BIOMONITOR, monitor);
            player.heal(Stats.monitorHeal(monitor) * body.healing(ImplantType.BIOMONITOR));
            Cyberware.play(player, ModSounds.PUMP_BLOOD.get(), 0.8F);
            player.level().sendParticles(ParticleTypes.HEART, player.getX(), player.getY(0.8), player.getZ(), 4, 0.3, 0.3, 0.3, 0);
        }
        if (body.tier(ImplantType.SELF_ICE) == null || body.waiting(ImplantType.SELF_ICE) > 0) return;
        for (MobEffectInstance effect : List.copyOf(player.getActiveEffects())) {
            if (effect.getEffect().value().getCategory() != MobEffectCategory.HARMFUL || effect.isInfiniteDuration() || !ice(player)) continue;
            player.removeEffect(effect.getEffect());
            return;
        }
    }

    /** Self-ICE stops one attack on your implants, and then has to rest. Says whether it did. */
    boolean ice(ServerPlayer player) {
        if (body.guest.guards(player)) return true;
        Tier tier = body.tier(ImplantType.SELF_ICE);
        if (tier == null || body.waiting(ImplantType.SELF_ICE) > 0) return false;
        body.rest(ImplantType.SELF_ICE, tier);
        Cyberware.play(player, ModSounds.ICE.get(), 0.8F);
        player.level().sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY(0.8), player.getZ(), 12, 0.3, 0.4, 0.3, 0.04);
        player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("hud.chromeneon.ice").withColor(0x8CE8FF));
        return true;
    }

    /** Nano-Plating and Neofiber: the hit never arrives. */
    private boolean avoids(ServerPlayer player, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.getEntity() == null || source.getEntity() == player || player.damageCooldownTime > 0) return false;
        Tier plating = body.tier(ImplantType.NANO_PLATING), fiber = body.tier(ImplantType.NEOFIBER);
        boolean flying = source.is(DamageTypeTags.IS_PROJECTILE);
        if (body.skills.perk.avoids(player, source)) {
            Cyberware.play(player, ModSounds.PLATING.get(), 0.5F);
            return true;
        }
        if (plating != null && flying && body.waiting(ImplantType.NANO_PLATING) == 0) body.rest(ImplantType.NANO_PLATING, plating);
        else if (fiber == null || !flying && !source.isDirect() || player.getRandom().nextFloat() >= Stats.fiberChance(fiber)) return false;
        Cyberware.play(player, ModSounds.PLATING.get(), 0.7F);
        Burst.spawn(player.level(), Burst.Kind.GLINT, plating == null ? fiber : plating, player.position().add(0, 1.1, 0), player.getYRot(), 0);
        return true;
    }

    /** What is left of a hit after everything that softens it. */
    private float soften(ServerPlayer player, DamageSource source, float amount) {
        Tier rage = body.tier(ImplantType.BERSERK), editor = body.tier(ImplantType.PAIN_EDITOR), scar = body.tier(ImplantType.SCAR_COALESCER);
        if (rage != null && body.rageLeft > 0) amount *= 1 - Stats.rageGuard(rage);
        if (editor != null) amount *= 1 - Stats.editorGuard(editor);
        if (scar != null) amount *= 1 - Stats.scarGuard(scar) * (1 - Math.clamp(player.getHealth() / player.getMaxHealth(), 0, 1));
        if (body.tier(ImplantType.KILN_HEART) != null) amount *= 1 - Stats.KILN_GUARD;
        Tier filter = body.tier(ImplantType.CATARESIST), far = body.tier(ImplantType.RANGEGUARD), near = body.tier(ImplantType.PROXISHIELD);
        if (filter != null && isElement(source)) amount *= 1 - Stats.cataGuard(filter);
        if (far != null && source.is(DamageTypeTags.IS_PROJECTILE) && source.getEntity() != null && source.getEntity().distanceTo(player) > Stats.RANGE_FROM) amount *= 1 - Stats.rangeGuard(far);
        if (near != null) {
            long crowd = player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(Stats.PROXI_REACH), mob -> mob.isAlive() && SmartAim.isEnemy(mob)).size();
            amount *= 1 - Stats.proxiGuard(near) * Math.min(Stats.PROXI_MOST, crowd);
        }
        return amount;
    }

    /** Fire, cold, lightning, magic and explosions: what a Cataresist filters. */
    private static boolean isElement(DamageSource source) {
        return source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_FREEZING) || source.is(DamageTypeTags.IS_LIGHTNING) || source.is(DamageTypeTags.IS_EXPLOSION)
                || source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC) || source.is(DamageTypes.WITHER);
    }

    // ---- Painducer and lungs -----------------------------------------------------------------------------------------

    private float pain; // still to come
    private int painLeft;
    private static boolean aching; // while old pain arrives, so it isn't put off again
    private Vec3 stood;

    /** Puts part of a hit off until later. Returns what arrives now. */
    private float later(ServerPlayer player, DamageSource source, float amount) {
        Tier tier = body.tier(ImplantType.PAINDUCER);
        if (tier == null || aching || amount <= 0 || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return amount;
        float part = amount * Stats.painLater(tier);
        pain += part;
        painLeft = Stats.PAIN_TIME;
        return amount - part;
    }

    private void ache(ServerPlayer player) {
        if (pain <= 0) return;
        if (!player.isAlive()) pain = 0;
        if (--painLeft % 10 != 0 || pain <= 0) return;
        float now = painLeft <= 0 ? pain : pain / (painLeft / 10F + 1);
        pain -= now;
        int rest = player.damageCooldownTime;
        player.damageCooldownTime = 0; // it doesn't protect you from the next real hit
        aching = true;
        try {
            player.hurtServer(player.level(), new DamageSource(player.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(PAIN)), now);
        } finally {
            aching = false;
            player.damageCooldownTime = rest;
        }
    }

    /** Synthetic Lungs give back part of what sprinting costs. */
    private void breathe(ServerPlayer player) {
        Tier tier = body.tier(ImplantType.SYNTHETIC_LUNGS);
        Vec3 now = player.position();
        if (tier != null && stood != null && player.isSprinting() && player.onGround()) {
            double far = now.subtract(stood).horizontalDistance();
            if (far < 2) player.getFoodData().addExhaustion((float) (-0.1 * far * Stats.lungsSprint(tier))); // a sprinted block costs 0.1
        }
        stood = now;
    }

    /** What your own hits gain: a lucky strike, and knowing where chrome breaks. */
    private float strengthen(ServerPlayer player, LivingEntity victim, float amount) {
        Tier luck = body.tier(ImplantType.LIMBIC_SYSTEM), core = body.tier(ImplantType.MECHATRONIC_CORE);
        if (core != null && (victim.typeHolder().is(CHROMED) || victim instanceof ServerPlayer other && Cyberware.of(other).hasAny())) amount *= 1 + Stats.corePower(core);
        if (luck == null || player.getRandom().nextFloat() >= Stats.limbicChance(luck)) return amount;
        player.level().sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.6), victim.getZ(), 12, 0.25, 0.35, 0.25, 0.4);
        DamageCounter.lucky(player, victim);
        return amount * Stats.limbicPower(luck);
    }

    /** The first round after a reload with a Microgenerator: a shock for whoever it hits and everyone beside them. */
    public static void discharge(ServerPlayer player, LivingEntity target, Tier tier) {
        player.level().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.GENERATOR.get(), net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1);
        for (LivingEntity near : player.level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(Stats.GENERATOR_REACH))) {
            if (near != target && !SmartAim.isEnemy(near) || !mayHurt(player, near)) continue;
            near.damageCooldownTime = 0;
            near.hurtServer(player.level(), new DamageSource(player.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.LIGHTNING_BOLT), player), Stats.generatorShock(tier));
            near.damageCooldownTime = 0;
            Vec3 at = near.position().add(0, near.getBbHeight() * 0.55, 0);
            player.level().sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 10, 0.25, 0.4, 0.25, 0.35);
        }
    }

    /** The Reflex Tuner slows time by itself when a hit leaves you in trouble. */
    private void reflexes(ServerPlayer player, float amount) {
        Tier tier = body.tier(ImplantType.REFLEX_TUNER);
        if (tier == null || body.waiting(ImplantType.REFLEX_TUNER) > 0 || body.slowLeft > 0 || player.getHealth() - amount > player.getMaxHealth() * Stats.REFLEX_BELOW) return;
        body.rest(ImplantType.REFLEX_TUNER, tier);
        TimeField.keep(player, tier, Math.round(Stats.reflexTime(tier) * body.lasting(ImplantType.REFLEX_TUNER)), TimeField.REFLEXES);
        Cyberware.play(player, ModSounds.DODGE.get(), 0.9F);
    }

    /** A new body after dying starts with all its hearts, also the extra ones. */
    void wakeUp(ServerPlayer player) {
        fit(player);
        player.setHealth(player.getMaxHealth());
    }

    /** Tidies up what a removed implant was still doing. */
    void removed(ServerPlayer player) {
        if (body.tier(ImplantType.BERSERK) == null) body.rageLeft = 0;
        body.running.keySet().removeIf(type -> body.tier(type) == null);
    }

    // ---- With a key --------------------------------------------------------------------------------------------------

    /** Berserk, on the same key as a Sandevistan. Pressing it again ends it early, which shortens the rest. */
    void rage(ServerPlayer player) {
        Tier tier = body.tier(ImplantType.BERSERK);
        if (tier == null) return;
        if (body.rageLeft > 0) {
            endRage(player, tier);
            return;
        }
        if (body.slowWait > 0 || body.psychosis) return;
        body.rageLeft = body.rageTime();
        body.used(player, ImplantType.BERSERK);
        Cyberware.play(player, ModSounds.RAGE_START.get(), 1);
        Burst.spawn(player.level(), Burst.Kind.RAGE, tier, player.position().add(0, 1, 0), player.getYRot(), 0);
        body.changed = true;
    }

    private void endRage(ServerPlayer player, Tier tier) {
        float used = 1 - body.rageLeft / (float) body.rageTime();
        body.rageLeft = 0;
        body.slowWait = body.slowWaitFull = Math.round(Stats.rageCooldown(tier) * body.restPart(ImplantType.BERSERK) * Math.clamp(used, Stats.SLOW_LEAST_WAIT, 1));
        if (body.has(ImplantType.BERSERK, Augment.REDLINE)) {
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, Augment.REDLINE_CRASH, 0, false, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Augment.REDLINE_CRASH, 1, false, false, true));
        }
        Cyberware.play(player, ModSounds.RAGE_END.get(), 0.7F);
        body.changed = true;
    }

    /** Losing your mind ends everything you had switched on. */
    void calmDown(ServerPlayer player) {
        Tier tier = body.tier(ImplantType.BERSERK);
        if (tier != null && body.rageLeft > 0) endRage(player, tier);
        reveal(player);
    }

    void pump(ServerPlayer player) {
        Tier tier = body.tier(ImplantType.BLOOD_PUMP);
        if (tier == null || body.waiting(ImplantType.BLOOD_PUMP) > 0 || player.getHealth() >= player.getMaxHealth()) return;
        body.run(ImplantType.BLOOD_PUMP, Stats.PUMP_TIME);
        body.rest(ImplantType.BLOOD_PUMP, Math.round(body.fullRest(ImplantType.BLOOD_PUMP, tier) * body.skills.perk.medicineRest(false)));
        body.skills.perk.medicated(player);
        Cyberware.play(player, ModSounds.PUMP_BLOOD.get(), 0.8F);
    }

    /** The jump to the side happens on the player's own computer. This adds the moment of slowed time. */
    void dodge(ServerPlayer player) {
        Tier tier = body.tier(ImplantType.KERENZIKOV);
        boolean dashed = body.skills.perk.dash(player);
        if (tier == null || body.waiting(ImplantType.KERENZIKOV) > 0) {
            if (dashed) Cyberware.play(player, ModSounds.DODGE.get(), 0.45F);
            return;
        }
        body.rest(ImplantType.KERENZIKOV, tier);
        if (body.slowLeft == 0) TimeField.keep(player, tier, Math.round(Stats.dodgeTime(tier) * body.lasting(ImplantType.KERENZIKOV) * body.skills.perk.dodgeTime(player)), TimeField.KERENZIKOV);
        body.used(player, ImplantType.KERENZIKOV);
        player.causeFoodExhaustion(0.3F);
        Cyberware.play(player, ModSounds.DODGE.get(), 0.7F);
    }

    void camo(ServerPlayer player) {
        Tier tier = body.tier(ImplantType.OPTICAL_CAMO);
        if (body.left(ImplantType.OPTICAL_CAMO) > 0) {
            reveal(player);
            return;
        }
        if (tier == null || body.waiting(ImplantType.OPTICAL_CAMO) > 0) return;
        body.run(ImplantType.OPTICAL_CAMO, body.camoTime());
        body.rest(ImplantType.OPTICAL_CAMO, body.camoTime() + body.fullRest(ImplantType.OPTICAL_CAMO, tier));
        body.used(player, ImplantType.OPTICAL_CAMO);
        Cyberware.play(player, ModSounds.CAMO_ON.get(), 0.7F);
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48))) {
            if (mob.typeHolder().is(BOSSES)) continue;
            if (mob.getTarget() == player) mob.setTarget(null);
            if (mob.getBrain().getMemoryInternal(MemoryModuleType.ATTACK_TARGET) instanceof java.util.Optional<?> target && target.orElse(null) == player) mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
            mob.getNavigation().stop();
        }
    }

    public boolean hidden() { return body.left(ImplantType.OPTICAL_CAMO) > 0; }

    /** Set by the client when the game starts: whether someone on this screen is hidden. */
    public static Predicate<Player> hiddenOnScreen = player -> false;
    public static boolean hidden(Player player) { return player instanceof ServerPlayer known ? Cyberware.of(known).quiet.hidden() : hiddenOnScreen.test(player); }

    /** Shooting or hitting someone gives you away. */
    public void reveal(ServerPlayer player) {
        if (!hidden()) return;
        Tier tier = body.tier(ImplantType.OPTICAL_CAMO);
        body.run(ImplantType.OPTICAL_CAMO, 0);
        if (tier != null) body.rest(ImplantType.OPTICAL_CAMO, tier);
        Cyberware.play(player, ModSounds.CAMO_OFF.get(), 0.6F);
    }

    /** Fortified Ankles. The player's own computer makes the jump, this shows it to everyone. */
    void highJump(ServerPlayer player) {
        Tier tier = body.tier(ImplantType.FORTIFIED_ANKLES);
        if (tier == null || player.isPassenger()) return;
        player.causeFoodExhaustion(Stats.leapHunger(tier));
        Cyberware.play(player, ModSounds.HIGH_JUMP.get(), 0.8F);
        Burst.spawn(player.level(), Burst.Kind.JUMP, tier, player.position().add(0, 0.1, 0), player.getYRot(), 0);
    }

    /** Whether you hit someone or were hit in the last few seconds. */
    boolean fighting() { return age - lastFight < 160; }

    // ---- By themselves -----------------------------------------------------------------------------------------------

    /** Bad effects run out sooner. The better ones keep poison and withering out completely. */
    private void detox(ServerPlayer player, Tier tier) {
        cleaned.keySet().removeIf(effect -> !player.hasEffect(effect));
        for (MobEffectInstance effect : List.copyOf(player.getActiveEffects())) {
            Holder<MobEffect> kind = effect.getEffect();
            if (kind.value().getCategory() != MobEffectCategory.HARMFUL) continue;
            if (kind.is(MobEffects.POISON) && tier.number() >= Stats.NO_POISON_TIER || kind.is(MobEffects.WITHER) && tier.number() >= Stats.NO_WITHER_TIER) {
                player.removeEffect(kind);
                continue;
            }
            if (effect.isInfiniteDuration()) continue;
            int left = effect.getDuration(), known = cleaned.getOrDefault(kind, 0);
            if (left > known) { // new, or given to you again
                int shorter = Math.max(1, Math.round((left - known) * Stats.detoxLeft(tier)) + known);
                player.removeEffectNoUpdate(kind);
                player.addEffect(new MobEffectInstance(kind, shorter, effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon()));
                known = shorter;
            }
            cleaned.put(kind, known - 1);
        }
    }

    /** Someone hit you or you hit someone. After a quiet time, that wakes up your nerves. */
    private void fighting(ServerPlayer player) {
        Tier tier = body.tier(ImplantType.ADRENO_TRIGGER);
        if (tier != null && age - lastFight > Stats.CALM_AFTER) {
            body.run(ImplantType.ADRENO_TRIGGER, Math.round(Stats.adrenoTime(tier) * body.lasting(ImplantType.ADRENO_TRIGGER)));
            Cyberware.play(player, ModSounds.ADRENALINE.get(), 0.5F);
        }
        lastFight = age;
    }

    private void killed(ServerPlayer player, LivingEntity victim) {
        Tier newton = body.tier(ImplantType.NEWTON_MODULE), heal = body.tier(ImplantType.HEAL_ON_KILL), rage = body.tier(ImplantType.BERSERK);
        if (newton != null) body.hurry(Stats.newtonSaves(newton));
        float health = (heal == null ? 0 : Stats.killHeal(heal) * body.healing(ImplantType.HEAL_ON_KILL)) + (rage == null || body.rageLeft == 0 ? 0 : Stats.rageHeal(rage));
        if (health <= 0 || player.getHealth() >= player.getMaxHealth()) return;
        player.heal(health);
        Cyberware.play(player, ModSounds.KILL_HEAL.get(), 0.4F);
    }

    /** One more chance. Falling out of the world or a command still kills you. */
    private boolean revive(ServerPlayer player, DamageSource source) {
        Tier tier = body.tier(ImplantType.SECOND_HEART);
        if (tier == null || body.waiting(ImplantType.SECOND_HEART) > 0 || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        body.rest(ImplantType.SECOND_HEART, tier);
        body.run(ImplantType.SECOND_HEART, 40);
        player.setHealth(Math.max(1, player.getMaxHealth() * Stats.reviveHealth(tier)));
        for (MobEffectInstance effect : List.copyOf(player.getActiveEffects())) if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) player.removeEffect(effect.getEffect());
        player.clearFire();
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 50, 4, true, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0, true, false, false));
        Cyberware.play(player, ModSounds.REVIVE.get(), 1);
        Burst.spawn(player.level(), Burst.Kind.REVIVE, tier, player.position().add(0, 1.1, 0), player.getYRot(), 0);
        var goal = player.level().getServer().getAdvancements().get(ChromeNeon.id("main/second_heart"));
        if (goal != null) player.getAdvancements().award(goal, "saved");
        return true;
    }

    private void shock(ServerPlayer player) {
        Tier tier = body.tier(ImplantType.SHOCK_N_AWE);
        if (tier == null || body.waiting(ImplantType.SHOCK_N_AWE) > 0 || player.getRandom().nextFloat() >= Stats.shockChance(tier)) return;
        body.rest(ImplantType.SHOCK_N_AWE, Stats.SHOCK_REST);
        float reach = Stats.shockReach(tier);
        Cyberware.play(player, ModSounds.SHOCK.get(), 0.9F);
        Burst.spawn(player.level(), Burst.Kind.SHOCK, tier, player.position().add(0, 1, 0), player.getYRot(), 0);
        shocking = true;
        try {
            for (LivingEntity near : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach))) {
                if (!mayHurt(player, near) || near.distanceTo(player) > reach + near.getBbWidth() * 0.5) continue;
                near.hurtServer(player.level(), new DamageSource(player.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.LIGHTNING_BOLT), player), Stats.shockDamage(tier));
                near.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 2, false, false, false), player);
                Vec3 at = near.position().add(0, near.getBbHeight() * 0.55, 0);
                player.level().sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 8, 0.2, 0.4, 0.2, 0.3);
            }
        } finally {
            shocking = false;
        }
    }

    /** Anyone an attack around you may hit: not you, your friends, your pets or an armour stand. */
    public static boolean boss(Entity who) { return who.typeHolder().is(BOSSES); }
    /** Whether there is metal in this one. */
    public static boolean chromed(LivingEntity who) { return who.typeHolder().is(CHROMED); }

    public static boolean mayHurt(ServerPlayer player, LivingEntity near) {
        if (near == player || !near.isAlive() || player.isAlliedTo(near) || near instanceof ArmorStand) return false;
        return !(near instanceof OwnableEntity pet) || pet.getOwnerReference() == null || !player.getUUID().equals(pet.getOwnerReference().getUUID());
    }

    // ---- What the game tells us --------------------------------------------------------------------------------------

    private static Quiet of(Entity player) { return player instanceof ServerPlayer known ? Cyberware.of(known).quiet : null; }

    public static void listen() {
        DamageCounter.listen();
        net.minecraftforge.event.entity.living.ShieldBlockEvent.BUS.addListener((net.minecraftforge.event.entity.living.ShieldBlockEvent event) -> {
            Quiet quiet = of(event.getEntity());
            if (quiet != null && event.getBlockedDamage() > 0) quiet.body.skills.perk.blocked((ServerPlayer) event.getEntity(), event.getDamageSource());
        });
        net.minecraftforge.event.entity.player.ArrowLooseEvent.BUS.addListener((net.minecraftforge.event.entity.player.ArrowLooseEvent event) -> {
            Quiet quiet = of(event.getEntity());
            if (quiet != null && event.hasAmmo()) quiet.body.skills.perk.looses((ServerPlayer) event.getEntity(), event.getCharge());
        });
        net.minecraftforge.event.entity.EntityJoinLevelEvent.BUS.addListener((net.minecraftforge.event.entity.EntityJoinLevelEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow && arrow.getOwner() instanceof ServerPlayer player) of(player).body.skills.perk.arrow(player, arrow);
        });
        // A perk draws bows faster. Both sides count, so both sides do it
        net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Tick.BUS.addListener((net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Tick event) -> {
            if (!(event.getEntity() instanceof Player player) || !(event.getItem().getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem)) return;
            Skills skills = Skills.of(player);
            float more = skills == null ? 0 : skills.perk.hands.draw() - 1;
            int gone = event.getItem().getUseDuration(player) - event.getDuration();
            if (more > 0 && event.getDuration() > 1 && (int) (gone * more / (1 + more)) > (int) ((gone - 1) * more / (1 + more))) event.setDuration(event.getDuration() - 1);
        });
        net.minecraftforge.event.entity.player.AdvancementEvent.AdvancementEarnEvent.BUS.addListener((net.minecraftforge.event.entity.player.AdvancementEvent.AdvancementEarnEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && event.getAdvancement().value().display().isPresent()) Cyberware.of(player).skills.gain(player, 60);
        });
        Deck.listen();
        Guest.listen();
        net.minecraftforge.event.entity.living.LivingAttackEvent.BUS.addListener((net.minecraftforge.event.entity.living.LivingAttackEvent event) -> {
            Quiet hurt = of(event.getEntity());
            return hurt != null && hurt.avoids((ServerPlayer) event.getEntity(), event.getSource());
        });
        LivingHurtEvent.BUS.addListener((LivingHurtEvent event) -> {
            Quiet hurt = of(event.getEntity());
            if (hurt != null && !aching && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) event.setAmount(hurt.body.skills.perk.soften((ServerPlayer) event.getEntity(), event.getSource(), hurt.soften((ServerPlayer) event.getEntity(), event.getSource(), event.getAmount())));
            Quiet hitter = event.getSource().getEntity() == event.getEntity() ? null : of(event.getSource().getEntity());
            if (hitter != null) event.setAmount(hitter.body.skills.perk.strengthen((ServerPlayer) event.getSource().getEntity(), event.getEntity(), event.getSource(), hitter.strengthen((ServerPlayer) event.getSource().getEntity(), event.getEntity(), event.getAmount())));
        });
        net.minecraftforge.event.entity.living.LivingExperienceDropEvent.BUS.addListener((net.minecraftforge.event.entity.living.LivingExperienceDropEvent event) -> {
            Quiet killer = of(event.getAttackingPlayer());
            Tier disk = killer == null ? null : killer.body.tier(ImplantType.EX_DISK);
            if (disk != null) event.setDroppedExperience(Math.round(event.getDroppedExperience() * (1 + Stats.diskXp(disk))));
        });
        LivingDamageEvent.BUS.addListener((LivingDamageEvent event) -> {
            if (event.getAmount() <= 0) return;
            LivingEntity victim = event.getEntity();
            if (victim instanceof ServerPlayer player) event.setAmount(of(player).later(player, event.getSource(), event.getAmount()));
            Entity by = event.getSource().getEntity();
            DamageCounter.count(event);
            if (!(by instanceof LivingEntity) || by == victim) return;
            if (by instanceof ServerPlayer player) of(player).body.skills.perk.landed(player, victim, event.getSource(), event.getAmount());
            if (victim instanceof ServerPlayer player) {
                Quiet quiet = of(player);
                quiet.body.skills.perk.suffered(player, event.getAmount());
                quiet.fighting(player);
                quiet.reflexes(player, event.getAmount());
                if (!shocking) quiet.shock(player);
            }
            if (by instanceof ServerPlayer player) {
                Quiet quiet = of(player);
                quiet.fighting(player);
                if (!(event.getSource().getDirectEntity() instanceof com.chromeneon.weapon.Bullet round && round.silent()) && !quiet.body.skills.perk.staysHidden(player)) quiet.reveal(player);
                if (event.getSource().is(DamageTypes.PLAYER_ATTACK) && quiet.body.tier(ImplantType.DENSE_MARROW) != null) player.causeFoodExhaustion(Stats.MARROW_HUNGER);
            }
        });
        LivingDeathEvent.BUS.addListener((LivingDeathEvent event) -> {
            LivingEntity victim = event.getEntity();
            if (victim instanceof ServerPlayer player && of(player).revive(player, event.getSource())) return true;
            if (event.getSource().getEntity() instanceof ServerPlayer player && player != victim) {
                of(player).killed(player, victim);
                of(player).body.skills.perk.killed(player, victim, event.getSource());
            }
            return false;
        });
        LivingEvent.LivingVisibilityEvent.BUS.addListener((LivingEvent.LivingVisibilityEvent event) -> {
            Quiet quiet = of(event.getEntity());
            if (quiet != null && quiet.hidden() && !(event.getLookingEntity() != null && event.getLookingEntity().typeHolder().is(BOSSES))) event.modifyVisibility(0);
            Tier paws = quiet == null ? null : quiet.body.tier(ImplantType.LYNX_PAWS);
            if (paws != null) event.modifyVisibility(Stats.lynxSeen(paws));
            if (event.getLookingEntity() != null && com.chromeneon.weapon.Grenade.hides(event.getEntity(), event.getLookingEntity())) event.modifyVisibility(0);
            if (quiet != null) event.modifyVisibility(quiet.body.skills.perk.seen((ServerPlayer) event.getEntity()));
        });
        LivingChangeTargetEvent.BUS.addListener((LivingChangeTargetEvent event) -> {
            if (event.getNewTarget() != null && (Deck.ignores(event.getEntity(), event.getNewTarget()) || com.chromeneon.weapon.Grenade.hides(event.getNewTarget(), event.getEntity()))) return true;
            Quiet quiet = of(event.getNewTarget());
            return quiet != null && quiet.hidden() && !event.getEntity().typeHolder().is(BOSSES);
        });
    }
}
