package com.chromeneon.client.mob;

import com.chromeneon.mob.Fighter.Move;
import net.minecraft.util.Mth;

/**
 * Sable Rook. Stands perfectly straight with his lance upright, while the two arms on his back do the fidgeting.
 * Those run arm2, fore2, edge: folded they arch over his shoulders, and in a cut they swing over his head and open out.
 */
public class RookModel extends PsychoModel {
    private static final float ARM = 148, FORE = 64, EDGE = 86, WIDE = 20;

    public RookModel() {
        super("rook");
        clips.put(Move.CUTS, new Clip()
                .at(0).turn("body", 4, 0, 0).turn("arm2_r", ARM, 0, WIDE).turn("fore2_r", FORE, 0, 0).turn("edge_r", EDGE, 0, 0).turn("arm2_l", ARM, 0, -WIDE).turn("fore2_l", FORE, 0, 0).turn("edge_l", EDGE, 0, 0).turn("arm_r", 14, 0, 14).turn("arm_l", 14, 0, -14)
                .at(6).turn("body", -6, 24, 0).turn("arm2_r", 128, 0, 34).turn("fore2_r", 74, 0, 0).turn("edge_r", 40, 0, 0)
                .at(10).turn("body", 14, -26, 0).turn("arm2_r", 286, -16, -6).turn("fore2_r", 14, 0, 0).turn("edge_r", 6, 0, 0)
                .at(13).turn("body", 14, -28, 0).turn("arm2_r", 306, -22, -12).turn("fore2_r", 16, 0, 0).turn("edge_r", 10, 0, 0).turn("arm2_l", 128, 0, -34).turn("fore2_l", 74, 0, 0).turn("edge_l", 40, 0, 0)
                .at(17).turn("body", 14, 26, 0).turn("arm2_r", 190, 0, 30).turn("fore2_r", 60, 0, 0).turn("edge_r", 40, 0, 0).turn("arm2_l", 286, 16, 6).turn("fore2_l", 14, 0, 0).turn("edge_l", 6, 0, 0)
                .at(20).turn("body", 12, 28, 0).turn("arm2_r", 132, 0, 34).turn("fore2_r", 74, 0, 0).turn("edge_r", 40, 0, 0).turn("arm2_l", 306, 22, 12).turn("fore2_l", 16, 0, 0).turn("edge_l", 10, 0, 0)
                .at(24).turn("body", 16, -30, 0).turn("arm2_r", 288, -20, -8).turn("fore2_r", 12, 0, 0).turn("edge_r", 4, 0, 0).turn("arm2_l", 200, 0, -30).turn("fore2_l", 60, 0, 0).turn("edge_l", 40, 0, 0)
                .at(31).turn("body", -14, 0, 0).turn("arm2_r", 122, 0, 52).turn("fore2_r", 60, 0, 0).turn("edge_r", 30, 0, 0).turn("arm2_l", 122, 0, -52).turn("fore2_l", 60, 0, 0).turn("edge_l", 30, 0, 0).turn("arm_r", 30, 0, 26).turn("arm_l", 30, 0, -26)
                .at(35).turn("body", 24, 0, 0).turn("arm2_r", 292, -46, 0).turn("fore2_r", 10, 0, 0).turn("edge_r", 2, 0, 0).turn("arm2_l", 292, 46, 0).turn("fore2_l", 10, 0, 0).turn("edge_l", 2, 0, 0)
                .at(39).turn("body", 26, 0, 0).turn("arm2_r", 308, -56, 0).turn("fore2_r", 14, 0, 0).turn("edge_r", 6, 0, 0).turn("arm2_l", 308, 56, 0).turn("fore2_l", 14, 0, 0).turn("edge_l", 6, 0, 0)
                .at(46).turn("body", 6, 0, 0).turn("arm2_r", 190, 0, WIDE).turn("fore2_r", FORE, 0, 0).turn("edge_r", EDGE, 0, 0).turn("arm2_l", 190, 0, -WIDE).turn("fore2_l", FORE, 0, 0).turn("edge_l", EDGE, 0, 0).turn("arm_r", 8, 0, 8).turn("arm_l", 8, 0, -8));
        clips.put(Move.THRUST, new Clip()
                .at(0).turn("body", 4, 0, 0).turn("arm_r", 0, 0, 8).turn("fore_r", -20, 0, 0).turn("arm_l", 0, 0, -8).turn("leg_r", 0, 0, 0).turn("shin_r", 0, 0, 0).turn("leg_l", 0, 0, 0).turn("shin_l", 0, 0, 0).shift("hips", 0, 0, 0)
                .at(10).turn("body", 10, 58, 0).turn("arm_r", 42, 0, 14).turn("fore_r", -118, 0, 0).turn("arm_l", -86, 30, 0).turn("leg_r", 26, 0, 0).turn("shin_r", 40, 0, 0).turn("leg_l", -48, 0, 0).turn("shin_l", 46, 0, 0).shift("hips", 0, 2.4F, 1.5F)
                .at(15).turn("body", 22, -34, 0).turn("arm_r", -96, -22, 0).turn("fore_r", -2, 0, 0).turn("arm_l", 58, 0, -34).turn("leg_r", 50, 0, 0).turn("shin_r", 12, 0, 0).turn("leg_l", -66, 0, 0).turn("shin_l", 48, 0, 0).shift("hips", 0, 3.4F, -3)
                .at(21).turn("body", 22, -32, 0).turn("arm_r", -92, -20, 0).turn("fore_r", -6, 0, 0).turn("arm_l", 54, 0, -32).turn("leg_r", 48, 0, 0).turn("shin_r", 14, 0, 0).turn("leg_l", -62, 0, 0).turn("shin_l", 46, 0, 0).shift("hips", 0, 3.2F, -2.6F)
                .at(30).turn("body", 4, 0, 0).turn("arm_r", 0, 0, 8).turn("fore_r", -20, 0, 0).turn("arm_l", 0, 0, -8).turn("leg_r", 0, 0, 0).turn("shin_r", 0, 0, 0).turn("leg_l", 0, 0, 0).turn("shin_l", 0, 0, 0).shift("hips", 0, 0, 0));
        clips.put(Move.FAN, new Clip()
                .at(0).turn("body", 4, 0, 0).turn("arm_l", 0, 0, -8).turn("fore_l", -10, 0, 0).turn("leg_r", 0, 0, 0).turn("leg_l", 0, 0, 0).turn("shin_r", 0, 0, 0).turn("shin_l", 0, 0, 0)
                .at(8).turn("body", -10, -46, 0).turn("arm_l", -70, -60, 0).turn("fore_l", -96, 0, 0).turn("leg_r", -44, 0, 0).turn("leg_l", -20, 0, 0).turn("shin_r", 66, 0, 0).turn("shin_l", 48, 0, 0)
                .at(14).turn("body", 12, 44, 0).turn("arm_l", -92, 34, -20).turn("fore_l", -4, 0, 0).turn("leg_r", -10, 0, 0).turn("leg_l", -26, 0, 0).turn("shin_r", 24, 0, 0).turn("shin_l", 34, 0, 0)
                .at(20).turn("body", 12, 46, 0).turn("arm_l", -78, 50, -28).turn("fore_l", -10, 0, 0).turn("leg_r", -6, 0, 0).turn("leg_l", -18, 0, 0).turn("shin_r", 14, 0, 0).turn("shin_l", 24, 0, 0)
                .at(30).turn("body", 4, 0, 0).turn("arm_l", 0, 0, -8).turn("fore_l", -10, 0, 0).turn("leg_r", 0, 0, 0).turn("leg_l", 0, 0, 0).turn("shin_r", 0, 0, 0).turn("shin_l", 0, 0, 0));
        clips.put(Move.CASTLE, new Clip()
                .at(0).turn("body", 0, 0, 0).turn("arm_l", 0, 0, -8).turn("fore_l", -10, 0, 0).turn("head", 0, 0, 0)
                .at(8).turn("body", -4, 0, 0).turn("arm_l", -150, 0, -16).turn("fore_l", -30, 0, 0).turn("head", -14, 0, 0)
                .at(18).turn("body", -6, 0, 0).turn("arm_l", -160, 0, -20).turn("fore_l", -20, 0, 0).turn("head", -16, 0, 0)
                .at(22).turn("body", 14, 0, 0).turn("arm_l", -40, 0, -30).turn("fore_l", -10, 0, 0).turn("head", 10, 0, 0)
                .at(34).turn("body", 0, 0, 0).turn("arm_l", 0, 0, -8).turn("fore_l", -10, 0, 0).turn("head", 0, 0, 0));
        clips.put(Move.CALL, new Clip()
                .at(0).turn("arm_l", 0, 0, -8).turn("fore_l", -10, 0, 0).turn("head", 0, 0, 0)
                .at(10).turn("arm_l", -128, 0, -34).turn("fore_l", -60, 0, 0).turn("head", -22, 0, 0)
                .at(24).turn("arm_l", -134, 0, -40).turn("fore_l", -34, 0, 0).turn("head", -26, 0, 0)
                .at(40).turn("arm_l", 0, 0, -8).turn("fore_l", -10, 0, 0).turn("head", 0, 0, 0));
        // Kneels and drives the lance into the ground, then needs a while to get up
        clips.put(Move.LANES, new Clip()
                .at(0).turn("body", 0, 0, 0).turn("arm_r", 0, 0, 8).turn("fore_r", -10, 0, 0).turn("arm_l", 0, 0, -8).turn("fore_l", -10, 0, 0).turn("head", 0, 0, 0)
                .at(10).turn("body", -12, 0, 0).turn("arm_r", -166, 0, -10).turn("fore_r", -20, 0, 0).turn("arm_l", -160, 0, 14).turn("fore_l", -24, 0, 0).turn("head", -10, 0, 0)
                .at(48).turn("body", -14, 0, 0).turn("arm_r", -170, 0, -10).turn("fore_r", -16, 0, 0).turn("arm_l", -164, 0, 14).turn("fore_l", -20, 0, 0).turn("head", -12, 0, 0)
                .at(56).turn("body", 34, 0, 0).turn("arm_r", -62, 0, -6).turn("fore_r", -14, 0, 0).turn("arm_l", -58, 0, 10).turn("fore_l", -20, 0, 0).turn("head", 8, 0, 0)
                .at(74).turn("body", 36, 0, 0).turn("arm_r", -58, 0, -6).turn("fore_r", -14, 0, 0).turn("arm_l", -40, 0, 0).turn("fore_l", -20, 0, 0).turn("head", 14, 0, 0));
    }

