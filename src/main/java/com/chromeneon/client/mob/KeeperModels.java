package com.chromeneon.client.mob;

import com.chromeneon.mob.Fighter.Move;
import com.chromeneon.mob.Matron;
import net.minecraft.util.Mth;

/** The bosses of the small places: Grist, Vesper Null, Kessa Vale and the Matron. */
public final class KeeperModels {
    private KeeperModels() {}

    /** Leans on his hammer when he is tired, and drags it behind him when he isn't. */
    public static class Grist extends PsychoModel {
        public Grist() {
            super("grist");
            clips.put(Move.QUAKE, new Clip()
                    .at(0).turn("body", 4, 0, 0).turn("head", 0, 0, 0).turn("arm_r", -10, 0, 8).turn("fore_r", -30, 0, 0).turn("blade", 40, 0, 0).turn("arm_l", -10, 0, -12).turn("fore_l", -20, 0, 0)
                    .at(12).turn("body", -14, 16, 0).turn("head", 6, -10, 0).turn("arm_r", -168, 0, 12).turn("fore_r", -52, 0, 0).turn("blade", 62, 0, 0).turn("arm_l", -150, 0, -18).turn("fore_l", -40, 0, 0)
                    .at(21).turn("body", -20, 20, 0).turn("head", 12, -12, 0).turn("arm_r", -178, 0, 14).turn("fore_r", -58, 0, 0).turn("blade", 58, 0, 0).turn("arm_l", -160, 0, -18).turn("fore_l", -44, 0, 0)
                    .at(26).turn("body", 44, -6, 0).turn("head", -26, 0, 0).turn("arm_r", -62, -8, 0).turn("fore_r", -4, 0, 0).turn("blade", 66, 0, 0).turn("arm_l", -48, 12, 0).turn("fore_l", -20, 0, 0)
                    .at(40).turn("body", 46, -6, 0).turn("head", -24, 0, 0).turn("arm_r", -58, -8, 0).turn("fore_r", -6, 0, 0).turn("blade", 62, 0, 0).turn("arm_l", -40, 10, 0).turn("fore_l", -26, 0, 0)
                    .at(48).turn("body", 16, 0, 0).turn("head", -8, 0, 0).turn("arm_r", -20, 0, 8).turn("fore_r", -26, 0, 0).turn("blade", 44, 0, 0).turn("arm_l", -10, 0, -12).turn("fore_l", -20, 0, 0));
            clips.put(Move.MAGNET, new Clip()
                    .at(0).turn("body", 4, 0, 0).turn("arm_l", -10, 0, -12).turn("fore_l", -20, 0, 0).turn("arm_r", -10, 0, 8).turn("fore_r", -30, 0, 0)
                    .at(9).turn("body", 2, 26, 0).turn("arm_l", -96, 26, 0).turn("fore_l", -4, 0, 0).turn("arm_r", 26, 0, 22).turn("fore_r", -40, 0, 0)
                    .at(36).turn("body", -6, 24, 0).turn("arm_l", -98, 24, 0).turn("fore_l", -10, 0, 0).turn("arm_r", 34, 0, 24).turn("fore_r", -60, 0, 0)
                    .at(44).turn("body", 4, 0, 0).turn("arm_l", -10, 0, -12).turn("fore_l", -20, 0, 0).turn("arm_r", -10, 0, 8).turn("fore_r", -30, 0, 0));
        }

        @Override protected boolean fists(MobLook s) { return false; }

        @Override
        protected void stand(MobLook s, float breath) {
            float mad = s.angry ? 1 : 0;
            turn("body", 6 + 6 * mad, 0, 0);
            turn("arm_r", 8 - 6 * mad, 0, 14 + breath);
            turn("fore_r", -14 - 12 * mad, 0, 0);
            turn("blade", mad > 0 ? 34 : 64, 0, 0);
            turn("arm_l", 4, 0, -14 - breath);
            turn("fore_l", -18, 0, 0);
            turn("leg_r", 0, 0, 4);
            turn("leg_l", 0, 0, -4);
            turn("jaw", s.angry ? 0 : -52, 0, 0); // pulls the mask down over his face
            if (s.open && s.move == Move.NONE) { // out of breath
                crouch(0.35F);
                turn("body", 26 + breath * 3, 0, 0);
                turn("head", 10, 0, 0);
                turn("arm_r", -34, 0, -6);
            }
        }
    }

