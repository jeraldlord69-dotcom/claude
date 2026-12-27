package com.chromeneon.mob;

import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.Bullet;
import com.chromeneon.weapon.Gun;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * What gangers, drones and the cyberpsycho share. Everything they do is a Move with a fixed length: it starts, it hits at one moment, and it ends.
 * The server picks the move, and everyone's own game plays the animation for it from its first tick.
 */
public abstract class Fighter extends Monster {
    /** How long each move lasts, and the tick it hits. The time before that is your warning. */
    public enum Move {
        NONE(0, 0),
        // Gangers
        SLASH(16, 8), BACKHAND(16, 7), LUNGE(26, 12), SHOOT(30, 13), RELOAD(40, 30), BASH(14, 6),
        // The drone
        ZAP(26, 14),
        // The cyberpsycho
        CUT_ONE(18, 9), CUT_TWO(18, 8), STAB(26, 13), SPRAY(44, 14), LEAP(40, 14), CHARGE(24, 18), DASH(13, 6), PULSE(44, 32), BREAK(46, 30),
        // Sable Rook
        CUTS(46, 10), THRUST(30, 15), AIM(54, 38), FAN(30, 14), CASTLE(34, 20), LANES(74, 56), CALL(40, 24),
        // The keepers of the small places: Grist, Vesper, Kessa and the Matron
        QUAKE(48, 26), MAGNET(44, 10), SURGE(60, 40), BLINK(20, 10), JOLT(40, 26), IAI(40, 26), STANCE(46, 4), BARRAGE(70, 20), BOMBS(52, 14), SWEEP(84, 28);

        public final int length, hit;

        Move(int length, int hit) {
            this.length = length;
            this.hit = hit;
        }
    }

    private static final Move[] MOVES = Move.values();
    /** The move, and a number that goes up every time, so the same move twice in a row still starts again. */
    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(Fighter.class, EntityDataSerializers.INT);

    private int began; // the tick the move started
    private Move last = Move.NONE; // on screen: the one before, to blend out of
    protected int rest; // ticks before the next move

    protected Fighter(EntityType<? extends Fighter> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(MOVE, 0);
    }

    public Move move() { return MOVES[Math.floorMod(entityData.get(MOVE), MOVES.length)]; }
    /** Ticks since the move started. */
    public int age() { return tickCount - began; }
    public boolean busy() { return move() != Move.NONE; }

    protected void begin(Move move) {
        if (move != Move.NONE && !level().isClientSide()) { // some quickhacks take its weapon or its implants away
            if (com.chromeneon.cyberware.Deck.glitched(this) && move != Move.RELOAD && move != Move.BREAK) return;
            if (com.chromeneon.cyberware.Deck.broken(this) && (move == Move.CHARGE || move == Move.PULSE || move == Move.LEAP || move == Move.DASH || move == Move.LUNGE || move == Move.CASTLE || move == Move.LANES || move == Move.CALL)) return;
        }
        entityData.set(MOVE, (entityData.get(MOVE) / MOVES.length + 1) % 1000 * MOVES.length + move.ordinal());
        began = tickCount;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> changed) {
        super.onSyncedDataUpdated(changed);
        if (MOVE.equals(changed) && level().isClientSide()) began = tickCount;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (rest > 0) rest--;
        if (busy()) {
            if (age() >= move().length) finished(level, move());
            else during(level, move(), age());
        }
    }

    /** Runs every tick of a move. */
    protected abstract void during(ServerLevel level, Move move, int age);
    protected void finished(ServerLevel level, Move move) { begin(Move.NONE); }

    // ---- Tools for the moves ----------------------------------------------------------------------------------------

    /** Turns to look at someone at once, body and all. */
    public void face(Entity target) {
        if (target == null) return;
        lookAt(target, 40, 40);
        setYBodyRot(getYRot());
        getLookControl().setLookAt(target, 40, 40);
    }

    protected void sound(SoundEvent sound, float volume, float pitch) { level().playSound(null, getX(), getEyeY(), getZ(), sound, getSoundSource(), volume, pitch * (0.95F + random.nextFloat() * 0.1F)); }

    /** Hits everyone it doesn't like in a wedge in front of it. */
    protected boolean cut(ServerLevel level, double reach, double halfAngle, float damage, double push) {
        boolean any = false;
        Vec3 look = Vec3.directionFromRotation(0, getYRot());
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(reach, 1.2, reach))) {
            if (!hates(near)) continue;
            Vec3 way = near.position().subtract(position()).multiply(1, 0, 1);
            double far = way.length() - near.getBbWidth() * 0.5;
            if (far > reach || way.lengthSqr() > 0.5 && way.normalize().dot(look) < Math.cos(Math.toRadians(halfAngle)) || !hasLineOfSight(near)) continue;
            any |= strike(level, near, damage, push);
        }
        return any;
    }

    /** Easy or hard: they keep their health, and every hit counts for more or for less. */
    @Override
    public boolean hurtServer(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return super.hurtServer(level, source, source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) ? amount : amount * com.chromeneon.config.WorldConfig.enemies().taken);
    }

    protected boolean strike(ServerLevel level, LivingEntity target, float damage, double push) {
        var source = damageSources().mobAttack(this);
        damage *= com.chromeneon.config.WorldConfig.enemies().dealt;
        if (hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS)) damage *= com.chromeneon.weapon.Build.JAMMED; // their moves don't use the game's own number
        if (!target.hurtServer(level, source, damage)) return false;
        Vec3 way = position().subtract(target.position());
        if (push > 0) target.knockback(push, way.x, way.z, source, damage);
        return true;
    }

    /** One round towards a spot. Spread is in degrees. */
    protected void shoot(ServerLevel level, Gun gun, Vec3 from, Vec3 at, float damage, float speed, float spread) {
        Vec3 way = at.subtract(from);
        double turn = random.nextFloat() * Mth.TWO_PI, away = spread * Math.sqrt(random.nextFloat());
        float yaw = (float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG), pitch = (float) (-Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG);
        level.addFreshEntity(new Bullet(this, gun, from, Vec3.directionFromRotation(pitch + (float) (Math.sin(turn) * away), yaw + (float) (Math.cos(turn) * away)), damage * com.chromeneon.config.WorldConfig.enemies().dealt, speed));
    }

    /** Where to aim at someone who may be moving: a little ahead of them, but not perfectly. */
    protected Vec3 ahead(LivingEntity target, Vec3 from, float speed, float skill) {
        Vec3 at = target.position().add(0, target.getBbHeight() * 0.55, 0);
        return at.add(target.getKnownMovement().multiply(1, 0.3, 1).scale(at.distanceTo(from) / speed * skill));
    }

    /** A spot beside this fighter: ahead, to its right, and up from its feet. */
    protected Vec3 beside(double ahead, double right, double up) {
        Vec3 look = Vec3.directionFromRotation(0, yBodyRot), side = Vec3.directionFromRotation(0, yBodyRot + 90);
        return position().add(look.scale(ahead)).add(side.scale(right)).add(0, up, 0);
    }

    /** Who it may hurt. The city's crooks leave each other alone. */
    public boolean hates(LivingEntity other) { return other != this && other.isAlive() && !(other instanceof Enemy && getTarget() != other) && !isAlliedTo(other) && canAttack(other); }

    @Override protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) { return ModSounds.CHROME_HURT.get(); }
}
