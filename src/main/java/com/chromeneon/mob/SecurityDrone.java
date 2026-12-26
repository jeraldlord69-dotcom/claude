package com.chromeneon.mob;

import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.Gun;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A flying guard. It circles above you, its eye lights up, and then it fires three bolts. Quick to break if you can reach it. */
public class SecurityDrone extends Fighter {
    private static final float BOLT = 2.5F, BOLT_SPEED = 1.3F;
    private Vec3 goal; // where it wants to be
    private BlockPos home;
    private float circle = -1;
    /** On screen: how far it leans, forwards and sideways, and how it did a tick ago. */
    public float lean, leanBefore, roll, rollBefore;

    public SecurityDrone(EntityType<? extends SecurityDrone> type, Level level) {
        super(type, level);
        setNoGravity(true);
        xpReward = 6;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.ARMOR, 4).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, 0.2);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new Hover());
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Fighter.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Flies towards its goal, slower the closer it gets, and drifts to a stop. */
    @Override
    public void travel(Vec3 input) {
        if (!isAlive()) return;
        if (goal != null && !level().isClientSide()) {
            Vec3 way = goal.subtract(position());
            double far = way.length();
            if (far > 0.15) addDeltaMovement(way.scale(Math.min(0.055, far * 0.022) / far));
            if (horizontalCollision) addDeltaMovement(new Vec3(0, 0.05, 0)); // climbs over walls
        }
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().scale(0.88));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        leanBefore = lean;
        rollBefore = roll;
        Vec3 moved = position().subtract(xo, yo, zo);
        float yaw = yBodyRot * Mth.DEG_TO_RAD, ahead = (float) (-moved.x * Mth.sin(yaw) + moved.z * Mth.cos(yaw)), side = (float) (moved.x * Mth.cos(yaw) + moved.z * Mth.sin(yaw));
        lean = Mth.lerp(0.2F, lean, Math.clamp(ahead * 2.2F, -0.5F, 0.5F));
        roll = Mth.lerp(0.2F, roll, Math.clamp(side * 2.2F, -0.5F, 0.5F));
    }

    @Override
    protected void during(ServerLevel level, Move move, int age) {
        LivingEntity target = getTarget();
        if (move != Move.ZAP || target == null) return;
        face(target);
        if (age == 1) sound(ModSounds.DRONE_CHARGE.get(), 0.9F, 1);
        int since = age - move.hit;
        if (since < 0 || since >= 9 || since % 3 != 0) return;
        Vec3 from = beside(0.5, since % 2 == 0 ? 0.06 : -0.06, 0.12);
        shoot(level, Gun.SMART_RIFLE, from, ahead(target, from, BOLT_SPEED, 0.6F), BOLT, BOLT_SPEED, 2.5F);
        sound(ModSounds.DRONE_FIRE.get(), 0.8F, 1);
        Vec3 way = target.position().subtract(position()).normalize();
        addDeltaMovement(way.scale(-0.06));
    }

    @Override
    protected void finished(ServerLevel level, Move move) {
        super.finished(level, move);
        rest = 38 + random.nextInt(24);
    }

    /** A quickhack sends it somewhere. */
    public void flyTo(Vec3 place) { goal = place; }

    private class Hover extends Goal {
        private int think;

        Hover() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override public boolean canUse() { return true; }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target != null && target.isAlive()) {
                if (circle < 0) circle = (float) Mth.atan2(getZ() - target.getZ(), getX() - target.getX());
                circle += (getId() % 2 == 0 ? 1 : -1) * (busy() ? 0.008F : 0.028F);
                boolean sees = hasLineOfSight(target);
                double away = sees ? 6.5 : 3, up = 3.2 + Mth.sin(tickCount * 0.07F) * 0.5;
                goal = target.position().add(Mth.cos(circle) * away, up, Mth.sin(circle) * away);
                face(target);
                if (sees && !busy() && rest == 0 && distanceTo(target) < 16) begin(Move.ZAP);
                return;
            }
            circle = -1;
            if (home == null) home = blockPosition();
            if (--think > 0 && goal != null) return;
            think = 60 + random.nextInt(80);
            int x = home.getX() + random.nextInt(17) - 8, z = home.getZ() + random.nextInt(17) - 8;
            int ground = Math.min(level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), blockPosition().getY() + 6);
            goal = new Vec3(x + 0.5, Math.max(ground, home.getY() - 4) + 2.5 + random.nextFloat() * 2, z + 0.5);
            setYRot((float) (Mth.atan2(z - getZ(), x - getX()) * Mth.RAD_TO_DEG) - 90);
            setYBodyRot(getYRot());
            setYHeadRot(getYRot());
        }
    }

    /** Built against bullets, not against a fist or a blade. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FALL)) return false;
        boolean close = source.getDirectEntity() instanceof LivingEntity;
        boolean hurt = super.hurtServer(level, source, close ? amount * 1.5F : amount);
        if (hurt) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(0.5), getZ(), 8, 0.25, 0.15, 0.25, 0.25);
        return hurt;
    }

    /** Drops out of the air, spinning and smoking, and blows up when it lands. It harms nobody. */
    @Override
    protected void tickDeath() {
        deathTime++;
        setNoGravity(false);
        setDeltaMovement(getDeltaMovement().add(0, -0.055, 0).multiply(0.96, 1, 0.96));
        move(MoverType.SELF, getDeltaMovement());
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(0.6), getZ(), 2, 0.1, 0.1, 0.1, 0.01);
            if (deathTime % 3 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(0.5), getZ(), 5, 0.3, 0.2, 0.3, 0.3);
            if (deathTime > 4 && onGround() || deathTime >= 40) {
                level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(0.5), getZ(), 1, 0, 0, 0, 0);
                level.sendParticles(ParticleTypes.FLAME, getX(), getY(0.5), getZ(), 14, 0.2, 0.2, 0.2, 0.08);
                sound(ModSounds.DRONE_CRASH.get(), 1, 1);
                remove(Entity.RemovalReason.KILLED);
            }
        }
    }

    @Override protected void checkFallDamage(boolean ground, BlockState state, BlockPos pos) {}
    @Override public boolean onClimbable() { return false; }
    @Override protected SoundEvent getAmbientSound() { return ModSounds.DRONE_HUM.get(); }
    @Override public int getAmbientSoundInterval() { return 60; }
    @Override protected float getSoundVolume() { return 0.6F; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return ModSounds.DRONE_HURT.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.DRONE_DOWN.get(); }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        if (home != null) out.store("post", BlockPos.CODEC, home);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        home = in.read("post", BlockPos.CODEC).orElse(null);
    }
}