    /** Never touches the ground. Her cables and her robe move as if she were under water. */
    public static class Vesper extends PsychoModel {
        public Vesper() {
            super("vesper");
            clips.put(Move.SURGE, new Clip()
                    .at(0).turn("arm_r", -20, 0, 14).turn("fore_r", -30, 0, 0).turn("arm_l", -20, 0, -14).turn("fore_l", -30, 0, 0).turn("body", 0, 0, 0).turn("head", 0, 0, 0)
                    .at(8).turn("arm_r", -150, 0, 40).turn("fore_r", -30, 0, 0).turn("arm_l", -150, 0, -40).turn("fore_l", -30, 0, 0).turn("body", -14, 0, 0).turn("head", -16, 0, 0)
                    .at(36).turn("arm_r", -160, 0, 48).turn("fore_r", -20, 0, 0).turn("arm_l", -160, 0, -48).turn("fore_l", -20, 0, 0).turn("body", -18, 0, 0).turn("head", -20, 0, 0)
                    .at(41).turn("arm_r", -50, 0, 26).turn("fore_r", -8, 0, 0).turn("arm_l", -50, 0, -26).turn("fore_l", -8, 0, 0).turn("body", 22, 0, 0).turn("head", 8, 0, 0)
                    .at(60).turn("arm_r", -20, 0, 14).turn("fore_r", -30, 0, 0).turn("arm_l", -20, 0, -14).turn("fore_l", -30, 0, 0).turn("body", 0, 0, 0).turn("head", 0, 0, 0));
            clips.put(Move.JOLT, new Clip()
                    .at(0).turn("arm_r", -20, 0, 14).turn("fore_r", -30, 0, 0).turn("body", 0, 0, 0).turn("arm_l", -20, 0, -14)
                    .at(8).turn("arm_r", -92, -8, 0).turn("fore_r", -30, 0, 0).turn("body", 0, 24, 0).turn("arm_l", 10, 0, -40)
                    .at(24).turn("arm_r", -88, -8, 0).turn("fore_r", -44, 0, 0).turn("body", 0, 30, 0).turn("arm_l", 16, 0, -46)
                    .at(27).turn("arm_r", -100, -16, 0).turn("fore_r", 0, 0, 0).turn("body", 4, -18, 0).turn("arm_l", 30, 0, -56)
                    .at(40).turn("arm_r", -20, 0, 14).turn("fore_r", -30, 0, 0).turn("body", 0, 0, 0).turn("arm_l", -20, 0, -14));
            clips.put(Move.BLINK, new Clip()
                    .at(0).turn("arm_r", -20, 0, 14).turn("arm_l", -20, 0, -14).turn("fore_r", -30, 0, 0).turn("fore_l", -30, 0, 0).turn("body", 0, 0, 0)
                    .at(8).turn("arm_r", -60, -44, 0).turn("arm_l", -60, 44, 0).turn("fore_r", -90, 0, 0).turn("fore_l", -90, 0, 0).turn("body", 26, 0, 0)
                    .at(12).turn("arm_r", -30, 0, 70).turn("arm_l", -30, 0, -70).turn("fore_r", -10, 0, 0).turn("fore_l", -10, 0, 0).turn("body", -12, 0, 0)
                    .at(20).turn("arm_r", -20, 0, 14).turn("arm_l", -20, 0, -14).turn("fore_r", -30, 0, 0).turn("fore_l", -30, 0, 0).turn("body", 0, 0, 0));
            clips.put(Move.CALL, new Clip()
                    .at(0).turn("arm_l", -20, 0, -14).turn("fore_l", -30, 0, 0).turn("head", 0, 0, 0)
                    .at(10).turn("arm_l", -150, 0, -24).turn("fore_l", -30, 0, 0).turn("head", -18, 0, 0)
                    .at(26).turn("arm_l", -156, 0, -30).turn("fore_l", -20, 0, 0).turn("head", -22, 0, 0)
                    .at(40).turn("arm_l", -20, 0, -14).turn("fore_l", -30, 0, 0).turn("head", 0, 0, 0));
        }

