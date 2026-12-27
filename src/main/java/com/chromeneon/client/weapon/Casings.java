package com.chromeneon.client.weapon;

import com.chromeneon.client.body.BodyMesh;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.config.ClientConfig.Effects;
import com.chromeneon.weapon.Gun;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Vector3f;

/** Empty cases that tumble out of your own gun. They live in front of your eyes for less than a second. */
final class Casings {
    private static final int LIFE = 14;
    private static final List<Casing> FLYING = new ArrayList<>();

    private static final class Casing {
        final Gun gun;
        final Vector3f at, before, speed;
        final float spin, tilt;
        int age;

        Casing(Gun gun, Vector3f at) {
            var random = ThreadLocalRandom.current();
            this.gun = gun;
            this.at = at;
            before = new Vector3f(at);
            speed = new Vector3f(0.045F + random.nextFloat(0.02F), 0.05F + random.nextFloat(0.02F), 0.016F + random.nextFloat(0.02F));
            spin = 25 + random.nextFloat(30);
            tilt = random.nextFloat(360);
        }
    }

    private Casings() {}

    static void eject(Holding who) {
        Effects detail = ClientConfig.EFFECTS.get();
        if (detail == Effects.MINIMAL || FLYING.size() > (detail == Effects.FULL ? 10 : 4)) return;
        Moves.Grip grip = Moves.of(who.gun);
        if (who.gun == Gun.REVOLVER) return; // its cases stay in the cylinder
        float[] place = FirstPersonWeapon.place(grip, grip.sight(), who.aim(), 0);
        FLYING.add(new Casing(who.gun, new Vector3f(grip.port()).sub(grip.hand()).mul(grip.size() / 16).add(place[0], place[1], place[2])));
    }

    static void tick() {
        FLYING.removeIf(c -> ++c.age > LIFE);
        for (Casing c : FLYING) {
            c.before.set(c.at);
            c.at.add(c.speed);
            c.speed.y -= 0.014F;
        }
    }

    static void draw(PoseStack pose, SubmitNodeCollector out, int light, float partial) {
        for (Casing c : FLYING) {
            Vector3f at = c.before.lerp(c.at, partial, new Vector3f());
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.rotateDegrees(Axis.YP, c.tilt * 0.2F + (c.age + partial) * c.spin * 0.6F);
            pose.rotateDegrees(Axis.XP, (c.age + partial) * c.spin);
            float size = c.gun == Gun.SHOTGUN ? 0.56F : c.gun == Gun.SNIPER ? 0.66F : c.gun == Gun.SMG ? 0.38F : 0.46F;
            String kind = (c.gun == Gun.SHOTGUN || c.gun == Gun.SMART_RIFLE ? c.gun : Gun.PISTOL).id();
            pose.scale(size, size, size);
            BodyMesh.get("item/casing").draw(pose, out, light, OverlayTexture.NO_OVERLAY, "item/casing", (part, p) -> { if (!part.equals(kind)) p.scale(0, 0, 0); });
            pose.popPose();
        }
    }
}
