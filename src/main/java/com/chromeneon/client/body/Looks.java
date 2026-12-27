package com.chromeneon.client.body;

import com.chromeneon.cyberware.Look;
import com.chromeneon.cyberware.TimeSlow;
import com.chromeneon.entity.Burst;
import com.chromeneon.registry.ModSounds;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;

/** What the implants of every player nearby look like, and where their blades are in each movement. */
public final class Looks {
    static final class Shown {
        Look look = Look.NONE;
        /** Folding out (0 to 1), the clock of the current cut, running and leaping (0 to 1), and steps taken. Each with its value a tick ago. */
        private final float[] now = {0, BladeMoves.CUT, 0, 0, 0}, before = now.clone();
        private float swingBefore = 1, leapLeft;
        long struck = -10000; // when the arms on the back last struck, in milliseconds
        private int cuts;
        /** The current cut: which kind, and whether the right arm does it. */
        int kind;
        boolean rightCuts;
        /** Whether it is a Monowire that cuts, instead of blades. */
        boolean whip;

        private float at(int i) { return Mth.lerp(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false), before[i], now[i]); }
        float out() { return at(0); }
        float cut() { return at(1); }
        float running() { return at(2); }
        float leaping() { return at(3); }
        float stride() { return at(4); }
        boolean folded() { return now[0] <= 0 && before[0] <= 0; }

        /** The clock of the cut as seen by one arm. Below 0 means the other arm is cutting. */
        float cut(boolean right) { return kind == BladeMoves.CROSS || right == rightCuts ? cut() : -1; }

        private void tick(Player player) {
            System.arraycopy(now, 0, before, 0, now.length);
            float time = TimeSlow.speed(player); // slowed players move their arms slowly too
            boolean out = look.mantis() > 0 && look.bladesOut() && player.getMainHandItem().isEmpty();
            now[0] = Math.clamp(now[0] + (out ? time / BladeMoves.OUT : -time / BladeMoves.IN), 0, 1);
            now[1] = Math.min(BladeMoves.CUT, now[1] + time);
            leapLeft = player.onGround() && leapLeft < 14 ? 0 : Math.max(0, leapLeft - time);
            var way = player.position().subtract(player.xo, player.yo, player.zo);
            float walked = (float) way.horizontalDistance();
            now[2] += ((player.isSprinting() && walked > 0.1F * time && !player.isSwimming() ? 1 : 0) - now[2]) * 0.28F * time;
            now[3] += ((leapLeft > 0 ? 1 : 0) - now[3]) * (leapLeft > 0 ? 0.45F : 0.3F) * time;
            now[4] += walked * 2.2F;
            // A new swing starts its clock again, so it is further back than a tick ago. Starting one over with the same hand shows up as a jump to the end
            var swing = player.getCurrentSwing();
            float progress = swing == null ? 1 : player.getSwingAnimation(1);
            if (swing != null && progress >= 1 && swingBefore + 1.05F / Math.max(1, swing.durationTicks()) < 1) progress = 0;
            whip = look.wire() > 0 && folded() && player.getMainHandItem().isEmpty();
            if (swing != null && progress < swingBefore - 0.001F && (whip || !folded())) cut(player, swing.hand() == InteractionHand.MAIN_HAND);
            swingBefore = progress;
        }

