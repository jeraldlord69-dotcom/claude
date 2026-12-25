package com.chromeneon.client;

import com.chromeneon.ChromeNeon;
import com.chromeneon.client.screen.Neon;
import com.chromeneon.client.screen.SettingsScreen;
import com.chromeneon.client.screen.Shape;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.cyberware.BodySystem;
import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.cyberware.Stats;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.network.Network;
import com.chromeneon.registry.ModSounds;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

/** The implant keys, and the small readout in the bottom left corner: Humanity, and how ready each implant is. */
public final class CyberHud {
    private static final KeyMapping.Category KEYS = KeyMapping.Category.register(ChromeNeon.id("implants"));
    public static final KeyMapping SCAN = new KeyMapping("key.chromeneon.scan", InputConstants.KEY_V, KEYS);
    public static final KeyMapping NIGHT = new KeyMapping("key.chromeneon.night_vision", InputConstants.KEY_N, KEYS);
    public static final KeyMapping SANDEVISTAN = new KeyMapping("key.chromeneon.sandevistan", InputConstants.KEY_Z, KEYS);

    public static final KeyMapping BLADES = new KeyMapping("key.chromeneon.blades", InputConstants.KEY_B, KEYS);
    public static final KeyMapping SETTINGS = new KeyMapping("key.chromeneon.settings", InputConstants.KEY_K, KEYS);

    public static final KeyMapping RELOAD = new KeyMapping("key.chromeneon.reload", InputConstants.KEY_R, KEYS);

    private static final int SLOT = 22;
    private static final Set<KeyMapping> HELD = new HashSet<>();
    private static float shownHumanity = Stats.FULL_HUMANITY;
    private static long drawnAt, lostAt = -10000, deniedAt = -10000;
    private static BodySystem denied;

    private CyberHud() {}

