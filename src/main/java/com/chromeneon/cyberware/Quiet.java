package com.chromeneon.cyberware;

import com.chromeneon.ChromeNeon;
import com.chromeneon.entity.Burst;
import com.chromeneon.entity.TimeField;
import com.chromeneon.network.DamageCounter;
import com.chromeneon.registry.ModSounds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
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
    private static final Identifier BONES = ChromeNeon.id("titanium_bones"), SKIN = ChromeNeon.id("subdermal_armor"), MARROW = ChromeNeon.id("dense_marrow"), RAGE = ChromeNeon.id("berserk"), RUSH = ChromeNeon.id("adreno_trigger");
    private static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE, ChromeNeon.id("resists_slowed_time"));
    private static boolean shocking; // while a shock does its damage, so two players can't shock each other forever

    private final Cyberware body;
    private Object fitted;
    private int age, lastFight = -1000;
    private final Map<Holder<MobEffect>, Integer> cleaned = new HashMap<>(); // how long each bad effect may still last

    Quiet(Cyberware body) { this.body = body; }

    private record Fitted(Tier bones, Tier skin, Tier marrow, boolean rage, boolean rush, ServerPlayer player) {}

    // ---- Every tick --------------------------------------------------------------------------------------------------

    void tick(ServerPlayer player) {
        age++;
        Tier rage = body.tier(ImplantType.BERSERK), pump = body.tier(ImplantType.BLOOD_PUMP);
        if (body.rageLeft > 0 && rage != null) {
            body.rageLeft--;
            body.adjustHumanity(player, -Stats.rageCost(rage) / (float) Stats.rageTime(rage));
            if (age % 4 == 0) player.level().sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY(0.6), player.getZ(), 3, 0.3, 0.5, 0.3, 0.02);
            if (body.rageLeft == 0) endRage(player, rage);
        }
        if (body.left(ImplantType.BLOOD_PUMP) > 0 && pump != null) player.heal(Stats.pumpHeal(pump) / Stats.PUMP_TIME);
        if (body.left(ImplantType.OPTICAL_CAMO) == 1) Cyberware.play(player, ModSounds.CAMO_OFF.get(), 0.6F);
        fit(player);
        Tier filter = body.tier(ImplantType.DETOXIFIER);
        if (filter != null) detox(player, filter);
        else if (!cleaned.isEmpty()) cleaned.clear();
    }

    private void fit(ServerPlayer player) {
        Tier bones = body.tier(ImplantType.TITANIUM_BONES), skin = body.tier(ImplantType.SUBDERMAL_ARMOR), marrow = body.tier(ImplantType.DENSE_MARROW), rage = body.tier(ImplantType.BERSERK), rush = body.tier(ImplantType.ADRENO_TRIGGER);
        boolean raging = rage != null && body.rageLeft > 0, rushing = rush != null && body.left(ImplantType.ADRENO_TRIGGER) > 0;
        Fitted now = new Fitted(bones, skin, marrow, raging, rushing, player);
        if (Objects.equals(now, fitted)) return;
        fitted = now;
        // Saved with the player, unlike the others: the game cuts your health down to the usual 20 when it loads you
        var health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health != null && bones != null) health.addOrReplacePermanentModifier(new AttributeModifier(BONES, Stats.bonesHealth(bones), Operation.ADD_VALUE));
        else if (health != null) health.removeModifier(BONES);
        set(player, Attributes.ARMOR, SKIN, skin == null ? 0 : Stats.skinArmor(skin), Operation.ADD_VALUE);
        set(player, Attributes.ARMOR_TOUGHNESS, SKIN, skin == null ? 0 : Stats.skinToughness(skin), Operation.ADD_VALUE);
        set(player, Attributes.ATTACK_DAMAGE, MARROW, marrow == null ? 0 : Stats.marrowPower(marrow), Operation.ADD_MULTIPLIED_TOTAL);
        set(player, Attributes.ATTACK_DAMAGE, RAGE, raging ? Stats.ragePower(rage) : 0, Operation.ADD_MULTIPLIED_TOTAL);
        set(player, Attributes.KNOCKBACK_RESISTANCE, RAGE, raging ? 0.5 : 0, Operation.ADD_VALUE);
        set(player, Attributes.MOVEMENT_SPEED, RUSH, rushing ? Stats.adrenoSpeed(rush) : 0, Operation.ADD_MULTIPLIED_BASE);
    }

    private static void set(ServerPlayer player, Holder<Attribute> attribute, Identifier id, double extra, Operation how) {
        var value = player.getAttribute(attribute);
        if (value == null) return;
        if (extra == 0) value.removeModifier(id);
        else value.addOrUpdateTransientModifier(new AttributeModifier(id, extra, how));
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
        body.rageLeft = Stats.rageTime(tier);
        Cyberware.play(player, ModSounds.RAGE_START.get(), 1);
        Burst.spawn(player.level(), Burst.Kind.RAGE, tier, player.position().add(0, 1, 0), player.getYRot(), 0);
        body.changed = true;
    }

    private void endRage(ServerPlayer player, Tier tier) {
        float used = 1 - body.rageLeft / (float) Stats.rageTime(tier);
        body.rageLeft = 0;
        body.slowWait = body.slowWaitFull = Math.round(Stats.rageCooldown(tier) * Math.clamp(used, Stats.SLOW_LEAST_WAIT, 1));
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
        body.rest(ImplantType.BLOOD_PUMP, Stats.rest(ImplantType.BLOOD_PUMP, tier));
        Cyberware.play(player, ModSounds.PUMP_BLOOD.get(), 0.8F);
    }

    /** The jump to the side happens on the player's own computer. This adds the moment of slowed time. */
    void dodge(ServerPlayer player) {
        Tier tier = body.tier(ImplantType.KERENZIKOV);
        if (tier == null || body.waiting(ImplantType.KERENZIKOV) > 0) return;
        body.rest(ImplantType.KERENZIKOV, Stats.rest(ImplantType.KERENZIKOV, tier));
        if (body.slowLeft == 0) TimeField.keep(player, tier, Stats.dodgeTime(tier), TimeField.KERENZIKOV);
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
        body.run(ImplantType.OPTICAL_CAMO, Stats.camoTime(tier));
        body.rest(ImplantType.OPTICAL_CAMO, Stats.camoTime(tier) + Stats.rest(ImplantType.OPTICAL_CAMO, tier));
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
        if (tier != null) body.rest(ImplantType.OPTICAL_CAMO, Stats.rest(ImplantType.OPTICAL_CAMO, tier));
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
            body.run(ImplantType.ADRENO_TRIGGER, Stats.adrenoTime(tier));
            Cyberware.play(player, ModSounds.ADRENALINE.get(), 0.5F);
        }
        lastFight = age;
    }

    private void killed(ServerPlayer player, LivingEntity victim) {
        Tier newton = body.tier(ImplantType.NEWTON_MODULE), heal = body.tier(ImplantType.HEAL_ON_KILL), rage = body.tier(ImplantType.BERSERK);
        if (newton != null) body.hurry(Stats.newtonSaves(newton));
        float health = (heal == null ? 0 : Stats.killHeal(heal)) + (rage == null || body.rageLeft == 0 ? 0 : Stats.rageHeal(rage));
        if (health <= 0 || player.getHealth() >= player.getMaxHealth()) return;
        player.heal(health);
        Cyberware.play(player, ModSounds.KILL_HEAL.get(), 0.4F);
    }

    /** One more chance. Falling out of the world or a command still kills you. */
    private boolean revive(ServerPlayer player, DamageSource source) {
        Tier tier = body.tier(ImplantType.SECOND_HEART);
        if (tier == null || body.waiting(ImplantType.SECOND_HEART) > 0 || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        body.rest(ImplantType.SECOND_HEART, Stats.rest(ImplantType.SECOND_HEART, tier));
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
    static boolean mayHurt(ServerPlayer player, LivingEntity near) {
        if (near == player || !near.isAlive() || player.isAlliedTo(near) || near instanceof ArmorStand) return false;
        return !(near instanceof OwnableEntity pet) || pet.getOwnerReference() == null || !player.getUUID().equals(pet.getOwnerReference().getUUID());
    }

    // ---- What the game tells us --------------------------------------------------------------------------------------

    private static Quiet of(Entity player) { return player instanceof ServerPlayer known ? Cyberware.of(known).quiet : null; }

    public static void listen() {
        DamageCounter.listen();
        LivingHurtEvent.BUS.addListener((LivingHurtEvent event) -> {
            Quiet hurt = of(event.getEntity());
            if (hurt == null || hurt.body.rageLeft <= 0 || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
            Tier rage = hurt.body.tier(ImplantType.BERSERK);
            if (rage != null) event.setAmount(event.getAmount() * (1 - Stats.rageGuard(rage)));
        });
        LivingDamageEvent.BUS.addListener((LivingDamageEvent event) -> {
            if (event.getAmount() <= 0) return;
            LivingEntity victim = event.getEntity();
            Entity by = event.getSource().getEntity();
            DamageCounter.count(event);
            if (!(by instanceof LivingEntity) || by == victim) return;
            if (victim instanceof ServerPlayer player) {
                Quiet quiet = of(player);
                quiet.fighting(player);
                if (!shocking) quiet.shock(player);
            }
            if (by instanceof ServerPlayer player) {
                Quiet quiet = of(player);
                quiet.fighting(player);
                quiet.reveal(player);
                if (event.getSource().is(DamageTypes.PLAYER_ATTACK) && quiet.body.tier(ImplantType.DENSE_MARROW) != null) player.causeFoodExhaustion(Stats.MARROW_HUNGER);
            }
        });
        LivingDeathEvent.BUS.addListener((LivingDeathEvent event) -> {
            LivingEntity victim = event.getEntity();
            if (victim instanceof ServerPlayer player && of(player).revive(player, event.getSource())) return true;
            if (event.getSource().getEntity() instanceof ServerPlayer player && player != victim) of(player).killed(player, victim);
            return false;
        });
        LivingEvent.LivingVisibilityEvent.BUS.addListener((LivingEvent.LivingVisibilityEvent event) -> {
            Quiet quiet = of(event.getEntity());
            if (quiet != null && quiet.hidden() && !(event.getLookingEntity() != null && event.getLookingEntity().typeHolder().is(BOSSES))) event.modifyVisibility(0);
        });
        LivingChangeTargetEvent.BUS.addListener((LivingChangeTargetEvent event) -> {
            Quiet quiet = of(event.getNewTarget());
            return quiet != null && quiet.hidden() && !event.getEntity().typeHolder().is(BOSSES);
        });
    }
}