        private void cut(Player player, boolean main) {
            boolean both = leapLeft > 0;
            // Four different cuts in turn, then both blades together
            if (whip) sound(player);
            kind = whip ? ++cuts % 2 == 0 ? BladeMoves.BACK : BladeMoves.DOWN : both || ++cuts % 5 == 0 ? BladeMoves.CROSS : (cuts % 5 - 1) / 2 % 2 == 0 ? BladeMoves.DOWN : cuts % 5 == 3 ? BladeMoves.BACK : BladeMoves.UP;
            rightCuts = main == (player.getMainArm() == HumanoidArm.RIGHT);
            leapLeft = 0;
            before[1] = 0;
            now[1] = TimeSlow.speed(player); // already on its way, so a cut never feels late
        }
    }

    private static void sound(Player player) {
        player.level().playLocalSound(player.getX(), player.getEyeY(), player.getZ(), ModSounds.WIRE_SWING.get(), SoundSource.PLAYERS, 0.6F, 0.94F + 0.12F * player.getRandom().nextFloat(), false);
    }

    /** Whether this player is out of sight behind Optical Camo. */
    public static boolean hidden(int player) {
        Shown shown = get(player);
        return shown != null && shown.look.hidden();
    }

    private static final Map<Integer, Shown> PLAYERS = new HashMap<>();

    private Looks() {}

    public static void receive(int player, Look look) { PLAYERS.computeIfAbsent(player, id -> new Shown()).look = look; }

    static Shown get(int player) { return PLAYERS.get(player); }

    /** Whether this player wears Gorilla Arms, which are much thicker than an arm. */
    public static boolean heavyArms(int player) {
        Shown shown = get(player);
        return shown != null && shown.look.heavy() > 0;
    }

    public static void tick() {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            PLAYERS.clear();
            return;
        }
        PLAYERS.forEach((id, shown) -> {
            if (level.getEntity(id) instanceof Player player) shown.tick(player);
        });
    }

    /** The arms on someone's back struck. They belong to whoever stands in the light. */
    public static void struck(Burst burst) {
        for (Player player : burst.level().players()) {
            Shown shown = get(player.getId());
            if (shown != null && (shown.look.kiln() & Look.ROOK) != 0 && player.distanceToSqr(burst) < 4) shown.struck = net.minecraft.util.Util.getMillis();
        }
    }

    /** A leap leaves a burst of light where it started. Whoever stands in it is the one leaping. */
    public static void leapt(Burst burst) {
        for (Player player : burst.level().players()) {
            Shown shown = get(player.getId());
            if (shown != null && shown.look.mantis() > 0 && player.distanceToSqr(burst) < 9) shown.leapLeft = 18;
        }
    }

    /** Angles of one arm at a moment in its cut, for a player seen from outside. */
    static float[] angles(Shown shown, AvatarRenderState state, boolean right, float cut) {
        float[] rest = BladeMoves.rest(BladeMoves.SEEN_READY, BladeMoves.SEEN_RUN, BladeMoves.SEEN_LEAP, shown.running(), shown.leaping(), state.ageInTicks, shown.stride() + (right ? 0 : Mth.PI),
                right == (state.mainArm == HumanoidArm.RIGHT));
        return BladeMoves.cut(rest, BladeMoves.SEEN[shown.kind], cut);
    }

    /** One arm throws the wire; the rest of the body keeps doing what it did. */
    private static void whip(PlayerModel model, Shown shown) {
        ModelPart arm = shown.rightCuts ? model.rightArm : model.leftArm;
        int side = shown.rightCuts ? 1 : -1;
        float[] now = BladeMoves.cut(new float[] {arm.xRot * Mth.RAD_TO_DEG, arm.yRot * side * Mth.RAD_TO_DEG, arm.zRot * side * Mth.RAD_TO_DEG}, BladeMoves.SEEN[shown.kind], shown.cut());
        arm.xRot = now[0] * Mth.DEG_TO_RAD;
        arm.yRot = now[1] * side * Mth.DEG_TO_RAD;
        arm.zRot = now[2] * side * Mth.DEG_TO_RAD;
    }

    /** Moves the arms and chest while the blades are out, instead of the game's own swing. */
    public static void pose(PlayerModel model, AvatarRenderState state) {
        Shown shown = get(state.id);
        if (shown != null && shown.whip && BladeMoves.cutting(shown.cut())) {
            whip(model, shown);
            return;
        }
        if (shown == null || shown.folded() || state.isFallFlying || state.swimAmount > 0) return;
        float out = BladeMoves.smooth(shown.out() * 1.4F), cut = shown.cut();
        float chest = BladeMoves.chest(shown.kind, cut) * (shown.rightCuts ? 1 : -1) * Mth.DEG_TO_RAD;
        model.body.yRot = Mth.lerp(out, model.body.yRot, chest);
        float sin = Mth.sin(model.body.yRot) * 5, cos = Mth.cos(model.body.yRot) * 5;
        model.rightArm.z = sin;
        model.rightArm.x = -cos;
        model.leftArm.z = -sin;
        model.leftArm.x = cos;
        for (int side = -1; side <= 1; side += 2) {
            boolean right = side == 1;
            float[] angles = angles(shown, state, right, shown.cut(right));
            ModelPart arm = right ? model.rightArm : model.leftArm;
            arm.xRot = Mth.lerp(out, arm.xRot, angles[0] * Mth.DEG_TO_RAD + (state.isCrouching ? 0.2F : 0));
            arm.yRot = Mth.lerp(out, arm.yRot, angles[1] * side * Mth.DEG_TO_RAD + model.body.yRot);
            arm.zRot = Mth.lerp(out, arm.zRot, angles[2] * side * Mth.DEG_TO_RAD);
        }
    }
}
