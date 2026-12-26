package com.chromeneon.client.mob;

import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.mob.Fighter.Move;
import net.minecraft.util.Mth;

/** The cyberpsycho. Stands far too still, until it doesn't. */
public class PsychoModel extends PersonModel {
    private final java.util.Map<Move, Clip> punches = new java.util.EnumMap<>(Move.class);

    public PsychoModel() { this("cyberpsycho"); }

    protected PsychoModel(String name) {
        super(name);
        clips.put(Move.CUT_ONE, new Clip()
                .at(0).turn("body", 4, 0, 0).turn("head", 0, 0, 0).turn("arm_r", -20, 0, 8).turn("fore_r", -24, 0, 0).turn("blade", 40, 0, 0).turn("tip", 30, 0, 0).turn("arm_l", 0, 0, -12)
                .at(6).turn("body", -8, 48, -4).turn("head", 6, -36, 0).turn("arm_r", -128, 46, 34).turn("fore_r", -70, 0, 0).turn("blade", 52, 0, 0).turn("tip", 10, 0, 0).turn("arm_l", -50, 0, -30)
                .at(9).turn("body", 16, -30, 4).turn("head", -10, 22, 0).turn("arm_r", -84, -26, 0).turn("fore_r", -6, 0, 0).turn("blade", 84, 0, 0).turn("tip", 0, 0, 0).turn("arm_l", 36, 0, -40)
                .at(12).turn("body", 22, -52, 4).turn("head", -14, 40, 0).turn("arm_r", -44, -62, -10).turn("fore_r", -10, 0, 0).turn("blade", 78, 0, 0).turn("tip", 4, 0, 0).turn("arm_l", 42, 0, -36)
                .at(18).turn("body", 16, -42, 0).turn("head", -10, 32, 0).turn("arm_r", -52, -56, -6).turn("fore_r", -30, 0, 0).turn("blade", 68, 0, 0).turn("tip", 8, 0, 0).turn("arm_l", 26, 0, -26));
        clips.put(Move.CUT_TWO, new Clip()
                .at(0).turn("body", 18, -46, 0).turn("head", -10, 34, 0).turn("arm_r", -54, -58, -6).turn("fore_r", -40, 0, 0).turn("blade", 66, 0, 0).turn("tip", 8, 0, 0).turn("arm_l", 28, 0, -26)
                .at(5).turn("body", 12, -58, 0).turn("head", -8, 44, 0).turn("arm_r", -92, -82, 0).turn("fore_r", -72, 0, 0).turn("blade", 60, 0, 0).turn("tip", 12, 0, 0).turn("arm_l", 40, 0, -34)
                .at(8).turn("body", 4, 20, 0).turn("head", -4, -14, 0).turn("arm_r", -92, 24, 4).turn("fore_r", -4, 0, 0).turn("blade", 86, 0, 0).turn("tip", 0, 0, 0).turn("arm_l", -36, 0, -24)
                .at(11).turn("body", 0, 48, 0).turn("head", 0, -38, 0).turn("arm_r", -88, 70, 16).turn("fore_r", -8, 0, 0).turn("blade", 80, 0, 0).turn("tip", 4, 0, 0).turn("arm_l", -58, 0, -14)
                .at(18).turn("body", 4, 8, 0).turn("head", 0, -6, 0).turn("arm_r", -24, 10, 10).turn("fore_r", -26, 0, 0).turn("blade", 44, 0, 0).turn("tip", 26, 0, 0).turn("arm_l", -4, 0, -12));
        // With heavy fists the same moves become a straight and a hook
        punches.put(Move.CUT_ONE, new Clip()
                .at(0).turn("body", 4, 0, 0).turn("head", 0, 0, 0).turn("arm_r", -30, 0, 8).turn("fore_r", -60, 0, 0).turn("arm_l", -40, 0, -10).turn("fore_l", -70, 0, 0)
                .at(6).turn("body", 2, 44, 0).turn("head", 2, -34, 0).turn("arm_r", 20, 0, 24).turn("fore_r", -110, 0, 0).turn("arm_l", -64, 20, 0).turn("fore_l", -80, 0, 0)
                .at(9).turn("body", 16, -36, 0).turn("head", -10, 28, 0).turn("arm_r", -92, -8, 0).turn("fore_r", -4, 0, 0).turn("arm_l", 14, 0, -20).turn("fore_l", -100, 0, 0)
                .at(12).turn("body", 16, -38, 0).turn("head", -10, 30, 0).turn("arm_r", -90, -10, 0).turn("fore_r", -6, 0, 0).turn("arm_l", 14, 0, -20).turn("fore_l", -100, 0, 0)
                .at(18).turn("body", 6, -14, 0).turn("head", -4, 10, 0).turn("arm_r", -40, 0, 6).turn("fore_r", -70, 0, 0).turn("arm_l", -30, 0, -12).turn("fore_l", -80, 0, 0));
        punches.put(Move.CUT_TWO, new Clip()
                .at(0).turn("body", 6, -24, 0).turn("head", -4, 18, 0).turn("arm_l", -20, 0, -24).turn("fore_l", -100, 0, 0).turn("arm_r", -50, 0, 6).turn("fore_r", -80, 0, 0)
                .at(5).turn("body", 4, -50, 0).turn("head", 0, 40, 0).turn("arm_l", 10, 0, -70).turn("fore_l", -80, 0, 0).turn("arm_r", -60, -10, 0).turn("fore_r", -90, 0, 0)
                .at(8).turn("body", 14, 34, 0).turn("head", -8, -26, 0).turn("arm_l", -88, 30, -16).turn("fore_l", -40, 0, 0).turn("arm_r", 16, 0, 20).turn("fore_r", -90, 0, 0)
                .at(12).turn("body", 14, 46, 0).turn("head", -8, -36, 0).turn("arm_l", -84, 60, -10).turn("fore_l", -50, 0, 0).turn("arm_r", 16, 0, 20).turn("fore_r", -90, 0, 0)
                .at(18).turn("body", 4, 6, 0).turn("head", 0, -4, 0).turn("arm_l", -36, 0, -12).turn("fore_l", -70, 0, 0).turn("arm_r", -34, 0, 10).turn("fore_r", -64, 0, 0));
        clips.put(Move.STAB, new Clip()
                .at(0).turn("body", 4, 0, 0).turn("head", 0, 0, 0).turn("arm_r", -20, 0, 8).turn("fore_r", -24, 0, 0).turn("blade", 40, 0, 0).turn("tip", 30, 0, 0).turn("arm_l", 0, 0, -12).turn("leg_r", 0, 0, 0).turn("shin_r", 0, 0, 0).turn("leg_l", 0, 0, 0).turn("shin_l", 0, 0, 0).shift("hips", 0, 0, 0)
                .at(9).turn("body", 14, 62, 0).turn("head", -8, -56, 0).turn("arm_r", 34, 4, 16).turn("fore_r", -112, 0, 0).turn("blade", 66, 0, 0).turn("tip", 0, 0, 0).turn("arm_l", -84, 34, 0).turn("leg_r", 24, 0, 0).turn("shin_r", 44, 0, 0).turn("leg_l", -52, 0, 0).turn("shin_l", 50, 0, 0).shift("hips", 0, 2.6F, 1.5F)
                .at(13).turn("body", 26, -30, 0).turn("head", -20, 26, 0).turn("arm_r", -112, -26, 0).turn("fore_r", -2, 0, 0).turn("blade", 90, 0, 0).turn("tip", 0, 0, 0).turn("arm_l", 56, 0, -30).turn("leg_r", 48, 0, 0).turn("shin_r", 14, 0, 0).turn("leg_l", -64, 0, 0).turn("shin_l", 46, 0, 0).shift("hips", 0, 3.4F, -3)
                .at(19).turn("body", 26, -28, 0).turn("head", -18, 24, 0).turn("arm_r", -106, -26, 0).turn("fore_r", -4, 0, 0).turn("blade", 88, 0, 0).turn("tip", 0, 0, 0).turn("arm_l", 50, 0, -30).turn("leg_r", 44, 0, 0).turn("shin_r", 16, 0, 0).turn("leg_l", -60, 0, 0).turn("shin_l", 46, 0, 0).shift("hips", 0, 3.2F, -2.6F)
                .at(26).turn("body", 6, 0, 0).turn("head", 0, 0, 0).turn("arm_r", -22, 0, 8).turn("fore_r", -26, 0, 0).turn("blade", 42, 0, 0).turn("tip", 28, 0, 0).turn("arm_l", 0, 0, -12).turn("leg_r", 0, 0, 0).turn("shin_r", 0, 0, 0).turn("leg_l", 0, 0, 0).turn("shin_l", 0, 0, 0).shift("hips", 0, 0, 0));
        clips.put(Move.LEAP, new Clip()
                .at(0).turn("body", 6, 0, 0).turn("head", 0, 0, 0).turn("arm_r", -20, 0, 8).turn("fore_r", -24, 0, 0).turn("blade", 40, 0, 0).turn("tip", 30, 0, 0).turn("arm_l", 0, 0, -12).turn("leg_r", 0, 0, 0).turn("shin_r", 0, 0, 0).turn("leg_l", 0, 0, 0).turn("shin_l", 0, 0, 0).shift("hips", 0, 0, 0)
                .at(11).turn("body", 52, 0, 0).turn("head", -46, 0, 0).turn("arm_r", 58, 0, 22).turn("fore_r", -30, 0, 0).turn("blade", 70, 0, 0).turn("tip", 10, 0, 0).turn("arm_l", 58, 0, -22).turn("leg_r", -92, 0, 6).turn("shin_r", 128, 0, 0).turn("leg_l", -92, 0, -6).turn("shin_l", 128, 0, 0).shift("hips", 0, 7.4F, 1)
                .at(16).turn("body", -16, 0, 0).turn("head", 10, 0, 0).turn("arm_r", -164, 0, 14).turn("fore_r", -44, 0, 0).turn("blade", 60, 0, 0).turn("tip", 0, 0, 0).turn("arm_l", -140, 0, -24).turn("leg_r", 22, 0, 0).turn("shin_r", 20, 0, 0).turn("leg_l", 6, 0, 0).turn("shin_l", 46, 0, 0).shift("hips", 0, 0, 0)
                .at(28).turn("body", -4, 0, 0).turn("head", 14, 0, 0).turn("arm_r", -172, 0, 10).turn("fore_r", -56, 0, 0).turn("blade", 56, 0, 0).turn("tip", 0, 0, 0).turn("arm_l", -120, 0, -34).turn("leg_r", -46, 0, 0).turn("shin_r", 70, 0, 0).turn("leg_l", -20, 0, 0).turn("shin_l", 60, 0, 0).shift("hips", 0, 0, 0)
                .at(40).turn("body", 34, -10, 0).turn("head", -10, 0, 0).turn("arm_r", -64, -10, 0).turn("fore_r", -6, 0, 0).turn("blade", 70, 0, 0).turn("tip", 0, 0, 0).turn("arm_l", 20, 0, -30).turn("leg_r", -70, 0, 0).turn("shin_r", 90, 0, 0).turn("leg_l", -40, 0, 0).turn("shin_l", 80, 0, 0).shift("hips", 0, 3, 0));
        clips.put(Move.CHARGE, new Clip()
                .at(0).turn("body", 4, 0, 0).turn("head", 0, 0, 0).turn("jaw", 0, 0, 0).turn("arm_r", -20, 0, 8).turn("fore_r", -24, 0, 0).turn("blade", 40, 0, 0).turn("tip", 30, 0, 0).turn("arm_l", 0, 0, -12).turn("fore_l", -20, 0, 0)
                .at(10).turn("body", 46, 0, 0).turn("head", 14, 0, 0).turn("jaw", 0, 0, 0).turn("arm_r", -46, -26, 0).turn("fore_r", -84, 0, 0).turn("blade", 60, 0, 0).turn("tip", 60, 0, 0).turn("arm_l", -46, 26, 0).turn("fore_l", -84, 0, 0)
                .at(17).turn("body", -22, 0, 0).turn("head", -30, 0, 0).turn("jaw", 32, 0, 0).turn("arm_r", 26, 0, 62).turn("fore_r", -24, 0, 0).turn("blade", 82, 0, 0).turn("tip", 0, 0, 0).turn("arm_l", 26, 0, -62).turn("fore_l", -24, 0, 0)
                .at(24).turn("body", 30, 0, 0).turn("head", -24, 0, 0).turn("jaw", 16, 0, 0).turn("arm_r", 30, 0, 24).turn("fore_r", -30, 0, 0).turn("blade", 78, 0, 0).turn("tip", 0, 0, 0).turn("arm_l", 20, 0, -30).turn("fore_l", -30, 0, 0));
        clips.put(Move.DASH, new Clip()
                .at(0).turn("body", 44, 30, 0).turn("head", -36, -24, 0).turn("arm_r", 52, 10, 26).turn("fore_r", -44, 0, 0).turn("blade", 82, 0, 0).turn("tip", 0, 0, 0).turn("arm_l", -60, 10, -14).turn("leg_r", -20, 0, 0).turn("shin_r", 78, 0, 0).turn("leg_l", -72, 0, 0).turn("shin_l", 80, 0, 0).shift("hips", 0, 4, 1)
                .at(5).turn("body", 52, 46, 0).turn("head", -42, -38, 0).turn("arm_r", 40, 60, 60).turn("fore_r", -50, 0, 0).turn("blade", 80, 0, 0).turn("tip", 0, 0, 0).turn("arm_l", -80, 14, -10).turn("leg_r", -24, 0, 0).turn("shin_r", 84, 0, 0).turn("leg_l", -78, 0, 0).turn("shin_l", 86, 0, 0).shift("hips", 0, 4.6F, 1.5F)
                .at(8).turn("body", 40, -24, 0).turn("head", -34, 18, 0).turn("arm_r", -88, -12, 0).turn("fore_r", -4, 0, 0).turn("blade", 86, 0, 0).turn("tip", 0, 0, 0).turn("arm_l", 58, 0, -36).turn("leg_r", 56, 0, 0).turn("shin_r", 30, 0, 0).turn("leg_l", -70, 0, 0).turn("shin_l", 34, 0, 0).shift("hips", 0, 2, -1)
                .at(13).turn("body", 40, -50, 0).turn("head", -30, 38, 0).turn("arm_r", -50, -66, -8).turn("fore_r", -10, 0, 0).turn("blade", 80, 0, 0).turn("tip", 0, 0, 0).turn("arm_l", 50, 0, -40).turn("leg_r", 30, 0, 0).turn("shin_r", 50, 0, 0).turn("leg_l", -60, 0, 0).turn("shin_l", 60, 0, 0).shift("hips", 0, 3, 0));
        clips.put(Move.PULSE, new Clip()
                .at(0).turn("body", 4, 0, 0).turn("head", 0, 0, 0).turn("jaw", 0, 0, 0).turn("arm_r", -20, 0, 8).turn("fore_r", -24, 0, 0).turn("blade", 40, 0, 0).turn("tip", 30, 0, 0).turn("arm_l", 0, 0, -12).turn("fore_l", -20, 0, 0).turn("leg_r", 0, 0, 0).turn("shin_r", 0, 0, 0).turn("leg_l", 0, 0, 0).turn("shin_l", 0, 0, 0).shift("hips", 0, 0, 0)
                .at(12).turn("body", 50, 0, 0).turn("head", 24, 0, 0).turn("jaw", 0, 0, 0).turn("arm_r", -62, -34, 0).turn("fore_r", -100, 0, 0).turn("blade", 70, 0, 0).turn("tip", 80, 0, 0).turn("arm_l", -62, 34, 0).turn("fore_l", -100, 0, 0).turn("leg_r", -34, 0, 0).turn("shin_r", 112, 0, 0).turn("leg_l", -88, 0, 0).turn("shin_l", 96, 0, 0).shift("hips", 0, 6, 0)
                .at(28).turn("body", 58, 0, 0).turn("head", 28, 0, 0).turn("jaw", 0, 0, 0).turn("arm_r", -66, -40, 0).turn("fore_r", -108, 0, 0).turn("blade", 70, 0, 0).turn("tip", 90, 0, 0).turn("arm_l", -66, 40, 0).turn("fore_l", -108, 0, 0).turn("leg_r", -36, 0, 0).turn("shin_r", 116, 0, 0).turn("leg_l", -92, 0, 0).turn("shin_l", 100, 0, 0).shift("hips", 0, 6.6F, 0)
                .at(32).turn("body", -26, 0, 0).turn("head", -34, 0, 0).turn("jaw", 36, 0, 0).turn("arm_r", -40, 40, 84).turn("fore_r", -8, 0, 0).turn("blade", 84, 0, 0).turn("tip", 0, 0, 0).turn("arm_l", -40, -40, -84).turn("fore_l", -8, 0, 0).turn("leg_r", 10, 0, 8).turn("shin_r", 20, 0, 0).turn("leg_l", -24, 0, -8).turn("shin_l", 30, 0, 0).shift("hips", 0, 1, 0)
                .at(44).turn("body", 6, 0, 0).turn("head", 0, 0, 0).turn("jaw", 0, 0, 0).turn("arm_r", -20, 0, 12).turn("fore_r", -24, 0, 0).turn("blade", 44, 0, 0).turn("tip", 26, 0, 0).turn("arm_l", 0, 0, -14).turn("fore_l", -20, 0, 0).turn("leg_r", 0, 0, 0).turn("shin_r", 0, 0, 0).turn("leg_l", 0, 0, 0).turn("shin_l", 0, 0, 0).shift("hips", 0, 0, 0));
        clips.put(Move.BREAK, new Clip()
                .at(0).turn("body", 4, 0, 0).turn("head", 0, 0, 0).turn("jaw", 0, 0, 0).turn("arm_r", -20, 0, 8).turn("fore_r", -24, 0, 0).turn("blade", 40, 0, 0).turn("tip", 30, 0, 0).turn("arm_l", 0, 0, -12).turn("fore_l", -20, 0, 0).shift("hips", 0, 0, 0)
                .at(10).turn("body", 54, 16, 0).turn("head", 30, 0, 20).turn("jaw", 10, 0, 0).turn("arm_r", 6, 0, 20).turn("fore_r", -50, 0, 0).turn("blade", 70, 0, 0).turn("tip", 40, 0, 0).turn("arm_l", -138, 20, 0).turn("fore_l", -96, 0, 0).shift("hips", 0, 2, 0) // one claw goes to its own head
                .at(22).turn("body", 60, -14, 0).turn("head", 34, 0, -22).turn("jaw", 14, 0, 0).turn("arm_r", 10, 0, 26).turn("fore_r", -60, 0, 0).turn("blade", 66, 0, 0).turn("tip", 50, 0, 0).turn("arm_l", -144, 24, 0).turn("fore_l", -100, 0, 0).shift("hips", 0, 2.4F, 0)
                .at(30).turn("body", -34, 0, 0).turn("head", -46, 0, 0).turn("jaw", 40, 0, 0).turn("arm_r", 20, 0, 78).turn("fore_r", -14, 0, 0).turn("blade", 84, 0, 0).turn("tip", 0, 0, 0).turn("arm_l", 20, 0, -78).turn("fore_l", -14, 0, 0).shift("hips", 0, 0, 0)
                .at(38).turn("body", -28, 0, 0).turn("head", -40, 0, 0).turn("jaw", 34, 0, 0).turn("arm_r", 16, 0, 70).turn("fore_r", -18, 0, 0).turn("blade", 82, 0, 0).turn("tip", 0, 0, 0).turn("arm_l", 16, 0, -70).turn("fore_l", -18, 0, 0).shift("hips", 0, 0, 0)
                .at(46).turn("body", 10, 0, 0).turn("head", -4, 0, 0).turn("jaw", 8, 0, 0).turn("arm_r", -20, 0, 10).turn("fore_r", -26, 0, 0).turn("blade", 44, 0, 0).turn("tip", 26, 0, 0).turn("arm_l", 0, 0, -12).turn("fore_l", -20, 0, 0).shift("hips", 0, 0, 0));
    }

