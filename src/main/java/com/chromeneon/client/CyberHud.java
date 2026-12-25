package com.chromeneon.client;

import com.chromeneon.ChromeNeon;
import com.chromeneon.client.screen.SettingsScreen;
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
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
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

    private static final Identifier SHEET = ChromeNeon.id("textures/gui/cyberware.png");
    private static final int DARK = 0xC00A0E18, TEXT = 0xFFE4F2FF, DIM = 0xFF7C8AA8, RED = 0xFFFF4058, SLOT = 20;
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
            mc.player.sendOverlayMessage(Component.translatable("hud.chromeneon.missing." + type.id()));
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
        int left = 5, bottom = g.guiHeight() - 5;
        // Never run into the hotbar, or the item in your other hand
        int room = g.guiWidth() / 2 - 91 - 29 - left - 4, width = Math.clamp(room, 40, 96);
        humanity(g, mc, body, left, bottom - 11, width);
        int x = left;
        Tier eyes = body.tier(ImplantType.KIROSHI), nerves = body.tier(ImplantType.SANDEVISTAN);
        if (eyes != null) {
            float full = Stats.nightVision(eyes);
            float wait = body.scanWait / (float) Stats.scanCooldown(eyes);
            box(g, mc, x, bottom - 34, body.get(BodySystem.EYES, 0), eyes, wait, 0, body.scanWait, SCAN, BodySystem.EYES);
            if (body.nightVision || !Float.isInfinite(full) && body.nightCharge < full) { // the night vision battery
                float charge = Float.isInfinite(full) ? 1 : body.nightCharge / full;
                battery(g, x, bottom - 37, charge, body.nightVision ? charge < 0.2F ? RED : 0xFF6CFF7A : 0xFF3C7A48);
            }
            x += SLOT + 3;
        }
        if (nerves != null) {
            float wait = body.slowWaitFull == 0 ? 0 : body.slowWait / (float) body.slowWaitFull, running = body.slowLeft / (float) Stats.slowTime(nerves);
            box(g, mc, x, bottom - 34, body.get(BodySystem.OPERATING_SYSTEM, 0), nerves, wait, running, running > 0 ? body.slowLeft : body.slowWait, SANDEVISTAN, BodySystem.OPERATING_SYSTEM);
            x += SLOT + 3;
        }
        Tier fists = body.tier(ImplantType.GORILLA_ARMS), blades = body.tier(ImplantType.MANTIS_BLADES);
        if (fists != null) box(g, mc, x, bottom - 34, body.get(BodySystem.ARMS, 0), fists, 0, 0, 0, null, BodySystem.ARMS);
        if (blades != null) box(g, mc, x, bottom - 34, body.get(BodySystem.ARMS, 0), blades, body.leapWait / (float) Stats.leapCooldown(blades), body.bladesOut ? 1 : 0, body.leapWait, BLADES, BodySystem.ARMS);
        if (body.psychosis) warning(g, mc);
    }

    /** A thin charge bar above an implant's box. */
    private static void battery(GuiGraphicsExtractor g, int x, int y, float charge, int colour) {
        g.fill(x, y, x + SLOT, y + 2, DARK);
        g.fill(x, y, x + Math.max(1, (int) (SLOT * charge)), y + 2, colour);
    }

    /** One implant: its picture, a shade that shrinks as it gets ready, seconds left and its key. */
    private static void box(GuiGraphicsExtractor g, Minecraft mc, int x, int y, ItemStack stack, Tier tier, float wait, float running, int ticks, KeyMapping key, BodySystem system) {
        boolean no = denied == system && Util.getMillis() - deniedAt < 350;
        int shake = no && !ClientConfig.calm() ? (int) (Mth.sin((Util.getMillis() - deniedAt) * 0.06F) * 2) : 0;
        x += shake;
        int edge = no ? RED : running > 0 ? 0xFFFFFFFF : wait > 0 ? 0xFF3A4660 : 0xFF000000 | tier.colour;
        g.fill(x + 1, y, x + SLOT - 1, y + SLOT, edge);
        g.fill(x, y + 1, x + SLOT, y + SLOT - 1, edge);
        g.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0xF00A0E18);
        g.item(stack, x + 2, y + 2);
        g.nextStratum();
        if (wait > 0) g.fill(x + 1, y + 1, x + SLOT - 1, y + 1 + (int) Math.ceil((SLOT - 2) * wait), 0xB8080A12);
        if (running > 0) {
            int tall = (int) ((SLOT - 2) * running);
            g.fill(x + 1, y + SLOT - 1 - tall, x + SLOT - 1, y + SLOT - 1, 0x7018F0E0);
        }
        if (ticks > 0) {
            String time = String.valueOf((ticks + 19) / 20);
            g.text(mc.font, time, x + SLOT / 2 - mc.font.width(time) / 2 + 1, y + 6, running > 0 ? 0xFF9CFFF4 : TEXT, true);
        } else if (key != null) {
            String name = key.getTranslatedKeyMessage().getString();
            if (name.length() > 3) name = name.substring(0, 3);
            g.pose().pushMatrix();
            g.pose().translate(x + SLOT - 1 - mc.font.width(name) * 0.75F, y + SLOT - 6);
            g.pose().scale(0.75F);
            g.text(mc.font, name, 0, 0, TEXT, true);
            g.pose().popMatrix();
        }
    }

    /** Humanity: the bright part is what you have, the striped part is what your implants have taken. */
    private static void humanity(GuiGraphicsExtractor g, Minecraft mc, Cyberware body, int x, int y, int width) {
        long now = Util.getMillis(); // the white part catches up in about half a second, however fast the game runs
        shownHumanity += (body.humanity - shownHumanity) * (1 - (float) Math.exp(-Math.min(200, now - drawnAt) / 160F));
        drawnAt = now;
        long since = Util.getMillis() - lostAt;
        int colour = colour(body), bar = x + 13, long_ = width - 13;
        g.fill(x, y, x + width, y + 11, DARK);
        g.blit(GuiPipeline.TEXTURED, SHEET, x + 1, y + 1, 0, 24, 9, 9, 16, 16, 256, 64, colour); // the brain picture
        int limit = long_ * body.limit() / Stats.FULL_HUMANITY, have = Math.round(long_ * Math.clamp(body.humanity / Stats.FULL_HUMANITY, 0F, 1F));
        int fading = Math.round(long_ * Math.clamp(shownHumanity / Stats.FULL_HUMANITY, 0F, 1F));
        g.fill(bar, y + 2, bar + limit, y + 9, 0xFF1C2436);
        if (fading > have) g.fill(bar, y + 2, bar + fading, y + 9, 0xFFFFFFFF);
        g.fillGradient(bar, y + 2, bar + have, y + 9, colour, 0xFF000000 | (colour >> 1 & 0x7F7F7F));
        for (int i = limit + 1; i < long_ - 1; i += 3) g.fill(bar + i, y + 3, bar + i + 1, y + 8, 0xFF5A2030);
        for (int i = 1; i < 10; i++) g.fill(bar + long_ * i / 10, y + 2, bar + long_ * i / 10 + 1, y + 9, 0x60000000);
        String text = String.valueOf((int) body.humanity);
        g.text(mc.font, text, bar + long_ / 2 - mc.font.width(text) / 2, y + 2, since < 500 ? 0xFFFFFFFF : TEXT, true);
    }

    public static int colour(Cyberware body) {
        return body.psychosis || body.humanity < Stats.GLITCH_HEAVY ? RED : body.humanity < Stats.GLITCH_LIGHT ? 0xFFFF9A2E : 0xFF18F0E0;
    }

    private static void warning(GuiGraphicsExtractor g, Minecraft mc) {
        boolean calm = ClientConfig.calm();
        long now = Util.getMillis();
        Component title = Component.translatable("hud.chromeneon.psychosis"), help = Component.translatable("hud.chromeneon.psychosis.help");
        int middle = g.guiWidth() / 2, y = g.guiHeight() / 4;
        g.pose().pushMatrix();
        g.pose().translate(middle, y);
        g.pose().scale(2);
        int half = mc.font.width(title) / 2, jump = !calm && now / 90 % 7 == 0 ? (int) (now / 90 % 5) - 2 : 0;
        if (!calm) {
            g.text(mc.font, title, -half - 1 + jump, 0, 0x9018F0E0, false);
            g.text(mc.font, title, -half + 1 - jump, 0, 0x90FF2E88, false);
        }
        g.text(mc.font, title, -half + jump, 0, RED, false);
        g.pose().popMatrix();
        g.text(mc.font, help, middle - mc.font.width(help) / 2, y + 20, 0xFFFFC0C8, true);
    }
}
