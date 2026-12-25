package com.chromeneon.client.weapon;

/** A movement written as a list of moments. Each row is a time and then some values; in between it eases from one row to the next. */
final class Keys {
    private final float[][] rows;

    private Keys(float[][] rows) { this.rows = rows; }

    static Keys of(float[]... rows) { return new Keys(rows); }
    static float[] row(float... values) { return values; }

    /** The values at a moment, without the time. */
    float[] at(float time) {
        int next = 0;
        while (next < rows.length && rows[next][0] <= time) next++;
        float[] from = rows[Math.max(0, next - 1)], to = rows[Math.min(rows.length - 1, next)], out = new float[from.length - 1];
        float t = from == to ? 0 : Moves.smooth((time - from[0]) / (to[0] - from[0]));
        for (int i = 0; i < out.length; i++) out[i] = from[i + 1] + (to[i + 1] - from[i + 1]) * t;
        return out;
    }

    float one(float time) { return at(time)[0]; }
}
