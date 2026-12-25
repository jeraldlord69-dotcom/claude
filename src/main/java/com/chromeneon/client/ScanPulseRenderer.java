package com.chromeneon.client;

import com.chromeneon.config.ClientConfig;
import com.chromeneon.config.ClientConfig.Effects;
import com.chromeneon.cyberware.Stats;
import com.chromeneon.entity.ScanPulse;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Draws the scan wave: light racing over the ground, a wall of light at its edge, and a lock-on reticle and a name over each hostile. */
public class ScanPulseRenderer extends EntityRenderer<ScanPulse, ScanPulseRenderer.State> {
    private static final float LIFT = 0.03F; // keeps light just above the block so it doesn't flicker

    public static class State extends EntityRenderState {
        List<ScanPulse.Tile> tiles = List.of();
        final List<Mark> marks = new ArrayList<>();
        final List<Tag> tags = new ArrayList<>();
        final float[] edgeHeights = new float[SEGMENTS + 1];
        float age, radius, range;
        Effects detail = Effects.FULL;
        boolean calm;
    }

    record Tag(float x, float y, float z, float away, FormattedCharSequence text, int width, float health, float fade) {}
    record Mark(float x, float y, float z, float halfWidth, float height, float age, float fade) {}

    private static final int SEGMENTS = 72, MOST_TAGS = 12;

    public ScanPulseRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override public State createRenderState() { return new State(); }
    @Override public boolean shouldRender(ScanPulse pulse, Frustum frustum, double x, double y, double z, float partial) { return true; }

    @Override
    public void extractRenderState(ScanPulse pulse, State state, float partial) {
        super.extractRenderState(pulse, state, partial);
        state.tiles = pulse.tiles;
        state.age = pulse.tickCount + partial;
        state.radius = pulse.radius(state.age);
        state.range = pulse.range();
        state.detail = ClientConfig.EFFECTS.get();
        state.calm = ClientConfig.calm();
        state.marks.clear();
        state.tags.clear();
        Minecraft mc = Minecraft.getInstance();
        boolean mine = mc.player != null && pulse.ownerId() == mc.player.getId(), health = pulse.tier().number() >= Stats.HEALTH_TIER;
        for (var target : pulse.targets) {
            float age = state.age - pulse.arrival(target.distance());
            if (age < 0 || !target.mob().isAlive()) continue;
            var at = target.mob().getPosition(partial).subtract(pulse.position());
            state.marks.add(new Mark((float) at.x, (float) at.y, (float) at.z, target.mob().getBbWidth() / 2,
                    target.mob().getBbHeight(), age, Math.clamp((pulse.life() - state.age) / 10, 0, 1)));
            if (!mine || state.tags.size() == MOST_TAGS) continue;
            float away = target.mob().distanceTo(mc.player);
            Component text = Component.empty().append(target.mob().getDisplayName()).append(Component.literal(" " + Math.round(away) + "m").withColor(0x18F0E0));
            state.tags.add(new Tag((float) at.x, (float) at.y + target.mob().getBbHeight(), (float) at.z, away, text.getVisualOrderText(), mc.font.width(text),
                    health ? Math.clamp(target.mob().getHealth() / target.mob().getMaxHealth(), 0, 1) : -1, Math.min(Math.clamp(age / 5, 0, 1), Math.clamp((pulse.life() - state.age) / 10, 0, 1))));
        }
        measureEdge(state);
    }

