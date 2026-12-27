package com.chromeneon.client.weapon;

import com.chromeneon.client.screen.Neon;
import com.chromeneon.client.screen.Shape;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.Gun;
import com.chromeneon.weapon.Gunner;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;

/** What you see around a gun: a crosshair that opens as your aim gets worse, marks for hits, the smart rifle's target, and rounds left at the bottom right. */
public final class GunHud {
    private static final int WHITE = 0xFFF2F8FF, WIDE = 92;
    private static long drawnAt, hitAt = -10000, firedAt = -10000, lockedAt = -10000;
    private static int hitKind;
    private static float gap = 6;
    private static LivingEntity shownTarget;
    private static float boxX, boxY, boxSize;

    private GunHud() {}

    static void fired() { firedAt = Util.getMillis(); }

    static void locked() {
        lockedAt = Util.getMillis();
        click(ModSounds.SMART_LOCK, 0.3F, 1);
    }

    /** One of your rounds hit: 0 body, 1 head, 2 it was the last one needed. */
    public static void hit(int kind) {
        long now = Util.getMillis();
        if (kind >= hitKind || now - hitAt > 60) hitKind = kind;
        if (now - hitAt > 40 || kind > 0) click(kind == 0 ? ModSounds.HIT_MARK : ModSounds.HEADSHOT, kind == 0 ? 0.35F : 0.45F, kind == 2 ? 0.8F : 1); // one sound for all pellets of a shot
        hitAt = now;
    }

