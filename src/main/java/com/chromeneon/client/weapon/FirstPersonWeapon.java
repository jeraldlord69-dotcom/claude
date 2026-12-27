package com.chromeneon.client.weapon;

import com.chromeneon.client.body.BodyMesh;
import com.chromeneon.client.body.Looks;
import com.chromeneon.client.weapon.Moves.Grip;
import com.chromeneon.client.weapon.Moves.Hold;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.config.ClientConfig.Effects;
import com.chromeneon.weapon.Build;
import com.chromeneon.weapon.Gun;
import com.chromeneon.weapon.KatanaItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderHandEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Your own weapon, held in both hands. It replaces how the game draws an item in one hand. */
public final class FirstPersonWeapon {
    private static final Holding STILL = new Holding(); // for a weapon that is being put away
    private static final float ARM = 0.74F;
    private static final Vector3f RIGHT_ELBOW = new Vector3f(0.50F, -0.66F, 0.02F), LEFT_ELBOW = new Vector3f(-0.44F, -0.72F, -0.06F), OVER_ELBOW = new Vector3f(-0.62F, -0.62F, -0.62F), WIDE_ELBOW = new Vector3f(0.84F, -0.46F, -0.12F);

    static final float KATANA = 0.72F;
    static final Vector3f KATANA_HAND = new Vector3f(8, 1.6F, 8);
    /** Along the blade, from its middle to its point, and how brightly each place shines in a cut. */
    static final Vector3f[] EDGE = {new Vector3f(8, 11, 8.1F), new Vector3f(8, 20, 8.6F), new Vector3f(8, 27.4F, 9.6F)};
    static final float[] SHINE = {0, 0.4F, 1};

    private FirstPersonWeapon() {}

    public static void listen() { RenderHandEvent.BUS.addListener(FirstPersonWeapon::hand); }

    private record Drawing(LocalPlayer player, PoseStack pose, SubmitNodeCollector out, int light, int side, float time, float away) {}

