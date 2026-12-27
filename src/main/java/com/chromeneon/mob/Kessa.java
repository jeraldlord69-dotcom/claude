package com.chromeneon.mob;

import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.entity.Burst;
import com.chromeneon.registry.ModItems;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.Gun;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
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

/** Kessa Vale keeps an old shrine and one very good sword. When she stands perfectly still with her hand on it, don't touch her: whoever hits her then gets cut down. */
public class Kessa extends Keeper {
    public static final float SIZE = 1.04F;
    private static final double DRAW = 12; // how far one draw of the sword carries her
    private Vec3 way = Vec3.ZERO;
    private double length;
    private boolean provoked;

    public Kessa(EntityType<? extends Kessa> type, Level level) { super(type, level, BossEvent.BossBarColor.WHITE); }

    public static AttributeSupplier.Builder attributes() {
        return Cyberpsycho.attributes().add(Attributes.MAX_HEALTH, 270).add(Attributes.ATTACK_DAMAGE, 9).add(Attributes.ARMOR, 8);
    }

    @Override public boolean has(ImplantType type) { return type == ImplantType.SANDEVISTAN || type == ImplantType.KERENZIKOV; }
    @Override protected Tier shine() { return Tier.IRON; }
    @Override protected ItemStack keepsake() { return new ItemStack(ModItems.STILL_BLADE.get()); }
    @Override protected String goal() { return "kessa"; }

    @Override
    protected boolean plan(LivingEntity target, double far, boolean sees) {
        if (first == 0 && sees && far > 1.2 && far < DRAW - 1 && onGround()) {
            first = 150 - 25 * phase();
            begin(Move.IAI);
        } else if (second == 0 && phase() >= 2 && sees && far < 15) {
            second = 260 - 30 * phase();
            begin(Move.STANCE);
        } else if (third == 0 && sees && far < 5) {
            third = 200;
            begin(Move.FAN);
        } else return false;
        return true;
    }

    @Override
    protected void during(ServerLevel level, Move move, int age) {
        LivingEntity target = getTarget();
        switch (move) {
            case IAI -> { // a thin line on the ground shows where she will go
                getNavigation().stop();
                int lock = move.hit - 10;
                if (age <= lock) {
                    face(target);
                    way = target == null ? Vec3.directionFromRotation(0, getYRot()) : target.position().subtract(position()).multiply(1, 0, 1).normalize();
                }
                if (age == 1) sound(ModSounds.KATANA_DRAW.get(), 1, 0.8F);
                if (age == lock) {
                    length = path();
                    Burst.spawn(level, Burst.Kind.LINE, shine(), position().add(0, 0.12, 0), getYRot(), 0, (float) length);
                    sound(ModSounds.IAI.get(), 1.3F, 1);
                }
                if (age != move.hit) return;
                Vec3 start = position(), end = start.add(way.scale(length));
                sound(ModSounds.KATANA_SWING.get(), 1.4F, 0.7F);
                for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(1.3, 1.5, 1.3))) {
                    Vec3 at = near.position().subtract(start);
                    double along = Math.clamp(at.x * way.x + at.z * way.z, 0, length);
                    if (hates(near) && start.add(way.scale(along)).subtract(near.position()).horizontalDistance() < 1.05 + near.getBbWidth() * 0.5 && strike(level, near, 13, 0.5)) sound(ModSounds.KATANA_CUT.get(), 1, 0.7F);
                }
                for (double at = 0.5; at < length; at += 1.6) Burst.spawn(level, Burst.Kind.SLASH, shine(), start.add(way.scale(at)).add(0, 1.1, 0), getYRot(), 0);
                teleportTo(end.x, end.y, end.z);
                level.sendParticles(ParticleTypes.CLOUD, start.x, start.y + 0.2, start.z, 10, 0.3, 0.1, 0.3, 0.05);
            }
            case STANCE -> {
                getNavigation().stop();
                face(target);
                if (age == 1) {
                    provoked = false;
                    sound(ModSounds.STANCE.get(), 1.3F, 1);
                }
                if (age % 6 == 0) level.sendParticles(ParticleTypes.END_ROD, getX(), getY(0.5), getZ(), 1, 0.5, 0.6, 0.5, 0.01);
                if (provoked && target != null) {
                    provoked = false;
                    begin(Move.IAI);
                }
            }
            case FAN -> { // springs back and throws a hand of blades
                if (age < move.hit) face(target);
                if (age == 5) {
                    Vec3 look = Vec3.directionFromRotation(0, getYRot());
                    setDeltaMovement(look.x * -0.9, 0.36, look.z * -0.9);
                    needsSync = true;
                    sound(ModSounds.DODGE.get(), 1, 1);
                }
                if (age != move.hit || target == null) return;
                Vec3 hand = beside(0.6, -0.4, 1.4), out = ahead(target, hand, 1.7F, 0.4F).subtract(hand);
                int blades = 3 + 2 * (phase() - 1);
                for (int i = 0; i < blades; i++) shoot(level, Gun.PISTOL, hand, hand.add(out.yRot((i - (blades - 1) / 2F) * 0.14F)), 4, 1.7F, 0.5F);
                sound(ModSounds.KATANA_DRAW.get(), 1, 1.3F);
            }
            default -> super.during(level, move, age);
        }
    }

    /** As far as she can go in a straight line and still stand on something. */
    private double path() {
        double most = reach(position().add(0, 0.7, 0), way, DRAW) - 0.5;
        for (double at = most; at > 1; at -= 0.5) {
            Vec3 spot = position().add(way.scale(at));
            if (level().noCollision(this, getBoundingBox().move(way.scale(at)).deflate(0.05)) && !level().noCollision(this, getBoundingBox().move(way.scale(at)).move(0, -0.6, 0))) return at;
        }
        return 0.1;
    }

    @Override
    protected void finished(ServerLevel level, Move move) {
        super.finished(level, move);
        if (move != Move.IAI) return;
        LivingEntity target = getTarget();
        if (phase() == 3 && target != null && distanceTo(target) < DRAW && random.nextInt(5) < 2) begin(Move.IAI);
        else openFor(24);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (move() == Move.STANCE && age() >= Move.STANCE.hit && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && source.getEntity() instanceof LivingEntity by && by != this) {
            if (!provoked) {
                sound(ModSounds.KATANA_DEFLECT.get(), 1.2F, 0.9F);
                Burst.spawn(level, Burst.Kind.GLINT, shine(), position().add(0, 1.3, 0), getYRot(), 0);
            }
            provoked = true;
            if (hates(by)) setTarget(by);
            return false;
        }
        return super.hurtServer(level, source, amount);
    }

    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() { return ModSounds.KESSA_IDLE.get(); }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return ModSounds.KESSA_DEATH.get(); }
}