        @Override protected boolean fists(MobLook s) { return false; }
        @Override protected void walk(float step, float pace, boolean angry) { turn("body", 16 * pace, 0, 0); turn("leg_r", 22 * pace, 0, 0); turn("leg_l", 22 * pace, 0, 0); }

        @Override
        protected void stand(MobLook s, float breath) {
            float t = s.ageInTicks, down = s.deathTime > 0 ? 0 : s.open ? 0.4F : 1;
            shift("hips", 0, (-5 + Mth.sin(t * 0.07F) * 1.6F) * down, 0);
            turn("leg_r", 6, 0, 0);
            turn("shin_r", 16, 0, 0);
            turn("leg_l", 14, 0, 0);
            turn("shin_l", 24, 0, 0);
            turn("arm_r", -16 + breath * 3, 0, 14);
            turn("fore_r", -34, 0, 0);
            turn("arm_l", -16 - breath * 3, 0, -14);
            turn("fore_l", -34, 0, 0);
            turn("halo", 0, 0, t * (s.move == Move.NONE ? 1.4F : 5));
            for (int i = 0; i < 4; i++) {
                turn("cable_" + i, 16 + Mth.sin(t * 0.08F + i * 1.7F) * 9, 0, (i - 1.5F) * 9 + Mth.sin(t * 0.06F + i) * 5);
                turn("end_" + i, 10 + Mth.sin(t * 0.08F + i * 1.7F - 0.9F) * 14, 0, 0);
            }
            for (int side = 0; side < 2; side++) {
                String end = side == 0 ? "_r" : "_l";
                turn("tail" + end, 12 + Mth.sin(t * 0.06F + side) * 5, 0, side == 0 ? 3 : -3);
                turn("side" + end, 4, 0, (side == 0 ? 1 : -1) * (7 + Mth.sin(t * 0.05F + side * 2) * 4));
            }
            if (s.open && s.move == Move.NONE) {
                turn("body", 30, 0, 0);
                turn("head", 16, 0, 0);
                turn("arm_r", 14, 0, 0);
                turn("arm_l", 14, 0, 0);
            }
        }
    }

