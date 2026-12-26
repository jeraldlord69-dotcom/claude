package com.chromeneon.weapon;

import com.chromeneon.cyberware.Quiet;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.entity.Burst;
import com.chromeneon.mob.Fighter;
import com.chromeneon.registry.ModEntities;
import com.chromeneon.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What comes out of a Projectile Launcher. It hurts everyone near the place it hits, but never blocks, and never whoever fired it. */
public class Rocket extends Projectile {
    private static final int LIFE = 60;
    private float damage = 8, reach = 2.5F;
    private Tier tier = Tier.COPPER;

    public Rocket(EntityType<? extends Rocket> type, Level level) { super(type, level); }

    public static void fire(LivingEntity by, Vec3 from, Vec3 way, float speed, float damage, float reach, Tier tier) {
        Rocket rocket = new Rocket(ModEntities.ROCKET.get(), by.level());
        rocket.setOwner(by);
        rocket.damage = damage;
        rocket.reach = reach;
        rocket.tier = tier;
        rocket.setPos(from.x, from.y, from.z);
        rocket.setDeltaMovement(way.normalize().scale(speed));
        rocket.turn();
        by.level().addFreshEntity(rocket);
    }

    private void turn() {
        Vec3 way = getDeltaMovement();
        setYRot((float) Math.toDegrees(Math.atan2(way.x, way.z)));
        setXRot((float) Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
        yRotO = getYRot();
        xRotO = getXRot();
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {}

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && target != getOwner() && !(getOwner() instanceof Fighter crook && target instanceof LivingEntity mob && !crook.hates(mob));
    }

    @Override
    public void tick() {
        super.tick();
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (level() instanceof ServerLevel level) {
            if (hit.getType() != HitResult.Type.MISS || tickCount > LIFE || isInWater()) {
                blow(level, hit.getType() == HitResult.Type.MISS ? position() : hit.getLocation());
                return;
            }
        } else {
            Vec3 way = getDeltaMovement();
            for (int i = 0; i < 3; i++) level().addParticle(i == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.SMOKE, getX() - way.x * i / 3, getY() - way.y * i / 3, getZ() - way.z * i / 3, 0, 0.01, 0);
        }
        setPos(position().add(getDeltaMovement()));
        setDeltaMovement(getDeltaMovement().add(0, -0.012, 0));
        turn();
    }

    private void blow(ServerLevel level, Vec3 at) {
        Entity owner = getOwner();
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 2, 0.4, 0.3, 0.4, 0);
        level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 24, 0.2, 0.2, 0.2, 0.12);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 10, 0.5, 0.4, 0.5, 0.02);
        Burst.spawn(level, Burst.Kind.BLAST, tier, at, 0, 0);
        level.playSound(null, at.x, at.y, at.z, ModSounds.ROCKET_BLAST.get(), SoundSource.PLAYERS, 1.6F, 0.95F + random.nextFloat() * 0.1F);
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(reach))) {
            Vec3 middle = near.position().add(0, near.getBbHeight() * 0.5, 0);
            double far = Math.max(0, middle.distanceTo(at) - near.getBbWidth() * 0.5);
            if (far > reach || near == owner || owner instanceof Fighter crook && !crook.hates(near) || owner instanceof ServerPlayer player && !Quiet.mayHurt(player, near)) continue;
            var source = damageSources().explosion(this, owner);
            float hurt = (float) (damage * (1 - 0.55 * far / reach));
            if (!near.hurtServer(level, source, hurt)) continue;
            Vec3 push = at.subtract(middle);
            near.knockback(0.7, push.x, push.z, source, hurt);
        }
        discard();
    }

    @Override public boolean shouldBeSaved() { return false; }
}
