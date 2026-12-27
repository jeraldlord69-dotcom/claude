package com.chromeneon.client;

import com.chromeneon.client.screen.Neon;
import com.chromeneon.client.screen.Shape;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.Perks;
import com.chromeneon.cyberware.Skills;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.phys.Vec3;

/** Your stamina while it isn't full, the end of Focus, the moment for a Bolt, who can be finished, and a line across the screen for a new level. */
public final class PerkHud {
    private static final int BANNER = 5200;
    private static float shown = 100, before;
    private static long deniedAt = -10000, roseAt = -100000, drawnAt, fullSince;
    private static int rose, drawn = -1;

    private PerkHud() {}

    public static void receive(Perks.Hands now) { Cyberware.shown.skills.perk.hands = now; }
    public static void rose(int level) {
        rose = level;
        roseAt = Util.getMillis();
    }
    static void deny() { deniedAt = Util.getMillis(); }

    static void tick() {
        var player = Minecraft.getInstance().player;
        if (player == null || !player.isUsingItem() || !(player.getUseItem().getItem() instanceof BowItem)) {
            drawn = -1;
            return;
        }
        int now = player.getUseItem().getUseDuration(player) - player.getUseItemRemainingTicks();
        if (drawn < 20 && now >= 20 && Cyberware.shown.skills.perk.boltWindow() > 0) player.level().playLocalSound(player.getX(), player.getEyeY(), player.getZ(), com.chromeneon.registry.ModSounds.IMPLANT_READY.get(), net.minecraft.sounds.SoundSource.PLAYERS, 0.35F, 1.7F, false);
        drawn = now;
    }

    static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isSpectator()) return;
        long now = Util.getMillis();
        float step = Math.min(200, now - drawnAt) / 1000F;
        drawnAt = now;
        Skills skills = Cyberware.shown.skills;
        Perks.Hands hands = skills.perk.hands;
        if (ClientConfig.HUD.get()) {
            stamina(g, hands, now, step);
            if (drawn >= 0) bolt(g, skills.perk.boltWindow());
            if (hands.finish() >= 0) finish(g, mc, hands.finish(), delta.getGameTimeDeltaPartialTick(false));
        }
        banner(g, skills, now);
    }

    /** A thin line below the crosshair. It hides when you have all of it. */
    private static void stamina(GuiGraphicsExtractor g, Perks.Hands hands, long now, float step) {
        shown = Neon.ease(shown, hands.stamina(), 14, step);
        if (shown < 99.5F || hands.focus() > 0) fullSince = now;
        boolean denied = now - deniedAt < 500;
        float show = denied ? 1 : Math.clamp(1 - (now - fullSince - 250) / 400F, 0, 1);
        if (show <= 0) return;
        float w = 46, x = g.guiWidth() / 2F - w / 2, y = g.guiHeight() / 2F + 17;
        int colour = denied ? Neon.RED : shown < 30 ? Neon.mix(Neon.RED, 0xFFFFC23A, shown / 30) : 0xFFFFD84A;
        Neon.box(g, x - 0.5F, y - 0.5F, w + 1, 2.5F, Neon.fade(0xB0060910, show));
        Neon.box(g, x, y, w * shown / 100, 1.5F, Neon.fade(colour, show));
        if (hands.focus() > 0) Neon.box(g, x + w / 2 * (1 - hands.focus()), y - 2.5F, w * hands.focus(), 1, 0xFFB98BFF);
        for (int i = 0; i < hands.stacks(); i++) Neon.box(g, x + i * 4, y + 3.5F, 3, 1, Neon.fade(Neon.CYAN, 0.9F));
    }

    /** Two marks come together while you draw a bow. When they meet, let go. */
    private static void bolt(GuiGraphicsExtractor g, int window) {
        if (window == 0) return;
        float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false), t = drawn + partial, x = g.guiWidth() / 2F, y = g.guiHeight() / 2F;
        boolean right = t >= 20 && t <= 20 + window;
        float away = 5 + 16 * Math.max(0, 1 - t / 20);
        int colour = right ? 0xFFFFF27A : t > 20 ? 0x608593AC : 0xC0FFB05A;
        for (int side = -1; side <= 1; side += 2) Neon.box(g, x + side * away - 0.5F, y - (right ? 5 : 3.5F), 1, right ? 10 : 7, colour);
        if (right) Neon.light(g, x, y, 12, 0x60FFF27A);
    }

    private static void finish(GuiGraphicsExtractor g, Minecraft mc, int id, float partial) {
        if (!(mc.level.getEntity(id) instanceof LivingEntity victim) || !victim.isAlive()) return;
        Vec3 at = mc.gameRenderer.projectPointToScreen(victim.getPosition(partial).add(0, victim.getBbHeight() * 0.72, 0));
        if (at.z > 1 || at.z < -1 || Math.abs(at.x) > 1 || Math.abs(at.y) > 1) return;
        float x = (float) (at.x + 1) / 2 * g.guiWidth(), y = (float) (1 - at.y) / 2 * g.guiHeight(), pulse = Neon.pulse(0.6F);
        Component key = CyberHud.STRIKE.getTranslatedKeyMessage(), what = Component.translatable("hud.chromeneon.finish");
        float wide = Neon.width(Neon.Type.TITLE, key) + 7, all = wide + 4 + Neon.width(Neon.Type.BODY, what), left = x - all / 2;
        Neon.fadeLeft(g, x - all / 2 - 12, y - 8, all / 2 + 12, 16, 0xB0060910);
        Neon.fadeRight(g, x, y - 8, all / 2 + 12, 16, 0xB0060910);
        Neon.frame(g, Neon.Frame.SLOT, left, y - 7, wide, 14, 0xF01A0E12, Neon.fade(Neon.RED, pulse), Neon.fade(Neon.RED, 0.4F * pulse));
        Neon.text(g, Neon.Type.TITLE, key, left + 3.5F, y - 4.5F, Neon.TEXT);
        Neon.shadowed(g, Neon.Type.BODY, what, left + wide + 4, y - 4, 0xFFFFB4BA);
    }

    private static void banner(GuiGraphicsExtractor g, Skills skills, long now) {
        long age = now - roseAt;
        if (age > BANNER || age < 0) return;
        float in = Math.clamp(age / 350F, 0, 1), out = Math.clamp((BANNER - age) / 500F, 0, 1), show = in * (2 - in) * out;
        float x = g.guiWidth() / 2F, y = g.guiHeight() * 0.2F, half = 96 * show;
        Neon.fadeLeft(g, x - half, y - 2, half, 34, Neon.fade(0xD0080B14, show));
        Neon.fadeRight(g, x, y - 2, half, 34, Neon.fade(0xD0080B14, show));
        Neon.fadeLeft(g, x - half, y - 2, half, 0.75F, Neon.fade(Neon.YELLOW, show));
        Neon.fadeRight(g, x, y - 2, half, 0.75F, Neon.fade(Neon.YELLOW, show));
        Neon.centred(g, Neon.Type.BIG, Component.translatable("hud.chromeneon.level_up", rose), x, y + 3, Neon.fade(Neon.YELLOW, show));
        Neon.centred(g, Neon.Type.SMALL, Component.translatable("hud.chromeneon.level_points", skills.traitPoints(), skills.perkPoints(), CyberHud.SKILLS.getTranslatedKeyMessage()), x, y + 20, Neon.fade(Neon.TEXT, show));
    }
}
