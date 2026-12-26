package com.chromeneon.mob;

import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.entity.Burst;
import com.chromeneon.entity.TimeField;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.Gun;
import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The boss: someone who lost themselves in chrome. Cold and exact at first. Below two thirds of its health it starts to use a Sandevistan,
 * and below one third it attacks everything that moves. Every attack shows itself before it lands.
 */
public class Cyberpsycho extends Fighter {
    /** How much larger than a person it is drawn. */
    public static final float SIZE = 1.24F;
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(Cyberpsycho.class, EntityDataSerializers.INT);
    private static final int PATIENCE = 2400; // ticks it stays without anyone near
    private static final float SLAM_REACH = 4.2F, PULSE_REACH = 8;

    private final ServerBossEvent bar;
    private int slowRest = 160, pulseRest = 200, leapRest, gunRest, dashes, alone, blocked;
    private boolean struck;
    private float sweep = 1;

    public Cyberpsycho(EntityType<? extends Cyberpsycho> type, Level level) {
        super(type, level);
        bar = new ServerBossEvent(getUUID(), getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_6);
        xpReward = 120;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 220).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, 9).add(Attributes.ARMOR, 8).add(Attributes.ARMOR_TOUGHNESS, 2)
                .add(Attributes.FOLLOW_RANGE, 48).add(Attributes.KNOCKBACK_RESISTANCE, 0.85).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new Hunt());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, (other, level) -> phase() == 3 && !(other instanceof Fixer)));
    }

    /** 1, 2 or 3. */
    public int phase() { return entityData.get(PHASE); }
    private int phaseFor(float health) { return health > 0.66F ? 1 : health > 0.33F ? 2 : 3; }

    @Override
    public boolean hates(LivingEntity other) { return other != this && other.isAlive() && !(other instanceof Fixer) && canAttack(other) && (phase() == 3 || super.hates(other)); }

    // ---- Choosing ----------------------------------------------------------------------------------------------------

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        slowRest = Math.max(0, slowRest - 1);
        pulseRest = Math.max(0, pulseRest - 1);
        leapRest = Math.max(0, leapRest - 1);
        gunRest = Math.max(0, gunRest - 1);
        bar.setProgress(getHealth() / getMaxHealth());
        setAggressive(getTarget() != null);
        if (!busy() && phaseFor(getHealth() / getMaxHealth()) > phase()) {
            begin(Move.BREAK);
            return;
        }
        alone = level.getNearestPlayer(this, 96) == null ? alone + 1 : 0;
        if (alone > PATIENCE) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(0.5), getZ(), 30, 0.4, 0.9, 0.4, 0.02);
            discard();
        }
    }

    private class Hunt extends Goal {
        Hunt() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override public boolean canUse() { return getTarget() != null && getTarget().isAlive(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void stop() { getNavigation().stop(); }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) return;
            double far = distanceTo(target) - target.getBbWidth() * 0.5;
            boolean sees = getSensing().hasLineOfSight(target), walking = !busy() || move() == Move.CUT_ONE || move() == Move.CUT_TWO;
            getLookControl().setLookAt(target, 40, 40);
            if (walking && tickCount % 4 == 0) {
                boolean way = getNavigation().moveTo(target, busy() ? 0.6 : 0.95 + 0.13 * phase());
                blocked = far < 3.5 || way && getNavigation().getPath() != null && getNavigation().getPath().canReach() ? 0 : blocked + 4;
            }
            if (!walking) getNavigation().stop();
            if (busy() || rest > 0) return;
            choose(target, far, sees);
        }

        private void choose(LivingEntity target, double far, boolean sees) {
            int phase = phase();
            if (phase >= 2 && slowRest == 0 && sees && far < 14) {
                begin(Move.CHARGE);
                return;
            }
            if (phase >= 2 && pulseRest == 0 && far < PULSE_REACH - 1) {
                begin(Move.PULSE);
                pulseRest = 420;
                return;
            }
            if (far < 3.2 && sees) {
                begin(random.nextInt(4) == 0 ? Move.STAB : Move.CUT_ONE);
                return;
            }
            // Standing on a pillar or behind water doesn't help
            if ((far > 5 && far < 14 && leapRest == 0 && sees && random.nextInt(12) == 0 || blocked > 40 && leapRest == 0 && far < 18) && onGround()) {
                begin(Move.LEAP);
                leapRest = 110 - phase * 15;
                blocked = 0;
                return;
            }
            if (far < 5.4 && sees && random.nextInt(8) == 0) begin(Move.STAB);
            else if (far > 5 && far < 26 && sees && gunRest == 0 && random.nextInt(16) == 0) {
                begin(Move.SPRAY);
                gunRest = 130;
                sweep = random.nextBoolean() ? 1 : -1;
            }
        }
    }

    // ---- The moves ---------------------------------------------------------------------------------------------------

    @Override
    protected void during(ServerLevel level, Move move, int age) {
        LivingEntity target = getTarget();
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (age == 1) struck = false;
        switch (move) {
            case CUT_ONE, CUT_TWO -> {
                if (age < move.hit - 2) face(target);
                if (age == move.hit - 2) sound(ModSounds.PSYCHO_SWING.get(), 1, move == Move.CUT_ONE ? 1 : 1.12F);
                if (age == move.hit && cut(level, 3.6, 70, damage, 0.5)) sound(ModSounds.KATANA_CUT.get(), 0.9F, 0.7F);
            }
            case STAB -> { // long and narrow: step to the side
                if (age < move.hit - 4) face(target);
                if (age == move.hit - 2) sound(ModSounds.PSYCHO_SWING.get(), 1, 0.75F);
                if (age == move.hit) {
                    Vec3 look = Vec3.directionFromRotation(0, getYRot());
                    setDeltaMovement(look.x * 0.55, 0.05, look.z * 0.55);
                    needsSync = true;
                    if (cut(level, 6, 16, damage + 3, 1)) sound(ModSounds.KATANA_CUT.get(), 1, 0.6F);
                }
            }
            case SPRAY -> {
                if (target != null && age < move.hit) face(target);
                int since = age - move.hit;
                if (since < 0 || since > 27 || since % 3 != 0 || target == null) return;
                face(target);
                Vec3 from = beside(1.5, -0.95, 1.55), at = target.position().add(0, target.getBbHeight() * 0.5, 0), way = at.subtract(from);
                float side = sweep * (1 - since / 13.5F) * 15; // the stream moves across you from one side to the other
                shoot(level, Gun.SMART_RIFLE, from, from.add(way.yRot(side * Mth.DEG_TO_RAD)), 3.5F, 1.8F, 1.5F);
                sound(ModSounds.PSYCHO_FIRE.get(), 1, 1);
            }
            case LEAP -> {
                if (age < move.hit) face(target);
                if (age == 1) sound(ModSounds.PSYCHO_ROAR.get(), 0.7F, 1.35F);
                if (age == move.hit) {
                    Vec3 way = target == null ? Vec3.directionFromRotation(0, getYRot()).scale(5) : target.position().subtract(position());
                    double up = 0.72 + Math.clamp(way.y, 0, 7) * 0.085, far = Math.max(0.1, way.horizontalDistance()), push = Math.min(far, 15) / 9.3;
                    setDeltaMovement(way.x / far * push, up, way.z / far * push);
                    needsSync = true;
                    level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.1, getZ(), 14, 0.4, 0.05, 0.4, 0.06);
                }
                if (age > move.hit + 4 && onGround() && !struck) {
                    slam(level, damage);
                    begin(Move.NONE);
                    rest = 16;
                }
            }
            case CHARGE -> {
                face(target);
                if (age == 1) sound(ModSounds.PSYCHO_ROAR.get(), 1, 1);
                if (age % 2 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(0.6), getZ(), 6, 0.35, 0.8, 0.35, 0.3);
                if (age == move.hit) {
                    dashes = phase() == 3 ? 5 : 3;
                    TimeField.keep(this, phase() == 3 ? Tier.IRON : Tier.COPPER, dashes * Move.DASH.length + 14, TimeField.SANDEVISTAN);
                    sound(ModSounds.SANDEVISTAN_START.get(), 1.2F, 0.8F);
                }
            }
            case DASH -> {
                if (age < move.hit) {
                    face(target);
                    setDeltaMovement(getDeltaMovement().multiply(0.4, 1, 0.4));
                    return;
                }
                Vec3 look = Vec3.directionFromRotation(0, getYRot());
                if (age == move.hit) {
                    sound(ModSounds.PSYCHO_SWING.get(), 1, 1.3F);
                    sweep = target == null ? 0.8F : (float) Math.clamp((distanceTo(target) + 2.6) / 6, 0.5, 2.1);
                }
                if (age < move.hit + 6) {
                    setDeltaMovement(look.x * sweep, Math.min(getDeltaMovement().y, 0.1), look.z * sweep);
                    needsSync = true;
                    if (!struck && cut(level, 1.9, 100, damage - 2, 0.6)) {
                        struck = true;
                        sound(ModSounds.KATANA_CUT.get(), 0.9F, 0.8F);
                    }
                } else setDeltaMovement(getDeltaMovement().multiply(0.3, 1, 0.3));
            }
            case PULSE -> {
                if (age == 1) sound(ModSounds.PSYCHO_CHARGE.get(), 1.2F, 1);
                if (age < move.hit && age % 2 == 0) for (int i = 0; i < 6; i++) { // sparks run inwards from the edge of what it will reach
                    double a = random.nextFloat() * Mth.TWO_PI, r = PULSE_REACH * (1 - age / (float) move.hit * 0.6);
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX() + Math.cos(a) * r, getY() + 0.3 + random.nextFloat(), getZ() + Math.sin(a) * r, 0, -Math.cos(a), 0.1, -Math.sin(a), 0.8);
                }
                if (age != move.hit) return;
                sound(ModSounds.PSYCHO_PULSE.get(), 1.3F, 1);
                Burst.spawn(level, Burst.Kind.PULSE, Tier.NETHERITE, position().add(0, 1.3, 0), getYRot(), 0);
                for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(PULSE_REACH, 3, PULSE_REACH))) {
                    if (!hates(near) || distanceTo(near) > PULSE_REACH || !hasLineOfSight(near)) continue;
                    strike(level, near, 4, 0.3);
                    near.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1), this);
                    if (near instanceof ServerPlayer player && Cyberware.of(player).jam(player)) player.sendOverlayMessage(Component.translatable("hud.chromeneon.jammed").withColor(0xFF4D5E));
                }
            }
            case BREAK -> {
                if (age == 1) sound(ModSounds.PSYCHO_BREAK.get(), 1.3F, phaseFor(getHealth() / getMaxHealth()) == 3 ? 0.9F : 1.05F);
                if (age % 3 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(0.6), getZ(), 9, 0.4, 0.9, 0.4, 0.4);
                if (age != move.hit) return;
                entityData.set(PHASE, Math.min(3, phase() + 1));
                slowRest = 40;
                pulseRest = Math.max(pulseRest, 200);
                Burst.spawn(level, Burst.Kind.SLAM, Tier.NETHERITE, position().add(0, 0.1, 0), getYRot(), 0);
                for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5, 2, 5))) if (hates(near) && distanceTo(near) < 5) strike(level, near, 3, 1.6);
            }
            default -> {}
        }
    }

    private void slam(ServerLevel level, float damage) {
        struck = true;
        sound(ModSounds.PSYCHO_SLAM.get(), 1.3F, 1);
        Burst.spawn(level, Burst.Kind.SLAM, Tier.NETHERITE, position().add(0, 0.1, 0), getYRot(), 0);
        var ground = getBlockStateOn();
        if (!ground.isAir()) level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, ground), getX(), getY() + 0.1, getZ(), 40, 1.4, 0.1, 1.4, 0.2);
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SLAM_REACH, 1, SLAM_REACH))) {
            double far = distanceTo(near);
            if (hates(near) && far < SLAM_REACH) strike(level, near, (float) (damage * (1.05 - 0.5 * far / SLAM_REACH)), 0.9);
        }
    }

    @Override
    protected void finished(ServerLevel level, Move move) {
        super.finished(level, move);
        int calm = 26 - phase() * 6; // less and less time to breathe
        switch (move) {
            case CUT_ONE -> {
                LivingEntity target = getTarget();
                if (target != null && distanceTo(target) < 5) begin(Move.CUT_TWO);
                else rest = calm;
            }
            case CUT_TWO -> {
                if (phase() == 3 && random.nextBoolean()) begin(Move.STAB);
                else rest = calm + 6;
            }
            case CHARGE, DASH -> {
                if (move == Move.DASH) dashes--;
                if (dashes > 0 && getTarget() != null) begin(Move.DASH);
                else {
                    TimeField.stop(this);
                    slowRest = phase() == 3 ? 260 : 340;
                    rest = 34; // worn out for a moment: your chance
                }
            }
            case SPRAY, STAB, PULSE -> rest = calm + 10;
            case BREAK -> rest = 10;
            default -> rest = calm;
        }
    }

    // ---- Taking hits -------------------------------------------------------------------------------------------------

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_DROWNING)) return false;
        if (move() == Move.BREAK && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) amount *= 0.25F;
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && amount >= 4) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(0.6), getZ(), 5, 0.3, 0.5, 0.3, 0.2);
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            TimeField.stop(this);
            bar.removeAllPlayers();
            sound(ModSounds.PSYCHO_BREAK.get(), 1.2F, 0.6F);
            if (getLastHurtByPlayer() != null) Cyberware.goalNear(level, this, 48, "cyberpsycho", "beaten"); // everyone who was in the fight
        }
    }

    /** Falls to its knees while everything in it burns out. */
    @Override
    protected void tickDeath() {
        deathTime++;
        if (!(level() instanceof ServerLevel level)) return;
        if (deathTime % 4 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(0.5), getZ(), 10, 0.4, 0.7, 0.4, 0.35);
        if (deathTime > 20) level.sendParticles(ParticleTypes.SMOKE, getX(), getY(0.4), getZ(), 2, 0.3, 0.4, 0.3, 0.01);
        if (deathTime < 56) return;
        Burst.spawn(level, Burst.Kind.PULSE, Tier.NETHERITE, position().add(0, 0.8, 0), getYRot(), 0);
        level.sendParticles(ParticleTypes.POOF, getX(), getY(0.4), getZ(), 24, 0.5, 0.5, 0.5, 0.04);
        remove(Entity.RemovalReason.KILLED);
    }

    @Override public boolean causeFallDamage(double distance, float factor, DamageSource source) { return false; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override public boolean canUsePortal(boolean ignorePassenger) { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (isAlive()) bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void setCustomName(Component name) {
        super.setCustomName(name);
        bar.setName(getDisplayName());
    }

    @Override protected SoundEvent getAmbientSound() { return ModSounds.PSYCHO_IDLE.get(); }
    @Override public int getAmbientSoundInterval() { return 140; }
    @Override protected SoundEvent getDeathSound() { return ModSounds.PSYCHO_ROAR.get(); }
    @Override protected float getSoundVolume() { return 1.2F; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(PHASE, 1);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("phase", phase());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        entityData.set(PHASE, Math.clamp(in.getIntOr("phase", 1), 1, 3));
        bar.setName(getDisplayName());
    }
}
