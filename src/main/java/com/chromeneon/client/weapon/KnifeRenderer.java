package com.chromeneon.client.weapon;

import com.chromeneon.weapon.ThrownKnife;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ThrownItemRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;

/** A throwing knife: it turns over in the air, and sticks out of whatever it hit. */
public class KnifeRenderer extends EntityRenderer<ThrownKnife, KnifeRenderer.State> {
    public static class State extends ThrownItemRenderState {
        float yaw, pitch;
        boolean stuck;
    }

    private final ItemModelResolver items;

    public KnifeRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemModelResolver();
    }

    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(ThrownKnife knife, State state, float partial) {
        super.extractRenderState(knife, state, partial);
        items.updateForNonLiving(state.item, knife.getItem(), ItemDisplayContext.FIXED, knife);
        var way = knife.getDeltaMovement();
        if (way.lengthSqr() > 1.0E-9) {
            state.yaw = (float) Math.toDegrees(Math.atan2(way.x, way.z));
            state.pitch = (float) Math.toDegrees(Math.atan2(way.y, way.horizontalDistance()));
        }
        state.stuck = knife.stuck();
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        super.submit(s, pose, out, camera);
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, s.yaw);
        pose.rotateDegrees(Axis.XP, 90 - s.pitch + (s.stuck ? 0 : s.ageInTicks * 62)); // the model stands on its handle
        pose.scale(0.62F, 0.62F, 0.62F);
        s.item.submit(pose, out, s.lightCoords, OverlayTexture.NO_OVERLAY, s.outlineColor);
        pose.popPose();
    }
}
