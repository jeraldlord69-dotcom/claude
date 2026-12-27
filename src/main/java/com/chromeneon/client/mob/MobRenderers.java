package com.chromeneon.client.mob;

import com.chromeneon.ChromeNeon;
import com.chromeneon.client.mesh.MeshModels;
import com.chromeneon.client.weapon.Flash;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.config.ClientConfig.Effects;
import com.chromeneon.cyberware.ImplantType;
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

        /** When it starts to cut. */
        float from(MobLook s) { return switch (s.move) { case SLASH, BACKHAND, CUT_ONE, CUT_TWO, DASH -> s.move.hit - 3; case LUNGE, STAB -> s.move.hit - 1; default -> 1000; }; }
        int colour(MobLook s) { return s.phase > 0 && !part.equals("blade") ? s.gang == 0 && part.equals("reel_r") ? 0xFF7A3C : 0xFF2A44 : GANG_LIGHTS[s.gang]; }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector out, int light, MobLook s, float yRot, float xRot) {
            float from = from(s), to = from + 8;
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
            Flash.ribbon(out, lines, colour(s), strength, shine);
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
            addLayer(new Trail(this, "blade", 3.2F, new Vector3f(0, 0.5F, -5), new Vector3f(0, 0.5F, -11), new Vector3f(0, 0.5F, -17.5F)));
            addLayer(new Muzzle(this, "gun", Move.SHOOT, 3, 4, Gun.PISTOL, 0.32F, new Vector3f(0, 0, -8.6F)) {
                @Override
                public void submit(PoseStack pose, SubmitNodeCollector out, int light, MobLook s, float yRot, float xRot) {
                    if (s.gunner) super.submit(pose, out, light, s, yRot, xRot);
                }
            });
        }

        @Override String skin(MobLook s) { return (s.gunner ? "ganger_gun_" : "ganger_blade_") + s.gang + "_" + s.face; }

        @Override
        public void extractRenderState(Ganger mob, MobLook s, float partial) {
            super.extractRenderState(mob, s, partial);
            s.gunner = mob.gunner();
            s.gang = mob.gang();
            s.face = mob.face();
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
            super(context, new PsychoModel(), 0.5F);
            // Only the arms it has leave light behind
            addLayer(new Trail(this, "tip", 3.4F, new Vector3f(0, 0, -2), new Vector3f(0, 0, -9), new Vector3f(0, 0, -17)) {
                @Override public void submit(PoseStack pose, SubmitNodeCollector out, int light, MobLook s, float yRot, float xRot) { if (!s.has(ImplantType.MANTIS_BLADES) && !s.has(ImplantType.GORILLA_ARMS) && !s.has(ImplantType.MONOWIRE)) super.submit(pose, out, light, s, yRot, xRot); }
            });
            addLayer(new Trail(this, "sting_r", 3.4F, new Vector3f(-2, -6, 0), new Vector3f(-2, 2, 0), new Vector3f(-2, 10, 0)) {
                @Override public void submit(PoseStack pose, SubmitNodeCollector out, int light, MobLook s, float yRot, float xRot) { if (s.has(ImplantType.MANTIS_BLADES)) super.submit(pose, out, light, s, yRot, xRot); }
            });
            addLayer(new Trail(this, "reel_r", 4.5F, new Vector3f(0, 1, 0), new Vector3f(0, 26, 2), new Vector3f(0, 58, -4)) {
                @Override public void submit(PoseStack pose, SubmitNodeCollector out, int light, MobLook s, float yRot, float xRot) { if (s.has(ImplantType.MONOWIRE)) super.submit(pose, out, light, s, yRot, xRot); }
            });
            addLayer(new Muzzle(this, "pistol", Move.SPRAY, 6, 5, Gun.PISTOL, 0.32F, new Vector3f(0, 0, -6.4F)) {
                @Override public void submit(PoseStack pose, SubmitNodeCollector out, int light, MobLook s, float yRot, float xRot) { if (!s.has(ImplantType.PROJECTILE_LAUNCHER)) super.submit(pose, out, light, s, yRot, xRot); }
            });
            addLayer(new Rage(this));
        }

        @Override String skin(MobLook s) { return "cyberpsycho_" + s.face; }

        @Override
        public void extractRenderState(Cyberpsycho mob, MobLook s, float partial) {
            super.extractRenderState(mob, s, partial);
            s.phase = mob.phase();
            s.kit = mob.kit();
            s.tier = mob.tier();
            s.face = mob.face();
            s.raging = mob.raging();
        }

        @Override protected void scale(MobLook s, PoseStack pose) { pose.scale(Cyberpsycho.SIZE, Cyberpsycho.SIZE, Cyberpsycho.SIZE); }
    }

    /** The red film over someone in a rage. */
    private static class Rage extends RenderLayer<MobLook, MeshModel> {
        Rage(RenderLayerParent<MobLook, MeshModel> owner) { super(owner); }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector out, int light, MobLook s, float yRot, float xRot) {
            if (!s.raging || s.isInvisible) return;
            float move = s.calm ? 0 : s.ageInTicks * 0.012F;
            out.order(2).submitModel(getParentModel(), s, pose, RenderTypes.energySwirl(ChromeNeon.id("textures/entity/fury.png"), move % 1, move * 0.6F % 1), 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFFC0C0C0, null, 0);
        }
    }

    public static class OfKiln extends Base<com.chromeneon.mob.Kiln> {
        public OfKiln(EntityRendererProvider.Context context) { super(context, new KilnModel(), 0.8F); }

        @Override String skin(MobLook s) { return "kiln"; }

        @Override
        public void extractRenderState(com.chromeneon.mob.Kiln mob, MobLook s, float partial) {
            super.extractRenderState(mob, s, partial);
            s.phase = mob.phase();
        }

        @Override protected void scale(MobLook s, PoseStack pose) { pose.scale(com.chromeneon.mob.Kiln.SIZE, com.chromeneon.mob.Kiln.SIZE, com.chromeneon.mob.Kiln.SIZE); }
    }

    public static class OfRook extends Base<com.chromeneon.mob.Rook> {
        public OfRook(EntityRendererProvider.Context context) {
            super(context, new RookModel(), 0.6F);
            addLayer(new Blade(this, true));
            addLayer(new Blade(this, false));
        }

        /** Pale light behind the blades on his back. */
        private static class Blade extends Trail {
            private final boolean right;

            Blade(RenderLayerParent<MobLook, MeshModel> owner, boolean right) {
                super(owner, right ? "edge_r" : "edge_l", 3.6F, new Vector3f(0, 2, -1), new Vector3f(0, 8, -1), new Vector3f(0, 15, -1));
                this.right = right;
            }

            @Override
            float from(MobLook s) {
                if (s.move != Move.CUTS) return 1000;
                for (int beat : right ? new int[] {35, 24, 10} : new int[] {35, 17}) if (s.sinceMove >= beat - 3) return beat - 3;
                return 1000;
            }

            @Override int colour(MobLook s) { return 0xD6E4FF; }
        }

        @Override String skin(MobLook s) { return "rook"; }

        @Override
        public void extractRenderState(com.chromeneon.mob.Rook mob, MobLook s, float partial) {
            super.extractRenderState(mob, s, partial);
            s.phase = mob.phase();
            s.open = mob.open();
            s.tip = s.aim = null;
            if (s.move != Move.AIM || s.sinceMove < 5 || s.sinceMove > Move.AIM.hit - 11) return;
            var way = net.minecraft.world.phys.Vec3.directionFromRotation(mob.getXRot(partial), mob.getYHeadRot());
            s.tip = mob.tip().subtract(mob.position());
            s.aim = s.tip.add(way.scale(mob.reach(mob.tip(), way)));
        }

        /** The thin line that follows you while he takes aim. */
        @Override
        public void submit(MobLook s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
            super.submit(s, pose, out, camera);
            if (s.aim == null) return;
            float strong = Math.min(1, (s.sinceMove - 5) / 8) * (s.calm ? 0.35F : 0.6F);
            Vector3f a = s.tip.toVector3f(), b = s.aim.toVector3f();
            out.submitCustomGeometry(pose, RenderTypes.lightning(), (p, buffer) -> com.chromeneon.client.BurstRenderer.bolt(new com.chromeneon.client.Pen(p, buffer), a, b, 0.012F, 0xFF5A6A, strong));
        }

        @Override protected void scale(MobLook s, PoseStack pose) { pose.scale(com.chromeneon.mob.Rook.SIZE, com.chromeneon.mob.Rook.SIZE, com.chromeneon.mob.Rook.SIZE); }
    }

    /** The bosses of the small places. */
    public static class OfKeeper<T extends com.chromeneon.mob.Keeper> extends Base<T> {
        private final String name;
        private final float size;

        public OfKeeper(EntityRendererProvider.Context context, String name, MeshModel model, float size, float shadow) {
            super(context, model, shadow);
            this.name = name;
            this.size = size;
            if (name.equals("kessa")) addLayer(new Trail(this, "tip", 3.8F, new Vector3f(0, 0, -2), new Vector3f(0, 0, -11), new Vector3f(0, 0, -20)) {
                @Override float from(MobLook s) { return s.move == Move.IAI ? Move.IAI.hit - 1 : super.from(s); }
                @Override int colour(MobLook s) { return 0xFF6A70; }
            });
            if (name.equals("grist")) addLayer(new Trail(this, "blade", 3.6F, new Vector3f(0, -2, -10), new Vector3f(0, -2, -15), new Vector3f(0, -2, -20)) {
                @Override float from(MobLook s) { return s.move == Move.QUAKE ? Move.QUAKE.hit - 5 : super.from(s); }
                @Override int colour(MobLook s) { return 0xFFB45A; }
            });
            if (name.equals("matron")) for (String side : new String[] {"_r", "_l"}) addLayer(new Muzzle(this, "gun" + side, Move.BARRAGE, 14, 3, Gun.SMART_RIFLE, 0.4F, new Vector3f(0, 0, -8.4F)));
        }

        @Override String skin(MobLook s) { return name; }

        @Override
        public void extractRenderState(T mob, MobLook s, float partial) {
            super.extractRenderState(mob, s, partial);
            s.phase = mob.phase();
            s.open = mob.open();
            s.raging = mob.raging();
            s.tip = s.aim = null;
            if (!(mob instanceof com.chromeneon.mob.Matron matron) || s.move != Move.SWEEP || s.sinceMove < Move.SWEEP.hit - 14 || s.sinceMove > Move.SWEEP.hit + com.chromeneon.mob.Matron.SWEEPS) return;
            float yaw = mob.getYRot(partial) + com.chromeneon.mob.Matron.turned(s.sinceMove);
            s.tip = matron.eye().subtract(mob.position());
            s.aim = s.tip.add(net.minecraft.world.phys.Vec3.directionFromRotation(0, yaw).scale(matron.beam(yaw)));
        }

        /** The Matron's beam: a thin line first, and then the real thing. */
        @Override
        public void submit(MobLook s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
            super.submit(s, pose, out, camera);
            if (s.aim == null) return;
            boolean on = s.sinceMove >= Move.SWEEP.hit;
            float strong = s.calm ? 0.55F : 1, wide = on ? 0.10F + (s.calm ? 0 : 0.02F * net.minecraft.util.Mth.sin(s.ageInTicks * 2.2F)) : 0.014F;
            Vector3f a = s.tip.toVector3f(), b = s.aim.toVector3f();
            out.submitCustomGeometry(pose, RenderTypes.lightning(), (p, buffer) -> {
                var pen = new com.chromeneon.client.Pen(p, buffer);
                com.chromeneon.client.BurstRenderer.bolt(pen, a, b, wide, on ? 0xFFFFFF : 0x60D6FF, strong * (on ? 0.95F : 0.6F));
                if (on) for (int i = 1; i <= 3; i++) com.chromeneon.client.BurstRenderer.bolt(pen, a, b, wide * (1 + i * 0.9F), 0x4CC8FF, strong * 0.30F / i);
            });
        }

        @Override protected void scale(MobLook s, PoseStack pose) { pose.scale(size, size, size); }
    }

    public static class OfFixer extends Base<Fixer> {
        public OfFixer(EntityRendererProvider.Context context) { super(context, new OtherModels.FixerModel(), 0.45F); }

        @Override String skin(MobLook s) { return "fixer_" + s.face; }

        @Override
        public void extractRenderState(Fixer mob, MobLook s, float partial) {
            super.extractRenderState(mob, s, partial);
            s.doing = mob.doing();
            s.face = mob.face();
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
