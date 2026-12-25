package com.chromeneon.client.body;

import com.chromeneon.cyberware.Look;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** What the implants of every player nearby look like, and how far their blades have folded out. */
public final class Looks {
    static final class Shown {
        Look look = Look.NONE;
        private float out, outBefore; // 0 folded in, 1 folded out

        float out() { return Mth.lerp(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false), outBefore, out); }
    }

    private static final Map<Integer, Shown> PLAYERS = new HashMap<>();

    private Looks() {}

    public static void receive(int player, Look look) { PLAYERS.computeIfAbsent(player, id -> new Shown()).look = look; }

    static Shown get(int player) { return PLAYERS.get(player); }

    public static void tick() {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            PLAYERS.clear();
            return;
        }
        PLAYERS.forEach((id, shown) -> {
            boolean out = shown.look.mantis() > 0 && shown.look.bladesOut() && level.getEntity(id) instanceof Player player && player.getMainHandItem().isEmpty();
            shown.outBefore = shown.out;
            shown.out = Math.clamp(shown.out + (out ? 0.17F : -0.2F), 0, 1);
        });
    }

    /** Holds the arms up and ready while the blades are out. */
    public static void pose(PlayerModel model, AvatarRenderState state) {
        Shown shown = get(state.id);
        if (shown == null || shown.outBefore <= 0 && shown.out <= 0 || state.isFallFlying || state.swimAmount > 0) return;
        float out = shown.out();
        out *= out * (3 - 2 * out);
        raise(model.rightArm, out, 1);
        raise(model.leftArm, out, -1);
    }

    private static void raise(ModelPart arm, float out, int side) {
        arm.xRot -= 0.85F * out;
        arm.yRot -= 0.22F * out * side;
        arm.zRot += 0.16F * out * side;
    }
}
