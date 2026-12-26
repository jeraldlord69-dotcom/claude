package com.chromeneon.client.mob;

import com.chromeneon.mob.Fighter.Move;
import com.chromeneon.mob.Fixer;
import net.minecraft.util.Mth;

/** The fixer and the drone. */
public final class OtherModels {
    private OtherModels() {}

    /** One hand behind his back and his list in the other. When you trade he holds it out to you and taps on it. */
    public static class FixerModel extends PersonModel {
        public FixerModel() { super("fixer"); }

        @Override
        protected void stand(MobLook s, float breath) {
            show("hat", s.face == 2);
            show("ponytail", s.face == 0);
            float deal = s.doing == Fixer.DEALING ? ease(s.sinceMove / 12) : s.doing == Fixer.STANDING ? 1 - ease(s.sinceMove / 12) : 0;
            if (s.doing == Fixer.STANDING && s.time < 14) deal = 0; // he has only just arrived
            float tap = deal * Math.max(0, Mth.sin(s.ageInTicks * 0.16F)) * Math.max(0, Mth.sin(s.ageInTicks * 0.55F));
            turn("arm_r", Mth.lerp(deal, 22, -46 - 6 * tap), Mth.lerp(deal, 14, -34), Mth.lerp(deal, -4, 4));
            turn("fore_r", Mth.lerp(deal, -46, -66 - 14 * tap), Mth.lerp(deal, -34, 0), 0);
            turn("arm_l", Mth.lerp(deal, -12, -34), Mth.lerp(deal, 8, 16), -5 - breath * 0.6F);
            turn("fore_l", Mth.lerp(deal, -62, -48), Mth.lerp(deal, 12, 10), 0);
            level("arm_l", "fore_l", "tablet", Mth.lerp(deal, -34, -42));
            turn("head", 4 + 8 * deal * (0.5F + 0.5F * Mth.sin(s.ageInTicks * 0.045F)), 0, Mth.sin(s.ageInTicks * 0.021F) * 3);
            turn("body", 1 + 3 * deal, 0, Mth.sin(s.ageInTicks * 0.03F));
            turn("hips", 0, 0, 0);
            float wind = Mth.sin(s.ageInTicks * 0.06F) * 2 + 24 * Math.min(1, s.walkAnimationSpeed);
            turn("tail_r", 2 + wind, 0, 3);
            turn("tail_l", 2 + wind * 0.85F, 0, -3);
            if (s.doing != Fixer.LEAVING) return;
            float t = ease(s.sinceMove / 10); // a short nod, two fingers to his temple
            turn("head", 14 * t, 0, 0);
            turn("arm_r", -128 * t, 8 * t, 20 * t);
            turn("fore_r", -56 * t, 0, 0);
        }

        private static float ease(float t) {
            t = Math.clamp(t, 0, 1);
            return t * t * (3 - 2 * t);
        }
    }

    /** Leans into every turn. Its eye swells before it shoots, and the guns kick. */
    public static class DroneModel extends MeshModel {
        public DroneModel() { super("security_drone"); }

        @Override
        public void setupAnim(MobLook s) {
            super.setupAnim(s);
            float bob = Mth.sin(s.ageInTicks * 0.13F + s.seed) * 0.5F;
            shift("pod", 0, 1.6F + bob, 0);
            var pod = parts.get("pod");
            pod.xRot = s.lean;
            pod.zRot = s.roll;
            float dead = s.deathTime > 0 ? 1 : 0;
            pod.yRot += dead * s.deathTime * 0.55F;
            pod.zRot += dead * Mth.sin(s.deathTime * 0.5F) * 0.5F;
            for (int i = 0; i < 4; i++) {
                var rotor = parts.get("rotor_" + i);
                float speed = i % 2 == 0 ? 1.9F : -2.1F;
                rotor.yRot = dead > 0 ? speed * s.deathTime * Math.max(0.1F, 1 - s.deathTime / 24) : s.ageInTicks * speed;
                turn("wing_" + i, 0, 0, (i % 2 == 0 ? 1 : -1) * (Mth.sin(s.ageInTicks * 0.13F + s.seed + 0.7F) * 1.6F + dead * 14 * (i % 3)));
            }
            float charge = s.move == Move.ZAP ? Math.clamp(s.sinceMove / s.move.hit, 0, 1) : 0, since = s.sinceMove - Move.ZAP.hit;
            turn("eye", s.xRot - s.lean * Mth.RAD_TO_DEG, 0, 0);
            turn("gun", s.xRot - s.lean * Mth.RAD_TO_DEG, 0, 0);
            if (s.move != Move.ZAP) return;
            scale("eye", 1 + 0.14F * (since < 0 ? charge : Math.max(0, 1 - since / 10)));
            if (since < 0 && !s.calm) shift("pod", Mth.sin(s.ageInTicks * 5) * 0.12F * charge, 0, 0);
            if (since >= 0 && since < 9) parts.get("gun").z += 1.2F * Math.max(0, 1 - since % 3 / 2);
        }
    }
}