    @Override
    protected void stand(MobLook s, float breath) {
        float mad = (s.phase - 1) / 2F, still = s.angry ? 1 : 0;
        dress(s);
        turn("arm_r", 4 - 20 * still, 0, 9 + breath * 0.8F + 6 * mad);
        turn("fore_r", -16 - 12 * still, 0, 0);
        turn("blade", 52 - 6 * still, 0, 0);
        turn("tip", 34 - 24 * mad, 0, 0);
        turn("arm_l", -2 - 10 * still, 0, -9 - breath * 0.8F - 6 * mad);
        turn("fore_l", -20 - 14 * still, 0, 0);
        turn("cannon", 80, 0, 0);
        turn("pistol", 34, 0, 0);
        turn("body", 4 + 10 * mad, 0, 0);
        turn("head", 6 - 8 * mad, 0, 5 + 5 * mad);
        turn("jaw", 6 * mad + breath * 2 * mad, 0, 0);
        crouch(0.08F + 0.12F * mad);
        float wind = Mth.sin(s.ageInTicks * 0.09F + 1) * 3 + 30 * Math.min(1, s.walkAnimationSpeed);
        turn("tail_r", wind, 0, -3);
        turn("tail_l", wind * 0.9F + 2, 0, 3);
        if (s.calm || s.simple) return;
        // The more it breaks, the more it shakes: short jerks that stop as suddenly as they start
        float beat = s.ageInTicks * (0.05F + 0.05F * mad) + s.seed, f = Mth.frac(beat);
        if (f < 0.10F + 0.16F * mad) {
            float jerk = Mth.sin(s.ageInTicks * 2.9F) * (3 + 7 * mad);
            turn("head", jerk * 0.5F, jerk, jerk * 1.4F);
            turn("arm_l", jerk, 0, -Math.abs(jerk));
        }
    }

