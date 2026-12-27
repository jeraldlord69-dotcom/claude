package com.chromeneon.client;

import com.chromeneon.config.ClientConfig;
import com.chromeneon.config.ClientConfig.Effects;
import com.chromeneon.cyberware.Stats;
import com.chromeneon.entity.Burst;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Draws the rings, shards and cuts of light that implants leave in the air. */
public class BurstRenderer extends EntityRenderer<Burst, BurstRenderer.State> {
    private static final int[] LIGHTS = {0xFF9E54, 0x8CD6FF, 0xFFEC60, 0x5CFFEC, 0xDE60FF};
    private static final int[] GROUPS = {0xFF4D5E, 0xFFC23A, 0x3FE0D4, 0xC86BFF, 0xFF1030}; // the four kinds of quickhacks, and the Blackwall
    private static final Vector3f FLAT_X = new Vector3f(1, 0, 0), FLAT_Z = new Vector3f(0, 0, 1);

    public static class State extends EntityRenderState {
        Burst.Kind kind = Burst.Kind.JUMP;
        float t, size, strength, length, age; // t runs from 0 to 1
        int light, seed, pieces, group;
        final Vector3f ahead = new Vector3f(), right = new Vector3f(), up = new Vector3f();
    }

    public BurstRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override public State createRenderState() { return new State(); }

    /** Some of them are long lines, so where they start says little about whether you can see them. */
    @Override
    public boolean shouldRender(Burst burst, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z, float partial) {
        return burst.size() > 1 || super.shouldRender(burst, frustum, x, y, z, partial);
    }

    @Override
    public void extractRenderState(Burst burst, State state, float partial) {
        super.extractRenderState(burst, state, partial);
        state.kind = burst.kind();
        state.t = Math.clamp((burst.tickCount + partial) / state.kind.life, 0, 1);
        state.light = LIGHTS[burst.tier().ordinal()];
        state.group = burst.tier().ordinal();
        state.size = state.kind == Burst.Kind.PUNCH ? Stats.waveReach(burst.tier()) : state.kind == Burst.Kind.SHOCK ? Stats.shockReach(burst.tier()) : 1;
        state.length = burst.size();
        state.age = burst.tickCount + partial;
        state.seed = burst.getId();
        state.strength = ClientConfig.calm() ? 0.45F : 1;
        state.pieces = ClientConfig.EFFECTS.get() == Effects.FULL ? 16 : ClientConfig.EFFECTS.get() == Effects.REDUCED ? 9 : 5;
        Vec3 ahead = Vec3.directionFromRotation(burst.getXRot(), burst.getYRot()), right = Vec3.directionFromRotation(0, burst.getYRot() + 90);
        state.ahead.set((float) ahead.x, (float) ahead.y, (float) ahead.z);
        state.right.set((float) right.x, (float) right.y, (float) right.z);
        state.right.cross(state.ahead, state.up);
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        if (s.t >= 1) return;
        out.submitCustomGeometry(pose, RenderTypes.lightning(), (p, buffer) -> {
            Pen pen = new Pen(p, buffer);
            switch (s.kind) {
                case JUMP -> jump(s, pen);
                case PUNCH -> punch(s, pen);
                case CUT -> {
                    cut(s, pen, 0, 0.62F, 1);
                    cut(s, pen, 0.18F, -0.75F, 0.6F);
                }
                case LEAP -> leap(s, pen);
                case SLASH -> cut(s, pen, 0, s.seed % 2 == 0 ? 0.55F : -0.55F, 0.9F);
                case SHOCK -> shock(s, pen);
                case REVIVE -> {
                    revive(s, pen, 0, 0xFF3C5A);
                    revive(s, pen, 0.22F, 0xFFFFFF);
                }
                case RAGE -> revive(s, pen, 0, 0xFF2A2A);
                case SLAM -> slam(s, pen, 1, 0xFF2A40, 0xFFD8DC);
                case PULSE -> pulse(s, pen);
                case BLAST -> blast(s, pen, 2.4F, 0xFFA040);
                case FURNACE -> { blast(s, pen, 6, 0xFF7A20); slam(s, pen, 1.35F, 0xFF8A2C, 0xFFE0A0); }
                case GLINT -> glint(s, pen);
                case LINE -> bolt(pen, new Vector3f(), new Vector3f(s.ahead).mul(s.length), 0.03F, 0xFF4A5C, (0.5F + 0.5F * s.t) * s.strength);
                case BEAM -> beam(s, pen);
                case LANE -> lane(s, pen);
                case CASTLE -> castle(s, pen);
                case MARK -> mark(s, pen);
                case GUEST -> guest(s, pen);
                case PULL -> pull(s, pen);
                case SCRAP -> scrap(s, pen);
                case ARMS -> {
                    cut(s, pen, 0, 0.8F, 1);
                    cut(s, pen, 0.1F, -0.8F, 1);
                }
                case HACK -> hack(s, pen, GROUPS[s.group]);
                case HACK_WAVE -> {
                    blast(s, pen, 4, GROUPS[s.group]);
                    dashes(pen, 0.4F + 4.6F * s.t, 0, s.t * 2, 30, 0.18F, GROUPS[s.group], (1 - s.t) * s.strength);
                }
                case HACK_BLAST -> {
                    blast(s, pen, 7, GROUPS[s.group]);
                    shock(s, pen);
                    dashes(pen, 0.5F + 8 * s.t, 0, s.t * 2, 44, 0.3F, GROUPS[s.group], (1 - s.t) * s.strength);
                }
            }
        });
    }

