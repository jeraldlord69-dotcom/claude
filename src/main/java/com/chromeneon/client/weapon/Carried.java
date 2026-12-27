package com.chromeneon.client.weapon;

import static com.chromeneon.client.weapon.Keys.row;

import com.chromeneon.config.ClientConfig;
import com.chromeneon.config.ClientConfig.Effects;
import com.chromeneon.weapon.Gun;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A player with a weapon, seen from outside: how they hold it, the flash at its muzzle and the light behind a cut. */
public final class Carried {
    /** Angles of the arm that holds the sword, in degrees: forward and up is negative, inwards is negative, out from the body is positive. Then how far the chest turns. */
    private static final float[][][] CUTS = {{{-152, 24, 28, 22}, {-36, -58, -8, -28}}, {{-86, -72, 0, -24}, {-86, 48, 10, 22}}, {{4, 24, 26, 18}, {-150, -30, -5, -20}}, {{-172, -10, 6, 0}, {-34, -14, 0, 0}}};
    private static final float[] READY = {-54, -20, 4, 0}, RUN = {34, 14, 16, 0}, GUARD = {-84, -46, 0, 0};
    private static final Keys HAND_AWAY = Keys.of(row(0, 0), row(0.18F, 1), row(0.42F, 1), row(0.66F, 0.1F), row(0.72F, 0.1F), row(0.84F, 0.25F), row(1, 0));
    private static final Vector3f KATANA_AT = new Vector3f(0, 3.1F, 0);
    private static final float KATANA_SIZE = 0.82F, KATANA_TILT = -62; // these match the model file

    private Carried() {}

    private static boolean off(Holding h, AvatarRenderState state) { return h == null || h.gun == null && !h.katana || state.isFallFlying || state.swimAmount > 0; }

    private static float[] sword(Holding h, float cut) {
        float[] pose = new float[4];
        float run = h.run(), guard = h.guard();
        for (int i = 0; i < 4; i++) pose[i] = Mth.lerp(guard, Mth.lerp(run, READY[i], RUN[i]), GUARD[i]);
        if (!Moves.cutting(cut)) return pose;
        float a = Moves.smooth(cut / 1.1F), b = Moves.part(cut, 0.9F, 3.7F), c = Moves.smooth(Moves.part(cut, 4.8F, Moves.CUT));
        b = 1 - (1 - b) * (1 - b);
        float[][] stroke = CUTS[h.kind];
        for (int i = 0; i < 4; i++) pose[i] = Mth.lerp(c, Mth.lerp(b, Mth.lerp(a, pose[i], stroke[0][i]), stroke[1][i]), pose[i]);
        return pose;
    }

    /** Puts both arms on the weapon, instead of the game's own pose. */
    public static void pose(PlayerModel model, AvatarRenderState state) {
        Holding h = Holding.get(state.id);
        if (off(h, state)) return;
        boolean right = state.mainArm == HumanoidArm.RIGHT;
        int side = right ? 1 : -1;
        ModelPart arm = right ? model.rightArm : model.leftArm, other = right ? model.leftArm : model.rightArm;
        float look = model.head.xRot * Mth.RAD_TO_DEG, turn = model.head.yRot * Mth.RAD_TO_DEG;
        if (h.katana) {
            float[] pose = sword(h, h.cut());
            float chest = pose[3] * side * Mth.DEG_TO_RAD, follow = Moves.cutting(h.cut()) ? 0.35F : 0.2F * (1 - h.run()) + 0.6F * h.guard();
            model.body.yRot = chest;
            shoulders(model, chest);
            set(arm, pose[0] + look * follow, pose[1] * side + chest * Mth.RAD_TO_DEG, pose[2] * side);
            if (h.run() < 0.5F) set(other, pose[0] + look * follow - 6, (pose[1] + 62) * side + chest * Mth.RAD_TO_DEG, 0);
            return;
        }
        boolean small = h.gun.small();
        // Up when aiming, reloading or shooting, otherwise lowered
        float age = h.fired(), up = Math.max(h.aim(), Math.max(h.reloading() ? 0.55F : 0, 1 - Moves.part(age, 34, 44)));
        float kick = age > 40 ? 0 : Moves.recoil(age, h.left) * (h.gun == Gun.SHOTGUN ? 13 : h.gun == Gun.REVOLVER ? 16 : h.gun == Gun.SNIPER ? 11 : small ? 9 : 2.5F);
        float away = h.reloading() ? h.gun == Gun.SHOTGUN ? 0.4F + 0.35F * Mth.sin(h.reloaded() / Gun.SHELL_EACH * Mth.TWO_PI) : HAND_AWAY.one(h.reloaded() / h.reloadTime()) : 0;
        float pump = h.gun == Gun.SHOTGUN && !h.reloading() ? Moves.pump(age) : 0;
        set(arm, Mth.lerp(up, small ? -58 : -50, -90) + look * Mth.lerp(up, 0.35F, 1) - kick, Mth.lerp(up, turn * 0.5F - side * (small ? 8 : 26), turn), 0);
        set(other, Mth.lerp(up, small ? -58 : -54, small ? -88 : -84) + look * Mth.lerp(up, 0.35F, 1) - kick * 0.8F + away * 48 + pump * 7, Mth.lerp(up, turn * 0.5F + side * (small ? 34 : 22), turn + side * (small ? 36 : 44)) - side * away * 14, 0);
    }

