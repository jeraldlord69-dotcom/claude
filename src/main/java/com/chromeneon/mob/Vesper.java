package com.chromeneon.mob;

import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.entity.Burst;
import com.chromeneon.item.AttachmentItem;
import com.chromeneon.registry.ModEntities;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.Attachment;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Vesper Null went into the servers years ago and never quite came back. Her drones shield her, so shoot those first, and keep moving. */
public class Vesper extends Keeper {
    public static final float SIZE = 1.06F, SHIELD = 0.25F;
    private static final double RANGE = 26;
    private Vec3 from = Vec3.ZERO, way = Vec3.ZERO;
    private int told, blink;

    public Vesper(EntityType<? extends Vesper> type, Level level) { super(type, level, BossEvent.BossBarColor.PURPLE); }

    public static AttributeSupplier.Builder attributes() {
        return Cyberpsycho.attributes().add(Attributes.MAX_HEALTH, 230).add(Attributes.ATTACK_DAMAGE, 7).add(Attributes.ARMOR, 6);
    }

    @Override public boolean has(ImplantType type) { return type == ImplantType.CYBERDECK; }
    @Override protected Tier shine() { return Tier.NETHERITE; }
    @Override protected ItemStack keepsake() { return AttachmentItem.of(Attachment.JAMMER); }
    @Override protected String goal() { return "vesper"; }
    public boolean shielded() { return !drones().isEmpty(); }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(getTarget() != null && distanceTo(getTarget()) < 9 ? 0.02 : 0.2); // she likes to keep away
        told = Math.max(0, told - 1);
        blink = Math.max(0, blink - 1);
        if (tickCount % 5 == 0) for (SecurityDrone drone : drones()) { // you can see where the shield comes from
            Vec3 a = drone.position().add(0, 0.3, 0), b = position().add(0, 1.3, 0);
            for (int i = 0; i < 5; i++) {
                Vec3 at = a.lerp(b, random.nextDouble());
                level.sendParticles(ParticleTypes.WITCH, at.x, at.y, at.z, 0, 0, 0, 0, 0);
            }
        }
    }

    @Override
    protected boolean plan(LivingEntity target, double far, boolean sees) {
        boolean works = !com.chromeneon.cyberware.Deck.broken(this);
        if (works && blink == 0 && (far < 4.5 || !sees && far > 6)) {
            blink = 90 - 15 * phase();
            begin(Move.BLINK);
        } else if (works && third == 0 && drones().isEmpty()) {
            third = 560 - 60 * phase();
            begin(Move.CALL);
        } else if (works && first == 0 && far < 24) {
            first = 190 - 30 * phase();
            begin(Move.SURGE);
        } else if (second == 0 && sees && far < RANGE) {
            second = 66 - 10 * phase();
            begin(Move.JOLT);
        }
        return true;
    }

    @Override
    protected void during(ServerLevel level, Move move, int age) {
        LivingEntity target = getTarget();
        getNavigation().stop();
        switch (move) {
            case SURGE -> { // circles where you are, and where you are about to be
                face(target);
                if (age == 1) sound(ModSounds.PSYCHO_CHARGE.get(), 1.2F, 1.2F);
                if (target == null || age != 8 && age != 16 && (age != 24 || phase() < 2) && (age != 32 || phase() < 3)) return;
                Vec3 at = target.position().add(target.getKnownMovement().multiply(1, 0, 1).scale(age == 8 ? 0 : 14));
                mark(level, at, 2.3F, 9);
                for (int i = 0; i < phase(); i++) {
                    double a = random.nextDouble() * Math.PI * 2, r = 3.4 + random.nextDouble() * 2.6;
                    mark(level, at.add(Math.cos(a) * r, 0, Math.sin(a) * r), 1.7F, 9);
                }
            }
            case JOLT -> {
                int lock = move.hit - 9;
                if (age <= lock && target != null) {
                    face(target);
                    from = beside(0.7, 0.3, 1.5);
                    way = target.position().add(0, target.getBbHeight() * 0.55, 0).subtract(from).normalize();
                }
                if (age == lock) {
                    Burst.spawn(level, Burst.Kind.LINE, shine(), from, yaw(way), pitch(way), (float) reach(from, way, RANGE));
                    sound(ModSounds.SMART_LOCK.get(), 1.2F, 1.2F);
                }
                if (age != move.hit) return;
                double length = reach(from, way, RANGE);
                Vec3 to = from.add(way.scale(length));
                sound(ModSounds.JOLT.get(), 1.5F, 1);
                Burst.spawn(level, Burst.Kind.BEAM, shine(), from, yaw(way), pitch(way), (float) length);
                for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1))) {
                    if (!hates(near) || near.getBoundingBox().inflate(0.3).clip(from, to).isEmpty() || !strike(level, near, 8, 0.4)) continue;
                    if (near instanceof ServerPlayer player && phase() >= 2 && Cyberware.of(player).jam(player)) player.sendOverlayMessage(Component.translatable("hud.chromeneon.jammed").withColor(0xFF4D5E));
                }
            }
            case BLINK -> {
                if (age == 1) {
                    sound(ModSounds.ROOK_CASTLE.get(), 1, 1.4F);
                    Burst.spawn(level, Burst.Kind.HACK, shine(), position().add(0, 1.1, 0), getYRot(), 0);
                }
                if (age != move.hit) return;
                BlockPos middle = hasHome() ? getHomePosition() : blockPosition(), best = null;
                double most = -1;
                for (int i = 0; i < 6; i++) { // the furthest of a few spots
                    BlockPos at = Spots.near(level, middle, 3, 8, ModEntities.VESPER.get());
                    if (at == null || Math.abs(at.getY() - middle.getY()) > 2) continue;
                    double away = target == null ? 1 : at.distToCenterSqr(target.position());
                    if (away <= most) continue;
                    most = away;
                    best = at;
                }
                if (best == null) return;
                level.sendParticles(ParticleTypes.WITCH, getX(), getY(0.5), getZ(), 30, 0.3, 0.7, 0.3, 0.1);
                teleportTo(best.getX() + 0.5, best.getY(), best.getZ() + 0.5);
                face(target);
                sound(ModSounds.ROOK_SWAP.get(), 1, 1.35F);
                Burst.spawn(level, Burst.Kind.HACK_WAVE, shine(), position().add(0, 0.2, 0), getYRot(), 0);
            }
            case CALL -> {
                if (age == 4) sound(ModSounds.DRONE_CHARGE.get(), 1.3F, 0.9F);
                if (age == move.hit) call(level, target, phase() == 3 ? 3 : 2, 2.2);
            }
            default -> super.during(level, move, age);
        }
    }

    private static float yaw(Vec3 way) { return (float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG); }
    private static float pitch(Vec3 way) { return (float) (-Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG); }

    @Override
    protected void finished(ServerLevel level, Move move) {
        super.finished(level, move);
        if (move == Move.SURGE) openFor(30);
        if (move == Move.JOLT) rest = 14;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !shielded()) return super.hurtServer(level, source, amount);
        if (told == 0) {
            told = 60;
            sound(ModSounds.SHIELDED.get(), 1, 1);
            Burst.spawn(level, Burst.Kind.GLINT, shine(), position().add(0, 1.2, 0), getYRot(), 0);
            if (source.getEntity() instanceof ServerPlayer player) player.sendOverlayMessage(Component.translatable("hud.chromeneon.shielded").withColor(0xDE60FF));
        }
        return super.hurtServer(level, source, amount * SHIELD);
    }

    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() { return ModSounds.VESPER_IDLE.get(); }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return ModSounds.VESPER_DEATH.get(); }
}
