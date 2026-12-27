package com.chromeneon.client.body;

import com.chromeneon.entity.Bike;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** How players sit on a bike: the first holds the bars, the second holds on to the first, and both lean with it. */
public final class Riding {
    private Riding() {}

    private static Entity rider(AvatarRenderState state) { return Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(state.id); }

    public static boolean pose(PlayerModel model, AvatarRenderState state) {
        Entity rider = rider(state);
        if (rider == null || !(rider.getVehicle() instanceof Bike bike)) return false;
        boolean first = bike.getFirstPassenger() == rider;
        float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false), bars = Mth.lerp(partial, bike.barsO, bike.bars) * Mth.DEG_TO_RAD, bend = first ? 0.34F : 0.22F;
        // Bent forward from the hips, which means moving everything above them
        float up = 12 * (1 - Mth.cos(bend)), ahead = 12 * Mth.sin(bend);
        model.body.xRot = bend;
        for (var part : new net.minecraft.client.model.geom.ModelPart[] {model.body, model.head}) {
            part.y += up;
            part.z -= ahead;
        }
        for (int side = -1; side <= 1; side += 2) {
            var arm = side < 0 ? model.rightArm : model.leftArm;
            var leg = side < 0 ? model.rightLeg : model.leftLeg;
            arm.y += up * 0.85F;
            arm.z -= ahead * 0.85F;
            if (first) {
                arm.xRot = -1.12F + side * bars * 0.35F;
                arm.yRot = -side * 0.02F;
                arm.zRot = -side * 0.10F;
            } else {
                arm.xRot = -1.0F;
                arm.yRot = side * 0.28F;
                arm.zRot = 0;
            }
            leg.xRot = first ? -1.02F : -1.12F;
            leg.yRot = -side * 0.26F;
            leg.zRot = -side * 0.05F;
        }
        return true;
    }

    public static void lean(AvatarRenderState state, PoseStack pose) {
        Entity rider = rider(state);
        if (rider == null || !(rider.getVehicle() instanceof Bike bike)) return;
        float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false), yaw = bike.getYRot(partial);
        double up = Mth.lerp(partial, rider.yOld, rider.getY()) - Mth.lerp(partial, bike.yOld, bike.getY());
        float x = (float) (Mth.lerp(partial, bike.xOld, bike.getX()) - Mth.lerp(partial, rider.xOld, rider.getX())), z = (float) (Mth.lerp(partial, bike.zOld, bike.getZ()) - Mth.lerp(partial, rider.zOld, rider.getZ()));
        pose.translate(x, -up, z); // around the point where the wheels touch the ground
        pose.rotateDegrees(Axis.YP, 180 - yaw);
        pose.rotateDegrees(Axis.ZP, -Mth.lerp(partial, bike.leanO, bike.lean));
        pose.rotateDegrees(Axis.XP, Mth.lerp(partial, bike.tiltO, bike.tilt));
        pose.rotateDegrees(Axis.YP, yaw - 180);
        pose.translate(-x, up, -z);
    }
}
