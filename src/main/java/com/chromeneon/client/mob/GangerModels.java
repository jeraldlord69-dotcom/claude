package com.chromeneon.client.mob;

import com.chromeneon.mob.Fighter.Move;
import net.minecraft.util.Mth;

/** How the two kinds of gangers stand and fight. */
public final class GangerModels {
    private GangerModels() {}

    private static void hair(PersonModel model, MobLook s) {
        model.show("mohawk", s.gang == 0 && s.face == 0);
        model.show("ponytail", s.gang == 1 && s.face == 2 || s.gang == 2 && s.face == 1);
    }

    /** The one with the machete: low, loose, always about to run. */
    public static class Blade extends PersonModel {
        public Blade() {
            super("ganger_blade");
            clips.put(Move.SLASH, new Clip()
                    .at(0).turn("body", 4, 0, 0).turn("arm_r", -20, 0, 8).turn("fore_r", -30, 0, 0).turn("blade", 40, 0, 0).turn("arm_l", 0, 0, -12)
                    .at(5).turn("body", -4, 38, 0).turn("arm_r", -138, 34, 26).turn("fore_r", -62, 0, 0).turn("blade", 62, 0, 0).turn("arm_l", -42, 0, -22)
                    .at(8).turn("body", 14, -26, 0).turn("arm_r", -74, -22, 0).turn("fore_r", -10, 0, 0).turn("blade", 78, 0, 0).turn("arm_l", 24, 0, -34)
                    .at(11).turn("body", 18, -42, 0).turn("arm_r", -34, -52, -8).turn("fore_r", -14, 0, 0).turn("blade", 70, 0, 0).turn("arm_l", 30, 0, -30)
                    .at(16).turn("body", 6, -8, 0).turn("arm_r", -24, -10, 4).turn("fore_r", -28, 0, 0).turn("blade", 45, 0, 0).turn("arm_l", 4, 0, -14));
            clips.put(Move.BACKHAND, new Clip()
                    .at(0).turn("body", 16, -38, 0).turn("arm_r", -46, -50, -6).turn("fore_r", -40, 0, 0).turn("blade", 66, 0, 0).turn("arm_l", 20, 0, -24)
                    .at(4).turn("body", 12, -50, 0).turn("arm_r", -78, -72, 0).turn("fore_r", -66, 0, 0).turn("blade", 66, 0, 0).turn("arm_l", 34, 0, -30)
                    .at(7).turn("body", 6, 12, 0).turn("arm_r", -86, 14, 0).turn("fore_r", -8, 0, 0).turn("blade", 82, 0, 0).turn("arm_l", -30, 0, -20)
                    .at(10).turn("body", 2, 36, 0).turn("arm_r", -82, 58, 12).turn("fore_r", -12, 0, 0).turn("blade", 76, 0, 0).turn("arm_l", -48, 0, -12)
                    .at(16).turn("body", 4, 6, 0).turn("arm_r", -26, 8, 8).turn("fore_r", -30, 0, 0).turn("blade", 42, 0, 0).turn("arm_l", 0, 0, -12));
            clips.put(Move.LUNGE, new Clip()
                    .at(0).turn("body", 6, 0, 0).turn("head", 0, 0, 0).turn("arm_r", -20, 0, 8).turn("fore_r", -30, 0, 0).turn("blade", 40, 0, 0).turn("arm_l", 0, 0, -12).shift("hips", 0, 0, 0).turn("leg_r", 0, 0, 0).turn("shin_r", 0, 0, 0).turn("leg_l", 0, 0, 0).turn("shin_l", 0, 0, 0)
                    .at(9).turn("body", 40, 26, 0).turn("head", -34, -20, 0).turn("arm_r", 46, 12, 20).turn("fore_r", -58, 0, 0).turn("blade", 74, 0, 0).turn("arm_l", -64, 10, -10).shift("hips", 0, 4.6F, 1.5F).turn("leg_r", -14, 0, 0).turn("shin_r", 74, 0, 0).turn("leg_l", -76, 0, 0).turn("shin_l", 86, 0, 0)
                    .at(13).turn("body", 30, -20, 0).turn("head", -24, 14, 0).turn("arm_r", -104, -10, 0).turn("fore_r", -6, 0, 0).turn("blade", 88, 0, 0).turn("arm_l", 48, 0, -22).shift("hips", 0, 0.5F, 0).turn("leg_r", 46, 0, 0).turn("shin_r", 26, 0, 0).turn("leg_l", -52, 0, 0).turn("shin_l", 22, 0, 0)
                    .at(20).turn("body", 26, -30, 0).turn("head", -18, 16, 0).turn("arm_r", -72, -30, 0).turn("fore_r", -8, 0, 0).turn("blade", 80, 0, 0).turn("arm_l", 34, 0, -26).shift("hips", 0, 2, 0).turn("leg_r", 34, 0, 0).turn("shin_r", 36, 0, 0).turn("leg_l", -46, 0, 0).turn("shin_l", 40, 0, 0)
                    .at(26).turn("body", 8, -4, 0).turn("head", -4, 0, 0).turn("arm_r", -24, -4, 6).turn("fore_r", -30, 0, 0).turn("blade", 44, 0, 0).turn("arm_l", 2, 0, -12).shift("hips", 0, 0, 0).turn("leg_r", 0, 0, 0).turn("shin_r", 0, 0, 0).turn("leg_l", 0, 0, 0).turn("shin_l", 0, 0, 0));
        }