    /** A ring in the plane of two directions, brightest at its outer edge. */
    private static void ring(Pen pen, Vector3f mid, Vector3f a, Vector3f b, float radius, float width, int colour, float alpha) {
        if (alpha <= 0) return;
        float inner = Math.max(0, radius - width);
        for (int i = 0; i < 28; i++) {
            float p = Mth.TWO_PI * i / 28, q = Mth.TWO_PI * (i + 1) / 28, pc = Mth.cos(p), ps = Mth.sin(p), qc = Mth.cos(q), qs = Mth.sin(q);
            pen.quad(mid.x + (a.x * pc + b.x * ps) * inner, mid.y + (a.y * pc + b.y * ps) * inner, mid.z + (a.z * pc + b.z * ps) * inner, colour, 0,
                    mid.x + (a.x * qc + b.x * qs) * inner, mid.y + (a.y * qc + b.y * qs) * inner, mid.z + (a.z * qc + b.z * qs) * inner, colour, 0,
                    mid.x + (a.x * qc + b.x * qs) * radius, mid.y + (a.y * qc + b.y * qs) * radius, mid.z + (a.z * qc + b.z * qs) * radius, colour, alpha,
                    mid.x + (a.x * pc + b.x * ps) * radius, mid.y + (a.y * pc + b.y * ps) * radius, mid.z + (a.z * pc + b.z * ps) * radius, colour, alpha);
        }
    }

    /** A thin sliver of light from one point to another, widest near its start. */
    private static void shard(Pen pen, Vector3f from, Vector3f to, Vector3f side, float width, int colour, float alpha) {
        pen.quad(from.x - side.x * width, from.y - side.y * width, from.z - side.z * width, 0xFFFFFF, alpha, from.x + side.x * width, from.y + side.y * width, from.z + side.z * width, 0xFFFFFF, alpha,
                to.x, to.y, to.z, colour, 0, to.x, to.y, to.z, colour, 0);
    }

    private static float random(State s, int i) { return Mth.frac(Mth.sin(s.seed * 12.9898F + i * 78.233F) * 43758.547F); }

    private static void jump(State s, Pen pen) {
        float grow = 1 - (1 - s.t) * (1 - s.t), fade = (1 - s.t) * s.strength;
        ring(pen, new Vector3f(0, 0.05F, 0), FLAT_X, FLAT_Z, 0.35F + grow * 1.5F, 0.5F, s.light, fade);
        ring(pen, new Vector3f(0, -0.25F - grow * 0.35F, 0), FLAT_X, FLAT_Z, 0.2F + grow * 0.9F, 0.3F, 0xFFFFFF, fade * 0.7F);
        for (int i = 0; i < s.pieces; i++) {
            float a = Mth.TWO_PI * (i + random(s, i)) / s.pieces, r = 0.25F + random(s, i + 40) * 0.35F, x = Mth.cos(a) * r, z = Mth.sin(a) * r, top = -0.05F - grow * 0.7F;
            pen.upright(x, z, top, top - 0.5F - random(s, i + 80) * 0.5F, 0.02F, s.light, fade, 0);
        }
    }

