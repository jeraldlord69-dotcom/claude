package com.chromeneon.entity;

import com.chromeneon.cyberware.Tier;
import com.chromeneon.registry.ModEntities;
import java.util.function.Consumer;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A short flash of light in the world, such as a shockwave or a cut. The server makes it, so everyone nearby sees the same one. */
public class Burst extends Entity {
    public enum Kind {
        JUMP(12), PUNCH(12), CUT(9), LEAP(12), SLASH(8), SHOCK(9), REVIVE(18), RAGE(14), SLAM(14), PULSE(18), BLAST(12), FURNACE(20), GLINT(7),
        /** For quickhacks. Their tier says which group of hacks it is. */
        HACK(16), HACK_WAVE(14), HACK_BLAST(16);

        public final int life; // in ticks

        Kind(int life) { this.life = life; }
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Burst.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TIER = SynchedEntityData.defineId(Burst.class, EntityDataSerializers.INT);

    /** Set on the player's own computer: runs once when a burst appears. */
    public static Consumer<Burst> onClientStart = burst -> {};

    public Burst(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static void spawn(ServerLevel level, Kind kind, Tier tier, Vec3 at, float yaw, float pitch) {
        Burst burst = new Burst(ModEntities.BURST.get(), level);
        burst.entityData.set(KIND, kind.ordinal());
        burst.entityData.set(TIER, tier.ordinal());
        burst.snapTo(at.x, at.y, at.z, yaw, pitch);
        level.addFreshEntity(burst);
    }

    public Kind kind() { return Kind.values()[Math.clamp(entityData.get(KIND), 0, Kind.values().length - 1)]; }
    public Tier tier() { return Tier.values()[Math.clamp(entityData.get(TIER), 0, 4)]; }

    @Override
    public void tick() {
        if (!level().isClientSide()) {
            if (tickCount > kind().life) discard();
        } else if (tickCount <= 1) {
            onClientStart.accept(this);
        }
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(KIND, 0).define(TIER, 0); }
    @Override protected void readAdditionalSaveData(ValueInput in) {}
    @Override protected void addAdditionalSaveData(ValueOutput out) {}
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean isIgnoringBlockTriggers() { return true; }
}
