package com.chromeneon.weapon;

import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.item.KnifeItem;
import com.chromeneon.network.DamageCounter;
import com.chromeneon.network.Network;
import com.chromeneon.registry.ModEntities;
import com.chromeneon.registry.ModItems;
import com.chromeneon.registry.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A throwing knife on its way. It stays where it lands for a while, and walking over it puts it back in your hand at once. */
public class ThrownKnife extends Projectile implements ItemSupplier {
    public static final float DAMAGE = 8, HEAD = 1.75F;
    private static final int LIES = 200;
    private static final EntityDataAccessor<Boolean> STUCK = SynchedEntityData.defineId(ThrownKnife.class, EntityDataSerializers.BOOLEAN);

    private ItemStack shown = ItemStack.EMPTY;
    private int lying;
    private boolean struck;

    public ThrownKnife(EntityType<? extends ThrownKnife> type, Level level) { super(type, level); }

    public static ThrownKnife toss(LivingEntity by, ItemStack stack, Vec3 from, Vec3 to) {
        ThrownKnife knife = new ThrownKnife(ModEntities.THROWN_KNIFE.get(), by.level());
        knife.setOwner(by);
        knife.shown = stack.copyWithCount(1);
        knife.setPos(from.x, from.y, from.z);
        knife.setDeltaMovement(to.subtract(from).normalize().scale(2.1));
        by.level().addFreshEntity(knife);
        return knife;
    }

    public boolean stuck() { return entityData.get(STUCK); }

    @Override
    public ItemStack getItem() {
        if (shown.isEmpty()) shown = new ItemStack(ModItems.THROWING_KNIFE.get());
        return shown;
    }

    @Override
    public void tick() {
        super.tick();
        if (stuck()) {
            if (level().isClientSide()) return;
            if (++lying > LIES) discard();
            else if (lying > 4 && getOwner() instanceof ServerPlayer player && player.isAlive() && player.getBoundingBox().inflate(0.8, 0.5, 0.8).contains(position())) {
                if (player.getCooldowns().isOnCooldown(new ItemStack(ModItems.THROWING_KNIFE.get()))) {
                    KnifeItem.ready(player);
                    if (struck) Cyberware.of(player).skills.perk.retrieved();
                    level().playSound(null, getX(), getY(), getZ(), net.minecraft.sounds.SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.3F, 1.6F);
                }
                discard();
            }
            return;
        }
        setDeltaMovement(getDeltaMovement().add(0, -0.035, 0).scale(isInWater() ? 0.75 : 0.99));
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() == HitResult.Type.MISS) {
            setPos(position().add(getDeltaMovement()));
            if (!level().isClientSide() && tickCount > 100) discard();
            return;
        }
        Vec3 way = getDeltaMovement();
        setPos(hit.getLocation().subtract(way.normalize().scale(0.1)));
        if (!(level() instanceof ServerLevel level)) {
            setDeltaMovement(way.scale(0.01));
            return;
        }
        if (hit instanceof net.minecraft.world.phys.EntityHitResult into) strike(level, into.getEntity(), way);
        else level.playSound(null, getX(), getY(), getZ(), ModSounds.KNIFE_STICK.get(), SoundSource.PLAYERS, 0.8F, 1);
        if (hit instanceof net.minecraft.world.phys.EntityHitResult) { // it falls to the ground there
            var ground = level.clip(new net.minecraft.world.level.ClipContext(position(), position().add(0, -5, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
            if (ground.getType() != HitResult.Type.MISS) setPos(ground.getLocation().add(0, 0.06, 0));
        }
        setDeltaMovement(way.normalize().scale(0.001)); // still says where it points
        entityData.set(STUCK, true);
        needsSync = true;
    }

    private void strike(ServerLevel level, Entity target, Vec3 way) {
        boolean head = target instanceof LivingEntity && target.getBbHeight() > 1 && getY() > target.getEyeY() - target.getBbHeight() * 0.1;
        var source = damageSources().trident(this, getOwner());
        DamageCounter.strong = head;
        boolean hurt = target.hurtServer(level, source, DAMAGE * (head ? HEAD : 1));
        DamageCounter.strong = false;
        struck = hurt;
        level.playSound(null, getX(), getY(), getZ(), ModSounds.KATANA_CUT.get(), SoundSource.PLAYERS, 0.7F, 1.25F);
        if (hurt && target instanceof LivingEntity mob) mob.knockback(0.2, -way.x, -way.z, source, DAMAGE);
        if (hurt && getOwner() instanceof ServerPlayer player) Network.hit(player, !target.isAlive() ? 2 : head ? 1 : 0);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(STUCK, false); }
    @Override protected void readAdditionalSaveData(ValueInput in) {}
    @Override protected void addAdditionalSaveData(ValueOutput out) {}
    @Override public boolean shouldBeSaved() { return false; }
}