    private static void punch(State s, Pen pen) {
        float grow = 1 - (1 - s.t) * (1 - s.t) * (1 - s.t), fade = (1 - s.t) * s.strength;
        Vector3f mid = new Vector3f(s.ahead).mul(0.3F + grow * 0.5F), mid2 = new Vector3f(s.ahead).mul(-0.1F);
        ring(pen, mid, s.right, s.up, 0.2F + grow * s.size, 0.55F, s.light, fade);
        ring(pen, mid2, s.right, s.up, 0.1F + grow * s.size * 0.6F, 0.35F, 0xFFFFFF, fade * 0.8F);
        ring(pen, new Vector3f(0, -0.5F, 0), FLAT_X, FLAT_Z, 0.3F + grow * s.size, 0.25F, s.light, fade * 0.5F);
        if (s.t < 0.3F) ring(pen, mid2, s.right, s.up, 0.7F, 0.7F, 0xFFFFFF, (1 - s.t / 0.3F) * s.strength * 0.8F);
        for (int i = 0; i < s.pieces; i++) {
            float a = Mth.TWO_PI * (i + random(s, i)) / s.pieces, near = 0.25F + grow * 0.7F, far = near + 0.4F + random(s, i + 30) * s.size * 0.6F * grow;
            Vector3f out = new Vector3f(s.right).mul(Mth.cos(a)).add(new Vector3f(s.up).mul(Mth.sin(a))).add(new Vector3f(s.ahead).mul(0.5F)), side = new Vector3f(out).cross(s.ahead).normalize();
            shard(pen, new Vector3f(out).mul(near), new Vector3f(out).mul(far), side, 0.045F, s.light, fade);
        }
    }

    /** A thin curved line of almost white light that races along its arc and then dies away. */
    private static void cut(State s, Pen pen, float late, float tilt, float strong) {
        float t = (s.t - late) / (1 - late);
        if (t <= 0) return;
        float head = Math.min(1, t * 3), tail = Math.max(0, t * 1.5F - 0.5F), fade = Math.min(1, (1 - t) * 1.6F) * s.strength * strong;
        int pale = Pen.mix(s.light, 0xFFFFFF, 0.65F);
        Vector3f a = new Vector3f(s.right).mul(Mth.cos(tilt)).add(new Vector3f(s.up).mul(Mth.sin(tilt))), b = new Vector3f(s.up).mul(Mth.cos(tilt)).sub(new Vector3f(s.right).mul(Mth.sin(tilt)));
        int steps = 18;
        for (int i = 0; i < steps; i++) {
            float p = Mth.lerp(i / (float) steps, tail, head), q = Mth.lerp((i + 1) / (float) steps, tail, head);
            Vector3f p0 = arc(s, a, b, p, 0), p1 = arc(s, a, b, p, 1), q0 = arc(s, a, b, q, 0), q1 = arc(s, a, b, q, 1), p2 = arc(s, a, b, p, 2), q2 = arc(s, a, b, q, 2);
            pen.quad(p0.x, p0.y, p0.z, pale, 0, q0.x, q0.y, q0.z, pale, 0, q1.x, q1.y, q1.z, 0xFFFFFF, fade * 0.8F, p1.x, p1.y, p1.z, 0xFFFFFF, fade * 0.8F);
            pen.quad(p1.x, p1.y, p1.z, 0xFFFFFF, fade * 0.8F, q1.x, q1.y, q1.z, 0xFFFFFF, fade * 0.8F, q2.x, q2.y, q2.z, pale, 0, p2.x, p2.y, p2.z, pale, 0);
        }
    }

    /** Edge runs across the line: 0 is its inside, 1 its bright middle, 2 its outside. */
    private static Vector3f arc(State s, Vector3f a, Vector3f b, float along, float edge) {
        float angle = (along - 0.5F) * 2.2F, thick = Mth.sin(along * Mth.PI) * (edge < 1 ? 0.13F : 0.05F), r = 1.2F + thick * (edge - 1);
        return new Vector3f(a).mul(Mth.sin(angle) * r).add(new Vector3f(b).mul(Mth.cos(angle) * r - 0.95F)).add(new Vector3f(s.ahead).mul(-0.25F));
    }

