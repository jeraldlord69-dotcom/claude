package com.chromeneon.client.body;

import net.minecraft.util.Mth;

/**
 * How Mantis Blades move. Everything here is worked out from two clocks, one for folding out and one for the current cut,
 * so your own arms, other players and the trail of light behind a blade always agree with each other.
 * <p>Angles are for the right arm; the left arm mirrors them.
 */
final class BladeMoves {
    /** How long one cut takes, in ticks, and how long the blades take to fold out and in. */
    static final float CUT = 9, OUT = 10, IN = 8;

    /** Down across the body, back outwards, up from below, and both blades crossing. */
    static final int DOWN = 0, BACK = 1, UP = 2, CROSS = 3;

    /** Where an arm goes in a cut: drawn back first, then through to the other side. Degrees: up, inwards, tilt. Then a push right, up and forward. */
    record Stroke(float[] back, float[] through) {}

    /** Your own arms, turned around the shoulder just outside the bottom corner of the view. */
    static final Stroke[] OWN = {
            new Stroke(new float[] {24, -26, -14, 0.06F, 0.10F, -0.04F}, new float[] {-20, 58, 30, -0.10F, -0.04F, 0.20F}),
            new Stroke(new float[] {-4, 52, 34, -0.16F, 0.02F, 0.06F}, new float[] {6, -38, -20, 0.08F, 0.02F, 0.16F}),
            new Stroke(new float[] {-34, 8, 10, 0.02F, -0.16F, 0.02F}, new float[] {30, 30, -18, -0.08F, 0.12F, 0.22F}),
            new Stroke(new float[] {10, -34, -22, 0.10F, 0.08F, -0.06F}, new float[] {-6, 60, 26, -0.12F, -0.02F, 0.26F})};
    static final float[] OWN_READY = {0, 0, 0, 0, 0, 0}, OWN_RUN = {-14, -15, -12, 0.05F, -0.12F, -0.06F}, OWN_LEAP = {12, 2, -6, -0.02F, 0.06F, 0.18F};

    /** The arms of a whole player, in degrees: forward and up is negative, inwards is negative, out from the body is positive. */
    static final Stroke[] SEEN = {
            new Stroke(new float[] {-148, 22, 26}, new float[] {-34, -58, -10}),
            new Stroke(new float[] {-84, -72, 0}, new float[] {-88, 46, 8}),
            new Stroke(new float[] {8, 8, 22}, new float[] {-150, -26, -6}),
            new Stroke(new float[] {-104, 54, 14}, new float[] {-78, -56, 0})};
    static final float[] SEEN_READY = {-76, -12, 12}, SEEN_RUN = {52, 10, 20}, SEEN_LEAP = {-152, 18, 24};
    /** How far the chest turns with a cut, in degrees: drawn back, then through. */
    static final float[][] CHEST = {{20, -26}, {-22, 20}, {14, -18}, {0, 0}};

    private BladeMoves() {}

    static float smooth(float t) {
        t = Math.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static float fast(float t) {
        t = 1 - Math.clamp(t, 0, 1);
        return 1 - t * t * t;
    }

    /** Goes a little too far and settles back. */
    private static float snap(float t, float extra) {
        t = Math.clamp(t, 0, 1) - 1;
        return 1 + (extra + 1) * t * t * t + extra * t * t;
    }

    private static float part(float t, float from, float to) { return (t - from) / (to - from); }

    // ---- Folding out: the cover lifts, the spar swings round, the tip whips open and its point shoots out ----

    static float cover(float out) { return 30 * smooth(part(out, 0, 0.2F)) - 26 * smooth(part(out, 0.62F, 1)); }
    static float spar(float out) { return 177 * (1 - snap(part(out, 0.12F, 0.62F), 0.9F)); }
    static float tip(float out) { return 178 * (1 - snap(part(out, 0.36F, 0.84F), 1.3F)); }
    /** How much of the point is still hidden inside the tip. Below 0 it reaches a little further than usual. */
    static float hidden(float out) { return 1 - snap(part(out, 0.66F, 1), 1.6F); }

    // ---- One cut: a short draw back, a fast stroke, a moment at the end, and a slower way back ----

    static boolean cutting(float age) { return age >= 0 && age < CUT; }
    private static float drawn(float age) { return smooth(age / 1.1F); }
    private static float struck(float age) { return fast(part(age, 0.9F, 3.8F)); }
    private static float returned(float age) { return smooth(part(age, 4.6F, CUT)); }

    /** How hard the blade is moving, from 0 to 1. Drives the bend of the tip and the trail of light. */
    static float force(float age) { return cutting(age) ? smooth(part(age, 0.8F, 1.6F)) * (1 - smooth(part(age, 2.6F, 5.2F))) : 0; }

    /** The tip lags behind in a stroke and then swings past, so its bend depends on which way the blade is going. */
    static float flex(int kind, float age) {
        if (!cutting(age)) return 0;
        return (kind == BACK ? -1 : 1) * (9 * force(age) - 4 * Mth.sin(Mth.PI * Math.clamp(part(age, 4, 7.5F), 0, 1)));
    }

    /** Mixes a cut into the pose the arm is in, and gives back a new pose. */
    static float[] cut(float[] rest, Stroke stroke, float age) {
        if (!cutting(age)) return rest;
        float[] pose = new float[rest.length];
        float a = drawn(age), b = struck(age), c = returned(age);
        for (int i = 0; i < pose.length; i++) pose[i] = Mth.lerp(c, Mth.lerp(b, Mth.lerp(a, rest[i], stroke.back[i]), stroke.through[i]), rest[i]);
        return pose;
    }

    static float chest(int kind, float age) {
        if (!cutting(age)) return 0;
        return Mth.lerp(returned(age), Mth.lerp(struck(age), CHEST[kind][0] * drawn(age), CHEST[kind][1]), 0);
    }

    static float[] mix(float[] a, float[] b, float t) {
        if (t <= 0) return a;
        float[] pose = new float[a.length];
        for (int i = 0; i < pose.length; i++) pose[i] = Mth.lerp(t, a[i], b[i]);
        return pose;
    }

    /** What an arm does between cuts. Time is in ticks, stride is how far through a step the player is. */
    static float[] rest(float[] ready, float[] run, float[] leap, float running, float leaping, float time, float stride, boolean lead) {
        float[] pose = mix(mix(ready, run, running), leap, leaping);
        if (pose == ready || pose == run || pose == leap) pose = pose.clone();
        float calm = (1 - running) * (1 - leaping);
        pose[0] += calm * (1.3F * Mth.sin(time * 0.07F) + (lead ? -3 : 3)) + running * 6 * Mth.sin(stride);
        pose[1] += calm * 0.9F * Mth.sin(time * 0.049F + 1);
        pose[2] += running * 3 * Mth.cos(stride);
        return pose;
    }
}