    /** Works out how high the ground is under each part of the wave's edge. */
    private static void measureEdge(State state) {
        float radius = state.radius;
        for (int i = 0; i <= SEGMENTS; i++) {
            float angle = Mth.TWO_PI * i / SEGMENTS, x = Mth.cos(angle) * radius, z = Mth.sin(angle) * radius;
            float best = 9, height = 0;
            for (var tile : state.tiles) {
                float d = Math.abs(tile.x() - x) + Math.abs(tile.z() - z);
                if (d < best) { best = d; height = tile.y(); }
            }
            state.edgeHeights[i] = height;
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        out.submitCustomGeometry(pose, RenderTypes.lightning(), (p, buffer) -> {
            Pen pen = new Pen(p, buffer);
            charge(state, pen);
            ground(state, pen);
            edge(state, pen);
            for (Mark mark : state.marks) reticle(mark, state, camera, pen);
        });
        for (Tag tag : state.tags) tag(tag, pose, out, camera);
    }

    /** A ring that snaps inward just before the wave leaves. */
    private static void charge(State s, Pen pen) {
        float t = s.age / ScanPulse.CHARGE;
        if (t >= 1.6F) return;
        float radius = t < 1 ? Mth.lerp(t * t, 2.4F, 0.25F) : 0.25F + (t - 1) * 4;
        float alpha = t < 1 ? t : 1 - (t - 1) / 0.6F;
        for (int i = 0; i < 40; i++) {
            float a = Mth.TWO_PI * i / 40, b = Mth.TWO_PI * (i + 1) / 40;
            float ax = Mth.cos(a), az = Mth.sin(a), bx = Mth.cos(b), bz = Mth.sin(b), r2 = radius + 0.35F;
            pen.quad(ax * radius, LIFT * 2, az * radius, 0xBFFFFF, alpha, bx * radius, LIFT * 2, bz * radius, 0xBFFFFF, alpha,
                    bx * r2, LIFT * 2, bz * r2, 0x18F0E0, 0, ax * r2, LIFT * 2, az * r2, 0x18F0E0, 0);
        }
    }

    private static float arrival(State s, float distance) {
        return ScanPulse.CHARGE + ScanPulse.TRAVEL * (1 - Mth.sqrt(Math.clamp(1 - distance / s.range, 0, 1)));
    }

    /** Lights each block as the wave passes: white-cyan at the front, fading through teal to magenta. */
    private static void ground(State s, Pen pen) {
        if (s.age < ScanPulse.CHARGE) return;
        for (var tile : s.tiles) {
            float since = s.age - arrival(s, tile.distance());
            if (since < 0) continue;
            float hold = 20 + tile.seed() * 14;
            float glow = 1 - since / hold;
            if (glow <= 0) continue;
            glow *= Mth.sqrt(glow);
            float front = Math.max(0, 1 - since / 3.5F);
            if (!s.calm && since > 2 && Mth.frac(tile.seed() * 57 + Mth.floor(s.age * 0.5F) * 0.37F) < 0.10F) glow *= 0.25F;
            int line = Pen.mix(Pen.mix(0xFF2E88, 0x18D8E0, Math.clamp(glow * 1.7F, 0, 1)), 0xD8FFFF, front);
            float x0 = tile.x() - 0.47F, x1 = tile.x() + 0.47F, z0 = tile.z() - 0.47F, z1 = tile.z() + 0.47F, y = tile.y() + LIFT;
            float w = 0.035F + front * 0.05F, la = Math.min(1, glow * 0.75F + front * 0.5F);
            pen.flat(x0, z0, x1, z0 + w, y, line, la);
            pen.flat(x0, z1 - w, x1, z1, y, line, la);
            pen.flat(x0, z0 + w, x0 + w, z1 - w, y, line, la);
            pen.flat(x1 - w, z0 + w, x1, z1 - w, y, line, la);
            float fill = front * 0.42F + (tile.seed() > 0.82F ? glow * 0.30F : glow * 0.06F);
            if (s.detail != Effects.MINIMAL && fill > 0.01F) pen.flat(x0, z0, x1, z1, y - 0.005F, 0x18B8D8, fill);
            if (s.detail == Effects.FULL) sparks(tile, since, y, pen);
        }
    }

    /** Data bits that rise from some blocks after the wave has gone by. */
    private static void sparks(ScanPulse.Tile tile, float since, float y, Pen pen) {
        if (tile.seed() < 0.55F) return;
        float t = since / 16;
        if (t >= 1) return;
        float ox = tile.x() + Mth.frac(tile.seed() * 91.7F) * 0.8F - 0.4F, oz = tile.z() + Mth.frac(tile.seed() * 37.3F) * 0.8F - 0.4F;
        float rise = (0.5F + Mth.frac(tile.seed() * 13.1F) * 1.6F) * (1 - (1 - t) * (1 - t));
        int colour = tile.seed() > 0.9F ? 0xF8EE2A : tile.seed() > 0.75F ? 0xFF2E88 : 0x18F0E0;
        float s = 0.045F, a = 1 - t;
        pen.box(ox - s, y + rise - s, oz - s, ox + s, y + rise + s, oz + s, colour, a);
        pen.upright(ox, oz, y + rise * 0.35F, y + rise, 0.018F, colour, 0, a * 0.7F);
    }

    /** The wall of light at the front of the wave. */
    private static void edge(State s, Pen pen) {
        float radius = s.radius;
        if (radius <= 0.05F || radius >= s.range) return;
        float alpha = Math.clamp((s.range - radius) / 3, 0, 1);
        for (int i = 0; i < SEGMENTS; i++) {
            float a = Mth.TWO_PI * i / SEGMENTS, b = Mth.TWO_PI * (i + 1) / SEGMENTS;
            float ax = Mth.cos(a) * radius, az = Mth.sin(a) * radius, bx = Mth.cos(b) * radius, bz = Mth.sin(b) * radius;
            float ay = s.edgeHeights[i] + LIFT, by = s.edgeHeights[i + 1] + LIFT;
            if (Math.abs(ay - by) > 1.6F) continue; // leave a gap at cliffs rather than a tall slanted wall
            float high = s.calm ? 1.5F : 1.25F + 0.5F * Mth.frac(Mth.sin(i * 7.31F + Mth.floor(s.age) * 3.7F) * 91.3F);
            pen.quad(ax, ay, az, 0x30F8F0, alpha * 0.75F, bx, by, bz, 0x30F8F0, alpha * 0.75F,
                    bx, by + high, bz, 0x1060FF, 0, ax, ay + high, az, 0x1060FF, 0);
            pen.quad(ax, ay, az, 0xFFFFFF, alpha, bx, by, bz, 0xFFFFFF, alpha,
                    bx, by + 0.12F, bz, 0x18F0E0, 0, ax, ay + 0.12F, az, 0x18F0E0, 0);
        }
    }

    /** A lock-on reticle that snaps onto a hostile and always faces you, with a marker floating above. */
    private static void reticle(Mark m, State s, CameraRenderState camera, Pen pen) {
        float snap = Math.clamp(m.age() / 5, 0, 1), loose = (1 - snap) * (1 - snap), flash = s.calm ? 0 : Math.max(0, 1 - m.age() / 7);
        float alpha = m.fade() * snap * (s.calm ? 0.95F : 0.82F + 0.18F * Mth.sin(m.age() * 0.6F));
        int colour = Pen.mix(0xFF2440, 0xFFFFFF, flash);
        Vector3f right = camera.orientation.transform(new Vector3f(1, 0, 0)), up = camera.orientation.transform(new Vector3f(0, 1, 0));
        // Sits just in front of the mob, on the side nearest you
        Vector3f mid = new Vector3f(m.x(), m.y() + m.height() / 2, m.z());
        Vector3f toEye = new Vector3f((float) (camera.pos.x - s.x), (float) (camera.pos.y - s.y), (float) (camera.pos.z - s.z)).sub(mid);
        float away = toEye.length();
        if (away < 1) return;
        mid.add(toEye.mul(Math.min(away - 0.6F, m.halfWidth() + 0.35F) / away));

        float w = (Math.max(m.halfWidth(), 0.35F) + 0.22F) * (1 + loose * 1.6F), h = (m.height() / 2 + 0.2F) * (1 + loose * 1.6F);
        float arm = Math.min(w, h) * 0.55F, thin = 0.028F * Math.max(1, away / 7); // stays readable at a distance
        for (int cx = -1; cx <= 1; cx += 2) for (int cy = -1; cy <= 1; cy += 2) {
            for (float t = thin, a = alpha; ; t = thin * 3.2F, a = alpha * 0.22F) { // a crisp line, then a soft glow around it
                pen.board(mid, right, up, cx * (w - arm), cy * h, cx * w, cy * h, t, colour, a);
                pen.board(mid, right, up, cx * w, cy * h, cx * w, cy * (h - arm), t, colour, a);
                if (t > thin) break;
            }
        }
        for (int i = 0; i < 4; i++) { // four ticks pointing at the middle
            float dx = i == 0 ? 1 : i == 1 ? -1 : 0, dy = i == 2 ? 1 : i == 3 ? -1 : 0;
            pen.board(mid, right, up, dx * w, dy * h, dx * (w - 0.14F), dy * (h - 0.14F), thin * 0.7F, colour, alpha * 0.8F);
        }
    }

    /** Name, distance and (from tier 3) health, floating over the mob. Shows through walls, like the outline. */
    private static void tag(Tag tag, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        float size = 0.022F * Math.max(1, tag.away() / 8); // stays readable at a distance
        int see = Math.max(12, (int) (tag.fade() * 255)), left = -tag.width() / 2 - 3, right = left + tag.width() + 6;
        pose.pushPose();
        pose.translate(tag.x(), tag.y() + 0.35F + size * 14, tag.z());
        pose.rotate(camera.orientation);
        pose.scale(size, -size, size);
        out.submitTextBackground(pose, left, -2, right, 10, see * 170 / 255 << 24 | 0x05080F, Font.DisplayMode.SEE_THROUGH, LightCoordsUtil.FULL_BRIGHT);
        out.submitTextBackground(pose, left - 2, -2, left, tag.health() < 0 ? 10 : 12, see << 24 | 0xFF2440, Font.DisplayMode.SEE_THROUGH, LightCoordsUtil.FULL_BRIGHT);
        if (tag.health() >= 0) {
            float end = left + (right - left) * tag.health();
            out.submitTextBackground(pose, left, 10, end, 12, see << 24 | 0xFF2440, Font.DisplayMode.SEE_THROUGH, LightCoordsUtil.FULL_BRIGHT);
            if (tag.health() < 1) out.submitTextBackground(pose, end, 10, right, 12, see << 24 | 0x40101C, Font.DisplayMode.SEE_THROUGH, LightCoordsUtil.FULL_BRIGHT);
        }
        out.submitText(pose, left + 3, 0, tag.text(), false, Font.DisplayMode.SEE_THROUGH, LightCoordsUtil.FULL_BRIGHT, see << 24 | 0xE8F4FF, 0, 0);
        pose.popPose();
    }

    /** Small helper for drawing glowing shapes. */
    private record Pen(PoseStack.Pose pose, VertexConsumer buffer) {
        static int mix(int from, int to, float t) {
            int r = (int) Mth.lerp(t, from >> 16 & 255, to >> 16 & 255), g = (int) Mth.lerp(t, from >> 8 & 255, to >> 8 & 255);
            return r << 16 | g << 8 | (int) Mth.lerp(t, from & 255, to & 255);
        }

        void point(float x, float y, float z, int colour, float alpha) {
            buffer.addVertex(pose, x, y, z).setColor(colour >> 16 & 255, colour >> 8 & 255, colour & 255, (int) (Math.clamp(alpha, 0, 1) * 255));
        }

        void quad(float ax, float ay, float az, int ac, float aa, float bx, float by, float bz, int bc, float ba,
                  float cx, float cy, float cz, int cc, float ca, float dx, float dy, float dz, int dc, float da) {
            // The game skips shapes seen from behind, so each one is drawn facing both ways
            point(ax, ay, az, ac, aa); point(bx, by, bz, bc, ba); point(cx, cy, cz, cc, ca); point(dx, dy, dz, dc, da);
            point(dx, dy, dz, dc, da); point(cx, cy, cz, cc, ca); point(bx, by, bz, bc, ba); point(ax, ay, az, ac, aa);
        }

        void flat(float x0, float z0, float x1, float z1, float y, int c, float a) {
            // Ground light is only ever seen from above, so one side is enough
            point(x0, y, z0, c, a); point(x0, y, z1, c, a); point(x1, y, z1, c, a); point(x1, y, z0, c, a);
        }

        /** Two crossed strips standing upright, fading from one end to the other. */
        void upright(float x, float z, float y0, float y1, float w, int c, float a0, float a1) {
            quad(x - w, y0, z, c, a0, x + w, y0, z, c, a0, x + w, y1, z, c, a1, x - w, y1, z, c, a1);
            quad(x, y0, z - w, c, a0, x, y0, z + w, c, a0, x, y1, z + w, c, a1, x, y1, z - w, c, a1);
        }

        /** A straight or slanted line on a flat board that faces the camera. */
        void board(Vector3f mid, Vector3f right, Vector3f up, float ax, float ay, float bx, float by, float t, int c, float a) {
            float dx = bx - ax, dy = by - ay, len = Mth.sqrt(dx * dx + dy * dy);
            if (len == 0) return;
            dx *= t / len; dy *= t / len;
            spot(mid, right, up, ax - dx + dy, ay - dy - dx, c, a); spot(mid, right, up, bx + dx + dy, by + dy - dx, c, a);
            spot(mid, right, up, bx + dx - dy, by + dy + dx, c, a); spot(mid, right, up, ax - dx - dy, ay - dy + dx, c, a);
        }

        void spot(Vector3f mid, Vector3f right, Vector3f up, float x, float y, int c, float a) {
            point(mid.x + right.x * x + up.x * y, mid.y + right.y * x + up.y * y, mid.z + right.z * x + up.z * y, c, a);
        }

        void box(float x0, float y0, float z0, float x1, float y1, float z1, int c, float a) {
            flat(x0, z0, x1, z1, y0, c, a);
            flat(x0, z0, x1, z1, y1, c, a);
            quad(x0, y0, z0, c, a, x1, y0, z0, c, a, x1, y1, z0, c, a, x0, y1, z0, c, a);
            quad(x0, y0, z1, c, a, x1, y0, z1, c, a, x1, y1, z1, c, a, x0, y1, z1, c, a);
            quad(x0, y0, z0, c, a, x0, y0, z1, c, a, x0, y1, z1, c, a, x0, y1, z0, c, a);
            quad(x1, y0, z0, c, a, x1, y0, z1, c, a, x1, y1, z1, c, a, x1, y1, z0, c, a);
        }
    }
}