    /** Shows the implants this one has. */
    protected void dress(MobLook s) {
        boolean mantis = s.has(ImplantType.MANTIS_BLADES), fists = s.has(ImplantType.GORILLA_ARMS), wire = s.has(ImplantType.MONOWIRE), launcher = s.has(ImplantType.PROJECTILE_LAUNCHER);
        show("rocket", false);
        show("blade", !mantis && !fists && !wire);
        for (String end : new String[] {"_r", "_l"}) {
            show("mantis" + end, mantis);
            show("fist" + end, fists);
            show("reel" + end, wire);
            show("plate" + end, s.has(ImplantType.SUBDERMAL_ARMOR));
            show("brace" + end, s.has(ImplantType.REINFORCED_TENDONS));
            turn("sting" + end, -14, 0, 0);
        }
        show("cannon", launcher);
        show("pistol", !launcher);
        show("spine", s.has(ImplantType.SANDEVISTAN));
        show("core", s.has(ImplantType.BERSERK));
        show("deck", s.has(ImplantType.CYBERDECK));
        show("coils", s.has(ImplantType.SHOCK_N_AWE));
        show("heart", s.has(ImplantType.SECOND_HEART));
        show("nerve", s.has(ImplantType.KERENZIKOV));
        show("emitters", s.has(ImplantType.OPTICAL_CAMO));
        show("mohawk", s.face == 4);
        show("ponytail", s.face == 7);
    }