    /** Crooked lines of electricity jumping outwards, in a new shape every other tick. */
    private static void shock(State s, Pen pen) {
        float fade = (1 - s.t) * s.strength, grow = Math.min(1, s.t * 4);
        int shape = (int) (s.t * 5), arms = Math.max(5, s.pieces * 2 / 3);
        ring(pen, new Vector3f(0, -0.7F, 0), FLAT_X, FLAT_Z, 0.4F + grow * s.size, 0.4F, 0x9FE8FF, fade * 0.7F);
        for (int i = 0; i < arms; i++) {
            float a = Mth.TWO_PI * (i + random(s, i + shape * 31)) / arms, rise = random(s, i + 200 + shape * 7) * 1.4F - 0.9F, far = s.size * (0.6F + 0.4F * random(s, i + 300)) * grow;
            Vector3f out = new Vector3f(Mth.cos(a), 0, Mth.sin(a)), last = new Vector3f(out).mul(0.3F);
            int joints = 6;
            for (int j = 1; j <= joints; j++) {
                float r = 0.3F + (far - 0.3F) * j / joints, side = (random(s, i * 13 + j * 5 + shape * 97) - 0.5F) * 0.55F, up = (random(s, i * 17 + j * 3 + shape * 61) - 0.5F) * 0.5F;
                Vector3f next = new Vector3f(out).mul(r).add(-out.z * side, rise * j / joints + up, out.x * side);
                bolt(pen, last, next, 0.05F, 0x5CC8FF, fade * 0.5F);
                bolt(pen, last, next, 0.016F, 0xFFFFFF, fade);
                last = next;
            }
        }
    }

    /** Two crossed strips, so a line looks equally thick from every side. */
    public static void bolt(Pen pen, Vector3f a, Vector3f b, float w, int colour, float alpha) {
        pen.quad(a.x, a.y - w, a.z, colour, alpha, a.x, a.y + w, a.z, colour, alpha, b.x, b.y + w, b.z, colour, alpha, b.x, b.y - w, b.z, colour, alpha);
        Vector3f side = new Vector3f(b).sub(a).cross(0, 1, 0);
        if (side.lengthSquared() < 1.0E-6F) return;
        side.normalize(w);
        pen.quad(a.x - side.x, a.y - side.y, a.z - side.z, colour, alpha, a.x + side.x, a.y + side.y, a.z + side.z, colour, alpha, b.x + side.x, b.y + side.y, b.z + side.z, colour, alpha, b.x - side.x, b.y - side.y, b.z - side.z, colour, alpha);
    }

    /** A heartbeat: a ring that races along the ground, one standing around the body, and thin rays upwards. */
    private static void revive(State s, Pen pen, float late, int colour) {
        float t = (s.t - late) / (1 - late);
        if (t <= 0) return;
        float grow = 1 - (1 - t) * (1 - t) * (1 - t), fade = (1 - t) * s.strength;
        ring(pen, new Vector3f(0, -0.95F, 0), FLAT_X, FLAT_Z, 0.3F + grow * 3.2F, 0.7F, colour, fade);
        ring(pen, new Vector3f(0, 0, 0), s.right, s.up, 0.2F + grow * 1.3F, 0.35F, colour, fade * 0.8F);
        for (int i = 0; i < s.pieces; i++) {
            float a = Mth.TWO_PI * (i + random(s, i)) / s.pieces, r = 0.5F + random(s, i + 40) * 0.6F;
            pen.upright(Mth.cos(a) * r, Mth.sin(a) * r, -0.9F + grow * 0.8F, 0.2F + grow * 2.2F * random(s, i + 90), 0.018F, colour, fade, 0);
        }
    }

    /** The ground gives way: two rings racing outwards and splinters of light thrown up. */
    private static void blast(State s, Pen pen, float size, int colour) {
        float grow = 1 - (1 - s.t) * (1 - s.t) * (1 - s.t), fade = (1 - s.t) * s.strength, r = 0.3F + grow * size;
        ring(pen, new Vector3f(), FLAT_X, FLAT_Z, r, 0.35F * size, colour, fade);
        ring(pen, new Vector3f(), s.right, s.up, r * 0.7F, 0.25F * size, colour, fade * 0.8F);
        ring(pen, new Vector3f(), s.ahead, s.up, r * 0.7F, 0.25F * size, 0xFFF0C8, fade * 0.6F);
    }

