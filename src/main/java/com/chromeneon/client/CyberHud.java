package com.chromeneon.client;

import com.chromeneon.ChromeNeon;
import com.chromeneon.client.screen.Neon;
import com.chromeneon.client.screen.SettingsScreen;
import com.chromeneon.client.screen.Shape;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.cyberware.Stats;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.network.Network;
import com.chromeneon.registry.ModItems;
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
    static final KeyMapping.Category KEYS = KeyMapping.Category.register(ChromeNeon.id("implants"));
    public static final KeyMapping SCAN = new KeyMapping("key.chromeneon.scan", InputConstants.KEY_V, KEYS);
    public static final KeyMapping NIGHT = new KeyMapping("key.chromeneon.see_in_the_dark", InputConstants.KEY_J, KEYS); // was N, and a new name means your old setting doesn't bring that back
    public static final KeyMapping SANDEVISTAN = new KeyMapping("key.chromeneon.sandevistan", InputConstants.KEY_Z, KEYS);

    public static final KeyMapping BLADES = new KeyMapping("key.chromeneon.blades", InputConstants.KEY_B, KEYS);
    public static final KeyMapping SETTINGS = new KeyMapping("key.chromeneon.settings", InputConstants.KEY_K, KEYS);

    public static final KeyMapping PUMP = new KeyMapping("key.chromeneon.blood_pump", InputConstants.KEY_H, KEYS);
    public static final KeyMapping DODGE = new KeyMapping("key.chromeneon.kerenzikov", InputConstants.KEY_C, KEYS);
    public static final KeyMapping CAMO = new KeyMapping("key.chromeneon.optical_camo", InputConstants.KEY_X, KEYS);
    public static final KeyMapping RELOAD = new KeyMapping("key.chromeneon.reload", InputConstants.KEY_R, KEYS);

    public static final KeyMapping HACKS = new KeyMapping("key.chromeneon.quickhacks", InputConstants.KEY_N, KEYS);
    public static final KeyMapping PARTS = new KeyMapping("key.chromeneon.gun_parts", InputConstants.KEY_Y, KEYS);
    public static final KeyMapping SKILLS = new KeyMapping("key.chromeneon.skills", InputConstants.KEY_U, KEYS);
    public static final KeyMapping STRIKE = new KeyMapping("key.chromeneon.strike", InputConstants.KEY_G, KEYS);
    public static final KeyMapping HACK_WHEEL = new KeyMapping("key.chromeneon.hack_wheel", InputConstants.KEY_LALT, KEYS);

    private static final int SLOT = 22;
    private static final Set<KeyMapping> HELD = new HashSet<>();
    private static float shownHumanity = Stats.FULL_HUMANITY;
    private static long drawnAt, lostAt = -10000, deniedAt = -10000;
    private static ImplantType denied;

    private CyberHud() {}

    /** New numbers from the server. */
    public static void receive(CompoundTag tag) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        Cyberware fresh = new Cyberware();
        fresh.read(tag, level.registryAccess());
        fresh.skills.perk.hands = Cyberware.shown.skills.perk.hands;
        if (fresh.limit() != Cyberware.shown.limit()) shownHumanity = fresh.humanity;
        else if (fresh.humanity < Cyberware.shown.humanity - 3) lostAt = Util.getMillis();
        Cyberware.shown = fresh;
    }

    public static void receiveJobs(CompoundTag tag) {
        var level = Minecraft.getInstance().level;
        if (level != null) com.chromeneon.mob.Jobs.shown.read(tag, level.registryAccess());
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            Cyberware.shown = new Cyberware();
            com.chromeneon.mob.Jobs.shown = new com.chromeneon.mob.Jobs();
            return;
        }
        Cyberware body = Cyberware.shown;
        boolean waiting = body.slowWait > 0;
        body.tickShown();
        if (waiting && body.slowWait == 0) mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.IMPLANT_READY.getHolder().orElseThrow(), 1, 0.35F));
        if (pressed(HACKS)) {
            if (body.tier(ImplantType.CYBERDECK) == null) mc.player.sendOverlayMessage(Neon.styled(Neon.Type.TITLE, Component.translatable("hud.chromeneon.missing.cyberdeck")));
            else mc.gui.setScreen(new com.chromeneon.client.screen.QuickhackScreen());
        }
        if (pressed(PARTS)) {
            if (com.chromeneon.weapon.Gun.of(mc.player.getMainHandItem()) == null) mc.player.sendOverlayMessage(Neon.styled(Neon.Type.TITLE, Component.translatable("hud.chromeneon.no_gun")));
            else mc.gui.setScreen(new com.chromeneon.client.screen.GunScreen());
        }
        if (pressed(SKILLS)) mc.gui.setScreen(new com.chromeneon.client.screen.SkillScreen());
        if (pressed(SETTINGS)) mc.gui.setScreen(new SettingsScreen(null));
        if (pressed(SCAN)) press(mc, body, Cyberware.Action.SCAN, ImplantType.KIROSHI, body.scanWait > 0);
        if (pressed(NIGHT)) press(mc, body, Cyberware.Action.NIGHT_VISION, ImplantType.KIROSHI, !body.nightVision && body.nightCharge < 1);
        boolean deck = body.tier(ImplantType.CYBERDECK) != null;
        ImplantType system = deck ? ImplantType.CYBERDECK : body.tier(ImplantType.KILN_HEART) != null ? ImplantType.KILN_HEART : body.tier(ImplantType.BERSERK) != null ? ImplantType.BERSERK : ImplantType.SANDEVISTAN;
        if (pressed(SANDEVISTAN)) press(mc, body, deck && mc.options.keyShift.isDown() ? Cyberware.Action.NEXT_HACK : Cyberware.Action.SANDEVISTAN, system, deck ? body.psychosis : system == ImplantType.KILN_HEART ? body.waiting(system) > 0 : body.slowLeft == 0 && body.rageLeft == 0 && (body.slowWait > 0 || body.psychosis));
        if (pressed(PUMP)) press(mc, body, Cyberware.Action.PUMP, ImplantType.BLOOD_PUMP, body.waiting(ImplantType.BLOOD_PUMP) > 0 || mc.player.getHealth() >= mc.player.getMaxHealth());
        if (pressed(CAMO)) press(mc, body, Cyberware.Action.CAMO, ImplantType.OPTICAL_CAMO, body.waiting(ImplantType.OPTICAL_CAMO) > 0 && body.left(ImplantType.OPTICAL_CAMO) == 0);
        if (pressed(DODGE)) {
            boolean ready = body.tier(ImplantType.KERENZIKOV) != null && body.waiting(ImplantType.KERENZIKOV) == 0;
            boolean dash = body.skills.perk.dashes(mc.player);
            if (ready || dash) {
                Network.use(Cyberware.Action.DODGE);
                ImplantMoves.dodge(mc.player, dash);
            } else if (body.skills.has(com.chromeneon.cyberware.Perk.DASH, 2)) PerkHud.deny();
            else press(mc, body, Cyberware.Action.DODGE, ImplantType.KERENZIKOV, true);
        }
        GuestHud.tick(mc, body);
        if (pressed(STRIKE)) Network.use(Cyberware.Action.STRIKE);
        if (pressed(BLADES)) press(mc, body, Cyberware.Action.BLADES, ImplantType.MANTIS_BLADES, false);
    }

    /**
     * True once for every time the key goes down. While a key is held, the game keeps reporting new presses,
     * which would switch an implant on and off over and over.
     */
    static boolean pressed(KeyMapping key) {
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
        denied = type;
        deniedAt = Util.getMillis();
    }

    static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Cyberware body = Cyberware.shown;
        if (mc.player == null || mc.player.isSpectator() || !body.hasAny() && !body.guest.carried && body.humanity >= Stats.FULL_HUMANITY && !body.psychosis) return;
        long now = Util.getMillis();
        float step = Math.min(200, now - drawnAt) / 1000F;
        drawnAt = now;
        float beat = body.slowLeft > 0 && body.endless() && body.freeTime() == 0 ? 1 - (Util.getMillis() % 1000) / 1000F : 0; // Endless Loop costs health now
        if (ClientConfig.HUD.get()) {
            float size = ClientConfig.HUD_SIZE.get() / 100F;
            g.pose().pushMatrix();
            g.pose().scale(size, size);
            boxes(g, mc, body, g.guiWidth() / size, g.guiHeight() / size, size, step, beat);
            g.pose().popMatrix();
        }
        if (beat > 0 && !ClientConfig.calm()) edges(g, 0xFF2844, beat * beat * 0.12F);
        Tier deck = body.tier(ImplantType.CYBERDECK);
        if (deck != null) deck(g, mc, body, deck);
        float saved = body.left(ImplantType.SECOND_HEART) / 40F, healing = body.left(ImplantType.BLOOD_PUMP) / (float) Stats.PUMP_TIME;
        if (saved > 0) edges(g, 0xFF2844, saved * 0.75F);
        if (healing > 0) edges(g, 0xFF5A7A, Math.min(1, healing * 3) * Math.min(1, (1 - healing) * 6) * 0.22F);
        if (body.guest.carried) GuestHud.edges(g, body.guest);
        if (body.psychosis) warning(g);
    }

    /** The implants and Humanity, in the corner you chose. Everything here is drawn at the size you chose, so wide and high are how much fits on the screen at that size. */
    private static void boxes(GuiGraphicsExtractor g, Minecraft mc, Cyberware body, float wide, float high, float size, float step, float beat) {
        ClientConfig.Corner corner = ClientConfig.HUD_CORNER.get();
        float middle = wide / 2, hotbar = corner.top() ? 24 : (91 + 29 + 4) / size; // never run into the hotbar, or the item in your other hand
        float width = Math.clamp(middle - hotbar - 7, 40, 104), edge = 7 / size;
        float left = corner.right() ? wide - edge - width : edge, top = 6 / size;
        if (corner == ClientConfig.Corner.TOP_RIGHT) { // the game shows potion effects there
            boolean good = false, bad = false;
            for (var effect : mc.player.getActiveEffects()) if (effect.showIcon()) { if (effect.getEffect().value().isBeneficial()) good = true; else bad = true; }
            top += (bad ? 52 : good ? 26 : 0) / size;
        }
        humanity(g, body, left, corner.top() ? top + 1 : high - 15 / size, width, step);
        rowUp = corner.top() ? -1 : 1;
        across = corner.right() ? -1 : 1;
        boxLeft = boxX = corner.right() ? wide - edge - SLOT : edge;
        boxY = corner.top() ? top + 19 : high - 6 / size - 16 - SLOT;
        boxRight = Math.max(3 * (SLOT + 4), middle - (corner.top() ? 40 : 97 / size) - edge);
        Tier deck = body.tier(ImplantType.CYBERDECK);
        Tier eyes = body.tier(ImplantType.KIROSHI), nerves = body.tier(ImplantType.SANDEVISTAN);
        if (eyes != null) {
            float full = Stats.nightVision(eyes);
            float wait = body.scanWait / (float) body.scanRest();
            float x = boxX, y = boxY;
            box(g, ImplantType.KIROSHI, eyes, wait, 0, body.scanWait, SCAN);
            if (body.nightVision || !Float.isInfinite(full) && body.nightCharge < full) { // the night vision battery
                float charge = Float.isInfinite(full) ? 1 : body.nightCharge / full;
                Neon.box(g, x, y - 3.5F, SLOT, 1.5F, 0xB00A0E18);
                Neon.box(g, x, y - 3.5F, Math.max(1, SLOT * charge), 1.5F, body.nightVision ? charge < 0.2F ? Neon.RED : 0xFF7CFF8A : 0xFF3F8450);
            }
        }
        if (nerves != null) {
            float wait = body.slowWaitFull == 0 ? 0 : body.slowWait / (float) body.slowWaitFull, running = body.slowLeft / (float) body.slowTime();
            float x = boxX, y = boxY;
            boolean loop = running > 0 && body.endless(), endless = loop && body.freeTime() == 0; // past its normal time, where it costs health
            if (loop) running = Math.max(0.001F, body.freeTime() / (float) body.slowTime());
            box(g, ImplantType.SANDEVISTAN, nerves, wait, running, endless ? 0 : loop ? body.freeTime() : running > 0 ? body.slowLeft : body.slowWait, SANDEVISTAN);
            if (endless) Neon.box(g, x + 4, y + SLOT - 2.5F, SLOT - 6, 1.25F, Neon.mix(0xFF5A2030, Neon.RED, beat)); // no number to count down, so a red pulse for every second it costs you
        }
        Tier rage = body.tier(ImplantType.BERSERK);
        if (rage != null) box(g, ImplantType.BERSERK, rage, body.slowWaitFull == 0 ? 0 : body.slowWait / (float) body.slowWaitFull, body.rageLeft / (float) body.rageTime(), body.rageLeft > 0 ? body.rageLeft : body.slowWait, SANDEVISTAN);
        Tier fists = body.tier(ImplantType.GORILLA_ARMS), blades = body.tier(ImplantType.MANTIS_BLADES);
        if (fists != null) box(g, ImplantType.GORILLA_ARMS, fists, 0, 0, 0, null);
        if (blades != null) box(g, ImplantType.MANTIS_BLADES, blades, body.leapWait / (float) body.leapRest(), body.bladesOut ? 1 : 0, body.leapWait, BLADES);
        Tier wire = body.tier(ImplantType.MONOWIRE), dodge = body.tier(ImplantType.KERENZIKOV), camo = body.tier(ImplantType.OPTICAL_CAMO), pump = body.tier(ImplantType.BLOOD_PUMP), heart = body.tier(ImplantType.SECOND_HEART);
        if (wire != null) box(g, ImplantType.MONOWIRE, wire, 0, 0, 0, null);
        if (dodge != null) timed(g, body, ImplantType.KERENZIKOV, dodge, 0, DODGE);
        if (camo != null) timed(g, body, ImplantType.OPTICAL_CAMO, camo, body.left(ImplantType.OPTICAL_CAMO) / (float) body.camoTime(), CAMO);
        if (pump != null) timed(g, body, ImplantType.BLOOD_PUMP, pump, body.left(ImplantType.BLOOD_PUMP) / (float) Stats.PUMP_TIME, PUMP);
        if (heart != null) timed(g, body, ImplantType.SECOND_HEART, heart, 0, null);
        Tier launcher = body.tier(ImplantType.PROJECTILE_LAUNCHER), kiln = body.tier(ImplantType.KILN_HEART);
        if (kiln != null) timed(g, body, ImplantType.KILN_HEART, kiln, 0, SANDEVISTAN);
        if (body.tier(ImplantType.KILN_FISTS) != null) box(g, ImplantType.KILN_FISTS, Tier.NETHERITE, 0, 0, 0, null);
        if (body.tier(ImplantType.ROOK_ARMS) != null) timed(g, body, ImplantType.ROOK_ARMS, Tier.NETHERITE, 0, null);
        if (launcher != null) timed(g, body, ImplantType.PROJECTILE_LAUNCHER, launcher, 0, null);
        for (ImplantType quiet : new ImplantType[] {ImplantType.BIOMONITOR, ImplantType.REFLEX_TUNER, ImplantType.SELF_ICE, ImplantType.NANO_PLATING}) if (body.tier(quiet) != null && body.waiting(quiet) > 0) timed(g, body, quiet, body.tier(quiet), 0, null); // only while they rest
        if (deck != null) box(g, ImplantType.CYBERDECK, deck, 0, 0, 0, SANDEVISTAN);
        if (body.guest.carried) {
            var power = body.guest.chosen();
            boolean knows = body.guest.knows(power);
            int going = body.guest.left(power), rest = body.guest.rest(power);
            box(g, null, AMBER, knows ? rest / (float) (power.rest + power.time) : 1, power.time == 0 ? 0 : going / (float) power.time, knows ? going > 0 ? going : rest : 0, GuestHud.CALL,
                    (x, y) -> Neon.shape(g, GuestHud.sign(power), x + 3, y + 1.5F, SLOT - 6, SLOT - 6, GuestHud.AMBER));
        }
    }

    /** Turning the wheel with the key for it held down goes through your quickhacks. Says whether it used the turn. */
    static boolean wheel(double turn) {
        Minecraft mc = Minecraft.getInstance();
        int most = Cyberware.shown.hacks().size();
        if (turn == 0 || most == 0 || mc.player == null || mc.gui.screen() != null || !HACK_WHEEL.isDown()) return false;
        Cyberware.shown.hack = Math.floorMod(Math.floorMod(Cyberware.shown.hack, most) - (int) Math.signum(turn), most);
        Network.deck(Network.PICK, Cyberware.shown.hack, 0);
        mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.HACK_PICK.getHolder().orElseThrow(), 1, 0.3F));
        return true;
    }

    private static int lastHack;
    private static long hackChanged = -10000;

    /** All slotted quickhacks beside the crosshair, while you hold the key or just after you changed. */
    private static void list(GuiGraphicsExtractor g, Cyberware body) {
        var hacks = body.hacks();
        int now = Math.floorMod(body.hack, hacks.size());
        if (now != lastHack) {
            lastHack = now;
            hackChanged = Util.getMillis();
        }
        float show = HACK_WHEEL.isDown() ? 1 : Math.clamp((1400 - (Util.getMillis() - hackChanged)) / 300F, 0, 1);
        if (show <= 0) return;
        float x = g.guiWidth() / 2F + 78, y = g.guiHeight() / 2F - hacks.size() * 7.5F;
        for (int i = 0; i < hacks.size(); i++, y += 15) {
            var hack = hacks.get(i);
            boolean on = i == now, enough = body.ram >= hack.ram;
            int colour = 0xFF000000 | hack.group.colour;
            float in = on ? 5 : 0;
            Neon.fadeRight(g, x + in - 3, y, 112, 13, Neon.fade(on ? Neon.mix(0xFF0B0F19, colour, 0.35F) : 0xFF0B0F19, show));
            if (on) Neon.box(g, x + in - 3, y, 1.25F, 13, Neon.fade(colour, show));
            Neon.shape(g, HackMarks.sign(hack), x + in + 1, y + 1, 11, 11, Neon.fade(colour, show * (enough ? 1 : 0.45F)));
            Neon.shadowed(g, on ? Neon.Type.BODY : Neon.Type.SMALL, hack.title(), x + in + 15, y + (on ? 2.5F : 3.5F), Neon.fade(on ? Neon.TEXT : Neon.DIM, show));
            Component price = Component.literal(String.valueOf(hack.ram));
            Neon.shadowed(g, Neon.Type.SMALL, price, x + 104 - Neon.width(Neon.Type.SMALL, price), y + 3.5F, Neon.fade(enough ? Neon.CYAN : Neon.RED, show));
        }
    }

    /** The hack it is set to, its RAM as a row of small lights, and brackets around whoever it would hit. */
    private static void deck(GuiGraphicsExtractor g, Minecraft mc, Cyberware body, Tier deck) {
        if (!mc.options.getCameraType().isFirstPerson()) return;
        com.chromeneon.cyberware.Hack hack = body.chosen();
        if (hack == null) return; // an empty deck
        list(g, body);
        float over = HackMarks.mine(com.chromeneon.cyberware.Hack.OVERCLOCK, 0);
        var target = hack.alone() ? null : com.chromeneon.cyberware.Deck.target(mc.player, deck);
        int ram = HackMarks.price(body, hack, target);
        boolean enough = body.ram >= ram || over > 0;
        int most = body.ramLimit();
        float w = most * 4 - 1, x = g.guiWidth() / 2F - w / 2, y = g.guiHeight() / 2F + 24;
        float title = Neon.width(Neon.Type.SMALL, hack.title()) + 11, start = g.guiWidth() / 2F - title / 2, shade = Math.max(w, title) / 2 + 14;
        for (int side = 0; side < 2; side++) { // dark behind it, so it can be read over anything
            if (side == 0) Neon.fadeLeft(g, g.guiWidth() / 2F - shade, y - 3, shade, 18, 0xB0060910);
            else Neon.fadeRight(g, g.guiWidth() / 2F, y - 3, shade, 18, 0xB0060910);
        }
        for (int i = 0; i < most; i++) Neon.box(g, x + i * 4, y, 3, 2, i < (int) body.ram ? i < ram ? Neon.CYAN : 0xFF1F8F8A : over > 0 && i < ram ? Neon.RED : 0x90101826);
        if (over > 0) Neon.box(g, x, y - 2.5F, w * over, 1, 0xFFC86BFF); // Overclock runs out
        Neon.shape(g, HackMarks.sign(hack), start, y + 4, 9, 9, enough ? 0xFF000000 | hack.group.colour : Neon.RED);
        Neon.shadowed(g, Neon.Type.SMALL, hack.title(), start + 11, y + 5, enough ? Neon.TEXT : Neon.RED);
        if (target == null) return;
        Component name = target.getDisplayName();
        float wide = Neon.width(Neon.Type.SMALL, name);
        int colour = enough ? Neon.CYAN : Neon.RED;
        for (int side = -1; side <= 1; side += 2) {
            Neon.box(g, g.guiWidth() / 2F + side * 14 - 0.5F, g.guiHeight() / 2F - 8, 1, 16, colour);
            Neon.box(g, g.guiWidth() / 2F + side * 14 - (side > 0 ? 3.5F : 0), g.guiHeight() / 2F - 8, 4, 1, colour);
            Neon.box(g, g.guiWidth() / 2F + side * 14 - (side > 0 ? 3.5F : 0), g.guiHeight() / 2F + 7, 4, 1, colour);
        }
        Neon.fadeLeft(g, g.guiWidth() / 2F - wide / 2 - 10, g.guiHeight() / 2F - 22, wide / 2 + 10, 11, 0xA0060910);
        Neon.fadeRight(g, g.guiWidth() / 2F, g.guiHeight() / 2F - 22, wide / 2 + 10, 11, 0xA0060910);
        Neon.shadowed(g, Neon.Type.SMALL, name, g.guiWidth() / 2F - wide / 2, g.guiHeight() / 2F - 20, colour);
    }

    private static float boxX, boxY, boxLeft, boxRight; // where the next box goes, where a row starts, and how long a row may get
    private static int across, rowUp; // from a right corner the boxes go to the left, and from a top corner new rows go down

    /** A coloured glow from the top and bottom of the screen. */
    static void edges(GuiGraphicsExtractor g, int colour, float alpha) {
        if (!ClientConfig.SCREEN_EFFECTS.get()) return;
        int strong = Math.clamp((int) (alpha * (ClientConfig.calm() ? 0.5F : 1) * 255), 0, 255) << 24 | colour, w = g.guiWidth(), h = g.guiHeight();
        g.fillGradient(0, 0, w, h / 3, strong, colour);
        g.fillGradient(0, h - h / 3, w, h, colour, strong);
    }

    /** An implant that rests for a set time after it was used. */
    private static void timed(GuiGraphicsExtractor g, Cyberware body, ImplantType type, Tier tier, float running, KeyMapping key) {
        int wait = body.waiting(type);
        box(g, type, tier, Math.min(1, wait / (float) body.fullRest(type, tier)), running, running > 0 ? body.left(type) : wait, key);
    }

    /** One implant: its picture, a bar under it that fills as it gets ready, seconds left, and its key. They line up beside each other, and start a new row before they reach the hotbar. */
    private static void box(GuiGraphicsExtractor g, ImplantType type, Tier tier, float wait, float running, int ticks, KeyMapping key) {
        ItemStack stack = new ItemStack(ModItems.IMPLANTS.get(type).get(tier.ordinal()).get());
        box(g, type, tier.colour, wait, running, ticks, key, (x, y) -> {
            g.pose().pushMatrix();
            g.pose().translate(x + SLOT / 2F, y + SLOT / 2F - 0.5F);
            g.item(stack, -8, -8);
            g.pose().popMatrix();
        });
    }

    private static final int AMBER = 0xFFC468;
    private interface Picture { void at(float x, float y); }
    private static void box(GuiGraphicsExtractor g, ImplantType type, int tint, float wait, float running, int ticks, KeyMapping key, Picture picture) {
        if (Math.abs(boxX - boxLeft) + SLOT > boxRight) {
            boxX = boxLeft;
            boxY -= rowUp * (SLOT + 6);
        }
        float x = boxX, y = boxY;
        boxX += across * (SLOT + 4);
        boolean no = type != null && denied == type && Util.getMillis() - deniedAt < 350, waiting = wait > 0 && running <= 0;
        if (no && !ClientConfig.calm()) x += Mth.sin((Util.getMillis() - deniedAt) * 0.06F) * 2;
        int own = 0xFF000000 | tint, edge = no ? Neon.RED : running > 0 ? 0xFFE8FFFD : waiting ? 0xFF3A4660 : Neon.fade(own, 0.85F);
        Neon.frame(g, Neon.Frame.CHIP, x, y, SLOT, SLOT, 0xD80B0F19, edge, no ? 0x90FF4D5E : running > 0 ? Neon.fade(0xB02EE6DA, Neon.pulse(0.6F)) : waiting ? 0 : Neon.fade(own, 0.22F));
        picture.at(x, y);
        g.nextStratum();
        if (waiting) Neon.box(g, x + 1, y + 1, SLOT - 2, SLOT - 2, 0xA80B0F19);
        if (running > 0 || waiting) {
            float full = running > 0 ? running : 1 - wait;
            Neon.box(g, x + 4, y + SLOT - 2.5F, SLOT - 6, 1.25F, 0xFF1C2639);
            Neon.box(g, x + 4, y + SLOT - 2.5F, (SLOT - 6) * full, 1.25F, running > 0 ? Neon.CYAN : own);
        }
        if (ticks > 0) {
            Component time = Component.literal(ticks > 1980 ? (ticks + 1199) / 1200 + "m" : String.valueOf((ticks + 19) / 20));
            Neon.shadowed(g, Neon.Type.TITLE, time, x + SLOT / 2F - Neon.width(Neon.Type.TITLE, time) / 2F, y + 7, running > 0 ? 0xFFB8FFF8 : Neon.TEXT);
        } else if (key != null && ClientConfig.HUD_KEYS.get()) {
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