    private static boolean hand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isInvisible()) return false;
        ItemStack held = player.getMainHandItem(), shown = event.getItemStack();
        boolean weapon = Gun.of(held) != null || held.getItem() instanceof KatanaItem;
        if (event.getHand() == InteractionHand.OFF_HAND) return weapon; // both hands are busy
        Gun gun = Gun.of(shown);
        if (gun == null && !(shown.getItem() instanceof KatanaItem)) return false;
        boolean same = shown.is(held.getItem());
        Holding state = same ? Holding.of(player) : STILL;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        int side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        pose.scale(side, 1, 1); // left-handed players see everything mirrored
        Drawing d = new Drawing(player, pose, event.getNodeCollector(), event.getPackedLight(), side, player.tickCount + event.getPartialTick(), event.getEquipProgress());
        if (gun != null) gun(d, gun, state, shown);
        else katana(d, state, same, "item/" + ((KatanaItem) shown.getItem()).id);
        pose.popPose();
        return true;
    }

    // ---- Guns ----

    /** Where a gun is held: right, up, towards you, and three angles. */
    static float[] place(Grip grip, float sight, float aim, float run) {
        float[] place = new float[6];
        for (int i = 0; i < 6; i++) place[i] = Mth.lerp(aim, Mth.lerp(run, grip.hip()[i], grip.run()[i]), i == 1 ? -(sight - grip.hand().y) * grip.size() / 16 : grip.aimed()[i]);
        return place;
    }

    private static Vector3f spot(Matrix4f frame, Grip grip, float x, float y, float z) {
        return frame.transformPosition(new Vector3f(x, y, z).sub(grip.hand()).mul(grip.size() / 16));
    }

    private static void gun(Drawing d, Gun gun, Holding h, ItemStack stack) {
        Grip grip = Moves.of(gun);
        Build build = Build.of(stack);
        if (build.scoped() && h.aim() > 0.8F) return; // you see the picture in the scope instead
        float aim = h.aim(), run = h.run(), age = h.fired(), kick = age > 60 ? 0 : Moves.recoil(age, h.left) * (ClientConfig.calm() ? 0.6F : 1), steady = 1 - 0.75F * aim;
        float[] at = place(grip, Fittings.sight(build), aim, run);
        at[0] += steady * (0.004F * Mth.sin(d.time * 0.052F) + run * 0.02F * Mth.sin(d.time * 0.62F));
        at[1] += steady * (0.005F * Mth.sin(d.time * 0.081F) + run * 0.018F * Mth.abs(Mth.cos(d.time * 0.62F))) - d.away * 0.62F;
        at[2] += grip.back() * kick * (1 - 0.3F * aim);
        at[3] += grip.kick() * kick * (1 - 0.62F * aim) + steady * 0.5F * Mth.sin(d.time * 0.063F) - d.away * 34;
        at[5] += kick * (h.shots % 2 == 0 ? 2.2F : -2.2F) * steady + run * 3 * Mth.sin(d.time * 0.62F);
        at[4] += d.away * 18;
        float bash = h.bash(); // the butt of the gun swings across your view
        if (bash > 0) {
            at[0] -= 0.20F * bash;
            at[1] += 0.10F * bash;
            at[2] -= 0.30F * bash;
            at[4] += 62 * bash;
            at[5] += 24 * bash;
        }

        // What the parts and the other hand do
        float slide = Moves.slide(age), drop = 0, pump = gun == Gun.SHOTGUN ? Moves.pump(age) : 0, open = 0, bolt = gun == Gun.SNIPER ? Moves.part(age, Moves.BOLT_FROM, Moves.BOLT_TO) : 0;
        Vector3f other = new Vector3f(grip.support()), inHand = null;
        float follow = 0;
        if (gun == Gun.PISTOL && Trigger.loaded(stack) == 0 && !h.reloading() && h != STILL) slide = Math.max(slide, 0.85F); // it stays open when it is empty
        if (h.reloading() || h.reloaded() >= 0) {
            float[] add;
            float ticks = Math.max(0, h.reloaded()), all = h.reloadTime(), t = ticks / all;
            if (gun == Gun.SHOTGUN) {
                float in = Moves.smooth(ticks / Gun.SHELL_START), end = (ticks - (all - Gun.SHELL_END)) / Gun.SHELL_END, loading = (ticks - Gun.SHELL_START) / Gun.SHELL_EACH;
                float lift = in * (1 - Moves.smooth(end * 1.5F));
                add = Moves.SHELL_POSE.clone();
                for (int i = 0; i < 6; i++) add[i] *= lift;
                float[] hand = Moves.SHELL_HAND.at(end >= 0 ? 1 : loading < 0 ? 0 : loading % 1);
                Vector3f loader = new Vector3f(hand[0], hand[1], hand[2]);
                if (end >= 0) {
                    pump = Moves.RACK_PUMP.one(end);
                    other = loader.lerp(other, Moves.smooth(end / 0.2F));
                } else {
                    if (loading >= 0 && hand[3] < 0.5F) inHand = loader;
                    if (loading >= 0) add[1] += 0.012F * Mth.sin(Mth.PI * Moves.part(loading % 1, 0.45F, 0.75F));
                    other = other.lerp(loader, in);
                }
            } else {
                boolean small = gun == Gun.PISTOL, turning = gun == Gun.REVOLVER;
                add = (small ? Moves.PISTOL_BODY : turning ? Moves.REVOLVER_BODY : Moves.RIFLE_BODY).at(t);
                drop = turning ? 0 : (small ? Moves.PISTOL_MAGAZINE : Moves.RIFLE_MAGAZINE).one(t);
                float[] hand = (small ? Moves.PISTOL_HAND : turning ? Moves.REVOLVER_HAND : gun == Gun.SMG ? Moves.SMG_HAND : gun == Gun.SNIPER ? Moves.SNIPER_HAND : Moves.RIFLE_HAND).at(t);
                other = new Vector3f(hand[0], hand[1], hand[2]);
                if (turning) {
                    open = Moves.REVOLVER_OPEN.one(t);
                    if (t > 0.35F && t < 0.645F) inHand = other;
                } else follow = hand[3];
                if (gun == Gun.SNIPER) bolt = Moves.part(t, 0.70F, 0.98F);
                float back = Moves.PISTOL_SLIDE.one(t);
                if (!turning && gun != Gun.SNIPER) slide = small && t < 0.86F && h.empty ? 0.85F : back;
            }
            for (int i = 0; i < 6; i++) at[i] += add[i];
        }
        if (follow > 0) { // the hand holds on to the magazine, which slides along the grip it sits in
            float lean = (gun == Gun.PISTOL ? 16 : -8) * Mth.DEG_TO_RAD;
            other.add(0, -Mth.cos(lean) * drop * follow, Mth.sin(lean) * drop * follow);
        }
        other.z += pump * 2.2F;

        // The hand that shoots also works the bolt of the sniper rifle
        Vector3f main = new Vector3f(grip.hand());
        float[] handle = Moves.BOLT.at(bolt);
        if (bolt > 0 && bolt < 1) {
            Vector3f knob = new Vector3f(2.35F, -1.55F, 0).rotateZ(Moves.HANDLE_UP * Mth.DEG_TO_RAD * handle[0]).add(8.35F, 10.0F, 13.0F + Moves.BOLT_BACK * handle[1]);
            main.lerp(knob, Moves.smooth(bolt / 0.14F) * (1 - Moves.smooth((bolt - 0.9F) / 0.1F)));
            at[3] += 3 * Mth.sin(Mth.PI * bolt) * steady;
            at[5] -= 5 * Mth.sin(Mth.PI * bolt) * steady;
        }

        Matrix4f frame = new Matrix4f().translation(at[0], at[1], at[2]).rotateY(at[4] * Mth.DEG_TO_RAD).rotateX(at[3] * Mth.DEG_TO_RAD).rotateZ(at[5] * Mth.DEG_TO_RAD);
        int light = Flash.lit(age) ? 0xF000F0 : d.light; // the flash lights up the gun and your hands
        float back = slide, out = drop, pulled = pump, swung = open, longer = Fittings.length(build.parts()), snap = gun == Gun.REVOLVER ? 1 - Moves.smooth((age - 3) / 7) : 0, turned = (h.shots - 1 + Moves.smooth(age / 3.5F)) * 60;
        boolean stop = build.parts().stream().noneMatch(part -> part.place == com.chromeneon.weapon.Attachment.Place.BELOW);
        Vector3f loose = inHand;
        PoseStack pose = d.pose;
        pose.pushPose();
        pose.mulPose(frame);
        pose.pushPose();
        pose.scale(grip.size(), grip.size(), grip.size());
        pose.translate((8 - grip.hand().x) / 16, (8 - grip.hand().y) / 16, (8 - grip.hand().z) / 16);
        Fittings.draw(pose, d.out, light, OverlayTexture.NO_OVERLAY, gun, build.parts(), slide * 2.3F);
        pose.scale(-1, -1, 1); // the models are kept the way bodies are drawn, upside down
        BodyMesh.get("item/" + gun.id()).draw(pose, d.out, light, OverlayTexture.NO_OVERLAY, "item/" + gun.id(), (part, p) -> {
            switch (part) {
                case "slide" -> p.translate(0, 0, back * 2.3F / 16);
                case "bolt" -> {
                    if (gun == Gun.SNIPER) {
                        p.translate(0, 0, handle[1] * Moves.BOLT_BACK / 16);
                        p.rotateDegrees(Axis.ZP, handle[0] * Moves.HANDLE_UP);
                    } else p.translate(0, 0, back * 2.6F / 16);
                }
                case "magazine" -> {
                    p.translate(0, out / 16, 0);
                    p.scale(1, longer, 1);
                }
                case "crane" -> p.rotateDegrees(Axis.ZP, swung * Moves.SWING);
                case "cylinder" -> p.rotateDegrees(Axis.ZP, -turned);
                case "hammer" -> p.rotateDegrees(Axis.XP, snap * 46 - 30);
                case "stop" -> { if (!stop) p.scale(0, 0, 0); }
                case "pump" -> p.translate(0, 0, pulled * 2.2F / 16);
                case "trigger" -> p.translate(0, 0, (age < 2.5F ? 0.35F : 0) / 16);
                case "shell" -> {
                    if (loose == null) p.scale(0, 0, 0);
                    else if (gun == Gun.REVOLVER) p.translate(-(loose.x - 8) / 16, -(loose.y - 8.5F) / 16, (loose.z - 13.4F) / 16);
                    else p.translate(-(loose.x - 7.8F) / 16, -(loose.y - 5.4F) / 16, (loose.z - 10.6F) / 16);
                }
                default -> {}
            }
        });
        pose.popPose();
        if (age < Flash.LIFE) {
            Vector3f muzzle = Fittings.muzzle(build).sub(grip.hand()).mul(grip.size() / 16);
            pose.pushPose();
            pose.translate(muzzle.x, muzzle.y, muzzle.z);
            Flash.muzzle(pose, d.out, gun, (gun == Gun.SHOTGUN || gun == Gun.SNIPER ? 0.42F : gun == Gun.REVOLVER ? 0.36F : gun == Gun.PISTOL ? 0.25F : gun == Gun.SMG ? 0.20F : 0.23F) * (build.silent() ? 0.35F : 1), age, h.shots);
            pose.popPose();
        }
        pose.popPose();

        arm(d, true, spot(frame, grip, main.x, main.y, main.z), RIGHT_ELBOW.lerp(WIDE_ELBOW, Math.clamp(-at[5] / 26, 0, 1), new Vector3f()), light); // out of the way while the gun is turned over
        // Reaching over the top of the gun, the arm comes in from the side so it doesn't fill your view
        arm(d, false, spot(frame, grip, other.x, other.y, other.z), LEFT_ELBOW.lerp(OVER_ELBOW, Moves.smooth(Moves.part(other.y, 8.5F, 11.5F)), new Vector3f()), light);
        if (h != STILL) Casings.draw(pose, d.out, light, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
    }


    // ---- Katana ----

    private static Hold hold(Holding h, float cut, float time) {
        float run = h.run(), guard = h.guard();
        Hold rest = Moves.READY.to(Moves.RUNNING, run).to(Moves.GUARDING, guard);
        rest = new Hold(new Vector3f(rest.at()).add(0.004F * Mth.sin(time * 0.05F) + run * 0.02F * Mth.sin(time * 0.62F), 0.006F * Mth.sin(time * 0.078F) + run * 0.015F * Mth.cos(time * 1.24F), 0), rest.turn());
        return Moves.cut(rest, h.kind, cut);
    }

    private static Matrix4f frame(Hold hold) { return new Matrix4f().translation(hold.at()).rotate(hold.turn()); }
    private static Vector3f onBlade(Matrix4f frame, Vector3f spot) { return frame.transformPosition(new Vector3f(spot).sub(KATANA_HAND).mul(KATANA / 16)); }

    private static void katana(Drawing d, Holding h, boolean same, String model) {
        float cut = h.cut(), out = same ? Moves.part(h.out(), 2, 2 + Moves.DRAW) : 1, struck = h.struck(), jolt = struck < 8 ? (float) Math.exp(-struck * 0.7F) : 0;
        Hold hold = Moves.draw(hold(h, cut, d.time), Moves.cutting(cut) ? 1 : out);
        Vector3f at = new Vector3f(hold.at()).add(0.02F * jolt, 0.03F * jolt, 0.10F * jolt).sub(0, d.away * (same ? 0.1F : 0.7F), 0);
        Matrix4f frame = frame(new Hold(at, hold.turn().rotateX(-0.16F * jolt, new Quaternionf())));
        PoseStack pose = d.pose;
        pose.pushPose();
        pose.mulPose(frame);
        pose.scale(KATANA, KATANA, KATANA);
        pose.translate((8 - KATANA_HAND.x) / 16, (8 - KATANA_HAND.y) / 16, (8 - KATANA_HAND.z) / 16);
        pose.scale(-1, -1, 1);
        BodyMesh.get(model).draw(pose, d.out, d.light, OverlayTexture.NO_OVERLAY, model, (part, p) -> {});
        pose.popPose();
        arm(d, true, onBlade(frame, new Vector3f(8, 3.3F, 8)), new Vector3f(0.62F, -0.78F, 0.02F), d.light);
        arm(d, false, onBlade(frame, new Vector3f(8, -0.6F, 8)), new Vector3f(-0.30F, -0.90F, -0.02F), d.light);

        if (out > 0.5F && out < 1 && !Moves.cutting(cut)) { // light runs up the blade as it comes out
            float t = (out - 0.5F) * 2;
            Flash.glint(pose, d.out, onBlade(frame, new Vector3f(8, Mth.lerp(t, 7, 27), 8 + 1.9F * t * t)), 0.16F, Mth.sin(Mth.PI * t), 0.3F);
        }
        if (struck < 4) Flash.glint(pose, d.out, onBlade(frame, new Vector3f(8, 15, 7.4F)), 0.34F * (1 + struck * 0.2F), 1 - struck / 4, struck * 0.2F + 0.5F);
        float force = Moves.force(cut);
        Effects detail = ClientConfig.EFFECTS.get();
        if (force <= 0.02F || detail == Effects.MINIMAL) return;
        int steps = detail == Effects.FULL ? 16 : 9;
        Vector3f[][] lines = new Vector3f[steps + 1][EDGE.length];
        for (int i = 0; i <= steps; i++) {
            Matrix4f then = new Matrix4f(pose.last().pose()).mul(frame(hold(h, Math.max(0, cut - 2.2F * i / steps), d.time)));
            for (int n = 0; n < EDGE.length; n++) lines[i][n] = onBlade(then, EDGE[n]);
        }
        Flash.ribbon(d.out, lines, 0xE6F2FF, force * (ClientConfig.calm() ? 0.18F : 0.40F), SHINE);
    }

    // ---- Arms ----

    /** An arm that comes from an elbow outside your view and ends in a hand at this place. */
    private static void arm(Drawing d, boolean right, Vector3f hand, Vector3f elbow, int light) {
        Vector3f way = new Vector3f(hand).sub(elbow).normalize();
        PoseStack pose = d.pose;
        pose.pushPose();
        pose.translate(hand.x, hand.y, hand.z);
        pose.rotate(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), way));
        pose.rotateDegrees(Axis.YP, right ? 150 : -150);
        float thick = Looks.heavyArms(d.player.getId()) ? ARM * 0.66F : ARM; // or Gorilla Arms would hide the whole weapon
        pose.scale(thick, ARM, thick);
        if (d.side < 0) pose.scale(-1, 1, 1); // mirrored twice, so skins stay the right way round
        boolean drawn = right == d.side > 0;
        pose.translate((drawn ? 1 : -1) / 16F, -9 / 16F, 0);
        pose.rotate(Axis.ZP, drawn ? -0.1F : 0.1F);
        pose.translate((drawn ? 5 : -5) / 16F, -2 / 16F, 0);
        var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getPlayerRenderers().get(d.player.getSkin().model());
        var skin = d.player.getSkin().body().texturePath();
        if (drawn) renderer.submitRightHand(pose, d.out, light, skin, d.player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE));
        else renderer.submitLeftHand(pose, d.out, light, skin, d.player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE));
        pose.popPose();
    }
}
