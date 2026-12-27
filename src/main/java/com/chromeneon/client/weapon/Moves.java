package com.chromeneon.client.weapon;

import static com.chromeneon.client.weapon.Keys.row;

import com.chromeneon.weapon.Attachment;
import com.chromeneon.weapon.Build;
import com.chromeneon.weapon.Gun;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How weapons move in your own hands. Everything is worked out from a few clocks, so it can be drawn at any moment.
 * <p>Places on a gun are written in the numbers of its model (tools/make_weapons.py): x to the right, y up, z towards you.
 * Places in front of your eyes are in blocks: x to the right, y up, and forward is negative z.
 */
final class Moves {
    private Moves() {}

    static float smooth(float t) {
        t = Math.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    static float part(float t, float from, float to) { return Math.clamp((t - from) / (to - from), 0, 1); }

    // ---- Guns ----

    /** Everything about one gun that is a place or an angle. */
    record Grip(float size, Vector3f hand, Vector3f support, Vector3f muzzle, float sight, float[] hip, float[] aimed, float[] run, float kick, float back, float climb, float view, float zoom,
                Vector3f port, int light, Vector3f carried, float carriedSize) {}

    /** The last two say how a gun sits in the hand of someone you look at; they match the model files. Six numbers place a gun: right, up, towards you, then degrees: muzzle up, muzzle left, and rolling to the left. */
    static final Grip PISTOL = new Grip(0.62F, new Vector3f(8, 5.4F, 11.2F), new Vector3f(6.9F, 4.4F, 10.4F), new Vector3f(8, 10.35F, 0.9F), 12.35F,
            new float[] {0.27F, -0.27F, -0.62F, 0, 3, 0}, new float[] {0, 0, -0.62F, 0, 0, 0}, new float[] {0.25F, -0.33F, -0.56F, -26, 16, 8}, 11, 0.07F, 0.45F, 1.5F, 0.16F, new Vector3f(9.1F, 11, 7.4F), 0xFFC878, new Vector3f(0, 1.7F, -1.4F), 0.6F);
    static final Grip SHOTGUN = new Grip(0.60F, new Vector3f(8, 5.8F, 15.4F), new Vector3f(8, 7.6F, 3), new Vector3f(8, 10.5F, -5.5F), 12.6F,
            new float[] {0.26F, -0.33F, -0.40F, 0, 3, -2}, new float[] {0, 0, -0.36F, 0, 0, 0}, new float[] {0.20F, -0.36F, -0.46F, -14, 44, 12}, 12, 0.15F, 1.7F, 4.6F, 0.14F, new Vector3f(9.4F, 10.4F, 10.8F), 0xFF9A58, new Vector3f(0, 0.8F, 1.6F), 0.72F);
    static final Grip SMART_RIFLE = new Grip(0.60F, new Vector3f(8, 5.2F, 13.9F), new Vector3f(8, 7.8F, 0.4F), new Vector3f(8, 9.85F, -8.1F), 13.05F,
            new float[] {0.26F, -0.33F, -0.44F, 0, 3, -2}, new float[] {0, 0, -0.40F, 0, 0, 0}, new float[] {0.20F, -0.38F, -0.48F, -14, 44, 12}, 2.6F, 0.045F, 0.24F, 0.6F, 0.34F, new Vector3f(9.4F, 10.8F, 8), 0x54F0DE, new Vector3f(0, 0.8F, 0.9F), 0.72F);

    static final Grip SMG = new Grip(0.62F, new Vector3f(8, 5.2F, 11.8F), new Vector3f(8, 6.9F, -0.8F), new Vector3f(8, 9.75F, -4.3F), 12.95F,
            new float[] {0.26F, -0.32F, -0.50F, 0, 3, -2}, new float[] {0, 0, -0.44F, 0, 0, 0}, new float[] {0.20F, -0.37F, -0.52F, -14, 40, 12}, 2.4F, 0.035F, 0.30F, 0.55F, 0.18F, new Vector3f(9.4F, 10.6F, 9.4F), 0xFF6AB0, new Vector3f(0, 0.8F, 2.4F), 0.72F);
    static final Grip REVOLVER = new Grip(0.62F, new Vector3f(8, 4.9F, 12.0F), new Vector3f(6.8F, 3.9F, 11.2F), new Vector3f(8, 10.4F, -5.1F), 12.72F,
            new float[] {0.27F, -0.27F, -0.64F, 0, 3, 0}, new float[] {0, 0, -0.62F, 0, 0, 0}, new float[] {0.25F, -0.33F, -0.56F, -26, 16, 8}, 20, 0.10F, 1.5F, 4.0F, 0.20F, new Vector3f(6, 9, 8), 0xFF9A58, new Vector3f(0, 2.0F, -1.9F), 0.6F);
    static final Grip SNIPER = new Grip(0.60F, new Vector3f(8, 5.4F, 14.4F), new Vector3f(8, 7.3F, -1.0F), new Vector3f(8, 9.9F, -19.3F), 13.45F,
            new float[] {0.26F, -0.33F, -0.42F, 0, 3, -2}, new float[] {0, 0, -0.30F, 0, 0, 0}, new float[] {0.20F, -0.38F, -0.46F, -14, 44, 12}, 9, 0.16F, 1.9F, 5.0F, 0.80F, new Vector3f(9.4F, 10.4F, 9.6F), 0xD6ECFF, new Vector3f(0, 0.65F, 0.55F), 0.72F);

    static Grip of(Gun gun) {
        return switch (gun) {
            case PISTOL -> PISTOL;
            case SHOTGUN -> SHOTGUN;
            case SMART_RIFLE -> SMART_RIFLE;
            case SMG -> SMG;
            case REVOLVER -> REVOLVER;
            case SNIPER -> SNIPER;
        };
    }

    /** How far your view closes in when you aim, from 0 to 1. */
    static float zoom(Build build) { return build.has(Attachment.LONG_SCOPE) ? 0.66F : of(build.gun()).zoom(); }

    /** A kick that comes at once and dies away. From is what was left of the last one. */
    static float recoil(float age, float from) {
        if (age < 0.7F) return Mth.lerp(age / 0.7F, from, 1);
        float t = age - 0.7F;
        return (float) Math.exp(-t * 0.55F) * (1 + 0.15F * Mth.sin(t * 0.9F));
    }

    /** How far a pistol's slide or a rifle's bolt has jumped back after a shot. */
    static float slide(float age) { return age >= 3 ? 0 : age < 0.8F ? age / 0.8F : 1 - smooth((age - 0.8F) / 2.2F); }

    /** The shotgun's pump after a shot: 0 forward, 1 pulled back. */
    static final int PUMP_FROM = 6, PUMP_TO = 15;
    static float pump(float age) { return smooth(part(age, PUMP_FROM, 9.5F)) * (1 - smooth(part(age, 10.5F, PUMP_TO))); }

    // ---- Reloading. Time runs from 0 to 1. The body rows add to where the gun already is ----

    /** Where the gun goes. */
    static final Keys PISTOL_BODY = Keys.of(row(0, 0, 0, 0, 0, 0, 0), row(0.13F, -0.07F, 0.13F, 0, 24, 18, -22), row(0.45F, -0.09F, 0.13F, 0, 28, 22, -28), row(0.62F, -0.08F, 0.13F, 0, 24, 20, -26),
            row(0.68F, -0.08F, 0.175F, 0, 30, 19, -24), row(0.79F, -0.06F, 0.0F, -0.10F, 2, 10, 8), row(0.86F, -0.05F, 0.0F, -0.05F, 7, 9, 10), row(0.90F, -0.04F, -0.01F, -0.13F, -4, 5, 5), row(1, 0, 0, 0, 0, 0, 0));
    /** How far the magazine is below its place. */
    static final Keys PISTOL_MAGAZINE = Keys.of(row(0, 0), row(0.12F, 0), row(0.28F, 19), row(0.42F, 19), row(0.60F, 3.6F), row(0.68F, 0), row(1, 0));
    /** Where the other hand goes on the gun. The last number is how much it follows the magazine instead. */
    static final Keys PISTOL_HAND = Keys.of(row(0, 6.9F, 4.4F, 10.4F, 0), row(0.15F, 3, -5, 13, 0), row(0.36F, 7.2F, 0.2F, 13, 1), row(0.68F, 7.2F, 0.0F, 13, 1), row(0.78F, 5.9F, 10.9F, 11.8F, 0), row(0.86F, 5.9F, 10.9F, 14.1F, 0), row(0.90F, 5.2F, 11.2F, 14.4F, 0), row(1, 6.9F, 4.4F, 10.4F, 0));
    static final Keys PISTOL_SLIDE = Keys.of(row(0, 0), row(0.79F, 0), row(0.86F, 1), row(0.875F, 1), row(0.90F, 0), row(1, 0));

    static final Keys RIFLE_BODY = Keys.of(row(0, 0, 0, 0, 0, 0, 0), row(0.12F, -0.05F, 0.10F, -0.02F, 12, 16, -26), row(0.45F, -0.07F, 0.10F, -0.02F, 15, 20, -34), row(0.62F, -0.06F, 0.10F, -0.02F, 12, 18, -31),
            row(0.68F, -0.06F, 0.14F, -0.02F, 16, 18, -29), row(0.79F, -0.05F, 0.0F, -0.08F, 0, 9, 10), row(0.86F, -0.04F, 0.0F, -0.03F, 4, 9, 12), row(0.90F, -0.03F, -0.01F, -0.11F, -3, 6, 7), row(1, 0, 0, 0, 0, 0, 0));
    static final Keys RIFLE_MAGAZINE = Keys.of(row(0, 0), row(0.15F, 0), row(0.19F, 1.4F), row(0.32F, 21), row(0.44F, 21), row(0.60F, 4), row(0.68F, 0), row(1, 0));
    static final Keys RIFLE_HAND = Keys.of(row(0, 8, 7.8F, 0.4F, 0), row(0.13F, 7.2F, 2.2F, 7.4F, 1), row(0.68F, 7.2F, 2.2F, 7.4F, 1), row(0.79F, 7.0F, 11.6F, 7.4F, 0), row(0.86F, 7.0F, 11.6F, 9.8F, 0), row(0.90F, 6.4F, 12, 10, 0), row(1, 8, 7.8F, 0.4F, 0));

    static final Keys SMG_HAND = Keys.of(row(0, 8, 6.9F, -0.8F, 0), row(0.13F, 7.2F, 1.0F, 4.7F, 1), row(0.68F, 7.2F, 1.0F, 4.7F, 1), row(0.79F, 7.0F, 11.6F, 9.0F, 0), row(0.86F, 7.0F, 11.6F, 11.2F, 0), row(0.90F, 6.4F, 12, 11.4F, 0), row(1, 8, 6.9F, -0.8F, 0));
    static final Keys SNIPER_HAND = Keys.of(row(0, 8, 7.3F, -1.0F, 0), row(0.13F, 7.2F, 4.6F, 7.2F, 1), row(0.68F, 7.2F, 4.6F, 7.2F, 1), row(0.80F, 8, 7.3F, -1.0F, 0), row(1, 8, 7.3F, -1.0F, 0));

    // ---- Revolver: the cylinder swings out to the left, six rounds go in at once, and it snaps shut ----

    static final Keys REVOLVER_BODY = Keys.of(row(0, 0, 0, 0, 0, 0, 0), row(0.12F, -0.08F, 0.12F, 0.02F, 34, 12, -14), row(0.24F, -0.10F, 0.12F, 0.02F, 40, 14, -20), row(0.40F, -0.10F, 0.10F, 0, 4, 20, -24), row(0.60F, -0.10F, 0.10F, 0, 2, 20, -24),
            row(0.72F, -0.09F, 0.10F, 0, 6, 18, -20), row(0.80F, -0.02F, 0.05F, -0.04F, 10, 4, 16), row(1, 0, 0, 0, 0, 0, 0));
    /** How far the cylinder is out, from 0 to 1. */
    static final Keys REVOLVER_OPEN = Keys.of(row(0, 0), row(0.08F, 0), row(0.17F, 1), row(0.73F, 1), row(0.80F, 0), row(1, 0));
    static final float SWING = 100;
    static final Keys REVOLVER_HAND = Keys.of(row(0, 6.8F, 3.9F, 11.2F, 0), row(0.08F, 5.4F, 8.4F, 7.6F, 0), row(0.18F, 3.2F, 7.4F, 7.6F, 0), row(0.33F, 3.0F, -6, 14, 0), row(0.36F, 3.0F, -6, 14, 1), row(0.52F, 5.05F, 7.4F, 15.4F, 1), row(0.62F, 5.05F, 7.4F, 11.2F, 1),
            row(0.66F, 5.05F, 7.4F, 11.4F, 0), row(0.73F, 3.0F, 7.6F, 8, 0), row(0.80F, 5.6F, 8.6F, 7.6F, 0), row(1, 6.8F, 3.9F, 11.2F, 0));

    // ---- Sniper rifle: turning the handle up, pulling it back, and everything the other way round ----

    static final int BOLT_FROM = 7, BOLT_TO = 25;
    /** How far the handle is up, and how far the bolt is back, both from 0 to 1. Time runs from 0 to 1. */
    static final Keys BOLT = Keys.of(row(0, 0, 0), row(0.18F, 1, 0), row(0.42F, 1, 1), row(0.54F, 1, 1), row(0.80F, 1, 0), row(1, 0, 0));
    static final float HANDLE_UP = 70, BOLT_BACK = 3.6F;

    /** Loading shells: turning the gun over, then once round for every shell, then working the pump. Times are in ticks. */
    static final float[] SHELL_POSE = {-0.06F, 0.16F, -0.06F, 16, 24, -52};
    static final Keys SHELL_HAND = Keys.of(row(0, 4, -8, 13, 0), row(0.45F, 7.8F, 4.6F, 11.6F, 0), row(0.62F, 7.8F, 6.4F, 9.4F, 1), row(0.80F, 6.6F, 1, 11, 1), row(1, 4, -8, 13, 1));

    static final Keys RACK_PUMP = Keys.of(row(0, 0), row(0.18F, 0), row(0.46F, 1), row(0.54F, 1), row(0.82F, 0), row(1, 0));

    // ---- Katana ----

    /** How long one cut takes, and how long the sword needs to come out, in ticks. */
    static final float CUT = 9, DRAW = 9;
    static final int FALL = 0, SWEEP = 1, RISE = 2, SPLIT = 3;

    /** Where the hands are, which way the blade points and which way its edge looks. */
    record Hold(Vector3f at, Quaternionf turn) {
        static Hold of(float x, float y, float z, float bx, float by, float bz, float ex, float ey, float ez) {
            Vector3f blade = new Vector3f(bx, by, bz).normalize(), edge = new Vector3f(ex, ey, ez);
            edge.sub(new Vector3f(blade).mul(edge.dot(blade))).normalize(); // the edge always looks straight away from the blade
            Vector3f back = edge.negate(new Vector3f()), right = blade.cross(back, new Vector3f());
            return new Hold(new Vector3f(x, y, z), new Quaternionf().setFromNormalized(new Matrix3f(right, blade, back)));
        }

        Hold to(Hold other, float t) {
            if (t <= 0) return this;
            return new Hold(at.lerp(other.at, t, new Vector3f()), turn.slerp(other.turn, t, new Quaternionf()));
        }
    }

    static final Hold READY = Hold.of(0.34F, -0.47F, -0.80F, -0.30F, 0.80F, -0.52F, -0.1F, -0.4F, -0.9F), RUNNING = Hold.of(0.40F, -0.52F, -0.74F, 0.30F, 0.82F, -0.42F, -0.2F, -0.2F, -0.9F),
            GUARDING = Hold.of(0.30F, -0.36F, -0.72F, -0.86F, 0.50F, -0.12F, 0, 0.25F, -0.95F), SHEATHED = Hold.of(-0.30F, -0.86F, -0.55F, -0.62F, -0.62F, 0.48F, 0.2F, 0.5F, -0.6F),
            DRAWN = Hold.of(0.20F, -0.40F, -0.85F, 0.15F, 0.30F, -0.94F, 0.9F, 0.3F, 0);
    /** Each cut: drawn back, halfway, and all the way through. */
    static final Hold[][] CUTS = {
            {Hold.of(0.40F, -0.20F, -0.66F, 0.50F, 0.80F, 0.30F, -0.5F, 0.1F, -0.8F), Hold.of(0.12F, -0.30F, -0.88F, -0.05F, 0.30F, -0.95F, -0.7F, -0.7F, 0), Hold.of(-0.20F, -0.38F, -0.82F, -0.86F, -0.14F, -0.50F, -0.3F, -0.8F, 0.5F)},
            {Hold.of(-0.26F, -0.30F, -0.68F, -0.94F, 0.24F, 0.05F, 0.1F, 0.1F, -0.9F), Hold.of(0.08F, -0.30F, -0.90F, -0.02F, 0.10F, -0.99F, 1, 0.05F, 0), Hold.of(0.42F, -0.34F, -0.70F, 0.95F, 0.10F, -0.20F, 0.2F, 0, 0.9F)},
            {Hold.of(0.42F, -0.60F, -0.62F, 0.72F, -0.50F, -0.42F, -0.3F, 0.4F, -0.8F), Hold.of(0.12F, -0.42F, -0.90F, 0.10F, 0.06F, -0.99F, -0.65F, 0.75F, 0), Hold.of(-0.18F, -0.18F, -0.74F, -0.62F, 0.74F, -0.10F, -0.5F, 0.3F, 0.7F)},
            {Hold.of(0.08F, 0.02F, -0.60F, 0.08F, 0.86F, 0.46F, 0, 0.5F, -0.85F), Hold.of(0.06F, -0.24F, -0.92F, 0, 0.26F, -0.96F, 0, -0.95F, -0.26F), Hold.of(0.05F, -0.42F, -0.84F, -0.05F, -0.24F, -0.97F, 0, -0.97F, 0.24F)}};

    /** Coming out: a wide sweep up from the hip, and then into the ready stance. */
    static Hold draw(Hold rest, float t) {
        if (t >= 1) return rest;
        return t < 0.45F ? SHEATHED.to(DRAWN, smooth(t / 0.45F)) : DRAWN.to(rest, smooth((t - 0.45F) / 0.55F));
    }

    static boolean cutting(float age) { return age >= 0 && age < CUT; }

    /** Winding up for a moment, one fast stroke, a short stop, and a slower way back. */
    static Hold cut(Hold rest, int kind, float age) {
        if (!cutting(age)) return rest;
        Hold[] cut = CUTS[kind];
        float struck = part(age, 0.9F, 3.7F);
        struck = 1 - (1 - struck) * (1 - struck);
        Hold now = rest.to(cut[0], smooth(age / 1.1F));
        now = struck <= 0 ? now : struck < 0.5F ? cut[0].to(cut[1], struck * 2) : cut[1].to(cut[2], struck * 2 - 1);
        return now.to(rest, smooth(part(age, 4.8F, CUT)));
    }

    /** How hard the sword is moving, from 0 to 1. Drives its trail of light. */
    static float force(float age) { return cutting(age) ? smooth(part(age, 0.8F, 1.5F)) * (1 - smooth(part(age, 2.8F, 5.4F))) : 0; }
}