    /** His shot: a white line with a cold edge that thins out, and rings along it. */
    private static void beam(State s, Pen pen) {
        float fade = (1 - s.t) * (1 - s.t) * s.strength, wide = 0.22F * (1 - s.t) + 0.02F;
        Vector3f end = new Vector3f(s.ahead).mul(s.length);
        for (int i = 0; i < 2; i++) { // two crossed ribbons for the glow, and a hard line inside
            Vector3f side = new Vector3f(i == 0 ? s.right : s.up).mul(wide * 2.4F);
            pen.quad(-side.x, -side.y, -side.z, 0x9CC4FF, 0, 0, 0, 0, 0x9CC4FF, fade * 0.8F, end.x, end.y, end.z, 0x9CC4FF, fade * 0.8F, end.x - side.x, end.y - side.y, end.z - side.z, 0x9CC4FF, 0);
            pen.quad(0, 0, 0, 0x9CC4FF, fade * 0.8F, side.x, side.y, side.z, 0x9CC4FF, 0, end.x + side.x, end.y + side.y, end.z + side.z, 0x9CC4FF, 0, end.x, end.y, end.z, 0x9CC4FF, fade * 0.8F);
        }
        bolt(pen, new Vector3f(), end, wide * 0.45F, 0xFFFFFF, fade);
        for (float at = 0.6F; at < Math.min(s.length, 26); at += 3.2F) ring(pen, new Vector3f(s.ahead).mul(at), s.right, s.up, 0.15F + s.t * (0.8F - at * 0.02F), 0.08F, 0xC4DAFF, fade);
    }

    /** A line on the ground. It fills from its edges, and when it is full, light stands up out of it. */
    private static void lane(State s, Pen pen) {
        float wait = com.chromeneon.mob.Rook.LANES, half = 0.95F, full = Math.clamp(s.age / wait, 0, 1), after = Math.max(0, s.age - wait) / 9;
        if (after >= 1) return;
        Vector3f a = new Vector3f(s.ahead).mul(-s.length), b = new Vector3f(s.ahead).mul(s.length), side = new Vector3f(s.right).mul(half);
        float strong = s.strength * (after > 0 ? 1 - after : Math.min(1, s.age / 6));
        int colour = after > 0 ? 0xFFFFFF : Pen.mix(0x9CC4FF, 0xFF5A6A, full);
        for (int i = -1; i <= 1; i += 2) { // both edges, and the fill that closes in on the middle
            float in = 1 - full;
            pen.quad(a.x + side.x * i, 0, a.z + side.z * i, colour, 0.75F * strong, b.x + side.x * i, 0, b.z + side.z * i, colour, 0.75F * strong,
                    b.x + side.x * i * 0.9F, 0, b.z + side.z * i * 0.9F, colour, 0.75F * strong, a.x + side.x * i * 0.9F, 0, a.z + side.z * i * 0.9F, colour, 0.75F * strong);
            pen.quad(a.x + side.x * i, 0, a.z + side.z * i, colour, 0.34F * strong, b.x + side.x * i, 0, b.z + side.z * i, colour, 0.34F * strong,
                    b.x + side.x * i * in, 0, b.z + side.z * i * in, colour, 0.14F * strong, a.x + side.x * i * in, 0, a.z + side.z * i * in, colour, 0.14F * strong);
            if (after > 0) {
                float up = 0.6F + 3.4F * after;
                pen.quad(a.x + side.x * i, 0, a.z + side.z * i, 0xC4DAFF, 0.8F * strong, b.x + side.x * i, 0, b.z + side.z * i, 0xC4DAFF, 0.8F * strong, b.x + side.x * i, up, b.z + side.z * i, 0xC4DAFF, 0, a.x + side.x * i, up, a.z + side.z * i, 0xC4DAFF, 0);
            }
        }
    }

    /** A circle on the ground. It fills from its edge, and when it is full, light stands up out of it. */
    private static void mark(State s, Pen pen) {
        float wait = com.chromeneon.mob.Keeper.WARNING, full = Math.clamp(s.age / wait, 0, 1), after = Math.max(0, s.age - wait) / 10, r = s.length;
        if (after >= 1) return;
        float strong = s.strength * (after > 0 ? 1 - after : Math.min(1, s.age / 5));
        int colour = after > 0 ? 0xFFFFFF : Pen.mix(0xFFB24A, 0xFF3C50, full);
        ring(pen, new Vector3f(), FLAT_X, FLAT_Z, r, 0.10F, colour, 0.95F * strong);
        ring(pen, new Vector3f(), FLAT_X, FLAT_Z, r, Math.max(0.12F, r * full), colour, 0.36F * strong);
        if (after == 0) {
            dashes(pen, r * (1.35F - 0.35F * full), 0.01F, s.age * 0.05F, 10, 0.06F, colour, 0.7F * strong);
            return;
        }
        float up = 0.6F + 3.2F * after;
        for (int i = 0; i < 20; i++) {
            float a = Mth.TWO_PI * i / 20, b = Mth.TWO_PI * (i + 1) / 20;
            pen.quad(Mth.cos(a) * r, 0, Mth.sin(a) * r, 0xFFD8A0, 0.8F * strong, Mth.cos(b) * r, 0, Mth.sin(b) * r, 0xFFD8A0, 0.8F * strong, Mth.cos(b) * r, up, Mth.sin(b) * r, 0xFF5A50, 0, Mth.cos(a) * r, up, Mth.sin(a) * r, 0xFF5A50, 0);
        }
    }

