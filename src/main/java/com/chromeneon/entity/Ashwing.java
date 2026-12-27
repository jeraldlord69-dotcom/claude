package com.chromeneon.entity;

import com.chromeneon.registry.ModEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Ashwing, hovering by your shoulder. Only the player who carries her shard is told about her, so nobody else sees her. */
public class Ashwing extends Entity {
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(Ashwing.class, EntityDataSerializers.INT);
    /** Set on the player's own computer: whether you look through your own eyes, so she can stay out of the middle of your view. */
    public static java.util.function.BooleanSupplier ownEyes = () -> false;
    private ServerPlayer owner;

    public Ashwing(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static Ashwing beside(ServerPlayer owner) {
        Ashwing one = new Ashwing(ModEntities.ASHWING.get(), owner.level());
        one.owner = owner;
        one.entityData.set(OWNER, owner.getId());
        one.snapTo(owner.getX(), owner.getEyeY(), owner.getZ(), owner.getYRot(), 0);
        owner.level().addFreshEntity(one);
        return one;
    }

    @Override public boolean broadcastToPlayer(ServerPlayer player) { return player == owner; }

    /** Where she wants to be: to the left, a little above your eyes, and further ahead when that is what you see with. */
    private static Vec3 place(Player owner, float age) {
        double yaw = Math.toRadians(owner.getYRot()), size = owner.getScale(), left = 1.25 * size, ahead = ownEyes.getAsBoolean() ? 2.1 * size : 0.15, up = 0.22 + 0.09 * Math.sin(age * 0.07);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        return owner.getEyePosition().add(fx * ahead + fz * left, up, fz * ahead - fx * left);
    }

    @Override
    public void tick() {
        if (level().isClientSide()) {
            if (!(level().getEntity(entityData.get(OWNER)) instanceof Player host)) return;
            xo = xOld = getX();
            yo = yOld = getY();
            zo = zOld = getZ();
            yRotO = getYRot();
            Vec3 to = place(host, tickCount), next = position().lerp(to, position().distanceToSqr(to) > 100 ? 1 : 0.32);
            setPos(next);
            setYRot(net.minecraft.util.Mth.rotLerp(0.25F, getYRot(), host.getYRot() + 24)); // half turned towards what you look at
        } else if (owner == null || owner.isRemoved() || !owner.isAlive() || owner.level() != level() || owner.isSpectator() || !com.chromeneon.cyberware.Cyberware.of(owner).guest.carried) discard();
        else setPos(owner.getX(), owner.getEyeY(), owner.getZ());
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(OWNER, 0); }
    @Override protected void readAdditionalSaveData(ValueInput in) {}
    @Override protected void addAdditionalSaveData(ValueOutput out) {}
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean isIgnoringBlockTriggers() { return true; }
}