        @Override
        protected void stand(MobLook s, float breath) {
            hair(this, s);
            float ready = s.angry ? 1 : 0;
            turn("arm_r", -14 - 16 * ready, 0, 7 + 5 * ready + breath);
            turn("fore_r", -20 - 24 * ready, 0, 0);
            turn("blade", 26 + 24 * ready + breath * 2, 0, 0);
            turn("arm_l", -4 - 18 * ready, 0, -7 - 6 * ready - breath);
            turn("fore_l", -14 - 34 * ready, 0, 0);
            turn("body", 3 + 7 * ready, 6 * ready, 0);
            turn("head", 4 - 7 * ready, -6 * ready, s.calm ? 0 : twitch(s) * 5);
            if (ready > 0) crouch(0.10F);
        }

        private static float twitch(MobLook s) { // now and then its head jerks, like a bad connection
            float t = s.ageInTicks * 0.05F + s.seed * 1.7F, f = Mth.frac(t);
            return f < 0.12F && Mth.floor(t) % 3 == 0 ? Mth.sin(f * 160) : 0;
        }
    }

    /** The one with the gun: upright, both hands on it as soon as there is trouble. */
    public static class Gunner extends PersonModel {
        public Gunner() {
            super("ganger_gun");
            clips.put(Move.BASH, new Clip()
                    .at(0).turn("body", 4, 16, 0).turn("arm_r", -52, -16, 0).turn("fore_r", -44, 0, 0)
                    .at(3).turn("body", -6, 40, 0).turn("arm_r", -30, 0, 14).turn("fore_r", -96, 0, 0)
                    .at(6).turn("body", 16, -24, 0).turn("arm_r", -84, -34, 0).turn("fore_r", -14, 0, 0)
                    .at(14).turn("body", 4, 14, 0).turn("arm_r", -52, -16, 0).turn("fore_r", -44, 0, 0));
        }

        @Override
        protected void stand(MobLook s, float breath) {
            hair(this, s);
            if (!s.angry) { // hangs in one hand
                turn("arm_r", -8, 0, 7 + breath);
                turn("fore_r", -24, 0, 0);
                turn("arm_l", 4, 0, -8 - breath);
                turn("fore_l", -12, 0, 0);
                level("arm_r", "fore_r", "gun", 32);
                return;
            }
            turn("body", 6, 24, 0);
            turn("head", -4, -24, 0);
            crouch(0.08F);
        }

        @Override
        protected void act(MobLook s) {
            if (!s.angry && s.move == Move.NONE) return;
            float pitch = Math.clamp(s.xRot, -50, 50), up = s.move == Move.SHOOT ? blend(s.sinceMove, s.move.length, 6, 7) : 0;
            // Held at the hip, and raised to the shoulder before every burst
            fix("arm_r", Mth.lerp(up, -34, -62) + pitch * 0.7F, Mth.lerp(up, -10, -20), 6);
            fix("fore_r", Mth.lerp(up, -62, -44), 0, 0);
            fix("arm_l", Mth.lerp(up, -44, -74) + pitch * 0.7F, Mth.lerp(up, 26, 34), 0);
            fix("fore_l", Mth.lerp(up, -46, -30), 12, 0);
            float since = s.sinceMove - Move.SHOOT.hit;
            if (s.move == Move.SHOOT && since >= 0 && since < 13) {
                float kick = Math.max(0, 1 - since % 4 / 2.6F);
                turn("arm_r", 7 * kick, 0, 0);
                turn("arm_l", 6 * kick, 0, 0);
                turn("body", -3 * kick, 2 * kick, 0);
                parts.get("gun").z += 1.1F * kick;
            }
            super.act(s);
            if (s.move == Move.RELOAD) reload(s.sinceMove);
            else {
                level("arm_r", "fore_r", "gun", pitch - 2);
                parts.get("gun").yRot = -(parts.get("body").yRot + parts.get("arm_r").yRot);
            }
        }

        /** The old magazine drops out, the left hand goes to the belt, and brings a new one. */
        private void reload(float t) {
            float tilt = blend(t, 40, 7, 8), away = blend(t - 8, 22, 7, 7);
            level("arm_r", "fore_r", "gun", -24 * tilt);
            turn("gun", 0, 0, 34 * tilt);
            turn("head", 16 * tilt, 0, 0);
            turn("arm_l", 74 * away, -40 * away, -10 * away);
            turn("fore_l", -22 * away, 0, 0);
            var mag = parts.get("mag");
            if (t > 6 && t < 14) mag.y += (t - 6) * (t - 6) * 0.45F;
            mag.visible = t < 14 || t > 22;
            if (t > 22 && t < 30) mag.y += (30 - t) * 0.7F;
            if (t > 30 && t < 33) parts.get("gun").y -= Mth.sin((t - 30) / 3 * Mth.PI) * 0.8F;
        }

        @Override
        public void setupAnim(MobLook s) {
            parts.get("mag").visible = true;
            super.setupAnim(s);
        }

        private void fix(String part, float x, float y, float z) {
            var p = parts.get(part);
            p.xRot = x * Mth.DEG_TO_RAD;
            p.yRot = y * Mth.DEG_TO_RAD;
            p.zRot = z * Mth.DEG_TO_RAD;
        }
    }
}
