package com.chromeneon.client.weapon;

import com.chromeneon.client.mesh.Boxes;
import com.chromeneon.weapon.Rocket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** A small blocky rocket, spinning as it flies. */
public class RocketRenderer extends EntityRenderer<Rocket, RocketRenderer.State> {
    public static class State extends EntityRenderState { float yaw, pitch; }

    public RocketRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(Rocket rocket, State state, float partial) {
        super.extractRenderState(rocket, state, partial);
        state.yaw = rocket.getYRot();
        state.pitch = rocket.getXRot();
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        super.submit(s, pose, out, camera);
        pose.pushPose();
        pose.translate(0, 0.12F, 0);
        pose.rotateDegrees(Axis.YP, s.yaw + 180);
        pose.rotateDegrees(Axis.XP, s.pitch);
        pose.rotateDegrees(Axis.ZP, s.ageInTicks * 24);
        Boxes.get("cyberpsycho").draw(pose, out, "rocket", "cyberpsycho_0", 0, 40, 0, s.lightCoords, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
