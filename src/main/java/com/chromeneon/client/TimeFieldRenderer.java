package com.chromeneon.client;

import com.chromeneon.ChromeNeon;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.config.ClientConfig.Effects;
import com.chromeneon.entity.TimeField;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;

/** Draws the trail of coloured copies a Sandevistan user leaves behind. */
public class TimeFieldRenderer extends EntityRenderer<TimeField, TimeFieldRenderer.State> {
    private static final Identifier GHOST = ChromeNeon.id("textures/entity/afterimage.png");
    private static final int[] COLOURS = {0x18F0E0, 0x2CFF9A, 0xF8EE2A, 0xFF8A2E, 0xFF2E88, 0xA040FF, 0x3A6CFF};
    private static final Map<TimeField, Trail> TRAILS = new WeakHashMap<>();

    /** One frozen moment of the owner: how they stood, where, and when. */
    private record Ghost(LivingEntityRenderState pose, Vec3 at, int born, int colour) {}

    private static class Trail {
        final ArrayDeque<Ghost> ghosts = new ArrayDeque<>();
        int count;
    }

    record Shown(LivingEntityRenderState pose, float x, float y, float z, int colour) {}

    public static class State extends EntityRenderState {
        final List<Shown> ghosts = new ArrayList<>();
    }

    public TimeFieldRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /** Keeps a new copy every time the owner has moved far enough. */
    static void record(TimeField field) {
        Trail trail = TRAILS.computeIfAbsent(field, f -> new Trail());
        Effects detail = ClientConfig.EFFECTS.get();
        int life = detail == Effects.FULL ? TimeField.TRAIL : detail == Effects.REDUCED ? 16 : 10;
        while (!trail.ghosts.isEmpty() && field.tickCount - trail.ghosts.peekFirst().born > life) trail.ghosts.removeFirst();
        var owner = field.owner();
        if (!field.isRunning() || owner == null || owner.isInvisible()) return;
        double gap = detail == Effects.FULL ? 0.35 : detail == Effects.REDUCED ? 0.8 : 1.6;
        Vec3 at = owner.position();
        if (!trail.ghosts.isEmpty() && trail.ghosts.peekLast().at.distanceTo(at) < gap) return;
        if (Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(owner, 1) instanceof LivingEntityRenderState pose) {
            trail.ghosts.addLast(new Ghost(pose, at, field.tickCount, COLOURS[trail.count++ % COLOURS.length]));
        }
    }

    @Override public State createRenderState() { return new State(); }
    @Override public boolean shouldRender(TimeField field, Frustum frustum, double x, double y, double z, float partial) { return true; }

    @Override
    public void extractRenderState(TimeField field, State state, float partial) {
        super.extractRenderState(field, state, partial);
        state.ghosts.clear();
        Trail trail = TRAILS.get(field);
        if (trail == null) return;
        Vec3 here = new Vec3(state.x, state.y, state.z), eye = Minecraft.getInstance().gameRenderer.mainCamera().position();
        int life = ClientConfig.EFFECTS.get() == Effects.FULL ? TimeField.TRAIL : ClientConfig.EFFECTS.get() == Effects.REDUCED ? 16 : 10;
        for (Ghost ghost : trail.ghosts) {
            float age = field.tickCount + partial - ghost.born, fade = 1 - age / life;
            // Copies right in front of your face would block the view
            float near = Math.clamp(((float) eye.distanceTo(ghost.at.add(0, 1, 0)) - 1.1F) / 1.2F, 0, 1);
            float alpha = 0.88F * fade * Mth.sqrt(Math.max(0, fade)) * near;
            if (alpha < 0.02F) continue;
            Vec3 to = ghost.at.subtract(here);
            state.ghosts.add(new Shown(ghost.pose, (float) to.x, (float) to.y, (float) to.z, (int) (alpha * 255) << 24 | ghost.colour));
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        var renderers = Minecraft.getInstance().getEntityRenderDispatcher();
        for (Shown ghost : state.ghosts) {
            if (!(renderers.getRenderer(ghost.pose) instanceof LivingEntityRenderer<?, ?, ?> renderer)) continue;
            pose.pushPose();
            pose.translate(ghost.x, ghost.y, ghost.z);
            pose.scale(ghost.pose.scale, ghost.pose.scale, ghost.pose.scale);
            if (!ghost.pose.hasPose(Pose.SLEEPING)) pose.rotateDegrees(Axis.YP, 180 - ghost.pose.bodyRot);
            pose.scale(-0.9375F, -0.9375F, 0.9375F); // players are drawn a touch smaller than their model
            pose.translate(0, -1.501F, 0);
            body(renderer, ghost, pose, out);
            pose.popPose();
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void body(LivingEntityRenderer renderer, Shown ghost, PoseStack pose, SubmitNodeCollector out) {
        out.submitModel(renderer.getModel(), ghost.pose, pose, RenderTypes.entityTranslucentEmissive(GHOST), 0xF000F0, OverlayTexture.NO_OVERLAY, ghost.colour, null, 0);
    }
}