    @Override
    protected void stand(MobLook s, float breath) {
        float mad = s.angry ? 1 : 0, wind = Mth.sin(s.ageInTicks * 0.07F + 1) * 3 + 26 * Math.min(1, s.walkAnimationSpeed);
        turn("arm_r", 2, 0, 7 + breath * 0.6F);
        turn("fore_r", -26 - 14 * mad, 0, 0);
        turn("arm_l", 2, 0, -7 - breath * 0.6F);
        turn("fore_l", -14 - 12 * mad, 0, 0);
        turn("lance", mad > 0 ? 34 : -62, 0, 0);
        turn("body", 3 * mad, 0, 0);
        // The arms on his back are never quite still, and never move together
        for (int side = 0; side < 2; side++) {
            String end = side == 0 ? "_r" : "_l";
            float way = side == 0 ? 1 : -1, sway = Mth.sin(s.ageInTicks * 0.05F + side * 2.1F) * 4;
            turn("arm2" + end, ARM + sway - 8 * mad, 0, way * (WIDE + 5 * mad));
            turn("fore2" + end, FORE - sway * 0.8F, 0, 0);
            turn("edge" + end, EDGE + sway * 1.4F - 26 * mad, 0, 0);
            turn("tail" + end, wind + side, 0, way * 3);
            turn("side" + end, wind * 0.5F, 0, way * (4 + 6 * Math.min(1, s.walkAnimationSpeed)));
        }
    }