    /** Two changing places: a square tower of light that shoots up around each of them. */
    private static void castle(State s, Pen pen) {
        float fade = (1 - s.t) * s.strength, up = 3.6F * (1 - (1 - s.t) * (1 - s.t)), r = 0.62F;
        float[][] corners = {{-r, -r}, {r, -r}, {r, r}, {-r, r}};
        for (int i = 0; i < 4; i++) {
            float[] a = corners[i], b = corners[(i + 1) % 4];
            pen.quad(a[0], 0, a[1], 0xDCE8FF, 0.55F * fade, b[0], 0, b[1], 0xDCE8FF, 0.55F * fade, b[0], up, b[1], 0x9CC4FF, 0, a[0], up, a[1], 0x9CC4FF, 0);
            pen.upright(a[0], a[1], 0, up + 0.5F, 0.03F, 0xFFFFFF, fade, 0);
            for (int n = 0; n < 2; n++) { // the battlements
                float t = 0.14F + n * 0.46F, q = t + 0.26F, x0 = Mth.lerp(t, a[0], b[0]), z0 = Mth.lerp(t, a[1], b[1]), x1 = Mth.lerp(q, a[0], b[0]), z1 = Mth.lerp(q, a[1], b[1]);
                pen.quad(x0, up, z0, 0xFFFFFF, fade * 0.8F, x1, up, z1, 0xFFFFFF, fade * 0.8F, x1, up + 0.3F, z1, 0xFFFFFF, fade * 0.8F, x0, up + 0.3F, z0, 0xFFFFFF, fade * 0.8F);
            }
        }
        ring(pen, new Vector3f(0, 0.03F, 0), FLAT_X, FLAT_Z, 0.5F + s.t * 2.2F, 0.5F, 0xC4DAFF, fade);
    }

    /** Code taking hold of a body: rings of short dashes that turn against each other and close in, small squares rising, and one bright line that scans it from top to bottom. */
    private static void hack(State s, Pen pen, int colour) {
        float fade = Math.min(1, (1 - s.t) * 2.2F) * s.strength, close = 1 - (1 - s.t) * (1 - s.t);
        for (int i = 0; i < 3; i++) dashes(pen, 1.25F - 0.5F * close, -0.75F + i * 0.7F, (i % 2 == 0 ? 1 : -1) * s.t * 3 + i, 14, 0.05F, i == 1 ? Pen.mix(colour, 0xFFFFFF, 0.5F) : colour, fade);
        float scan = 1.1F - 2.1F * Math.min(1, s.t * 1.6F);
        if (s.t < 0.62F) ring(pen, new Vector3f(0, scan, 0), FLAT_X, FLAT_Z, 0.8F, 0.8F, colour, fade * 0.5F);
        for (int i = 0; i < s.pieces * 2; i++) {
            float a = Mth.TWO_PI * random(s, i), r = 0.45F + random(s, i + 50) * 0.5F, y = -0.9F + random(s, i + 100) * 1.4F + s.t * 0.9F, w = 0.02F + random(s, i + 150) * 0.03F;
            if (((int) (s.t * 12) + i) % 3 == 0) continue; // they flicker like characters on a screen
            pen.upright(Mth.cos(a) * r, Mth.sin(a) * r, y, y + w * 2, w, i % 4 == 0 ? 0xFFFFFF : colour, fade, fade);
        }
    }

    /** Warm dust that climbs around a body, and two rings that pass each other. */
    private static void guest(State s, Pen pen) {
        float fade = Math.min(1, (1 - s.t) * 1.8F) * s.strength;
        for (int side = -1; side <= 1; side += 2) dashes(pen, 0.95F - 0.25F * Mth.sin(s.t * Mth.PI), side * (1 - 2 * s.t) * 1.1F, side * s.t * 4, 18, 0.05F, 0xFFC468, fade);
        for (int i = 0; i < s.pieces * 3; i++) {
            float a = Mth.TWO_PI * random(s, i) + s.t * 2.4F, r = 0.85F + random(s, i + 50) * 0.5F, y = -1 + random(s, i + 100) + s.t * (1.2F + random(s, i + 150)), w = 0.015F + random(s, i + 200) * 0.025F;
            pen.upright(Mth.cos(a) * r, Mth.sin(a) * r, y, y + w * 3, w, i % 3 == 0 ? 0xFFF4D8 : 0xFFB04A, fade, fade * 0.3F);
        }
    }

