package com.chromeneon.client;

import com.chromeneon.ChromeNeon;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.cyberware.Stats;
import com.chromeneon.cyberware.TimeSlow;
import java.util.ArrayList;
import java.util.List;
import com.chromeneon.entity.TimeField;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Decides which full-screen effects to show: the Sandevistan's stretched colours, and glitches when Humanity runs low. */
public final class ScreenEffects {
    private static final Identifier[] SLOW = {ChromeNeon.id("sandevistan_1"), ChromeNeon.id("sandevistan_2"), ChromeNeon.id("sandevistan_3")};
    private static final Identifier SLOW_CALM = ChromeNeon.id("sandevistan_calm"), GLITCH_CALM = ChromeNeon.id("glitch_calm");
    private static final Identifier RAGE = ChromeNeon.id("berserk"), RAGE_CALM = ChromeNeon.id("berserk_calm"), HIDDEN = ChromeNeon.id("optical_camo");
    private static final Identifier[] GLITCH = {ChromeNeon.id("glitch_1"), ChromeNeon.id("glitch_2"), ChromeNeon.id("glitch_3")};
    private static float slow, wide, wideBefore; // 0 to 1, eased so the effects grow and fade
    private static TimeField lastHeld;

    private ScreenEffects() {}

    static void tick() {
        var player = Minecraft.getInstance().player;
        boolean running = player != null && TimeSlow.find(player) != null && TimeSlow.find(player).kind() != TimeField.FOCUS;
        // Caught in someone else's slowed time: the same picture, but gentler
        TimeField held = player == null || running ? null : TimeSlow.heldBy(player);
        if (held != null && held != lastHeld && held.owner() != null && held.kind() == TimeField.SANDEVISTAN) player.sendOverlayMessage(Component.translatable("hud.chromeneon.slowed_by", held.owner().getDisplayName()).withColor(0x18F0E0));
        if (held != null) lastHeld = held;
        slow = ease(slow, running ? 1 : held != null ? 0.6F : 0);
        wideBefore = wide;
        wide = ease(wide, running ? 1 : 0);
    }

    private static float ease(float now, float goal) { return now < goal ? Math.min(goal, now + 0.2F) : Math.max(goal, now - 0.1F); }

    /** Whether the slowed-time picture is on screen right now. */
    static boolean isSlowed() { return slow > 0.3F && ClientConfig.SCREEN_EFFECTS.get(); }

    /** 0 to 3: how badly your mind is slipping. */
    static int strain() {
        Cyberware body = Cyberware.shown;
        if (body.psychosis) return 3;
        return body.humanity < Stats.GLITCH_HEAVY ? 2 : body.humanity < Stats.GLITCH_LIGHT ? 1 : 0;
    }

    /** The game's own list of effects, plus ours. */
    public static List<Identifier> with(List<Identifier> already) {
        int strain = strain();
        var player = Minecraft.getInstance().player;
        boolean raging = Cyberware.shown.rageLeft > 0 || Cyberware.shown.skills.perk.hands.fury(), hidden = Cyberware.shown.left(ImplantType.OPTICAL_CAMO) > 0;
        if (slow <= 0 && strain == 0 && !raging && !hidden || !ClientConfig.SCREEN_EFFECTS.get() || player == null || player.isDeadOrDying()) return already;
        var all = new ArrayList<>(already);
        boolean calm = ClientConfig.calm();
        if (slow > 0) all.add(calm ? SLOW_CALM : SLOW[slow < 0.35F ? 0 : slow < 0.75F ? 1 : 2]);
        if (raging) all.add(calm ? RAGE_CALM : RAGE);
        if (hidden) all.add(HIDDEN);
        if (strain > 0) all.add(calm ? GLITCH_CALM : GLITCH[strain - 1]);
        return all;
    }

    /** Your view widens a little while time is slowed. */
    static float zoom(float partial) {
        if (!ClientConfig.SCREEN_EFFECTS.get() || ClientConfig.calm()) return 0;
        float t = Mth.lerp(partial, wideBefore, wide);
        return 12 * t * t * (3 - 2 * t);
    }

    public static float pitch(SoundInstance sound, float pitch) {
        if (slow <= 0 || sound.getIdentifier().getNamespace().equals(ChromeNeon.MOD_ID)) return pitch;
        return Math.clamp(pitch * (1 - 0.45F * slow), 0.4F, 2);
    }
}
