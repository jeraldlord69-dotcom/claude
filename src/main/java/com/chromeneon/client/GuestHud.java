package com.chromeneon.client;

import com.chromeneon.client.screen.GuestScreen;
import com.chromeneon.client.screen.Neon;
import com.chromeneon.client.screen.Shape;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.Guest;
import com.chromeneon.network.Network;
import com.chromeneon.registry.ModSounds;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/** What Ashwing says, and her keys. Her box beside your implants is drawn by CyberHud. */
public final class GuestHud {
    public static final int AMBER = 0xFFFFC468;
    public static final KeyMapping MENU = new KeyMapping("key.chromeneon.guest_menu", InputConstants.KEY_M, CyberHud.KEYS);
    public static final KeyMapping CALL = new KeyMapping("key.chromeneon.guest_call", InputConstants.KEY_I, CyberHud.KEYS);

    private static final int LETTER = 26; // milliseconds
    private static Component line;
    private static long since = -100000, beatAt;
    private static float beat;

    private GuestHud() {}

    public static void said(String key) {
        line = Component.translatable(key);
        since = Util.getMillis();
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.GUEST_VOICE.getHolder().orElseThrow(), 0.94F + 0.12F * (float) Math.random(), 0.4F));
    }

    private static long lasts() { return line == null ? 0 : line.getString().length() * (long) LETTER + 2600; }

    /** From 0 to 1: whether she speaks right now. */
    static float talking() {
        long now = Util.getMillis() - since;
        return line == null || now > lasts() ? 0 : Math.clamp((lasts() - now) / 1500F, 0, 1);
    }

    /** Where her wings are. They beat faster while she talks, without ever jumping. */
    static float beat() {
        long now = Util.getMillis();
        beat += Math.min(100, now - beatAt) * (0.007F + 0.015F * talking());
        beatAt = now;
        return beat;
    }

    static void tick(Minecraft mc, Cyberware body) {
        if (CyberHud.pressed(MENU)) {
            if (body.guest.carried) mc.gui.setScreen(new GuestScreen());
            else missing(mc);
        }
        if (CyberHud.pressed(CALL)) {
            if (body.guest.carried) Network.guest(Network.CALL, body.guest.chosen().ordinal());
            else missing(mc);
        }
    }
    private static void missing(Minecraft mc) { mc.player.sendOverlayMessage(Neon.styled(Neon.Type.TITLE, Component.translatable("hud.chromeneon.guest.missing"))); }

    public static Shape sign(Guest.Power power) { return Shape.valueOf("ICON_GUEST_" + power.name()); }

    static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        long now = Util.getMillis() - since;
        if (mc.player == null || line == null || now > lasts() || mc.gui.screen() instanceof GuestScreen) return;
        String all = line.getString();
        int shown = (int) Math.min(all.length(), now / LETTER);
        float show = Math.min(1, now / 200F) * Math.clamp((lasts() - now) / 500F, 0, 1);
        var lines = Neon.split(Neon.Type.BODY, line, 220);
        float wide = Math.min(220, Neon.width(Neon.Type.BODY, line)), x = g.guiWidth() / 2F - wide / 2 + 9, y = 30; // under a boss bar, and above everything else
        int tall = 9 * lines.size() + 7, half = Math.round(wide / 2) + 34, middle = g.guiWidth() / 2;
        Neon.fadeLeft(g, middle - half, y - 4, half, tall, Neon.fade(0xC0060910, show));
        Neon.fadeRight(g, middle, y - 4, half, tall, Neon.fade(0xC0060910, show));
        Neon.light(g, x - 14, y + 4, 12, Neon.fade(AMBER, 0.4F * show));
        Neon.shape(g, Shape.ICON_GUEST, x - 22, y - 4, 16, 16, Neon.fade(AMBER, show));
        // One letter after the other, broken into the same lines from the start
        int left = shown;
        for (var part : lines) {
            var text = new StringBuilder();
            part.accept((at, style, code) -> { text.appendCodePoint(code); return true; });
            String some = text.substring(0, Math.min(text.length(), Math.max(0, left)));
            left -= text.length() + 1;
            if (!some.isEmpty()) Neon.shadowed(g, Neon.Type.BODY, Component.literal(some), x, y, Neon.fade(0xFFFFE3B4, show));
            y += 9;
        }
    }

    /** A warm edge around the screen while she uses your body, or lets you wear the metal. */
    static void edges(GuiGraphicsExtractor g, Guest guest) {
        float strong = guest.left(Guest.Power.TAKEOVER) > 0 ? 0.5F : guest.left(Guest.Power.LAMPGUARD) > 0 ? 0.2F : guest.left(Guest.Power.OVERDRIVE) > 0 ? 0.24F : 0;
        if (strong > 0) CyberHud.edges(g, 0xFFA83C, strong * (ClientConfig.calm() ? 1 : Neon.pulse(0.75F)));
    }
}