    private static void click(RegistryObject<SoundEvent> sound, float volume, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound.getHolder().orElseThrow(), pitch, volume));
    }

    /** With a gun in your hand, this crosshair replaces the game's own. */
    public static boolean hasCrosshair() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && !player.isSpectator() && Gun.of(player.getMainHandItem()) != null;
    }

    public static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || player.isSpectator()) return;
        ItemStack stack = player.getMainHandItem();
        Gun gun = Gun.of(stack);
        Holding held = Holding.get(player.getId());
        if (gun == null || held == null) {
            shownTarget = null;
            return;
        }
        long now = Util.getMillis();
        float step = Math.min(200, now - drawnAt) / 1000F;
        drawnAt = now;
        if (gun == Gun.SMART_RIFLE) target(g, mc, delta.getGameTimeDeltaPartialTick(false), step, now);
        else shownTarget = null;
        if (mc.options.getCameraType().isFirstPerson()) crosshair(g, mc, player, gun, held, step, now);
        rounds(g, player, stack, gun, held, now);
    }

    // ---- Crosshair ----

    private static void crosshair(GuiGraphicsExtractor g, Minecraft mc, LocalPlayer player, Gun gun, Holding held, float step, long now) {
        float x = g.guiWidth() / 2F, y = g.guiHeight() / 2F, aim = held.aim(), busy = held.reloading() ? 0.35F : 1 - 0.7F * held.run();
        float view = mc.gameRenderer.mainCamera().getFov() * Mth.DEG_TO_RAD;
        float open = (float) (Math.tan(Trigger.spread(player, gun) * Mth.DEG_TO_RAD) / Math.tan(view / 2)) * y + 2.5F + 3 * Math.max(0, 1 - (now - firedAt) / 140F);
        gap = Neon.ease(gap, open, 16, step);
        float lines = busy * (gun == Gun.SHOTGUN ? 1 - 0.4F * aim : 1 - aim);
        int dot = Neon.fade(WHITE, 0.9F * busy), line = Neon.fade(WHITE, 0.85F * lines), shade = Neon.fade(0xFF05070C, 0.55F * lines);
        if (lines > 0.03F) {
            if (gun == Gun.SHOTGUN) { // a broken ring, as wide as the pellets spread
                for (int i = 0; i < 4; i++) arc(g, x, y, gap, i * Mth.HALF_PI + 0.42F, i * Mth.HALF_PI + Mth.HALF_PI - 0.42F, line);
            } else if (gun == Gun.SMART_RIFLE) {
                for (int i = 0; i < 4; i++) {
                    float sx = i == 0 || i == 3 ? -1 : 1, sy = i < 2 ? -1 : 1, cx = x + sx * (gap + 2), cy = y + sy * (gap + 2);
                    Neon.box(g, sx < 0 ? cx : cx - 4, cy - 0.375F, 4, 0.75F, line);
                    Neon.box(g, cx - 0.375F, sy < 0 ? cy : cy - 4, 0.75F, 4, line);
                }
            } else {
                for (int i = 0; i < 2; i++) {
                    float w = i == 0 ? 5 : 1, h = i == 0 ? 1 : 5; // sideways, then up and down
                    for (int s = -1; s <= 1; s += 2) {
                        float cx = x + (i == 0 ? s * (gap + 2.5F) : 0), cy = y + (i == 0 ? 0 : s * (gap + 2.5F));
                        Neon.box(g, cx - w / 2 - 0.5F, cy - h / 2 - 0.5F, w + 1, h + 1, shade);
                        Neon.box(g, cx - w / 2, cy - h / 2, w, h, line);
                    }
                }
            }
        }
        Neon.box(g, x - 1.1F, y - 1.1F, 2.2F, 2.2F, Neon.fade(0xFF05070C, 0.5F * busy));
        Neon.box(g, x - 0.6F, y - 0.6F, 1.2F, 1.2F, dot);
        float since = (now - hitAt) / 220F;
        if (since < 1) {
            int colour = Neon.fade(hitKind == 2 ? Neon.RED : hitKind == 1 ? Neon.YELLOW : WHITE, 1 - since * since);
            float from = 3.5F + 2 * since, to = from + (hitKind == 0 ? 3.5F : 5);
            for (int i = 0; i < 4; i++) {
                float sx = i % 2 == 0 ? 1 : -1, sy = i < 2 ? 1 : -1;
                Neon.line(g, x + sx * from, y + sy * from, x + sx * to, y + sy * to, hitKind == 0 ? 1 : 1.4F, colour);
            }
        }
    }

    private static void arc(GuiGraphicsExtractor g, float x, float y, float r, float from, float to, int colour) {
        int n = 6;
        for (int i = 0; i < n; i++) {
            float a = Mth.lerp(i / (float) n, from, to), b = Mth.lerp((i + 1) / (float) n, from, to);
            Neon.line(g, x + Mth.cos(a) * r, y + Mth.sin(a) * r, x + Mth.cos(b) * r, y + Mth.sin(b) * r, 1, colour);
        }
    }

    /** Brackets that slide onto whoever the next round will fly to. */
    private static void target(GuiGraphicsExtractor g, Minecraft mc, float partial, float step, long now) {
        LivingEntity mob = Trigger.target;
        if (mob == null || !mob.isAlive()) {
            shownTarget = null;
            return;
        }
        Vec3 feet = mob.getPosition(partial), top = mc.gameRenderer.projectPointToScreen(feet.add(0, mob.getBbHeight(), 0)), low = mc.gameRenderer.projectPointToScreen(feet);
        if (top.z > 1 || low.z > 1 || Math.abs(top.x) > 1.2 || Math.abs(low.y) > 6) return;
        float x = (float) (top.x + low.x + 2) / 4 * g.guiWidth(), y = (float) (2 - top.y - low.y) / 4 * g.guiHeight(), size = Math.clamp((float) Math.abs(top.y - low.y) / 2 * g.guiHeight() * 0.62F + 5, 9, 120);
        boolean fresh = shownTarget == null;
        shownTarget = mob;
        boxX = fresh ? g.guiWidth() / 2F : Neon.ease(boxX, x, 26, step);
        boxY = fresh ? g.guiHeight() / 2F : Neon.ease(boxY, y, 26, step);
        boxSize = fresh ? 60 : Neon.ease(boxSize, size, 20, step);
        float since = Math.min(1, (now - lockedAt) / 260F), half = boxSize * 0.8F;
        int colour = pale(since);
        for (int i = 0; i < 4; i++) {
            float cx = boxX + (i == 0 || i == 3 ? -1 : 1) * half * 0.7F, cy = boxY + (i < 2 ? -1 : 1) * half, piece = Math.clamp(half * 0.62F, 6, 18);
            Neon.turned(g, Shape.BRACKET, cx, cy, piece, piece, i * Mth.HALF_PI, colour);
        }
        Neon.shape(g, Shape.DOT, boxX - 1.5F, boxY - 1.5F, 3, 3, colour);
        String away = Math.round(mob.distanceTo(mc.player)) + " m";
        Neon.text(g, Neon.Type.SMALL, away, boxX + half * 0.7F + 6, boxY + half - 6, Neon.fade(Neon.CYAN, 0.9F));
    }

    private static int pale(float since) { return Neon.mix(0xFFFFFFFF, Neon.CYAN, since); }

    // ---- Rounds ----

    private static void rounds(GuiGraphicsExtractor g, LocalPlayer player, ItemStack stack, Gun gun, Holding held, long now) {
        int loaded = Trigger.loaded(stack), spare = Gunner.carried(player, gun), own = 0xFF000000 | Moves.of(gun).light();
        boolean low = loaded <= Math.max(1, gun.magazine / 4), infinite = player.hasInfiniteMaterials();
        float width = Math.clamp(g.guiWidth() / 2F - 91 - 14, 48, WIDE), right = com.chromeneon.config.ClientConfig.HUD.get() && com.chromeneon.config.ClientConfig.HUD_CORNER.get() == com.chromeneon.config.ClientConfig.Corner.BOTTOM_RIGHT ? 7 + width : g.guiWidth() - 7, /* the implants are there: go to the other side */ left = right - width, bottom = g.guiHeight() - 6;
        int main = loaded == 0 ? Neon.fade(Neon.RED, Neon.pulse(0.5F)) : low ? 0xFFFFA23A : Neon.TEXT;
        Neon.fadeLeft(g, left - 26, bottom - 28, width + 33, 31, 0x90060910); // keeps it readable over bright ground
        // One mark for every round
        float space = gun.magazine > 16 ? 0.75F : 1.25F, wide = (width - space * (gun.magazine - 1)) / gun.magazine, tall = 4;
        float t = held.reloading() ? Math.clamp(held.reloaded() / held.reloadTime(), 0, 1) : 0;
        for (int i = 0; i < gun.magazine; i++) {
            boolean full = i < loaded;
            Neon.box(g, left + i * (wide + space), bottom - tall, wide, tall, full ? low ? main : own : 0xC0202A3E);
        }
        if (held.reloading()) {
            Neon.box(g, left, bottom - tall - 3, width, 1, 0xC0202A3E);
            Neon.box(g, left, bottom - tall - 3, width * t, 1, Neon.CYAN);
            Neon.light(g, left + width * t, bottom - tall - 2.5F, 5, Neon.fade(Neon.CYAN, 0.7F));
        }
        Component big = Component.literal(String.valueOf(loaded)), rest = Component.literal(infinite ? "/ --" : "/ " + spare);
        float restWide = Neon.width(Neon.Type.TITLE, rest);
        float push = ClientConfig.calm() ? 0 : Math.max(0, 1 - (now - firedAt) / 90F);
        Neon.shadowed(g, Neon.Type.TITLE, rest, right - restWide, bottom - 17, spare == 0 && !infinite ? Neon.RED : 0xFF9AA8BE);
        Neon.shadowed(g, Neon.Type.HUGE, big, right - restWide - 4 - Neon.width(Neon.Type.HUGE, big), bottom - 17.5F - push, main);
        Component word = held.reloading() ? Component.translatable("hud.chromeneon.reloading") : loaded == 0 && (spare > 0 || infinite) ? Component.translatable("hud.chromeneon.reload", Component.keybind("key.chromeneon.reload")) : null;
        if (word != null) Neon.shadowed(g, Neon.Type.SMALL, word, left, bottom - 15, held.reloading() ? Neon.CYAN : main);
    }
}