    /** Rings that keep falling into one point, and slivers that are dragged along with them. */
    private static void pull(State s, Pen pen) {
        float fade = Math.min(1, Math.min(s.t * 6, (1 - s.t) * 5)) * s.strength;
        for (int i = 0; i < 3; i++) {
            float q = Mth.frac(s.t * 2.6F + i / 3F), r = s.length * (1 - q) * (1 - q) + 0.15F;
            ring(pen, new Vector3f(), FLAT_X, FLAT_Z, r, 0.05F + 0.22F * (1 - q), 0xFFA040, fade * q);
            ring(pen, new Vector3f(), s.right, s.up, r * 0.75F, 0.04F + 0.16F * (1 - q), 0xFFD8A0, fade * q * 0.6F);
        }
        for (int i = 0; i < s.pieces * 2; i++) {
            float q = Mth.frac(s.t * 3 + random(s, i)), a = Mth.TWO_PI * random(s, i + 40), h = random(s, i + 80) * 2 - 1, flat = Mth.sqrt(1 - h * h), r = s.length * (1 - q) * 0.9F;
            Vector3f way = new Vector3f(Mth.cos(a) * flat, h, Mth.sin(a) * flat), side = new Vector3f(way.z, 0, -way.x);
            if (side.lengthSquared() < 1e-4F) continue;
            shard(pen, new Vector3f(way).mul(r + 0.1F), new Vector3f(way).mul(r + 0.9F), side.normalize(), 0.03F, 0xFFB04A, fade * q);
        }
        ring(pen, new Vector3f(), s.right, s.up, 0.25F + 0.35F * s.t, 0.4F, 0xFFB04A, fade * 0.6F);
    }

    /** A glowing lump of metal that tumbles along its line, with a tail of heat. */
    private static void scrap(State s, Pen pen) {
        float q = Math.min(1, s.age / com.chromeneon.cyberware.Guest.FLIGHT), past = Math.max(0, s.age - com.chromeneon.cyberware.Guest.FLIGHT) / 3;
        Vector3f at = new Vector3f(s.ahead).mul(s.length * q), tail = new Vector3f(s.ahead).mul(s.length * Math.max(0, q - 0.3F));
        if (past > 0) {
            ring(pen, at, s.right, s.up, 0.2F + past * 1.1F, 0.4F, 0xFFA040, (1 - past) * s.strength);
            return;
        }
        shard(pen, at, tail, s.right, 0.16F, 0xFF8A2C, 0.8F * s.strength);
        shard(pen, at, tail, s.up, 0.16F, 0xFF8A2C, 0.8F * s.strength);
        for (int i = 0; i < 4; i++) {
            float w = 0.1F + random(s, i) * 0.12F, a = s.age * 0.9F + i * 1.7F, x = at.x + Mth.cos(a) * 0.12F, y = at.y + Mth.sin(a * 1.3F) * 0.12F, z = at.z + Mth.sin(a) * 0.12F;
            pen.box(x - w, y - w, z - w, x + w, y + w, z + w, i == 0 ? 0xFFF0C8 : i == 1 ? 0xFFB04A : 0xC85A1E, 0.85F * s.strength);
        }
    }

    /** A flat ring made of short dashes. */
    private static void dashes(Pen pen, float radius, float y, float turn, int count, float width, int colour, float alpha) {
        for (int i = 0; i < count; i++) {
            float p = turn + Mth.TWO_PI * i / count, q = p + Mth.TWO_PI / count * (i % 3 == 0 ? 0.75F : 0.4F), pc = Mth.cos(p), ps = Mth.sin(p), qc = Mth.cos(q), qs = Mth.sin(q), in = radius - width;
            pen.quad(pc * in, y, ps * in, colour, alpha, qc * in, y, qs * in, colour, alpha, qc * radius, y, qs * radius, colour, alpha, pc * radius, y, ps * radius, colour, alpha);
            pen.quad(pc * radius, y - width * 0.6F, ps * radius, colour, alpha, qc * radius, y - width * 0.6F, qs * radius, colour, alpha, qc * radius, y + width * 0.6F, qs * radius, colour, alpha, pc * radius, y + width * 0.6F, ps * radius, colour, alpha);
        }
    }

