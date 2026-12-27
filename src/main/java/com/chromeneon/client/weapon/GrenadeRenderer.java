package com.chromeneon.client.weapon;

import com.chromeneon.weapon.Grenade;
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

/** A grenade tumbling through the air. The seeker keeps its nose in front. */
public class GrenadeRenderer extends EntityRenderer<Grenade, GrenadeRenderer.State> {
    public static class State extends ThrownItemRenderState {
        float yaw, pitch;
        boolean seeker, resting, open;
    }

    private final ItemModelResolver items;

    public GrenadeRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemModelResolver();
    }

    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(Grenade grenade, State state, float partial) {
        super.extractRenderState(grenade, state, partial);
        items.updateForNonLiving(state.item, grenade.getItem(), ItemDisplayContext.FIXED, grenade);
        var way = grenade.getDeltaMovement();
        state.seeker = grenade.kind() == Grenade.Kind.SEEKER;
        state.yaw = (float) Math.toDegrees(Math.atan2(way.x, way.z));
        state.pitch = (float) Math.toDegrees(Math.atan2(way.y, way.horizontalDistance()));
        state.resting = grenade.resting();
        state.open = grenade.open() > 0;
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        super.submit(s, pose, out, camera);
        if (s.open) return;
        pose.pushPose();
        pose.translate(0, 0.14F, 0);
        pose.rotateDegrees(Axis.YP, s.yaw);
        if (s.seeker) pose.rotateDegrees(Axis.XP, -s.pitch);
        else pose.rotateDegrees(Axis.XP, s.resting ? 90 : s.ageInTicks * 27);
        pose.scale(0.5F, 0.5F, 0.5F);
        s.item.submit(pose, out, s.lightCoords, OverlayTexture.NO_OVERLAY, s.outlineColor);
        pose.popPose();
    }
}
