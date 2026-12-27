package com.chromeneon.mob;

import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.entity.Burst;
import com.chromeneon.registry.ModEntities;
import com.chromeneon.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The boss of one small place. It belongs there: it doesn't follow you far, and when you run it goes back and gets its breath back.
 * Each one has something of its own that it always leaves behind.
 */
public abstract class Keeper extends Cyberpsycho {
    /** Ticks between a circle on the ground and what comes out of it. */
    public static final int WARNING = 32;
    private static final int LEASH = 26;
    private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(Keeper.class, EntityDataSerializers.BOOLEAN);

    private record Mark(Vec3 at, int due, float size, float damage) {}

    private final List<Mark> marks = new ArrayList<>();
    protected int first = 60, second = 140, third = 100; // ticks until its own moves can be used again
    private int openLeft;
    private boolean met;

    protected Keeper(EntityType<? extends Keeper> type, Level level, BossEvent.BossBarColor colour) {
        super(type, level);
        bar.setColor(colour);
        xpReward = 300;
    }

    /** What it always drops, once. */
    protected abstract ItemStack keepsake();
    /** The name of its goal. */
    protected abstract String goal();

    @Override protected void dress() {}
    @Override public void fit(int kit, int tier, int face) {}
    @Override protected Tier shine() { return Tier.GOLD; }
    @Override protected void wound(ServerLevel level, LivingEntity target) {}

    /** It only cares about players, and about whoever hits it. */
    @Override public boolean hates(LivingEntity other) { return other != this && other.isAlive() && !(other instanceof Fixer) && canAttack(other) && !(other instanceof Enemy && getTarget() != other); }

    @Override
    public void setTarget(LivingEntity target) {
        if (target != null && !(target instanceof Player) && target != getLastHurtByMob()) return;
        if (target != null && hasHome() && far(target)) return;
        super.setTarget(target);
        if (target instanceof Player && !met && level() instanceof ServerLevel level) {
            met = true;
            int players = 0;
            for (ServerPlayer player : level.players()) if (player.distanceToSqr(this) < 32 * 32 && !player.isSpectator()) players++;
            if (players > 1) { // a quarter more health for everyone after the first
                getAttribute(Attributes.MAX_HEALTH).setBaseValue(getAttributeBaseValue(Attributes.MAX_HEALTH) * (1 + 0.25 * Math.min(5, players - 1)));
                setHealth(getMaxHealth());
            }
        }
    }