    /** A hit that never arrived: a quick shield of light in front of the body. */
    private static void glint(State s, Pen pen) {
        float fade = (1 - s.t) * s.strength;
        Vector3f front = new Vector3f(s.ahead).mul(0.5F);
        ring(pen, front, s.right, s.up, 0.55F + s.t * 0.3F, 0.18F, s.light, fade);
        ring(pen, front, s.right, s.up, 0.3F + s.t * 0.2F, 0.08F, 0xFFFFFFFF, fade * 0.8F);
    }

    private static void slam(State s, Pen pen, float size, int colour, int inner) {
        float grow = 1 - (1 - s.t) * (1 - s.t) * (1 - s.t), fade = (1 - s.t) * s.strength;
        ring(pen, new Vector3f(0, 0.06F, 0), FLAT_X, FLAT_Z, 0.4F + grow * 4.2F * size, 1.1F, colour, fade);
        ring(pen, new Vector3f(0, 0.09F, 0), FLAT_X, FLAT_Z, 0.2F + grow * 2.9F * size, 0.4F, inner, fade * 0.8F);
        for (int i = 0; i < s.pieces; i++) {
            float a = Mth.TWO_PI * (i + random(s, i)) / s.pieces, r = 0.6F + grow * (1.4F + random(s, i + 40) * 2);
            pen.upright(Mth.cos(a) * r, Mth.sin(a) * r, 0, 0.35F + (1 - s.t) * (0.5F + random(s, i + 80) * 1.1F), 0.035F, colour, fade, 0);
        }
    }

    /** A ball of broken signal: rings standing at three angles that grow to the edge of its reach, with crooked lines between them. */
    private static void pulse(State s, Pen pen) {
        float grow = 1 - (1 - s.t) * (1 - s.t), fade = (1 - s.t) * s.strength, r = 0.3F + grow * 7.7F;
        ring(pen, new Vector3f(0, -1.2F, 0), FLAT_X, FLAT_Z, r, 1.3F, 0xFF2A40, fade);
        ring(pen, new Vector3f(), FLAT_X, FLAT_Z, r * 0.96F, 0.5F, 0xFF6A78, fade * 0.7F);
        ring(pen, new Vector3f(), s.right, s.up, r * 0.5F, 0.6F, 0xFF2A40, fade * 0.6F);
        ring(pen, new Vector3f(), s.ahead, s.up, r * 0.5F, 0.6F, 0xFF2A40, fade * 0.6F);
        int shape = (int) (s.t * 7);
        for (int i = 0; i < s.pieces; i++) {
            float a = Mth.TWO_PI * (i + random(s, i + shape * 31)) / s.pieces;
            Vector3f from = new Vector3f(Mth.cos(a) * r * 0.45F, random(s, i + 7) - 0.8F, Mth.sin(a) * r * 0.45F), to = new Vector3f(Mth.cos(a + 0.12F) * r, random(s, i + 60 + shape) * 1.6F - 1, Mth.sin(a + 0.12F) * r);
            bolt(pen, from, to, 0.04F, 0xFF3048, fade * 0.7F);
            bolt(pen, from, to, 0.014F, 0xFFFFFF, fade);
        }
    }

    private static void leap(State s, Pen pen) {
        float grow = 1 - (1 - s.t) * (1 - s.t), fade = (1 - s.t) * s.strength;
        ring(pen, new Vector3f(), s.right, s.up, 0.4F + grow * 0.9F, 0.45F, s.light, fade);
        ring(pen, new Vector3f(s.ahead).mul(1.2F), s.right, s.up, 0.3F + grow * 0.55F, 0.3F, 0xFFFFFF, fade * 0.7F);
        for (int i = 0; i < s.pieces; i++) {
            float a = Mth.TWO_PI * random(s, i), r = 0.3F + random(s, i + 20) * 0.6F;
            Vector3f from = new Vector3f(s.right).mul(Mth.cos(a) * r).add(new Vector3f(s.up).mul(Mth.sin(a) * r)).add(new Vector3f(s.ahead).mul(grow * 2.6F * random(s, i + 60)));
            shard(pen, from, new Vector3f(s.ahead).mul(1.1F + random(s, i + 90)).negate().add(from), s.right, 0.03F, s.light, fade);
        }
    }
}
