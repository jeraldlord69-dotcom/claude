package com.chromeneon.mob;

import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.entity.Burst;
import com.chromeneon.entity.TimeField;
import com.chromeneon.registry.ModEntities;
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
 * The boss: someone who lost themselves in chrome. No two are the same. Each has its own arms, one big power that it starts to use below two thirds
 * of its health, and two smaller implants. Below one third it attacks everything that moves. Every attack shows itself before it lands.
 */
public class Cyberpsycho extends Fighter {
    /** How much larger than a person it is drawn. */
    public static final float SIZE = 1.1F;
    public static final int FACES = 8, RAGE = 170, CAMO = 70;
    /** One in this many isn't just anyone. */
    public static final int LEGEND = 1000;
    private static final ImplantType[] ARMS = {null, ImplantType.MANTIS_BLADES, ImplantType.GORILLA_ARMS, ImplantType.MONOWIRE}, POWERS = {ImplantType.SANDEVISTAN, ImplantType.BERSERK, ImplantType.CYBERDECK},
            EXTRAS = {ImplantType.OPTICAL_CAMO, ImplantType.SHOCK_N_AWE, ImplantType.SUBDERMAL_ARMOR, ImplantType.SECOND_HEART, ImplantType.KERENZIKOV, ImplantType.REINFORCED_TENDONS};
    private static final EntityDataAccessor<Integer> KIT = SynchedEntityData.defineId(Cyberpsycho.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TIER = SynchedEntityData.defineId(Cyberpsycho.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FACE = SynchedEntityData.defineId(Cyberpsycho.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> POWER = SynchedEntityData.defineId(Cyberpsycho.class, EntityDataSerializers.INT); // 1 while raging, 2 while out of sight
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(Cyberpsycho.class, EntityDataSerializers.INT);
    private static final int PATIENCE = 2400; // ticks it stays without anyone near
    private static final float SLAM_REACH = 4.2F, PULSE_REACH = 8;

    protected final ServerBossEvent bar;
    private int slowRest = 160, pulseRest = 200, leapRest, gunRest, dashes, alone, blocked;
    private int raging, hidden, camoRest = 110, dodgeRest;
    private boolean struck, revived;
    private float sweep = 1;

    public Cyberpsycho(EntityType<? extends Cyberpsycho> type, Level level) {
        super(type, level);
        bar = new ServerBossEvent(getUUID(), getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_6);
        xpReward = 120;
        setPersistenceRequired();
        if (!level.isClientSide()) dress();
    }

    /** Someone new with a cyberpsycho's luck. Once in a very long while it is the one everybody tells stories about. */
    public static Cyberpsycho anyone(ServerLevel level) {
        return level.getRandom().nextInt(LEGEND) == 0 ? new Kiln(ModEntities.KILN.get(), level) : new Cyberpsycho(ModEntities.CYBERPSYCHO.get(), level);
    }

    /** Picks a face and a set of implants. */
    protected void dress() {
        ImplantType arms = ARMS[random.nextInt(ARMS.length)];
        int kit = 1 << POWERS[random.nextInt(POWERS.length)].ordinal();
        if (arms != null) kit |= 1 << arms.ordinal();
        if (random.nextInt(5) < 2) kit |= 1 << ImplantType.PROJECTILE_LAUNCHER.ordinal();
        for (int found = 0; found < 2; ) {
            int one = 1 << EXTRAS[random.nextInt(EXTRAS.length)].ordinal();
            if ((kit & one) != 0) continue;
            kit |= one;
            found++;
        }
        fit(kit, 1 + Math.min(3, random.nextInt(4) + random.nextInt(2)), random.nextInt(FACES));
    }

    public void fit(int kit, int tier, int face) {
        entityData.set(KIT, kit);
        entityData.set(TIER, Math.clamp(tier, 1, 4));
        entityData.set(FACE, Math.floorMod(face, FACES));
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(170 + 25 * tier());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(7.5 + 0.6 * tier());
        getAttribute(Attributes.ARMOR).setBaseValue(has(ImplantType.SUBDERMAL_ARMOR) ? 14 : 8);
        setHealth(getMaxHealth());
    }

    /** Whether this implant is in its body. You can see most of them. */
    public boolean has(ImplantType type) { return type.ordinal() < 31 && (entityData.get(KIT) & 1 << type.ordinal()) != 0; }
    public int kit() { return entityData.get(KIT); }
    public int tier() { return entityData.get(TIER); }
    public int face() { return entityData.get(FACE); }
    public boolean raging() { return entityData.get(POWER) == 1; }
    protected boolean fists() { return has(ImplantType.GORILLA_ARMS); }
    private boolean blades() { return has(ImplantType.MANTIS_BLADES); }
    private boolean wire() { return has(ImplantType.MONOWIRE); }
    /** What its lights look like in shockwaves and cuts. */
    protected Tier shine() { return Tier.values()[tier()]; }

    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level, net.minecraft.world.DifficultyInstance difficulty, net.minecraft.world.entity.EntitySpawnReason reason, net.minecraft.world.entity.SpawnGroupData group) {
        if (getClass() == Cyberpsycho.class && reason != net.minecraft.world.entity.EntitySpawnReason.STRUCTURE && random.nextInt(LEGEND) == 0) { // the same luck for a spawn egg
            Kiln other = new Kiln(ModEntities.KILN.get(), level.getLevel());
            other.snapTo(getX(), getY(), getZ(), getYRot(), 0);
            level.addFreshEntity(other);
            discard();
        }
        if (reason == net.minecraft.world.entity.EntitySpawnReason.STRUCTURE) setHomeTo(blockPosition(), 16); // the one at the top of the tower
        return super.finalizeSpawn(level, difficulty, reason, group);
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
        camoRest = Math.max(0, camoRest - 1);
        dodgeRest = Math.max(0, dodgeRest - 1);
        if (raging > 0 && --raging == 0) power(0);
        if (raging > 0 && raging % 5 == 0) level.sendParticles(ParticleTypes.CRIMSON_SPORE, getX(), getY(0.6), getZ(), 4, 0.3, 0.5, 0.3, 0.02);
        if (hidden > 0 && (--hidden == 0 || busy() && age() >= move().hit - 3)) {
            hidden = 0;
            setInvisible(false);
            power(raging > 0 ? 1 : 0);
            sound(ModSounds.CAMO_OFF.get(), 1, 1);
        }
        if (has(ImplantType.OPTICAL_CAMO) && !com.chromeneon.cyberware.Deck.broken(this) && camoRest == 0 && hidden == 0 && !busy() && getTarget() != null && distanceTo(getTarget()) > 2.5) {
            camoRest = 300;
            hidden = CAMO;
            setInvisible(true);
            power(2);
            sound(ModSounds.CAMO_ON.get(), 1, 1);
        }
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        speed.setBaseValue(raging > 0 ? 0.38 : hidden > 0 ? 0.35 : 0.3);
        bar.setProgress(getHealth() / getMaxHealth());
        if (hasHome() && tickCount % 20 == 0) for (ServerPlayer player : level.players()) { // the one in the tower: no bar while you're still down in the street
            if (isAlive() && player.distanceToSqr(this) < 26 * 26) bar.addPlayer(player);
            else bar.removePlayer(player);
        }
        setAggressive(getTarget() != null);
        if (!busy() && phaseFor(getHealth() / getMaxHealth()) > phase()) {
            begin(Move.BREAK);
            return;
        }
        alone = level.getNearestPlayer(this, 96) == null ? alone + 1 : 0;
        if (alone > PATIENCE && !hasHome()) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(0.5), getZ(), 30, 0.4, 0.9, 0.4, 0.02);
            discard();
        }
    }

