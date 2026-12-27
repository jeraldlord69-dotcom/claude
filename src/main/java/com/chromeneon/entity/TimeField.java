package com.chromeneon.entity;

import com.chromeneon.cyberware.Stats;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.cyberware.TimeSlow;
import com.chromeneon.registry.ModEntities;
import java.util.function.Consumer;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The bubble of slowed time around someone using a Sandevistan. It has no body: it follows its owner,
 * TimeSlow asks it how slow things near it should be, and TimeFieldRenderer draws the afterimages.
 */
public class TimeField extends Entity {
    private static final int FADE = 6;   // ticks to ease in and out
    public static final int SANDEVISTAN = 0, KERENZIKOV = 1, REFLEXES = 2, FOCUS = 3; // what made it
    public static final int TRAIL = 26;  // ticks the afterimages take to vanish once time runs normally again
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(TimeField.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TIER = SynchedEntityData.defineId(TimeField.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(TimeField.class, EntityDataSerializers.INT);
    /** The world time at which it ends. */
    private static final EntityDataAccessor<Integer> LEFT = SynchedEntityData.defineId(TimeField.class, EntityDataSerializers.INT);

    /** Set by the client when the game starts. Records the afterimages. */
    public static Consumer<TimeField> onClientTick = field -> {};

    private int left = -1;

    public TimeField(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Refreshes this user's field, or makes one if it is missing. */
    public static void keep(LivingEntity owner, Tier tier, int ticks, int kind) {
        TimeField field = TimeSlow.find(owner);
        if (field != null && field.kind() != kind) { // a Sandevistan takes over from a dodge
            stop(owner);
            field = null;
        }
        if (field == null) {
            field = new TimeField(ModEntities.TIME_FIELD.get(), owner.level());
            field.entityData.set(OWNER, owner.getId());
            field.entityData.set(TIER, tier.ordinal());
            field.entityData.set(KIND, kind);
            field.follow(owner);
            field.entityData.set(LEFT, ticks);
            field.left = ticks;
            TimeSlow.add(field);
            ((ServerLevel) owner.level()).addFreshEntity(field);
        } else if (Math.abs(field.left - ticks) > 2 || field.tickCount % 20 < 10) { // also tells players who came closer later on
            field.entityData.set(LEFT, ticks);
            field.left = ticks;
        }
    }

    public static void stop(LivingEntity owner) {
        TimeField field = TimeSlow.find(owner);
        if (field == null || field.left <= 0) return;
        field.entityData.set(LEFT, 0);
        field.left = 0;
    }

    public int ownerId() { return entityData.get(OWNER); }
    public Entity owner() { return level().getEntity(ownerId()); }
    public int kind() { return entityData.get(KIND); }
    public Tier tier() { return Tier.values()[Math.clamp(entityData.get(TIER), 0, 4)]; }
    public boolean isRunning() { return left > 0 && !isRemoved(); }
    public int ticksLeft() { return left; }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> changed) {
        super.onSyncedDataUpdated(changed);
        if (LEFT.equals(changed) && level().isClientSide()) left = entityData.get(LEFT);
    }

    @Override
    public void tick() {
        if (level().isClientSide() && tickCount <= 1) TimeSlow.add(this);
        if (left > -TRAIL) left--;
        Entity owner = owner();
        if (owner != null) follow(owner);
        if (level().isClientSide()) onClientTick.accept(this);
        else if (left <= -TRAIL || owner == null || !owner.isAlive() && left > 0) discard();
    }

    private void follow(Entity owner) {
        setPos(owner.getX(), owner.getY(), owner.getZ());
    }

    /** How fast time runs for something at this spot: 1 is normal. Eases in and out at the start, the end and the edge. */
    public float speedAt(Entity target) {
        if (!isRunning()) return 1;
        boolean dodge = kind() != SANDEVISTAN;
        int ease = dodge ? 3 : FADE; // a dodge is over so soon that it has to bite at once
        float reach = dodge ? Stats.DODGE_REACH : Stats.slowReach(tier()), distance = Mth.sqrt((float) target.distanceToSqr(this));
        if (distance >= reach) return 1;
        float strength = Math.min(1, (tickCount + 1F) / ease) * Math.min(1, left / (float) ease) * Math.min(1, (reach - distance) / (reach * 0.2F));
        return Mth.lerp(strength, 1, kind() == FOCUS ? 0.75F : kind() == REFLEXES ? Stats.reflexSpeed(tier()) : dodge ? Stats.dodgeSpeed(tier()) : Stats.worldSpeed(tier()));
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(OWNER, -1).define(TIER, 0).define(KIND, 0).define(LEFT, 0); }
    @Override protected void readAdditionalSaveData(ValueInput in) {}
    @Override protected void addAdditionalSaveData(ValueOutput out) {}
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean isIgnoringBlockTriggers() { return true; }
}