    /** Very little of her ever moves, until all of it does. */
    public static class Kessa extends PsychoModel {
        public Kessa() {
            super("kessa");
            clips.put(Move.IAI, new Clip()
                    .at(0).turn("body", 2, 0, 0).turn("head", 0, 0, 0).turn("arm_r", -6, 0, 8).turn("fore_r", -20, 0, 0).turn("blade", 70, 0, 0).turn("arm_l", 0, 0, -8).turn("fore_l", -20, 0, 0).turn("leg_r", 0, 0, 0).turn("leg_l", 0, 0, 0).turn("shin_r", 0, 0, 0).turn("shin_l", 0, 0, 0)
                    .at(9).turn("body", 34, -52, 0).turn("head", -26, 46, 0).turn("arm_r", -40, -58, 0).turn("fore_r", -54, 0, 0).turn("blade", 156, 0, 0).turn("arm_l", 10, 0, -10).turn("fore_l", -60, 0, 0).turn("leg_r", -66, 0, 0).turn("shin_r", 74, 0, 0).turn("leg_l", 34, 0, 0).turn("shin_l", 30, 0, 0)
                    .at(25).turn("body", 38, -58, 0).turn("head", -30, 52, 0).turn("arm_r", -42, -62, 0).turn("fore_r", -58, 0, 0).turn("blade", 160, 0, 0).turn("arm_l", 12, 0, -10).turn("fore_l", -64, 0, 0).turn("leg_r", -70, 0, 0).turn("shin_r", 80, 0, 0).turn("leg_l", 38, 0, 0).turn("shin_l", 34, 0, 0)
                    .at(27).turn("body", 26, 40, 0).turn("head", -20, -30, 0).turn("arm_r", -88, 56, 10).turn("fore_r", -4, 0, 0).turn("blade", 84, 0, 0).turn("arm_l", 44, 0, -50).turn("fore_l", -20, 0, 0).turn("leg_r", -58, 0, 0).turn("shin_r", 50, 0, 0).turn("leg_l", 46, 0, 0).turn("shin_l", 12, 0, 0)
                    .at(34).turn("body", 24, 46, 0).turn("head", -18, -34, 0).turn("arm_r", -80, 64, 14).turn("fore_r", -6, 0, 0).turn("blade", 80, 0, 0).turn("arm_l", 40, 0, -46).turn("fore_l", -20, 0, 0).turn("leg_r", -52, 0, 0).turn("shin_r", 50, 0, 0).turn("leg_l", 40, 0, 0).turn("shin_l", 14, 0, 0)
                    .at(40).turn("body", 6, 10, 0).turn("head", 0, -6, 0).turn("arm_r", -20, 10, 8).turn("fore_r", -20, 0, 0).turn("blade", 70, 0, 0).turn("arm_l", 0, 0, -8).turn("fore_l", -20, 0, 0).turn("leg_r", 0, 0, 0).turn("leg_l", 0, 0, 0).turn("shin_r", 0, 0, 0).turn("shin_l", 0, 0, 0));
            clips.put(Move.STANCE, new Clip()
                    .at(0).turn("body", 2, 0, 0).turn("head", 0, 0, 0).turn("arm_r", -6, 0, 8).turn("fore_r", -20, 0, 0).turn("blade", 70, 0, 0).turn("arm_l", 0, 0, -8).turn("fore_l", -20, 0, 0)
                    .at(5).turn("body", 8, -34, 0).turn("head", 12, 32, 0).turn("arm_r", -74, -46, 0).turn("fore_r", -62, 0, 0).turn("blade", 30, 0, 78).turn("arm_l", -66, 40, 0).turn("fore_l", -58, 0, 0)
                    .at(40).turn("body", 8, -36, 0).turn("head", 14, 34, 0).turn("arm_r", -76, -46, 0).turn("fore_r", -62, 0, 0).turn("blade", 30, 0, 80).turn("arm_l", -68, 40, 0).turn("fore_l", -58, 0, 0)
                    .at(46).turn("body", 2, 0, 0).turn("head", 0, 0, 0).turn("arm_r", -6, 0, 8).turn("fore_r", -20, 0, 0).turn("blade", 70, 0, 0).turn("arm_l", 0, 0, -8).turn("fore_l", -20, 0, 0));
            clips.put(Move.FAN, new Clip()
                    .at(0).turn("body", 4, 0, 0).turn("arm_l", 0, 0, -8).turn("fore_l", -10, 0, 0).turn("leg_r", 0, 0, 0).turn("leg_l", 0, 0, 0).turn("shin_r", 0, 0, 0).turn("shin_l", 0, 0, 0)
                    .at(8).turn("body", -10, -46, 0).turn("arm_l", -70, -60, 0).turn("fore_l", -96, 0, 0).turn("leg_r", -44, 0, 0).turn("leg_l", -20, 0, 0).turn("shin_r", 66, 0, 0).turn("shin_l", 48, 0, 0)
                    .at(14).turn("body", 12, 44, 0).turn("arm_l", -92, 34, -20).turn("fore_l", -4, 0, 0).turn("leg_r", -10, 0, 0).turn("leg_l", -26, 0, 0).turn("shin_r", 24, 0, 0).turn("shin_l", 34, 0, 0)
                    .at(30).turn("body", 4, 0, 0).turn("arm_l", 0, 0, -8).turn("fore_l", -10, 0, 0).turn("leg_r", 0, 0, 0).turn("leg_l", 0, 0, 0).turn("shin_r", 0, 0, 0).turn("shin_l", 0, 0, 0));
        }

        @Override protected boolean fists(MobLook s) { return false; }