    private static void set(ModelPart arm, float x, float y, float z) {
        arm.xRot = x * Mth.DEG_TO_RAD;
        arm.yRot = y * Mth.DEG_TO_RAD;
        arm.zRot = z * Mth.DEG_TO_RAD;
    }

    private static void shoulders(PlayerModel model, float chest) {
        float sin = Mth.sin(chest) * 5, cos = Mth.cos(chest) * 5;
        model.rightArm.z = sin;
        model.rightArm.x = -cos;
        model.leftArm.z = -sin;
        model.leftArm.x = cos;
    }

    /** From the end of an arm to where the game puts an item in it. */
    private static void toHand(PoseStack pose, int side) {
        pose.rotateDegrees(Axis.XP, -90);
        pose.rotateDegrees(Axis.YP, 180);
        pose.translate(side / 16F, 2 / 16F, -10 / 16F);
    }

    /** The lights. The drawing position is that of the whole body. */
    public static void lights(PlayerModel model, AvatarRenderState state, PoseStack pose, SubmitNodeCollector out) {
        Holding h = Holding.get(state.id);
        if (off(h, state) || state.isInvisible) return;
        boolean right = state.mainArm == HumanoidArm.RIGHT;
        int side = right ? 1 : -1;
        ModelPart arm = right ? model.rightArm : model.leftArm;
        if (h.gun != null) {
            float age = h.fired();
            if (age >= Flash.LIFE) return;
            Moves.Grip grip = Moves.of(h.gun);
            Vector3f at = (h.build == null ? new Vector3f(grip.muzzle()) : Fittings.muzzle(h.build)).sub(8, 8, 8).mul(grip.carriedSize()).add(grip.carried()).div(16);
            pose.pushPose();
            model.root().translateAndRotate(pose);
            arm.translateAndRotate(pose);
            toHand(pose, side);
            pose.translate(at.x * side, at.y, at.z);
            Flash.muzzle(pose, out, h.gun, (h.gun == Gun.SHOTGUN || h.gun == Gun.SNIPER ? 0.55F : h.gun == Gun.REVOLVER ? 0.46F : h.gun == Gun.PISTOL ? 0.34F : h.gun == Gun.SMG ? 0.28F : 0.32F) * (h.build != null && h.build.silent() ? 0.35F : 1), age, h.shots);
            pose.popPose();
            return;
        }
        float cut = h.cut(), force = Moves.force(cut), struck = h.struck();
        Effects detail = ClientConfig.EFFECTS.get();
        if (force <= 0.02F && struck >= 4 || detail == Effects.MINIMAL) return;
        float follow = Moves.cutting(cut) ? 0.35F : 0.8F, look = model.head.xRot * Mth.RAD_TO_DEG * follow;
        pose.pushPose();
        model.root().translateAndRotate(pose);
        if (struck < 4) {
            Vector3f at = blade(pose, h, cut, look, arm.y, side, new Vector3f(8, 14, 8));
            pose.pushPose();
            pose.last().pose().identity(); // always facing you
            Flash.glint(pose, out, at, 0.5F * (1 + struck * 0.2F), 1 - struck / 4, struck * 0.2F + 0.5F);
            pose.popPose();
        }
        if (force > 0.02F) {
            int steps = detail == Effects.FULL ? 14 : 8;
            Vector3f[][] lines = new Vector3f[steps + 1][FirstPersonWeapon.EDGE.length];
            for (int i = 0; i <= steps; i++) for (int n = 0; n < lines[i].length; n++) lines[i][n] = blade(pose, h, Math.max(0, cut - 2.2F * i / steps), look, arm.y, side, FirstPersonWeapon.EDGE[n]);
            Flash.ribbon(out, lines, 0xE6F2FF, force * (ClientConfig.calm() ? 0.2F : 0.45F), FirstPersonWeapon.SHINE);
        }
        pose.popPose();
    }

    /** Where a place on the blade is at a moment of the cut. */
    private static Vector3f blade(PoseStack body, Holding h, float cut, float look, float shoulder, int side, Vector3f spot) {
        float[] angles = sword(h, cut);
        float chest = angles[3] * side * Mth.DEG_TO_RAD;
        PoseStack pose = new PoseStack();
        pose.last().pose().set(body.last().pose());
        pose.translate(-side * Mth.cos(chest) * 5 / 16, shoulder / 16, side * Mth.sin(chest) * 5 / 16);
        pose.rotate(new Quaternionf().rotationZYX(angles[2] * side * Mth.DEG_TO_RAD, angles[1] * side * Mth.DEG_TO_RAD + chest, (angles[0] + look) * Mth.DEG_TO_RAD));
        toHand(pose, side);
        pose.translate(KATANA_AT.x / 16, KATANA_AT.y / 16, KATANA_AT.z / 16);
        pose.rotateDegrees(Axis.XP, KATANA_TILT);
        return new Matrix4f(pose.last().pose()).transformPosition(new Vector3f(spot).sub(8, 8, 8).mul(KATANA_SIZE / 16));
    }
}
