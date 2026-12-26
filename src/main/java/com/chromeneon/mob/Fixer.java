package com.chromeneon.mob;

import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.menu.FixerMenu;
import com.chromeneon.registry.ModEntities;
import com.chromeneon.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Knows everyone, sells everything, and hands out the jobs nobody wants. Comes when you call him, and walks through the city by himself now and then. */
public class Fixer extends PathfinderMob {
    /** What he is doing with his hands. */
    public static final int STANDING = 0, DEALING = 1, LEAVING = 2;
    private static final EntityDataAccessor<Integer> DOING = SynchedEntityData.defineId(Fixer.class, EntityDataSerializers.INT);
    public static final int STAY = 12000, FADE = 24; // half a day, and how long he takes to vanish

    private long seed;
    private int[] sold = {};
    private List<Offer> offers;
    private int left = STAY;
    private final List<Player> customers = new ArrayList<>();
    /** On screen: the tick at which he began what he is doing. */
    public int since;

    public Fixer(EntityType<? extends Fixer> type, Level level) {
        super(type, level);
        seed = random.nextLong();
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.26); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Deal());
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.7));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8, 0.05F));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    /** Stands still and looks at whoever is reading his list. */
    private class Deal extends Goal {
        Deal() { setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return !customers.isEmpty() || doing() == LEAVING; }
        @Override public void start() { getNavigation().stop(); }
        @Override public void tick() {
            getNavigation().stop();
            if (!customers.isEmpty()) getLookControl().setLookAt(customers.getFirst(), 30, 30);
        }
    }

    public int doing() { return entityData.get(DOING); }
    private void doing(int what) { entityData.set(DOING, what); }

    // ---- The shop ----------------------------------------------------------------------------------------------------

    public List<Offer> offers() {
        if (offers == null) offers = Offer.list(seed);
        if (sold.length != offers.size()) sold = java.util.Arrays.copyOf(sold, offers.size());
        return offers;
    }

    public int left(int offer) { return offers().get(offer).stock() - sold[offer]; }

    public void sold(ServerPlayer player, int offer) {
        sold[offer]++;
        level().playSound(null, getX(), getEyeY(), getZ(), ModSounds.FIXER_DEAL.get(), getSoundSource(), 0.8F, 1);
        Cyberware.giveGoal(player, "fixer", "dealt");
        left = Math.max(left, 600);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !isAlive() || doing() == LEAVING) return InteractionResult.PASS;
        if (player instanceof ServerPlayer known) {
            level().playSound(null, getX(), getEyeY(), getZ(), ModSounds.FIXER_HELLO.get(), getSoundSource(), 0.9F, 1);
            known.openMenu(new SimpleMenuProvider((id, inventory, p) -> new FixerMenu(id, inventory, this), getDisplayName()), data -> FixerMenu.write(new net.minecraft.network.RegistryFriendlyByteBuf(data, level().registryAccess()), this));
        }
        return InteractionResult.SUCCESS;
    }

    public void opened(Player player) {
        customers.add(player);
        if (doing() == STANDING) doing(DEALING);
    }

    public void closed(Player player) {
        customers.remove(player);
        if (customers.isEmpty() && doing() == DEALING) doing(STANDING);
    }

    // ---- Coming and going --------------------------------------------------------------------------------------------

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        customers.removeIf(p -> !(p.containerMenu instanceof FixerMenu) || !p.isAlive());
        if (customers.isEmpty() && doing() == DEALING) doing(STANDING);
        if (doing() == LEAVING) {
            if (--left <= 0) discard();
        } else if (customers.isEmpty() && --left <= 0) leave();
    }

    /** Bends the light around himself and is gone. */
    public void leave() {
        if (doing() == LEAVING || !(level() instanceof ServerLevel level)) return;
        doing(LEAVING);
        left = FADE;
        level.playSound(null, getX(), getEyeY(), getZ(), ModSounds.CAMO_ON.get(), getSoundSource(), 0.9F, 0.9F);
    }

    /** Looks for a free spot at this distance from someone, and arrives there. Null if there is no room. */
    public static Fixer arrive(ServerLevel level, Player near, int least, int most) {
        Fixer fixer = new Fixer(ModEntities.FIXER.get(), level);
        BlockPos at = null;
        for (int attempt = 0; attempt < 16; attempt++) { // somewhere you can walk to if possible, not on a roof or behind a wall
            BlockPos spot = Spots.near(level, near.blockPosition(), least, most, ModEntities.FIXER.get());
            if (spot == null) break;
            if (at == null || Math.abs(spot.getY() - near.getBlockY()) < Math.abs(at.getY() - near.getBlockY())) at = spot;
            fixer.snapTo(Vec3.atBottomCenterOf(spot));
            fixer.setOnGround(true);
            var way = fixer.getNavigation().createPath(near.blockPosition(), 1, 48);
            if (way == null || !way.canReach()) continue;
            at = spot;
            break;
        }
        if (at == null) return null;
        Vec3 way = near.position().subtract(Vec3.atBottomCenterOf(at));
        float yaw = (float) (net.minecraft.util.Mth.atan2(-way.x, way.z) * net.minecraft.util.Mth.RAD_TO_DEG);
        fixer.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0);
        fixer.setYBodyRot(yaw);
        fixer.setYHeadRot(yaw);
        fixer.setHomeTo(at, 7);
        level.addFreshEntity(fixer);
        level.playSound(null, fixer.getX(), fixer.getEyeY(), fixer.getZ(), ModSounds.CAMO_OFF.get(), fixer.getSoundSource(), 1, 0.9F);
        level.sendParticles(ParticleTypes.END_ROD, fixer.getX(), fixer.getY(0.5), fixer.getZ(), 16, 0.3, 0.6, 0.3, 0.02);
        return fixer;
    }

    /** Nobody lays a hand on him: he is gone before the second blow. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(level, source, amount);
        if (source.getEntity() instanceof LivingEntity by && doing() != LEAVING) {
            if (by instanceof ServerPlayer player) player.sendOverlayMessage(Component.translatable("entity.chromeneon.fixer.insulted").withColor(0xFFBA5C));
            leave();
        }
        return false;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> changed) {
        super.onSyncedDataUpdated(changed);
        if (DOING.equals(changed)) since = tickCount;
    }

    @Override protected SoundEvent getAmbientSound() { return doing() == STANDING ? ModSounds.FIXER_IDLE.get() : null; }
    @Override public int getAmbientSoundInterval() { return 320; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean canBeLeashed() { return false; }
    @Override public boolean canUsePortal(boolean ignorePassenger) { return false; }
    @Override protected void checkFallDamage(boolean ground, BlockState state, BlockPos pos) {}

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(DOING, STANDING);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putLong("list", seed);
        out.putIntArray("sold", sold);
        out.putInt("stays", left);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        seed = in.getLongOr("list", seed);
        sold = in.getIntArray("sold").orElse(sold);
        left = in.getIntOr("stays", STAY);
        offers = null;
    }
}