        @Override
        protected void stand(MobLook s, float breath) {
            float mad = s.angry ? 1 : 0, wind = Mth.sin(s.ageInTicks * 0.07F + 1) * 3 + 26 * Math.min(1, s.walkAnimationSpeed);
            turn("body", 2 + 4 * mad, 0, 0);
            turn("head", 8 - 6 * mad, 0, 0); // looks at the ground, so the hat hides her eyes
            turn("arm_r", 2, 0, 8 + breath * 0.5F);
            turn("fore_r", -12 - 10 * mad, 0, 0);
            turn("blade", 62 - 10 * mad, 0, 0);
            turn("tip", 18 - 18 * mad, 0, 0);
            turn("arm_l", 6, 0, -8 - breath * 0.5F);
            turn("fore_l", -26, 0, 0);
            turn("ponytail", 6 + wind * 0.7F, 0, Mth.sin(s.ageInTicks * 0.05F) * 3);
            turn("sheath", -16, 6, 0);
            for (int side = 0; side < 2; side++) {
                String end = side == 0 ? "_r" : "_l";
                turn("tail" + end, wind + side, 0, side == 0 ? 3 : -3);
                turn("side" + end, wind * 0.5F, 0, (side == 0 ? 1 : -1) * (4 + 6 * Math.min(1, s.walkAnimationSpeed)));
            }
            if (s.open && s.move == Move.NONE) {
                crouch(0.55F);
                turn("body", 24 + breath * 2, 0, 0);
                turn("arm_r", -30, 0, 0);
            }
        }
    }

    /** Four rotors, and an eye that never blinks. Leans into every move. */
    public static class TheMatron extends MeshModel {
        public TheMatron() { super("matron"); }

        @Override
        public void setupAnim(MobLook s) {
            super.setupAnim(s);
            float t = s.ageInTicks, dead = s.deathTime / 20, spin = s.calm ? 26 : 47, pace = Math.min(1, s.walkAnimationSpeed);
            shift("hull", 0, Mth.sin(t * 0.08F) * 1.2F + (s.open && s.move == Move.NONE ? 5 : 0) + 11 * dead * dead, 0);
            turn("hull", 10 * pace + Mth.sin(t * 0.05F) * 2 + (s.open && s.move == Move.NONE ? 12 : 0) + 24 * dead, 0, Mth.sin(t * 0.063F) * 2 + 30 * dead);
            for (int i = 0; i < 4; i++) {
                turn("rotor_" + i, 0, (i % 3 == 0 ? 1 : -1) * t * spin * (1 - Math.min(1, dead)), 0);
                turn("arm_" + i, 0, 0, Mth.sin(t * 0.4F + i) * (s.open ? 3 : 0.8F));
            }
            turn("eye", Math.clamp(s.xRot, -24, 24), Math.clamp(Mth.wrapDegrees(s.yRot), -26, 26), 0);
            for (String gun : new String[] {"gun_r", "gun_l"}) turn(gun, 6 + Math.clamp(s.xRot, -10, 30), 0, 0);
            float on = s.move == Move.NONE ? 0 : blend(s.sinceMove, s.move.length, 8, 8);
            switch (s.move) {
                case BARRAGE -> {
                    float since = s.sinceMove - s.move.hit, kick = since < 0 || since > 44 ? 0 : 1 - since % 3 / 3;
                    shift(since / 3 % 2 < 1 ? "gun_r" : "gun_l", 0, 0, 2.4F * kick);
                    turn("hull", 6 * on, 0, 0);
                }
                case BOMBS -> { turn("hull", 26 * on, 0, 0); shift("back", 0, -2 * on, 0); }
                case SWEEP -> { // looks along her beam
                    turn("eye", 12 * on, Matron.turned(s.sinceMove) * 0.35F * on, 0);
                    turn("hull", 8 * on, Matron.turned(s.sinceMove) * 0.65F * on, 0);
                    shift("hull", 0, 4 * on, 0);
                }
                case PULSE -> { scale("hull", 1 + 0.05F * on * Math.clamp(s.sinceMove / s.move.hit, 0, 1)); turn("hull", -10 * on, 0, 0); }
                case BREAK -> turn("hull", Mth.sin(t * 2.3F) * 7 * on, Mth.sin(t * 1.7F) * 9 * on, 0);
                case CALL -> shift("back", 0, -3 * on, 0);
                default -> {}
            }
        }
    }
}
