package com.chromeneon.client.mob;

import com.chromeneon.ChromeNeon;
import com.chromeneon.client.mesh.MeshModels;
import com.chromeneon.client.weapon.Flash;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.config.ClientConfig.Effects;
import com.chromeneon.mob.Cyberpsycho;
import com.chromeneon.mob.Fighter;
import com.chromeneon.mob.Fighter.Move;
import com.chromeneon.mob.Fixer;
import com.chromeneon.mob.Ganger;
import com.chromeneon.mob.SecurityDrone;
import com.chromeneon.weapon.Gun;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;
import org.joml.Vector3f;

/** Draws the people of the city: the model, its lights, the light behind a blade, and the fire at a muzzle. */
public final class MobRenderers {
    private static final int[] GANG_LIGHTS = {0xFF542C, 0xFF3AAA, 0xDEF642};

    private MobRenderers() {}

    private static Identifier picture(String name) { return ChromeNeon.id("textures/mob/" + name + ".png"); }

    /** What all of them share. */
    private abstract static class Base<T extends Mob> extends MobRenderer<T, MobLook, MeshModel> {
        Base(EntityRendererProvider.Context context, MeshModel model, float shadow) {
            super(context, model, shadow);
            addLayer(new Glow(this));
        }

        abstract String skin(MobLook s);

        @Override public MobLook createRenderState() { return new MobLook(); }
        @Override public Identifier getTextureLocation(MobLook s) { return picture(skin(s)); }
        @Override protected float getFlipDegrees() { return 0; } // they fall in their own way

        @Override
        public void extractRenderState(T mob, MobLook s, float partial) {
            super.extractRenderState(mob, s, partial);
            s.time = mob.tickCount + partial;
            s.seed = mob.getId() % 97;
            s.calm = ClientConfig.calm();
            s.simple = ClientConfig.EFFECTS.get() == Effects.MINIMAL;
            s.angry = mob.isAggressive();
            if (mob instanceof Fighter fighter) {
                s.move = fighter.move();
                s.sinceMove = fighter.age() + partial;
                if (s.sinceMove > s.move.length + 2) s.move = Move.NONE; // the end of the move is still on its way here
            }
        }

        /** People fall on their backs. */
        void lieDown(MobLook s, PoseStack pose) {
            if (s.deathTime <= 0) return;
            float t = Math.clamp((s.deathTime - 1) / 15, 0, 1);
            pose.translate(0, 0.12F * t, 0);
            pose.rotateDegrees(Axis.XP, 88 * t * t * (3 - 2 * t));
        }

        RenderType glow(MobLook s) { return RenderTypes.eyes(picture(skin(s) + "_glowmask")); }
    }

    /** The parts that shine, at full brightness. */
    private static class Glow extends RenderLayer<MobLook, MeshModel> {
        private final Base<?> owner;

        Glow(Base<?> owner) {
            super(owner);
            this.owner = owner;
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector out, int light, MobLook s, float yRot, float xRot) {
            if (s.isInvisible || s.deathTime > 12 && (int) (s.deathTime * 0.9F) % 3 != 0) return; // flickers out
            out.order(1).submitModel(getParentModel(), s, pose, owner.glow(s), MeshModels.GLOW, OverlayTexture.NO_OVERLAY, -1, null, 0);
        }
    }

    /** The sheet of light a blade draws through the air: the pose is worked out again for the last few moments. */
    private static class Trail extends RenderLayer<MobLook, MeshModel> {
        private final String part;
        private final Vector3f[] along;
        private final float[] shine;
        private final float length;

        /** along: places on the blade in pixels from its hinge, from the grip to the point. */
        Trail(RenderLayerParent<MobLook, MeshModel> owner, String part, float length, Vector3f... along) {
            super(owner);
            this.part = part;
            this.length = length;
            this.along = along;
            shine = new float[along.length];
            for (int i = 0; i < along.length; i++) shine[i] = i / (along.length - 1F);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector out, int light, MobLook s, float yRot, float xRot) {
            float from = switch (s.move) { case SLASH, BACKHAND, CUT_ONE, CUT_TWO, DASH -> s.move.hit - 3; case LUNGE, STAB -> s.move.hit - 1; default -> 1000; }, to = from + 8;
            if (s.gunner || s.sinceMove < from || s.sinceMove > to + length || s.isInvisible || s.simple) return;
            float strength = Math.min(1, (s.sinceMove - from) / 1.5F) * Math.clamp((to + length - s.sinceMove) / 4, 0, 1) * (s.calm ? 0.25F : 0.6F);
            int steps = ClientConfig.EFFECTS.get() == Effects.FULL ? 14 : 7;
            MeshModel model = getParentModel();
            Vector3f[][] lines = new Vector3f[steps + 1][along.length];
            for (int i = 0; i <= steps; i++) {
                MobLook then = s.at(s.time);
                then.sinceMove = Math.max(from - 1, s.sinceMove - length * i / steps);
                model.setupAnim(then);
                pose.pushPose();
                model.go(pose, part);
                for (int n = 0; n < along.length; n++) lines[i][n] = pose.last().pose().transformPosition(new Vector3f(along[n]).div(16), new Vector3f());
                pose.popPose();
            }
            model.setupAnim(s);
            Flash.ribbon(out, lines, s.phase > 0 && part.equals("tip") ? 0xFF2A44 : GANG_LIGHTS[s.gang], strength, shine);
        }
    }

    /** Fire at the end of a barrel while it is shooting. */
    private static class Muzzle extends RenderLayer<MobLook, MeshModel> {
        private final String part;
        private final Move move;
        private final int shots, every;
        private final Gun look;
        private final float size;
        private final Vector3f[] ends;

