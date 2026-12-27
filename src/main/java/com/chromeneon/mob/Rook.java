package com.chromeneon.mob;

import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.entity.Burst;
import com.chromeneon.registry.ModEntities;
import com.chromeneon.registry.ModItems;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.Gun;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Sable Rook, who closes accounts for companies nobody can name. The hardest fight there is. He treats it like a board game: two blades on his back,
 * a lance in his hand, and he trades places with you when he likes yours better. Everything he does can be seen coming.
 */
public class Rook extends Cyberpsycho {
    public static final float SIZE = 1.28F, LUCK = 0.34F; // the chance that his second pair of arms survives
    public static final int LANES = 56;                   // ticks between the lines on the ground and what comes out of them
    private static final double LANE = 1.05, LANE_LENGTH = 15, SHOT = 34;
    private int aimRest = 60, castleRest = 120, laneRest = 80, callRest = 120, stuck, parryRest;
    private Vec3 shot = Vec3.ZERO, from = Vec3.ZERO;
    private Vec3 board = Vec3.ZERO;
    private int rows, columns; // which lines are lit, one bit for each of five
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> OPEN = net.minecraft.network.syncher.SynchedEntityData.defineId(Rook.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN); // worn out for a moment

    public Rook(EntityType<? extends Rook> type, Level level) {
        super(type, level);
        bar.setColor(BossEvent.BossBarColor.WHITE);
        xpReward = 900;
    }