    /** New numbers from the server. */
    public static void receive(CompoundTag tag) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        Cyberware fresh = new Cyberware();
        fresh.read(tag, level.registryAccess());
        if (fresh.limit() != Cyberware.shown.limit()) shownHumanity = fresh.humanity;
        else if (fresh.humanity < Cyberware.shown.humanity - 3) lostAt = Util.getMillis();
        Cyberware.shown = fresh;
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            Cyberware.shown = new Cyberware();
            return;
        }
        Cyberware body = Cyberware.shown;
        boolean waiting = body.slowWait > 0;
        body.tickShown();
        if (waiting && body.slowWait == 0) mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.IMPLANT_READY.getHolder().orElseThrow(), 1, 0.35F));
        if (pressed(SETTINGS)) mc.gui.setScreen(new SettingsScreen(null));
        if (pressed(SCAN)) press(mc, body, Cyberware.Action.SCAN, ImplantType.KIROSHI, body.scanWait > 0);
        if (pressed(NIGHT)) press(mc, body, Cyberware.Action.NIGHT_VISION, ImplantType.KIROSHI, !body.nightVision && body.nightCharge < 1);
        if (pressed(SANDEVISTAN)) press(mc, body, Cyberware.Action.SANDEVISTAN, ImplantType.SANDEVISTAN, body.slowLeft == 0 && (body.slowWait > 0 || body.psychosis));
        if (pressed(BLADES)) press(mc, body, Cyberware.Action.BLADES, ImplantType.MANTIS_BLADES, false);
    }

    /**
     * True once for every time the key goes down. While a key is held, the game keeps reporting new presses,
     * which would switch an implant on and off over and over.
     */
    private static boolean pressed(KeyMapping key) {
        boolean clicked = false;
        while (key.consumeClick()) clicked = true;
        boolean held = HELD.contains(key);
        if (key.isDown()) HELD.add(key);
        else HELD.remove(key);
        return clicked && !held;
    }

    /** Sends the key press on, or says why nothing happens. */
    private static void press(Minecraft mc, Cyberware body, Cyberware.Action action, ImplantType type, boolean notReady) {
        if (body.tier(type) == null) {
            mc.player.sendOverlayMessage(Neon.styled(Neon.Type.TITLE, Component.translatable("hud.chromeneon.missing." + type.id())));
        } else if (notReady) {
            deny(type);
        } else {
            Network.use(action);
        }
    }

    /** Makes an implant's box flash red: not ready yet. */
    static void deny(ImplantType type) {
        denied = type.system;
        deniedAt = Util.getMillis();
    }

    static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Cyberware body = Cyberware.shown;
        if (mc.player == null || mc.player.isSpectator() || !body.hasAny() && body.humanity >= Stats.FULL_HUMANITY && !body.psychosis) return;
        long now = Util.getMillis();
        float step = Math.min(200, now - drawnAt) / 1000F;
        drawnAt = now;
        int left = 7, bottom = g.guiHeight() - 6;
        // Never run into the hotbar, or the item in your other hand
        int room = g.guiWidth() / 2 - 91 - 29 - left - 4, width = Math.clamp(room, 40, 104);
        humanity(g, body, left, bottom - 9, width, step);
        int x = left, y = bottom - 16 - SLOT;
        Tier eyes = body.tier(ImplantType.KIROSHI), nerves = body.tier(ImplantType.SANDEVISTAN);
        if (eyes != null) {
            float full = Stats.nightVision(eyes);
            float wait = body.scanWait / (float) Stats.scanCooldown(eyes);
            box(g, x, y, body.get(BodySystem.EYES, 0), eyes, wait, 0, body.scanWait, SCAN, BodySystem.EYES);
            if (body.nightVision || !Float.isInfinite(full) && body.nightCharge < full) { // the night vision battery
                float charge = Float.isInfinite(full) ? 1 : body.nightCharge / full;
                Neon.box(g, x, y - 3.5F, SLOT, 1.5F, 0xB00A0E18);
                Neon.box(g, x, y - 3.5F, Math.max(1, SLOT * charge), 1.5F, body.nightVision ? charge < 0.2F ? Neon.RED : 0xFF7CFF8A : 0xFF3F8450);
            }
            x += SLOT + 4;
        }
        if (nerves != null) {
            float wait = body.slowWaitFull == 0 ? 0 : body.slowWait / (float) body.slowWaitFull, running = body.slowLeft / (float) Stats.slowTime(nerves);
            box(g, x, y, body.get(BodySystem.OPERATING_SYSTEM, 0), nerves, wait, running, running > 0 ? body.slowLeft : body.slowWait, SANDEVISTAN, BodySystem.OPERATING_SYSTEM);
            x += SLOT + 4;
        }
        Tier fists = body.tier(ImplantType.GORILLA_ARMS), blades = body.tier(ImplantType.MANTIS_BLADES);
        if (fists != null) box(g, x, y, body.get(BodySystem.ARMS, 0), fists, 0, 0, 0, null, BodySystem.ARMS);
        if (blades != null) box(g, x, y, body.get(BodySystem.ARMS, 0), blades, body.leapWait / (float) Stats.leapCooldown(blades), body.bladesOut ? 1 : 0, body.leapWait, BLADES, BodySystem.ARMS);
        if (body.psychosis) warning(g);
    }

    /** One implant: its picture, a bar under it that fills as it gets ready, seconds left, and its key. */
    private static void box(GuiGraphicsExtractor g, float x, float y, ItemStack stack, Tier tier, float wait, float running, int ticks, KeyMapping key, BodySystem system) {
        boolean no = denied == system && Util.getMillis() - deniedAt < 350, waiting = wait > 0 && running <= 0;
        if (no && !ClientConfig.calm()) x += Mth.sin((Util.getMillis() - deniedAt) * 0.06F) * 2;
        int own = 0xFF000000 | tier.colour, edge = no ? Neon.RED : running > 0 ? 0xFFE8FFFD : waiting ? 0xFF3A4660 : Neon.fade(own, 0.85F);
        Neon.frame(g, Neon.Frame.CHIP, x, y, SLOT, SLOT, 0xD80B0F19, edge, no ? 0x90FF4D5E : running > 0 ? Neon.fade(0xB02EE6DA, Neon.pulse(0.6F)) : waiting ? 0 : Neon.fade(own, 0.22F));
        g.pose().pushMatrix();
        g.pose().translate(x + SLOT / 2F, y + SLOT / 2F - 0.5F);
        g.item(stack, -8, -8);
        g.pose().popMatrix();
        g.nextStratum();
        if (waiting) Neon.box(g, x + 1, y + 1, SLOT - 2, SLOT - 2, 0xA80B0F19);
        if (running > 0 || waiting) {
            float full = running > 0 ? running : 1 - wait;
            Neon.box(g, x + 4, y + SLOT - 2.5F, SLOT - 6, 1.25F, 0xFF1C2639);
            Neon.box(g, x + 4, y + SLOT - 2.5F, (SLOT - 6) * full, 1.25F, running > 0 ? Neon.CYAN : own);
        }
        if (ticks > 0) {
            Component time = Component.literal(String.valueOf((ticks + 19) / 20));
            Neon.shadowed(g, Neon.Type.TITLE, time, x + SLOT / 2F - Neon.width(Neon.Type.TITLE, time) / 2F, y + 7, running > 0 ? 0xFFB8FFF8 : Neon.TEXT);
        } else if (key != null) {
            String name = key.getTranslatedKeyMessage().getString();
            Component word = Component.literal(name.length() > 3 ? name.substring(0, 3) : name);
            float wide = Neon.width(Neon.Type.SMALL, word);
            Neon.frame(g, Neon.Frame.SLOT, x + SLOT - wide - 3.5F, y + SLOT - 8.5F, wide + 3, 8, 0xE00B0F19, 0, 0);
            Neon.text(g, Neon.Type.SMALL, word, x + SLOT - wide - 2, y + SLOT - 7.5F, Neon.TEXT);
        }
    }

    /** Humanity: the bright part is what you have, the dark red end is what your implants have taken. */
    private static void humanity(GuiGraphicsExtractor g, Cyberware body, float x, float y, float width, float step) {
        shownHumanity = Neon.ease(shownHumanity, body.humanity, 6, step); // the white part catches up in about half a second, however fast the game runs
        long since = Util.getMillis() - lostAt;
        int colour = colour(body);
        Component text = Component.literal(String.valueOf((int) body.humanity));
        float bar = x + 13, wide = width - 13 - 17, limit = wide * body.limit() / Stats.FULL_HUMANITY, have = wide * Math.clamp(body.humanity / Stats.FULL_HUMANITY, 0F, 1F);
        float fading = wide * Math.clamp(shownHumanity / Stats.FULL_HUMANITY, 0F, 1F), low = body.humanity < Stats.GLITCH_LIGHT || body.psychosis ? Neon.pulse(0.6F) : 1;
        Neon.fadeRight(g, x - 7, y - 3, width + 34, 14, 0x90060910); // keeps it readable over bright ground
        Neon.shape(g, Shape.ICON_CORTEX, x - 0.5F, y - 1.5F, 11, 11, colour);
        Neon.box(g, bar, y + 2.5F, wide, 3, 0xE0481A28);
        Neon.box(g, bar, y + 2.5F, limit, 3, 0xF01E283C);
        if (fading > have) Neon.box(g, bar, y + 2.5F, fading, 3, 0xFFFFFFFF);
        Neon.light(g, bar + have, y + 4, 8, Neon.fade(colour, 0.55F * low));
        Neon.box(g, bar, y + 2.5F, have, 3, Neon.fade(colour, low));
        for (int i = 1; i < 10; i++) Neon.box(g, bar + wide * i / 10 - 0.25F, y + 2.5F, 0.5F, 3, 0xFF0B0F19);
        Neon.shadowed(g, Neon.Type.BODY, text, bar + wide + 4, y, since < 500 ? 0xFFFFFFFF : colour);
    }

    public static int colour(Cyberware body) {
        return body.psychosis || body.humanity < Stats.GLITCH_HEAVY ? Neon.RED : body.humanity < Stats.GLITCH_LIGHT ? 0xFFFFA23A : Neon.CYAN;
    }

    private static void warning(GuiGraphicsExtractor g) {
        boolean calm = ClientConfig.calm();
        long now = Util.getMillis();
        Component title = Component.translatable("hud.chromeneon.psychosis"), help = Component.translatable("hud.chromeneon.psychosis.help");
        float middle = g.guiWidth() / 2F, y = g.guiHeight() / 4F, half = Neon.width(Neon.Type.HUGE, title) / 2F, jump = !calm && now / 90 % 7 == 0 ? now / 90 % 5 - 2 : 0;
        Neon.light(g, middle, y + 8, half * 1.2F, 0x50FF2038);
        if (!calm) {
            Neon.text(g, Neon.Type.HUGE, title, middle - half - 1.5F + jump, y, 0x902EE6DA);
            Neon.text(g, Neon.Type.HUGE, title, middle - half + 1.5F - jump, y, 0x90FF3D8B);
        }
        Neon.text(g, Neon.Type.HUGE, title, middle - half + jump, y, Neon.RED);
        Neon.fadeRight(g, middle, y + 23, half, 0.75F, Neon.RED);
        Neon.fadeLeft(g, middle - half, y + 23, half, 0.75F, Neon.RED);
        Neon.shadowed(g, Neon.Type.TITLE, help, middle - Neon.width(Neon.Type.TITLE, help) / 2F, y + 28, 0xFFFFD0D6);
    }
}
