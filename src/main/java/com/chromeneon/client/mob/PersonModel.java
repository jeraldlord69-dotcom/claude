package com.chromeneon.client.mob;

import com.chromeneon.mob.Fighter.Move;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.util.Mth;

/** Anyone who walks on two legs: walking with real knees and elbows, breathing, looking around, falling. Each kind adds how it stands and fights. */
public abstract class PersonModel extends MeshModel {
    protected final Map<Move, Clip> clips = new EnumMap<>(Move.class);

    protected PersonModel(String name) { super(name); }

    /** How this character stands with nothing going on. */
    protected abstract void stand(MobLook s, float breath);

    @Override
    public void setupAnim(MobLook s) {
        super.setupAnim(s);
        float breath = Mth.sin(s.ageInTicks * 0.075F + s.seed), pace = Math.min(1, s.walkAnimationSpeed * 1.25F), step = s.walkAnimationPos * 0.6662F;
        turn("body", breath * 0.8F, 0, 0);
        stand(s, breath);
        walk(step, pace, s.angry);
        float look = Mth.wrapDegrees(s.yRot);
        turn("head", s.xRot, look * 0.72F, 0);
        turn("body", 0, look * 0.18F, 0);
        act(s);
        if (s.deathTime > 0) die(s);
    }

    protected void walk(float step, float pace, boolean angry) {
        if (pace <= 0.01F) return;
        float swing = Mth.cos(step), stride = (angry ? 46 : 36) * pace;
        for (int side = 0; side < 2; side++) {
            String end = side == 0 ? "_r" : "_l";
            float s = side == 0 ? swing : -swing, lift = Math.max(0, Mth.sin(step + (side == 0 ? 0 : Mth.PI)));
            turn("leg" + end, s * stride - (angry ? 6 : 2) * pace, 0, 0);
            turn("shin" + end, (lift * 62 + 6) * pace, 0, 0);
            turn("arm" + end, -s * stride * 0.62F, 0, 0);
            turn("fore" + end, -(10 + Math.max(0, s) * 26) * pace, 0, 0);
        }
        turn("body", (angry ? 11 : 4) * pace, swing * 7 * pace, Mth.sin(step) * 1.6F * pace);
        turn("head", -(angry ? 9 : 3) * pace, -swing * 5 * pace, 0);
        shift("hips", 0, Math.abs(Mth.sin(step)) * -0.7F * pace + 0.35F * pace, 0);
    }

    /** Bends both legs and lowers the body with them. */
    protected void crouch(float amount) {
        for (String end : new String[] {"_r", "_l"}) {
            turn("leg" + end, -52 * amount, 0, 0);
            turn("shin" + end, 88 * amount, 0, 0);
        }
        shift("hips", 0, 4.2F * amount, 1.2F * amount);
    }

    protected void act(MobLook s) {
        Clip clip = clips.get(s.move);
        if (clip != null) play(clip, s.sinceMove, blend(s.sinceMove, s.move.length, 2.5F, 5));
    }

    /** Falls backwards with loose arms and knees. The whole body is laid down by the renderer. */
    protected void die(MobLook s) {
        float t = Math.clamp(s.deathTime / 16, 0, 1), soft = t * t * (3 - 2 * t);
        turn("arm_r", -34 * soft, 0, 58 * soft);
        turn("arm_l", -18 * soft, 0, -66 * soft);
        turn("fore_r", -20 * soft, 0, 0);
        turn("leg_r", -26 * Mth.sin(t * Mth.PI) + 4 * soft, 0, 6 * soft);
        turn("shin_r", 50 * Mth.sin(t * Mth.PI) + 8 * soft, 0, 0);
        turn("leg_l", -12 * Mth.sin(t * Mth.PI), 0, -9 * soft);
        turn("shin_l", 34 * Mth.sin(t * Mth.PI), 0, 0);
        turn("head", -14 * soft, 24 * soft, 8 * soft);
    }

    /** Keeps something in a hand pointing forwards, however the arm is bent. extra tips it further down. */
    protected void level(String arm, String fore, String held, float extra) {
        parts.get(held).xRot = -(parts.get(arm).xRot + parts.get(fore).xRot + parts.get("body").xRot) + extra * Mth.DEG_TO_RAD;
    }
}
