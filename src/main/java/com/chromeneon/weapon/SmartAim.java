package com.chromeneon.weapon;

import com.chromeneon.cyberware.Quiet;
import com.chromeneon.cyberware.Skills;
import com.chromeneon.cyberware.Stats;
import com.chromeneon.cyberware.Tier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Picks who a smart round flies to. Your screen and the server use the same rule, so the brackets never lie. */
public final class SmartAim {
    private static final float ON_PURPOSE = 2.5F; // animals, villagers and players are only chosen when you point right at them

    public static LivingEntity find(Player shooter, float yaw, float pitch, boolean aiming, Tier link) {
        return other(shooter, yaw, pitch, aiming, link, null);
    }

    /** The best one besides this one. */
    public static LivingEntity other(Player shooter, float yaw, float pitch, boolean aiming, Tier link, LivingEntity not) {
        Skills skills = Skills.of(shooter);
        int range = Gun.SMART_RANGE + Stats.linkRange(link);
        float cone = (aiming ? Gun.SMART_CONE_AIMED : Gun.SMART_CONE) + Stats.linkCone(link);
        return skills == null ? find(shooter, yaw, pitch, range, cone, not) : find(shooter, yaw, pitch, Math.round(range * skills.perk.lockRange()), cone * skills.perk.lockCone(), not);
    }

    public static LivingEntity find(Player shooter, float yaw, float pitch, int range, float cone) { return find(shooter, yaw, pitch, range, cone, null); }

    private static LivingEntity find(Player shooter, float yaw, float pitch, int range, float cone, LivingEntity not) {
        Vec3 eye = shooter.getEyePosition(), look = Vec3.directionFromRotation(pitch, yaw);
        LivingEntity best = null;
        double least = Double.MAX_VALUE;
        for (LivingEntity mob : shooter.level().getEntitiesOfClass(LivingEntity.class, shooter.getBoundingBox().inflate(range))) {
            if (mob == shooter || mob == not || !mob.isAlive() || mob.isSpectator() || !mob.isPickable() || mob instanceof ArmorStand || shooter.isAlliedTo(mob) || mob.isInvisibleTo(shooter)) continue;
            if (mob instanceof OwnableEntity pet && pet.getOwner() == shooter || mob instanceof Player other && Quiet.hidden(other)) continue;
            Vec3 way = middle(mob).subtract(eye);
            double far = way.length();
            if (far > range || far < 0.5) continue;
            double angle = Math.toDegrees(Math.acos(Math.clamp(way.dot(look) / far, -1, 1)));
            // Big or close things fill more of your view, so their edge counts, not only their middle
            angle = Math.max(0, angle - Math.toDegrees(Math.atan2(mob.getBbWidth() * 0.5, far)));
            boolean enemy = isEnemy(mob);
            if (angle > (enemy ? cone : ON_PURPOSE)) continue;
            double score = angle + far * 0.08 + (enemy ? 0 : 100); // enemies always come first
            if (score < least && shooter.hasLineOfSight(mob)) {
                least = score;
                best = mob;
            }
        }
        return best;
    }

    public static boolean isEnemy(LivingEntity mob) { return mob instanceof Enemy && !(mob instanceof NeutralMob) || mob instanceof NeutralMob angry && angry.isAngry(); }
    public static Vec3 middle(LivingEntity mob) { return mob.position().add(0, mob.getBbHeight() * 0.6, 0); }

    private SmartAim() {}
}
