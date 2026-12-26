package com.chromeneon.client.mob;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * A movement written down as poses at certain ticks, with smooth curves in between. Every part keeps its own list, so one arm can be ahead of the other.
 * Turns are in degrees: x tips forwards (negative) and backwards, y turns left and right, z leans sideways.
 */
public final class Clip {
    private record Key(float time, float[] value) {}

    private final Map<String, List<Key>> tracks = new LinkedHashMap<>();
    private final Set<String> moving = new HashSet<>();
    private float now;

    /** Everything after this happens at this tick. */
    public Clip at(float time) {
        now = time;
        return this;
    }

    public Clip turn(String part, float x, float y, float z) {
        tracks.computeIfAbsent(part, p -> new ArrayList<>()).add(new Key(now, new float[] {x, y, z}));
        return this;
    }

    /** Moves a part instead of turning it, in pixels. A part can only do one of the two in a clip. */
    public Clip shift(String part, float x, float y, float z) {
        moving.add(part);
        return turn(part, x, y, z);
    }

    boolean moves(String part) { return moving.contains(part); }

    void each(float time, BiConsumer<String, float[]> use) {
        tracks.forEach((part, keys) -> use.accept(part, sample(keys, time)));
    }

    /** A curve through all the poses, without overshooting where it stands still. */
    private static float[] sample(List<Key> keys, float time) {
        int i = 0;
        while (i < keys.size() - 1 && keys.get(i + 1).time <= time) i++;
        Key a = keys.get(i);
        if (time <= a.time || i == keys.size() - 1) return a.value;
        Key b = keys.get(i + 1), before = i > 0 ? keys.get(i - 1) : null, after = i + 2 < keys.size() ? keys.get(i + 2) : null;
        float long_ = b.time - a.time, t = (time - a.time) / long_, t2 = t * t, t3 = t2 * t;
        float[] out = new float[3];
        for (int n = 0; n < 3; n++) {
            float from = slope(before, a, b, n) * long_, to = slope(a, b, after, n) * long_;
            out[n] = (2 * t3 - 3 * t2 + 1) * a.value[n] + (t3 - 2 * t2 + t) * from + (3 * t2 - 2 * t3) * b.value[n] + (t3 - t2) * to;
        }
        return out;
    }

    private static float slope(Key before, Key at, Key after, int n) {
        if (before == null || after == null) return 0;
        float in = (at.value[n] - before.value[n]) / (at.time - before.time), out = (after.value[n] - at.value[n]) / (after.time - at.time);
        return in * out <= 0 ? 0 : 2 * in * out / (in + out); // flat at a turning point
    }
}
