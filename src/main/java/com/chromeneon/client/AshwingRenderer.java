package com.chromeneon.client;

import com.chromeneon.client.body.BodyMesh;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.entity.Ashwing;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/** Draws Ashwing: slow wing beats while she watches, quick ones while she talks. */
public class AshwingRenderer extends EntityRenderer<Ashwing, AshwingRenderer.State> {
    private static final float SIZE = 0.44F;

    public static class State extends EntityRenderState {
        float yaw, beat, talk;
    }

    public AshwingRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override public State createRenderState() { return new State(); }
    @Override public boolean shouldRender(Ashwing one, Frustum frustum, double x, double y, double z, float partial) { return true; }

    @Override
    public void extractRenderState(Ashwing one, State s, float partial) {
        super.extractRenderState(one, s, partial);
        s.yaw = one.getYRot(partial);
        s.talk = GuestHud.talking();
        s.beat = GuestHud.beat();
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, 180 - s.yaw);
        pose.rotateDegrees(Axis.XP, 34 + 5 * Mth.sin(s.ageInTicks * 0.05F)); // tilted, so you see her wings and not their edge
        pose.scale(-SIZE, -SIZE, SIZE);
        float wide = ClientConfig.calm() ? 16 : 30, wing = 14 + wide * Mth.sin(s.beat), tail = 8 + wide * 0.7F * Mth.sin(s.beat - 0.7F);
        BodyMesh.get("item/ashwing").draw(pose, out, 0xF000F0, OverlayTexture.NO_OVERLAY, "item/ashwing", (part, p) -> {
            switch (part) {
                case "wing_l" -> p.rotateDegrees(Axis.ZP, wing);
                case "wing_r" -> p.rotateDegrees(Axis.ZP, -wing);
                case "tail_l" -> p.rotateDegrees(Axis.ZP, tail);
                case "tail_r" -> p.rotateDegrees(Axis.ZP, -tail);
                default -> {}
            }
        });
        pose.popPose();
        super.submit(s, pose, out, camera);
    }
}