    private boolean far(LivingEntity target) { return target.position().distanceToSqr(Vec3.atBottomCenterOf(getHomePosition())) > LEASH * LEASH; }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        first = Math.max(0, first - 1);
        second = Math.max(0, second - 1);
        third = Math.max(0, third - 1);
        if (openLeft > 0) {
            if (--openLeft == 0) entityData.set(OPEN, false);
            else if (tickCount % 4 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(0.7), getZ(), 3, 0.3, 0.4, 0.3, 0.1);
        }
        goOff(level);
        if (!hasHome()) return;
        if (getTarget() != null && far(getTarget())) super.setTarget(null);
        if (getTarget() != null) return;
        Vec3 home = Vec3.atBottomCenterOf(getHomePosition());
        if (tickCount % 20 == 0 && position().distanceToSqr(home) > 9) getNavigation().moveTo(home.x, home.y, home.z, 1);
        if (tickCount % 10 == 0 && getHealth() < getMaxHealth() && level.getNearestPlayer(this, LEASH) == null) heal(getMaxHealth() * 0.02F);
    }

    // ---- Circles on the ground ---------------------------------------------------------------------------------------

    /** Lights up a circle. Everyone who still stands in it when it is full gets hurt. */
    protected void mark(ServerLevel level, Vec3 at, float size, float damage) {
        at = floor(at);
        marks.add(new Mark(at, tickCount + WARNING, size, damage));
        Burst.spawn(level, Burst.Kind.MARK, shine(), at.add(0, 0.06, 0), 0, 0, size);
        level.playSound(null, at.x, at.y, at.z, ModSounds.MARKED.get(), getSoundSource(), 0.8F, 0.9F + random.nextFloat() * 0.2F);
    }

    private void goOff(ServerLevel level) {
        for (var each = marks.iterator(); each.hasNext(); ) {
            Mark mark = each.next();
            if (tickCount < mark.due) continue;
            each.remove();
            level.playSound(null, mark.at.x, mark.at.y, mark.at.z, ModSounds.MARK_BLAST.get(), getSoundSource(), 1, 0.9F + random.nextFloat() * 0.2F);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, mark.at.x, mark.at.y + 0.4, mark.at.z, 24, mark.size * 0.4, 0.3, mark.size * 0.4, 0.4);
            for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(mark.at, mark.at).inflate(mark.size + 1, 2.4, mark.size + 1)))
                if (hates(near) && near.position().subtract(mark.at).horizontalDistance() < mark.size + near.getBbWidth() * 0.3) strike(level, near, mark.damage, 0.5);
        }
    }

    /** The ground under a spot, or the spot itself if there is none close by. */
    protected Vec3 floor(Vec3 at) {
        var hit = level().clip(new net.minecraft.world.level.ClipContext(at.add(0, 1.2, 0), at.add(0, -5, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? at : hit.getLocation();
    }

    /** How far you can go from a spot in a direction before something solid is in the way. */
    protected double reach(Vec3 at, Vec3 way, double most) {
        var hit = level().clip(new net.minecraft.world.level.ClipContext(at, at.add(way.scale(most)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? most : hit.getLocation().distanceTo(at);
    }

    // ---- Help --------------------------------------------------------------------------------------------------------

    protected List<SecurityDrone> drones() { return level().getEntitiesOfClass(SecurityDrone.class, getBoundingBox().inflate(22), LivingEntity::isAlive); }

    protected void call(ServerLevel level, LivingEntity target, int many, double up) {
        sound(ModSounds.HACK_BEEP.get(), 1.4F, 0.8F);
        for (int i = 0; i < many; i++) {
            SecurityDrone drone = ModEntities.SECURITY_DRONE.get().create(level, EntitySpawnReason.MOB_SUMMONED);
            Vec3 at = beside(0.5, (i - (many - 1) / 2.0) * 2.6, up);
            if (drone == null || !level.noCollision(ModEntities.SECURITY_DRONE.get().getSpawnAABB(at.x, at.y, at.z))) continue;
            drone.snapTo(at.x, at.y, at.z, getYRot(), 0);
            if (hasHome()) drone.setHomeTo(getHomePosition(), 14);
            drone.setTarget(target);
            level.addFreshEntity(drone);
            level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 10, 0.3, 0.3, 0.3, 0.03);
        }
    }

    /** Worn out for a moment: it stands still and takes more. */
    protected void openFor(int ticks) {
        openLeft = ticks;
        rest = ticks;
        entityData.set(OPEN, true);
    }

    public boolean open() { return entityData.get(OPEN); }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (open() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) amount *= 1.35F;
        return super.hurtServer(level, source, amount);
    }

    @Override
    protected void credit(ServerLevel level) {
        Cyberware.goalNear(level, this, 48, goal(), "beaten");
        for (SecurityDrone drone : drones()) drone.hurtServer(level, damageSources().generic(), 100);
    }

    @Override
    protected void treasure(ServerLevel level) { spawnAtLocation(level, keepsake()); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(OPEN, false);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putBoolean("met", met);
        out.putDouble("full_health", getAttributeBaseValue(Attributes.MAX_HEALTH));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        float health = in.getFloatOr("Health", getHealth());
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(in.getDoubleOr("full_health", getAttributeBaseValue(Attributes.MAX_HEALTH)));
        super.readAdditionalSaveData(in);
        met = in.getBooleanOr("met", false);
        setHealth(Math.min(health, getMaxHealth()));
    }

}