        Muzzle(RenderLayerParent<MobLook, MeshModel> owner, String part, Move move, int shots, int every, Gun look, float size, Vector3f... ends) {
            super(owner);
            this.part = part;
            this.move = move;
            this.shots = shots;
            this.every = every;
            this.look = look;
            this.size = size;
            this.ends = ends;
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector out, int light, MobLook s, float yRot, float xRot) {
            float since = s.sinceMove - move.hit;
            if (s.move != move || since < 0 || since >= shots * every || s.isInvisible) return;
            int shot = (int) (since / every);
            Vector3f end = ends[shot % ends.length];
            pose.pushPose();
            getParentModel().go(pose, part);
            pose.translate(end.x / 16, end.y / 16, end.z / 16);
            Flash.muzzle(pose, out, look, size, since % every, s.seed * 31 + shot);
            pose.popPose();
        }
    }

    public static class OfGanger extends Base<Ganger> {
        private final MeshModel blade, gun;

        public OfGanger(EntityRendererProvider.Context context) {
            super(context, new GangerModels.Blade(), 0.45F);
            blade = model;
            gun = new GangerModels.Gunner();
            addLayer(new Trail(this, "blade", 3.2F, new Vector3f(0, -0.2F, -7), new Vector3f(0, -0.6F, -13), new Vector3f(0, -1.6F, -18.8F)));
            addLayer(new Muzzle(this, "gun", Move.SHOOT, 3, 4, Gun.PISTOL, 0.32F, new Vector3f(0, -1.7F, -10.6F)) {
                @Override
                public void submit(PoseStack pose, SubmitNodeCollector out, int light, MobLook s, float yRot, float xRot) {
                    if (s.gunner) super.submit(pose, out, light, s, yRot, xRot);
                }
            });
        }

        @Override String skin(MobLook s) { return (s.gunner ? "ganger_gun_" : "ganger_blade_") + (s.gang + 1); }

        @Override
        public void extractRenderState(Ganger mob, MobLook s, float partial) {
            super.extractRenderState(mob, s, partial);
            s.gunner = mob.gunner();
            s.gang = mob.gang();
        }

        @Override
        public void submit(MobLook s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
            model = s.gunner ? gun : blade;
            super.submit(s, pose, out, camera);
        }

        @Override
        protected void setupRotations(MobLook s, PoseStack pose, float bodyRot, float scale) {
            super.setupRotations(s, pose, bodyRot, scale);
            lieDown(s, pose);
        }
    }

    public static class OfDrone extends Base<SecurityDrone> {
        public OfDrone(EntityRendererProvider.Context context) {
            super(context, new OtherModels.DroneModel(), 0.4F);
            addLayer(new Muzzle(this, "gun", Move.ZAP, 3, 3, Gun.SMART_RIFLE, 0.2F, new Vector3f(-0.55F, 0.4F, -5.8F), new Vector3f(0.55F, 0.4F, -5.8F)));
        }

        @Override String skin(MobLook s) { return "security_drone"; }

        @Override
        public void extractRenderState(SecurityDrone mob, MobLook s, float partial) {
            super.extractRenderState(mob, s, partial);
            s.lean = net.minecraft.util.Mth.lerp(partial, mob.leanBefore, mob.lean);
            s.roll = net.minecraft.util.Mth.lerp(partial, mob.rollBefore, mob.roll);
        }
    }

    public static class OfPsycho extends Base<Cyberpsycho> {
        public OfPsycho(EntityRendererProvider.Context context) {
            super(context, new PsychoModel(), 0.6F);
            addLayer(new Trail(this, "tip", 3.4F, new Vector3f(0, -0.4F, 0), new Vector3f(0, 0.4F, -7), new Vector3f(0, 4.1F, -15)));
            addLayer(new Muzzle(this, "cannon", Move.SPRAY, 10, 3, Gun.SMART_RIFLE, 0.4F, new Vector3f(1.55F, 0.2F, -8)));
        }

        @Override String skin(MobLook s) { return "cyberpsycho"; }

        @Override
        public void extractRenderState(Cyberpsycho mob, MobLook s, float partial) {
            super.extractRenderState(mob, s, partial);
            s.phase = mob.phase();
        }

        @Override protected void scale(MobLook s, PoseStack pose) { pose.scale(Cyberpsycho.SIZE, Cyberpsycho.SIZE, Cyberpsycho.SIZE); }
    }

    public static class OfFixer extends Base<Fixer> {
        public OfFixer(EntityRendererProvider.Context context) { super(context, new OtherModels.FixerModel(), 0.45F); }

        @Override String skin(MobLook s) { return "fixer"; }

        @Override
        public void extractRenderState(Fixer mob, MobLook s, float partial) {
            super.extractRenderState(mob, s, partial);
            s.doing = mob.doing();
            s.sinceMove = mob.tickCount - mob.since + partial;
        }

        /** Fades as he bends the light around himself. */
        @Override
        protected RenderType getRenderType(MobLook s, boolean visible, boolean transparent, boolean glowing) {
            return s.doing == Fixer.LEAVING ? RenderTypes.entityTranslucentCull(getTextureLocation(s)) : super.getRenderType(s, visible, transparent, glowing);
        }

        @Override
        protected int getModelTint(MobLook s) {
            float left = s.doing == Fixer.LEAVING ? Math.clamp(1 - (s.sinceMove - 8) / (Fixer.FADE - 9F), 0, 1) : 1;
            return (int) (left * 255) << 24 | 0xFFFFFF;
        }

        @Override
        protected boolean shouldRenderLayers(MobLook s) { return s.doing != Fixer.LEAVING || s.sinceMove < 14; }

        @Override
        protected void setupRotations(MobLook s, PoseStack pose, float bodyRot, float scale) {
            super.setupRotations(s, pose, bodyRot, scale);
            lieDown(s, pose);
        }
    }
}
