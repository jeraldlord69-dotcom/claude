package com.chromeneon.client.weapon;

import com.chromeneon.client.Pen;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.weapon.Bullet;
import com.chromeneon.weapon.Gun;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** A round in flight: a bright line that starts at the muzzle and joins the true path of the round a few blocks further on. */
public class BulletRenderer extends EntityRenderer<Bullet, BulletRenderer.State> {
    private static final double JOINS = 9; // blocks until the line has moved from the muzzle to the middle of the view

    public static class State extends EntityRenderState {
        final List<Vector3f> line = new ArrayList<>(); // newest first, seen from the round
        int colour;
        float width, strength;
    }

    public BulletRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override public State createRenderState() { return new State(); }
    @Override protected boolean affectedByCulling(Bullet bullet) { return false; } // its line can be in view while the round itself isn't

    @Override
    public void extractRenderState(Bullet bullet, State state, float partial) {
        super.extractRenderState(bullet, state, partial);
        state.line.clear();
        Gun gun = bullet.gun();
        float length = gun == Gun.SMART_RIFLE ? 4.5F : gun == Gun.SHOTGUN ? 1.8F : gun == Gun.SNIPER ? 14 : gun == Gun.SMG ? 2.4F : 3.2F;
        state.colour = bullet.carries() == null ? Moves.of(gun).light() : bullet.carries().colour;
        state.width = gun == Gun.SHOTGUN ? 0.018F : gun == Gun.PISTOL ? 0.028F : gun == Gun.SMG ? 0.02F : gun == Gun.REVOLVER || gun == Gun.SNIPER ? 0.042F : 0.032F;
        state.strength = (ClientConfig.calm() ? 0.6F : 1) * (gun == Gun.SMG ? 0.75F : 1);
        if (bullet.spent && bullet.gone > 0) return;
        Vec3 now = bullet.getPosition(partial), last = now;
        double flown = bullet.travelled() - bullet.position().distanceTo(now), left = Math.min(length, flown);
        Vec3 muzzle = muzzle(bullet, partial);
        state.line.add(seen(now, now, muzzle, flown));
        for (Vec3 before : bullet.past) {
            double piece = before.distanceTo(last);
            if (piece < 0.001 || left <= 0) continue;
            if (piece > left) before = last.lerp(before, left / piece);
            flown -= Math.min(piece, left);
            left -= piece;
            state.line.add(seen(before, now, muzzle, flown));
            last = before;
        }
    }

    private static Vector3f seen(Vec3 at, Vec3 from, Vec3 muzzle, double flown) {
        double share = Math.max(0, 1 - flown / JOINS);
        return at.subtract(from).add(muzzle.scale(share * share)).toVector3f();
    }

    /** From the shooter's eye to where the muzzle is, across their view. */
    private static Vec3 muzzle(Bullet bullet, float partial) {
        if (!(bullet.getOwner() instanceof LivingEntity shooter)) return Vec3.ZERO;
        Minecraft mc = Minecraft.getInstance();
        float yaw = shooter.getViewYRot(partial), pitch = shooter.getViewXRot(partial);
        int side = shooter.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        Vec3 right = Vec3.directionFromRotation(0, yaw + 90), up = Vec3.directionFromRotation(pitch - 90, yaw);
        if (shooter == mc.player && mc.options.getCameraType().isFirstPerson()) {
            Holding held = Holding.get(shooter.getId());
            float aim = held == null ? 0 : held.aim();
            return right.scale(side * 0.24 * (1 - aim)).add(up.scale(-0.12 - 0.04 * (1 - aim)));
        }
        return right.scale(side * 0.32).add(up.scale(-0.22));
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        if (s.line.size() < 2) return;
        Vector3f eye = new Vector3f((float) (camera.pos.x - s.x), (float) (camera.pos.y - s.y), (float) (camera.pos.z - s.z));
        out.submitCustomGeometry(pose, RenderTypes.lightning(), (p, buffer) -> {
            Pen pen = new Pen(p, buffer);
            float all = 0, done = 0;
            for (int i = 0; i + 1 < s.line.size(); i++) all += s.line.get(i).distance(s.line.get(i + 1));
            if (all < 0.01F) return;
            for (int i = 0; i + 1 < s.line.size(); i++) {
                Vector3f a = s.line.get(i), b = s.line.get(i + 1);
                float piece = a.distance(b), from = 1 - done / all, to = 1 - (done + piece) / all;
                done += piece;
                // Up close a line would fill your view, so it never gets thicker on your screen than this, and it fades just before it reaches you
                float nearA = a.distance(eye), nearB = b.distance(eye), thinA = Math.min(1, nearA * 0.009F / s.width), thinB = Math.min(1, nearB * 0.009F / s.width);
                from *= Math.clamp(nearA - 0.5F, 0, 1);
                float end = to * Math.clamp(nearB - 0.5F, 0, 1);
                for (int glow = 0; glow < 2; glow++) { // a soft wide line, and a white hot one inside it
                    float wide = s.width * (glow == 0 ? 2.6F : 1), strong = s.strength * (glow == 0 ? 0.45F : 1), shrink = thinB * to;
                    int colour = glow == 0 ? s.colour : Pen.mix(s.colour, 0xFFFFFF, 0.7F);
                    Vector3f side = new Vector3f(b).sub(a).cross(new Vector3f(eye).sub(a)).normalize(wide);
                    if (!side.isFinite()) continue;
                    pen.quad(a.x - side.x * thinA, a.y - side.y * thinA, a.z - side.z * thinA, colour, strong * from, a.x + side.x * thinA, a.y + side.y * thinA, a.z + side.z * thinA, colour, strong * from,
                            b.x + side.x * shrink, b.y + side.y * shrink, b.z + side.z * shrink, colour, strong * end, b.x - side.x * shrink, b.y - side.y * shrink, b.z - side.z * shrink, colour, strong * end);
                }
            }
        });
    }
}