    protected void resting(int ticks) { slowRest = ticks; }
    private void power(int what) { entityData.set(POWER, what); }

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
            if (!plan(target, far, sees)) choose(target, far, sees);
        }

        private void choose(LivingEntity target, double far, boolean sees) {
            int phase = phase();
            boolean works = !com.chromeneon.cyberware.Deck.broken(Cyberpsycho.this); // a quickhack can take its implants away for a while
            if (works && (phase >= 2 || early()) && slowRest == 0 && raging == 0 && sees && far < 14) {
                begin(Move.CHARGE);
                return;
            }
            if (works && has(ImplantType.CYBERDECK) && phase >= 2 && pulseRest == 0 && far < PULSE_REACH - 1) {
                begin(Move.PULSE);
                pulseRest = 420;
                return;
            }
            if (far < (wire() ? 5 : 3.2) && sees) {
                begin(random.nextInt(4) == 0 ? Move.STAB : Move.CUT_ONE);
                return;
            }
            // Standing on a pillar or behind water doesn't help
            if ((far > 5 && far < 14 && leapRest == 0 && sees && random.nextInt(has(ImplantType.REINFORCED_TENDONS) ? 4 : 12) == 0 || blocked > 40 && leapRest == 0 && far < 18) && onGround()) {
                begin(Move.LEAP);
                leapRest = (110 - phase * 15) / (has(ImplantType.REINFORCED_TENDONS) ? 2 : 1);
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

    /** For someone with moves of his own: picks one, and says that it did the choosing. */
    protected boolean plan(LivingEntity target, double far, boolean sees) { return false; }
    /** Whether it uses its big power from the start. */
    protected boolean early() { return false; }
    /** What happens to someone after a hit from its arms. */
    protected void wound(ServerLevel level, LivingEntity target) {
        if (blades()) target.addEffect(new MobEffectInstance(com.chromeneon.registry.ModEffects.BLEEDING.getHolder().orElseThrow(), 60, 0, false, false, true), this);
    }

    @Override
    protected boolean strike(ServerLevel level, LivingEntity target, float damage, double push) {
        if (!super.strike(level, target, damage * (raging > 0 ? 1.25F : 1), push)) return false;
        if (busy() && move() != Move.PULSE && move() != Move.BREAK) wound(level, target);
        return true;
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
                if (age == move.hit - 2) sound(wire() ? ModSounds.WIRE_SWING.get() : ModSounds.PSYCHO_SWING.get(), 1, move == Move.CUT_ONE ? 1 : 1.12F);
                if (age != move.hit) return;
                boolean hit = wire() ? cut(level, 5.6, 85, damage - 2, 0.2) : fists() ? cut(level, 3.3, 50, damage + 1, 1.5) : cut(level, 3.4, 70, damage, 0.4);
                if (hit) sound(fists() ? ModSounds.GORILLA_PUNCH.get() : wire() ? ModSounds.WIRE_HIT.get() : ModSounds.KATANA_CUT.get(), 0.9F, 0.8F);
                if (hit && fists()) Burst.spawn(level, Burst.Kind.PUNCH, shine(), beside(1.6, 0, 1.3), getYRot(), 0);
            }
            case STAB -> { // long and narrow: step to the side
                if (age < move.hit - 4) face(target);
                if (age == move.hit - 2) sound(ModSounds.PSYCHO_SWING.get(), 1, 0.75F);
                if (age == move.hit) {
                    Vec3 look = Vec3.directionFromRotation(0, getYRot());
                    setDeltaMovement(look.x * 0.55, 0.05, look.z * 0.55);
                    needsSync = true;
                    if (cut(level, fists() ? 4.4 : 5.6, 18, damage + 3, fists() ? 2.4 : 1)) sound(fists() ? ModSounds.GORILLA_PUNCH.get() : ModSounds.KATANA_CUT.get(), 1, 0.6F);
                }
            }
            case SPRAY -> {
                if (target != null && age < move.hit) face(target);
                int since = age - move.hit;
                if (since < 0 || since > 27 || target == null) return;
                face(target);
                Vec3 from = beside(0.75, -0.42, 1.5);
                volley(level, target, from, since);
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
                if (!has(ImplantType.SANDEVISTAN)) {
                    unleash(level, target, age, move.hit);
                    return;
                }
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
                Burst.spawn(level, Burst.Kind.PULSE, shine(), position().add(0, 1.3, 0), getYRot(), 0);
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
                Burst.spawn(level, Burst.Kind.SLAM, shine(), position().add(0, 0.1, 0), getYRot(), 0);
                for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5, 2, 5))) if (hates(near) && distanceTo(near) < 5) strike(level, near, 3, 1.6);
            }
            default -> {}
        }
    }

    /** Shoots from its left hand: rockets if it has a launcher, a pistol if not. since counts from the first shot. */
    protected void volley(ServerLevel level, LivingEntity target, Vec3 from, int since) {
        if (has(ImplantType.PROJECTILE_LAUNCHER)) {
            if (since % 13 != 0) return;
            Vec3 at = ahead(target, from, 1.1F, 0.6F);
            com.chromeneon.weapon.Rocket.fire(this, from, at.subtract(from).add(0, at.distanceTo(from) * 0.05, 0), 1.1F, 7 + tier(), 2.6F, shine());
            sound(ModSounds.ROCKET_FIRE.get(), 1, 1);
            return;
        }
        if (since % 5 != 0) return;
        shoot(level, Gun.PISTOL, from, ahead(target, from, 2.2F, 0.5F), 3, 2.2F, 3);
        sound(ModSounds.SMG_FIRE.get(), 1, 0.9F);
    }

    /** The big power, when it isn't a Sandevistan: a fit of rage, or a hack that sets you on fire from the inside. */
    protected void unleash(ServerLevel level, LivingEntity target, int age, int hit) {
        face(target);
        if (age == 1) sound(has(ImplantType.BERSERK) ? ModSounds.PSYCHO_ROAR.get() : ModSounds.PSYCHO_CHARGE.get(), 1, 1);
        if (age % 2 == 0) level.sendParticles(has(ImplantType.BERSERK) ? ParticleTypes.CRIMSON_SPORE : ParticleTypes.ELECTRIC_SPARK, getX(), getY(0.6), getZ(), 6, 0.35, 0.8, 0.35, 0.2);
        if (age != hit) return;
        slowRest = 360;
        if (has(ImplantType.BERSERK)) {
            raging = RAGE;
            power(1);
            heal(10);
            sound(ModSounds.RAGE_START.get(), 1.2F, 0.8F);
            Burst.spawn(level, Burst.Kind.RAGE, shine(), position().add(0, 1, 0), getYRot(), 0);
            return;
        }
        if (target == null || !hasLineOfSight(target)) return; // hiding helps
        sound(ModSounds.HACK.get(), 1.3F, 0.7F);
        Vec3 from = getEyePosition(), to = target.position().add(0, target.getBbHeight() * 0.6, 0);
        for (int i = 1; i < 24; i++) {
            Vec3 at = from.lerp(to, i / 24.0);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 1, 0.03, 0.03, 0.03, 0);
        }
        if (target instanceof ServerPlayer player && Cyberware.of(player).ice(player)) return;
        target.igniteForSeconds(3);
        strike(level, target, 4, 0);
        if (target instanceof ServerPlayer player) player.sendOverlayMessage(Component.translatable("hud.chromeneon.hacked").withColor(0xFF4D5E));
    }

    private void slam(ServerLevel level, float damage) {
        struck = true;
        sound(ModSounds.PSYCHO_SLAM.get(), 1.3F, 1);
        Burst.spawn(level, Burst.Kind.SLAM, shine(), position().add(0, 0.1, 0), getYRot(), 0);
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
                if (!has(ImplantType.SANDEVISTAN) && dashes <= 0) {
                    rest = calm;
                    return;
                }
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
        boolean real = !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (move() == Move.BREAK && real) amount *= 0.25F;
        if (raging > 0 && real) amount *= 0.7F;
        if (real && has(ImplantType.KERENZIKOV) && dodgeRest == 0 && source.is(DamageTypeTags.IS_PROJECTILE) && (!busy() || move() == Move.CUT_ONE)) { // steps out of the way
            dodgeRest = 46;
            Vec3 side = Vec3.directionFromRotation(0, getYRot() + (random.nextBoolean() ? 90 : -90)).scale(0.85);
            setDeltaMovement(side.x, 0.12, side.z);
            needsSync = true;
            sound(ModSounds.DODGE.get(), 1, 1);
            Burst.spawn(level, Burst.Kind.GLINT, shine(), position().add(0, 1.1, 0), getYRot(), 0);
            return false;
        }
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && amount >= 4) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(0.6), getZ(), 5, 0.3, 0.5, 0.3, 0.2);
        if (hurt && isAlive() && has(ImplantType.SHOCK_N_AWE) && source.getDirectEntity() instanceof LivingEntity close && random.nextInt(4) == 0) {
            sound(ModSounds.SHOCK.get(), 1, 1);
            Burst.spawn(level, Burst.Kind.SHOCK, shine(), position().add(0, 1, 0), getYRot(), 0);
            if (hates(close) && distanceTo(close) < 4.5) super.strike(level, close, 3, 0.6);
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        if (has(ImplantType.SECOND_HEART) && !revived && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && level() instanceof ServerLevel level) { // its second heart kicks in
            revived = true;
            setHealth(getMaxHealth() * 0.2F);
            begin(Move.BREAK);
            sound(ModSounds.REVIVE.get(), 1.4F, 0.8F);
            Burst.spawn(level, Burst.Kind.REVIVE, shine(), position().add(0, 1.1, 0), getYRot(), 0);
            return;
        }
        super.die(source);
        if (level() instanceof ServerLevel level) {
            TimeField.stop(this);
            setInvisible(false);
            power(0);
            bar.removeAllPlayers();
            sound(ModSounds.PSYCHO_BREAK.get(), 1.2F, 0.6F);
            if (getLastHurtByPlayer() == null) return;
            credit(level);
            treasure(level);
        }
    }

    /** Goals and jobs, for everyone who was in the fight. */
    protected void credit(ServerLevel level) {
        Cyberware.goalNear(level, this, 48, "cyberpsycho", "beaten");
        for (ServerPlayer player : level.players()) if (player.distanceToSqr(this) < 48 * 48) Jobs.did(player, Job.Kind.CYBERPSYCHO, 1);
    }

    /** One of the implants it was wearing survives. */
    protected void treasure(ServerLevel level) {
        java.util.List<ImplantType> worn = java.util.Arrays.stream(ImplantType.values()).filter(this::has).toList();
        if (!worn.isEmpty()) spawnAtLocation(level, new net.minecraft.world.item.ItemStack(com.chromeneon.registry.ModItems.IMPLANTS.get(worn.get(random.nextInt(worn.size()))).get(tier() - 1).get()));
    }

    /** Falls to its knees while everything in it burns out. */
    @Override
    protected void tickDeath() {
        deathTime++;
        if (!(level() instanceof ServerLevel level)) return;
        if (deathTime % 4 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(0.5), getZ(), 10, 0.4, 0.7, 0.4, 0.35);
        if (deathTime > 20) level.sendParticles(ParticleTypes.SMOKE, getX(), getY(0.4), getZ(), 2, 0.3, 0.4, 0.3, 0.01);
        if (deathTime < 56) return;
        Burst.spawn(level, Burst.Kind.PULSE, shine(), position().add(0, 0.8, 0), getYRot(), 0);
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
        if (isAlive() && !hasHome()) bar.addPlayer(player);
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
        data.define(KIT, 0);
        data.define(TIER, 1);
        data.define(FACE, 0);
        data.define(POWER, 0);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("phase", phase());
        out.putInt("kit", kit());
        out.putInt("tier", tier());
        out.putInt("face", face());
        out.putBoolean("revived", revived);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        float health = getHealth();
        if (in.getIntOr("kit", -1) >= 0) fit(in.getIntOr("kit", 0), in.getIntOr("tier", 1), in.getIntOr("face", 0));
        setHealth(Math.min(health, getMaxHealth()));
        setInvisible(false);
        revived = in.getBooleanOr("revived", false);
        entityData.set(PHASE, Math.clamp(in.getIntOr("phase", 1), 1, 3));
        bar.setName(getDisplayName());
    }
}