    protected boolean fists(MobLook s) { return s.has(ImplantType.GORILLA_ARMS); }

    @Override
    protected void act(MobLook s) {
        Clip punch = fists(s) ? punches.get(s.move) : null;
        if (punch != null) play(punch, s.sinceMove, blend(s.sinceMove, s.move.length, 2.5F, 5));
        else super.act(s);
        if (s.move != Move.SPRAY) return;
        // The gun on its left arm folds forward, and the whole arm shakes with every shot
        float up = blend(s.sinceMove, s.move.length, 10, 8), since = s.sinceMove - s.move.hit, kick = since < 0 || since > 28 ? 0 : Math.max(0, 1 - since % 3 / 2.2F);
        var arm = parts.get("arm_l");
        var fore = parts.get("fore_l");
        arm.xRot = Mth.lerp(up, arm.xRot, (-84 + s.xRot + 5 * kick) * Mth.DEG_TO_RAD);
        arm.yRot = Mth.lerp(up, arm.yRot, (Mth.wrapDegrees(s.yRot) + 4) * Mth.DEG_TO_RAD);
        arm.zRot *= 1 - up;
        fore.xRot = Mth.lerp(up, fore.xRot, -6 * Mth.DEG_TO_RAD);
        for (String gun : new String[] {"cannon", "pistol"}) {
            var held = parts.get(gun);
            if (held == null) continue;
            held.xRot = Mth.lerp(up, held.xRot, 90 * Mth.DEG_TO_RAD);
            held.y += 1.4F * kick;
        }
        turn("body", -3 * kick, -14 * up, 0);
        turn("head", 0, 12 * up, 0);
        turn("arm_r", 24 * up, 0, 14 * up);
    }