    public static AttributeSupplier.Builder attributes() {
        return Cyberpsycho.attributes().add(Attributes.MAX_HEALTH, 640).add(Attributes.ATTACK_DAMAGE, 11).add(Attributes.ARMOR, 14).add(Attributes.ARMOR_TOUGHNESS, 8).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 64);
    }

    /** Stronger for a group: a third more health for everyone after the first. */
    public void measure(int players) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(640 + 190 * Math.clamp(players - 1, 0, 5));
        setHealth(getMaxHealth());
    }

    @Override protected void dress() {}
    @Override public void fit(int kit, int tier, int face) {}
    @Override protected Tier shine() { return Tier.IRON; }
    @Override protected void wound(ServerLevel level, LivingEntity target) {}

    // ---- Choosing ----------------------------------------------------------------------------------------------------

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        aimRest = Math.max(0, aimRest - 1);
        castleRest = Math.max(0, castleRest - 1);
        laneRest = Math.max(0, laneRest - 1);
        callRest = Math.max(0, callRest - 1);
        parryRest = Math.max(0, parryRest - 1);
        if (open() && (rest <= 0 || busy() && move() != Move.LANES)) entityData.set(OPEN, false);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.30 + 0.02 * phase());
        if (open() && tickCount % 4 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(0.7), getZ(), 3, 0.3, 0.4, 0.3, 0.1);
    }

    @Override
    protected boolean plan(LivingEntity target, double far, boolean sees) {
        boolean works = !com.chromeneon.cyberware.Deck.broken(this);
        stuck = far > 3.5 && (Math.abs(target.getY() - getY()) > 3 || getNavigation().isDone()) ? stuck + 1 : 0;
        if (works && castleRest == 0 && far > 4 && far < 26 && (stuck > 50 || phase() >= 2 && random.nextInt(40) == 0) && swappable(target)) {
            stuck = 0;
            castleRest = 260 - 40 * phase();
            begin(Move.CASTLE);
        } else if (works && phase() >= 2 && laneRest == 0 && sees && far < 16) {
            laneRest = phase() == 3 ? 260 : 380;
            begin(Move.LANES);
        } else if (works && phase() >= 2 && callRest == 0 && far > 4 && level() instanceof ServerLevel level && level.getEntitiesOfClass(SecurityDrone.class, getBoundingBox().inflate(24)).size() < 2) {
            callRest = 620;
            begin(Move.CALL);
        } else if (far < 3.9 && sees) {
            begin(random.nextInt(4) == 0 ? Move.FAN : random.nextInt(3) == 0 ? Move.THRUST : Move.CUTS);
        } else if (far < 6.8 && sees && random.nextInt(8) == 0) {
            begin(Move.THRUST);
        } else if (far > 6 && far < 30 && sees && aimRest == 0 && random.nextInt(10) == 0) {
            aimRest = 150 - 30 * phase();
            begin(Move.AIM);
        }
        return true;
    }

    /** Only onto solid places where both of them fit, and never with someone who is riding or asleep. */
    private boolean swappable(LivingEntity target) {
        if (target.isPassenger() || target.isSleeping() || isPassenger() || target.typeHolder().is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, com.chromeneon.ChromeNeon.id("resists_slowed_time")))) return false;
        return level().noCollision(this, getDimensions(getPose()).makeBoundingBox(target.position()).deflate(0.05)) && level().noCollision(target, target.getDimensions(target.getPose()).makeBoundingBox(position()).deflate(0.05)) && onGround();
    }

    // ---- The moves ---------------------------------------------------------------------------------------------------

    @Override
    protected void during(ServerLevel level, Move move, int age) {
        LivingEntity target = getTarget();
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        switch (move) {
            case CUTS -> { // right, left, right, and then both at once
                int beat = age == 10 ? 1 : age == 17 ? 2 : age == 24 ? 3 : age == 35 ? 4 : 0;
                if (age < 33 && age % 7 != 3) face(target);
                if (age == 8 || age == 15 || age == 22 || age == 33) {
                    sound(ModSounds.PSYCHO_SWING.get(), 1, age == 33 ? 0.8F : 1.1F + age * 0.01F);
                    Vec3 look = Vec3.directionFromRotation(0, getYRot());
                    if (target != null && distanceTo(target) > 2.2) {
                        setDeltaMovement(look.x * 0.42, getDeltaMovement().y, look.z * 0.42);
                        needsSync = true;
                    }
                }
                if (beat == 0) return;
                if (beat == 4 ? cut(level, 4.4, 80, damage, 1.2) : cut(level, 4.1, 60, damage * 0.55F, 0.15)) sound(ModSounds.KATANA_CUT.get(), 0.9F, 0.8F + beat * 0.05F);
            }
            case THRUST -> { // long and very narrow
                if (age < move.hit - 4) face(target);
                if (age == move.hit - 2) sound(ModSounds.PSYCHO_SWING.get(), 1, 0.7F);
                if (age != move.hit) return;
                Vec3 look = Vec3.directionFromRotation(0, getYRot());
                setDeltaMovement(look.x * 0.75, 0.05, look.z * 0.75);
                needsSync = true;
                if (cut(level, 6.6, 13, damage + 4, 1)) sound(ModSounds.KATANA_CUT.get(), 1, 0.55F);
            }
            case AIM -> aim(level, target, age);
            case FAN -> { // springs back and throws a hand of blades
                if (age < move.hit) face(target);
                if (age == 5) {
                    Vec3 look = Vec3.directionFromRotation(0, getYRot());
                    setDeltaMovement(look.x * -0.95, 0.38, look.z * -0.95);
                    needsSync = true;
                    sound(ModSounds.DODGE.get(), 1, 0.9F);
                }
                if (age != move.hit || target == null) return;
                Vec3 hand = beside(0.6, -0.4, 1.7), way = ahead(target, hand, 1.7F, 0.4F).subtract(hand);
                int cards = phase() == 3 ? 7 : 5;
                for (int i = 0; i < cards; i++) shoot(level, Gun.PISTOL, hand, hand.add(way.yRot((i - (cards - 1) / 2F) * 0.13F)), 4, 1.7F, 0.5F);
                sound(ModSounds.KATANA_DRAW.get(), 1.1F, 1.25F);
            }
            case CASTLE -> {
                face(target);
                if (age == 1) {
                    sound(ModSounds.ROOK_CASTLE.get(), 1.2F, 1);
                    Burst.spawn(level, Burst.Kind.HACK, Tier.IRON, position().add(0, 1.2, 0), getYRot(), 0);
                }
                if (target != null && age < move.hit && age % 2 == 0) for (Vec3 at : new Vec3[] {position(), target.position()}) level.sendParticles(new DustParticleOptions(0xDCE8FF, 1.1F), at.x, at.y + age * 0.09, at.z, 4, 0.45, 0.05, 0.45, 0);
                if (age != move.hit || target == null || !target.isAlive() || distanceTo(target) > 30 || !swappable(target)) return;
                castle(level, target);
            }
            case LANES -> lanes(level, target, age);
            case CALL -> {
                if (age == 4) sound(ModSounds.DRONE_CHARGE.get(), 1.4F, 0.7F);
                if (age != move.hit) return;
                sound(ModSounds.HACK_BEEP.get(), 1.5F, 0.7F);
                for (int side = -1; side <= 1; side += 2) {
                    SecurityDrone drone = ModEntities.SECURITY_DRONE.get().create(level, EntitySpawnReason.MOB_SUMMONED);
                    Vec3 at = beside(0.5, side * 2.2, 3);
                    if (drone == null || !level.noCollision(ModEntities.SECURITY_DRONE.get().getSpawnAABB(at.x, at.y, at.z))) continue;
                    drone.snapTo(at.x, at.y, at.z, getYRot(), 0);
                    drone.setTarget(target);
                    level.addFreshEntity(drone);
                    level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 10, 0.3, 0.3, 0.3, 0.03);
                }
            }
            default -> super.during(level, move, age);
        }
    }

    /** A thin line follows you, then it stands still, and then everything on it is gone. */
    private void aim(ServerLevel level, LivingEntity target, int age) {
        getNavigation().stop();
        int lock = Move.AIM.hit - 11;
        if (age <= lock && target != null) {
            face(target);
            Vec3 way = target.position().add(0, target.getBbHeight() * 0.55, 0).subtract(tip());
            setXRot((float) (-Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG));
            shot = way.normalize();
        }
        if (age == 1) sound(ModSounds.ROOK_AIM.get(), 1.2F, 1);
        if (age == lock) {
            from = tip();
            Burst.spawn(level, Burst.Kind.LINE, Tier.IRON, from, (float) (Mth.atan2(-shot.x, shot.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(shot.y, shot.horizontalDistance()) * Mth.RAD_TO_DEG), (float) reach(from, shot));
            sound(ModSounds.SMART_LOCK.get(), 1.4F, 0.7F);
        }
        if (age != Move.AIM.hit) return;
        double length = reach(from, shot);
        Vec3 to = from.add(shot.scale(length));
        sound(ModSounds.ROOK_SHOT.get(), 2, 1);
        Burst.spawn(level, Burst.Kind.BEAM, Tier.IRON, from, (float) (Mth.atan2(-shot.x, shot.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(shot.y, shot.horizontalDistance()) * Mth.RAD_TO_DEG), (float) length);
        level.sendParticles(ParticleTypes.POOF, to.x, to.y, to.z, 12, 0.2, 0.2, 0.2, 0.05);
        setDeltaMovement(getDeltaMovement().add(-shot.x * 0.4, 0, -shot.z * 0.4));
        needsSync = true;
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(from, to).inflate(1))) {
            if (hates(near) && near.getBoundingBox().inflate(0.35).clip(from, to).isPresent()) strike(level, near, 15, 1.1);
        }
    }

    /** The end of his lance. */
    public Vec3 tip() { return beside(1.9, 0.42, 1.75); }

    /** How far a shot gets before something solid stops it. */
    public double reach(Vec3 at, Vec3 way) {
        var hit = level().clip(new ClipContext(at, at.add(way.scale(SHOT)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.MISS ? SHOT : hit.getLocation().distanceTo(at);
    }

    /** The king and the rook change places. */
    private void castle(ServerLevel level, LivingEntity target) {
        Vec3 mine = position(), yours = target.position();
        for (Vec3 at : new Vec3[] {mine, yours}) Burst.spawn(level, Burst.Kind.CASTLE, Tier.IRON, at.add(0, 0.1, 0), 0, 0);
        level.playSound(null, yours.x, yours.y, yours.z, ModSounds.ROOK_SWAP.get(), getSoundSource(), 1.3F, 1);
        sound(ModSounds.ROOK_SWAP.get(), 1.3F, 0.9F);
        teleportTo(yours.x, yours.y, yours.z);
        target.teleportTo(mine.x, mine.y, mine.z);
        target.resetFallDistance();
        if (target instanceof Fighter || target instanceof net.minecraft.world.entity.Mob) return;
        aimRest = 0; // and he likes to follow it up
    }

    /** Which rows and columns light up. They are counted from where you stood, so standing still is always wrong. */
    private void lanes(ServerLevel level, LivingEntity target, int age) {
        getNavigation().stop();
        if (age < LANES - 6) face(target);
        if (age == 1) {
            board = target == null ? position() : target.position();
            int many = phase() == 3 ? 3 : 2;
            rows = 1 << 2;
            columns = random.nextBoolean() ? 1 << 2 : 0;
            while (Integer.bitCount(rows) < many) rows |= 1 << random.nextInt(5);
            while (Integer.bitCount(columns) < many) columns |= 1 << random.nextInt(5);
            sound(ModSounds.ROOK_LANES.get(), 1.6F, 1);
            for (int i = 0; i < 5; i++) {
                double off = (i - 2) * 3.6;
                if ((rows & 1 << i) != 0) Burst.spawn(level, Burst.Kind.LANE, Tier.IRON, board.add(0, 0.06, off), 90, 0, (float) LANE_LENGTH);
                if ((columns & 1 << i) != 0) Burst.spawn(level, Burst.Kind.LANE, Tier.IRON, board.add(off, 0.07, 0), 0, 0, (float) LANE_LENGTH);
            }
        }
        if (age != LANES) return;
        sound(ModSounds.ROOK_SHOT.get(), 2, 0.7F);
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(board, board).inflate(LANE_LENGTH, 3, LANE_LENGTH))) if (hates(near) && caught(near)) strike(level, near, 13, 0.4);
    }

    private boolean caught(LivingEntity near) {
        double x = near.getX() - board.x, z = near.getZ() - board.z, wide = LANE + near.getBbWidth() * 0.3;
        for (int i = 0; i < 5; i++) {
            double off = (i - 2) * 3.6;
            if ((rows & 1 << i) != 0 && Math.abs(z - off) < wide || (columns & 1 << i) != 0 && Math.abs(x - off) < wide) return true;
        }
        return false;
    }

    @Override
    protected void finished(ServerLevel level, Move move) {
        super.finished(level, move);
        switch (move) {
            case CUTS -> { rest = 20 - 4 * phase(); if (phase() == 3 && random.nextInt(3) == 0) begin(Move.FAN); }
            case AIM -> {
                rest = 16;
                if (phase() == 3 && getTarget() != null && random.nextBoolean() && distanceTo(getTarget()) > 5) begin(Move.AIM); // once more
            }
            case CASTLE -> rest = 4;
            case LANES -> { // this one takes everything out of him: your chance
                rest = 50;
                entityData.set(OPEN, true);
            }
            default -> {}
        }
    }

    // ---- Taking hits -------------------------------------------------------------------------------------------------

    /** The blades on his back swat bullets and arrows away, unless he is busy with something else. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean real = !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (real && open()) amount *= 1.35F;
        else if (real && !busy() && parryRest == 0 && source.is(DamageTypeTags.IS_PROJECTILE) && !com.chromeneon.cyberware.Deck.broken(this) && !com.chromeneon.cyberware.Deck.still(this) && random.nextFloat() < 0.45F) {
            parryRest = 5;
            sound(ModSounds.KATANA_DEFLECT.get(), 1, 0.8F);
            Burst.spawn(level, Burst.Kind.GLINT, Tier.IRON, position().add(0, 1.7, 0), getYRot(), 0);
            return false;
        }
        return super.hurtServer(level, source, amount);
    }

    public boolean open() { return entityData.get(OPEN); }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(OPEN, false);
    }

    @Override
    protected void credit(ServerLevel level) {
        Cyberware.goalNear(level, this, 64, "rook", "beaten");
        for (ServerPlayer player : level.players()) if (player.distanceToSqr(this) < 64 * 64) Jobs.did(player, Job.Kind.ROOK, 1);
        for (SecurityDrone drone : level.getEntitiesOfClass(SecurityDrone.class, getBoundingBox().inflate(32))) drone.hurtServer(level, damageSources().generic(), 100);
    }

    @Override
    protected void treasure(ServerLevel level) {
        if (random.nextFloat() < 0.25F) spawnAtLocation(level, new ItemStack(ModItems.ASHWING_SHARD.get()));
        if (random.nextFloat() < LUCK) spawnAtLocation(level, new ItemStack(ModItems.IMPLANTS.get(ImplantType.ROOK_ARMS).getFirst().get()));
    }

    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() { return ModSounds.ROOK_IDLE.get(); }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return ModSounds.ROOK_DEATH.get(); }

    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putDouble("full_health", getMaxHealth());
    }

    @Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) {
        float health = getHealth();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(in.getDoubleOr("full_health", 640));
        super.readAdditionalSaveData(in);
        setHealth(Math.min(Math.max(health, getHealth()), getMaxHealth()));
    }
}
