package com.chromeneon.client;

import com.chromeneon.client.body.BodyMesh;
import com.chromeneon.entity.Bike;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/** The bike: wheels that turn, handlebars that steer, and it leans into its turns. */
public class BikeRenderer extends EntityRenderer<Bike, BikeRenderer.State> {
    public static class State extends EntityRenderState {
        float yaw, spin, lean, bars, tilt, hurt, shake;
        int paint;
    }

    private static final float RAKE = 24; // how far the fork leans back

    public BikeRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.7F;
    }

    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(Bike bike, State s, float partial) {
        super.extractRenderState(bike, s, partial);
        s.yaw = bike.getYRot(partial);
        s.spin = Mth.lerp(partial, bike.spinO, bike.spin);
        s.lean = Mth.lerp(partial, bike.leanO, bike.lean);
        s.bars = Mth.lerp(partial, bike.barsO, bike.bars);
        s.tilt = Mth.lerp(partial, bike.tiltO, bike.tilt);
        s.hurt = bike.getHurtTime() - partial;
        s.shake = Math.max(bike.getDamage() - partial, 0) * bike.getHurtDir();
        s.paint = bike.paint();
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, 180 - s.yaw);
        pose.rotateDegrees(Axis.ZP, -s.lean + (s.hurt > 0 ? Mth.sin(s.hurt) * s.hurt * s.shake / 25 : 0));
        pose.rotateDegrees(Axis.XP, s.tilt);
        pose.translate(0, 7 * Bike.SCALE / 16, 0); // the middle of the model is 7 above the ground
        pose.scale(-Bike.SCALE, -Bike.SCALE, Bike.SCALE);
        BodyMesh.get("item/bike").draw(pose, out, s.lightCoords, OverlayTexture.NO_OVERLAY, "item/bike_" + (s.paint + 1), (part, p) -> {
            if (part.equals("fork")) {
                p.rotateDegrees(Axis.XP, -RAKE);
                p.rotateDegrees(Axis.YP, s.bars);
                p.rotateDegrees(Axis.XP, RAKE);
            } else if (part.startsWith("wheel")) p.rotate(new org.joml.Quaternionf().rotationX(s.spin));
        });
        pose.popPose();
        super.submit(s, pose, out, camera);
    }
}