    /** Down on one knee, then on both, and then forward. */
    @Override
    protected void die(MobLook s) {
        float t = s.deathTime, a = ease(t / 12), b = ease((t - 14) / 12), c = ease((t - 36) / 12);
        turn("leg_r", -30 * a + 26 * b, 0, 0);
        turn("shin_r", 104 * a, 0, 0);
        turn("leg_l", -84 * a + 78 * b, 0, 0);
        turn("shin_l", 86 * a + 16 * b, 0, 0);
        shift("hips", 0, 4.4F * a + 2.4F * b, 0);
        turn("body", 26 * a - 30 * b + 74 * c, 8 * a, 0);
        turn("head", 20 * a - 44 * b + 50 * c, 0, 10 * b);
        turn("jaw", 26 * b, 0, 0);
        turn("arm_r", -16 * a + 20 * b, 0, 10 * a + 12 * b);
        turn("arm_l", 6 * a + 18 * b, 0, -8 * a - 16 * b);
        turn("blade", 26 * a, 0, 0);
        if (!s.calm && t < 40) {
            float jerk = Mth.sin(t * 3.1F) * 6 * (1 - c);
            turn("head", 0, jerk, 0);
            turn("arm_l", jerk * 0.6F, 0, 0);
        }
    }

    private static float ease(float t) {
        t = Math.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