    @Override
    protected void act(MobLook s) {
        Clip clip = clips.get(s.move);
        float strength = blend(s.sinceMove, s.move.length, s.move == Move.LANES ? 6 : 2.5F, s.move == Move.LANES ? 3 : 5);
        if (clip != null) play(clip, s.sinceMove, strength);
        if (s.move == Move.THRUST) hold(s, strength, 0);
        if (s.move == Move.AIM) {
            float up = blend(s.sinceMove, s.move.length, 9, 9), kick = Math.max(0, 1 - Math.abs(s.sinceMove - s.move.hit - 1) / 6);
            var arm = parts.get("arm_r");
            var fore = parts.get("fore_r");
            var left = parts.get("arm_l");
            var second = parts.get("fore_l");
            arm.xRot = Mth.lerp(up, arm.xRot, (-58 + s.xRot + 10 * kick) * Mth.DEG_TO_RAD);
            fore.xRot = Mth.lerp(up, fore.xRot, -34 * Mth.DEG_TO_RAD);
            left.xRot = Mth.lerp(up, left.xRot, (-78 + s.xRot + 10 * kick) * Mth.DEG_TO_RAD);
            left.yRot = Mth.lerp(up, left.yRot, 40 * Mth.DEG_TO_RAD);
            second.xRot = Mth.lerp(up, second.xRot, -12 * Mth.DEG_TO_RAD);
            crouch(0.28F * up);
            hold(s, up, s.xRot);
            turn("body", -5 * kick, 0, 0);
        }
        if (s.move == Move.LANES) {
            float down = Math.clamp((s.sinceMove - 48) / 8, 0, 1) * blend(s.sinceMove, s.move.length, 6, 3);
            crouch(0.75F * down);
            var lance = parts.get("lance");
            lance.xRot = Mth.lerp(strength, lance.xRot, Mth.lerp(down, -60, 88) * Mth.DEG_TO_RAD);
        }
        if (s.open && s.move == Move.NONE) { // still on one knee, getting his breath back
            crouch(0.7F);
            turn("body", 30, 0, 0);
            turn("arm_r", -52, 0, 0);
            turn("arm_l", -30, 0, 0);
            var lance = parts.get("lance");
            lance.xRot = 88 * Mth.DEG_TO_RAD;
        }
    }

    /** Keeps the lance pointing where he looks, however the arm is bent. */
    private void hold(MobLook s, float strength, float down) {
        var lance = parts.get("lance");
        float straight = -(parts.get("arm_r").xRot + parts.get("fore_r").xRot + parts.get("body").xRot) + down * Mth.DEG_TO_RAD;
        lance.xRot = Mth.lerp(strength, lance.xRot, straight);
    }
}
