package com.chromeneon.client;

import com.chromeneon.ChromeNeon;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.config.ClientConfig.Effects;
import com.chromeneon.entity.TimeField;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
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
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Draws the trail of coloured copies a Sandevistan user leaves behind. */
public class TimeFieldRenderer extends EntityRenderer<TimeField, TimeFieldRenderer.State> {
    private static final Identifier GHOST = ChromeNeon.id("textures/entity/afterimage.png");
    private static final int[] COLOURS = {0x18F0E0, 0x2CFF9A, 0xF8EE2A, 0xFF8A2E, 0xFF2E88, 0xA040FF, 0x3A6CFF};
    private static final int[] REDS = {0xFF1E3C, 0xFF5A2E, 0xFF2E88, 0xC01830}; // the cyberpsycho
    private static final Map<TimeField, Trail> TRAILS = new WeakHashMap<>();
    private static final int MOST = 260; // copies in one trail
    private static final int VANISH = 12; // ticks one copy takes to fade once time runs normally again
    private Frustum view;

    /** One frozen moment of the owner: how they stood, where, and when. */
    private record Ghost(LivingEntityRenderState pose, Vec3 at, int born, int colour) {}

    private static class Trail {
        final List<Ghost> ghosts = new ArrayList<>();
        int count;
        boolean over;
    }

    record Shown(LivingEntityRenderState pose, float x, float y, float z, int colour) {}

    public static class State extends EntityRenderState {
        final List<Shown> ghosts = new ArrayList<>();
    }

    public TimeFieldRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /**
     * Leaves a copy behind every time the owner has moved far enough. Copies stay for as long as time is slowed.
     * A very long trail gets thinner instead of shorter, so an Endless Loop never slows the game down.
     */
    static void record(TimeField field) {
        Trail trail = TRAILS.computeIfAbsent(field, f -> new Trail());
        var owner = field.owner();
        if (!field.isRunning() || owner == null) {
            trail.over = true;
            return;
        }
        if (trail.over) { // switched on again before the last trail was gone
            trail.ghosts.clear();
            trail.over = false;
        }
        if (owner.isInvisible()) return;
        Effects detail = ClientConfig.EFFECTS.get();
        double gap = detail == Effects.FULL ? 0.6 : detail == Effects.REDUCED ? 1.2 : 2.4;
        int wait = detail == Effects.FULL ? 1 : detail == Effects.REDUCED ? 2 : 4;
        Vec3 at = owner.position();
        if (!trail.ghosts.isEmpty() && (trail.ghosts.getLast().at.distanceTo(at) < gap || field.tickCount - trail.ghosts.getLast().born < wait)) return;
        if (Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(owner, 1) instanceof LivingEntityRenderState pose) {
            if (trail.ghosts.size() >= MOST) {
                List<Ghost> thinner = new ArrayList<>();
                for (int i = 0; i < trail.ghosts.size(); i++) if (i % 2 == 0 || i > MOST * 3 / 4) thinner.add(trail.ghosts.get(i));
                trail.ghosts.clear();
                trail.ghosts.addAll(thinner);
            }
            trail.ghosts.add(new Ghost(pose, at, field.tickCount, (owner instanceof com.chromeneon.mob.Cyberpsycho ? REDS : COLOURS)[trail.count++ % (owner instanceof com.chromeneon.mob.Cyberpsycho ? REDS : COLOURS).length]));
        }
    }

    @Override public State createRenderState() { return new State(); }

    @Override
    public boolean shouldRender(TimeField field, Frustum frustum, double x, double y, double z, float partial) {
        view = frustum; // the trail can be long, so each copy is checked by itself
        return true;
    }

    @Override
    public void extractRenderState(TimeField field, State state, float partial) {
        super.extractRenderState(field, state, partial);
        state.ghosts.clear();
        Trail trail = TRAILS.get(field);
        if (trail == null) return;
        Vec3 here = new Vec3(state.x, state.y, state.z), eye = Minecraft.getInstance().gameRenderer.mainCamera().position();
        float over = field.isRunning() ? 0 : partial - field.ticksLeft();
        for (int i = 0; i < trail.ghosts.size(); i++) {
            Ghost ghost = trail.ghosts.get(i);
            if (view != null && !view.isVisible(AABB.ofSize(ghost.at.add(0, 1, 0), 2, 2.6, 2))) continue;
            // Bright when new, then steady. At the end they go out one after the other, oldest first
            float fresh = Math.max(0, 1 - (field.tickCount + partial - ghost.born) / 10);
            float fade = Math.clamp(1 - (over - (TimeField.TRAIL - VANISH) * i / (float) trail.ghosts.size()) / VANISH, 0, 1);
            // Copies right in front of your face would block the view
            float near = Math.clamp(((float) eye.distanceTo(ghost.at.add(0, 1, 0)) - 1.1F) / 1.2F, 0, 1);
            float alpha = (0.72F + 0.16F * fresh) * fade * near;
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
            float size = ghost.pose instanceof com.chromeneon.client.mob.MobLook ? com.chromeneon.mob.Cyberpsycho.SIZE : 0.9375F; // players are drawn a touch smaller than their model
            pose.scale(-size, -size, size);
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
