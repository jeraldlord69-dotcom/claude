package com.chromeneon.client.weapon;

import com.chromeneon.cyberware.TimeSlow;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.Build;
import com.chromeneon.weapon.Gun;
import com.chromeneon.weapon.GunItem;
import com.chromeneon.weapon.Gunner;
import com.chromeneon.weapon.KatanaItem;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/** What every player nearby is doing with their weapon, so it can be drawn and heard. For you it changes at once, for others when the server says so. */
public final class Holding {
    private static final Map<Integer, Holding> PLAYERS = new HashMap<>();
    private static final float NEVER = 1000;

    /** Clocks in ticks: since the last shot, through a reload, through a cut, since a deflected hit, since the weapon was taken out. Then how far aiming, running and guarding are, from 0 to 1. */
    private static final int FIRED = 0, RELOAD = 1, CUT = 2, STRUCK = 3, OUT = 4, AIM = 5, RUN = 6, GUARD = 7, BASH = 8;
    private final float[] now = {NEVER, -1, NEVER, NEVER, 0, 0, 0, 0, NEVER}, before = now.clone();
    private float swingBefore = 1, reloadBefore = -1;
    private int cuts;
    private Item item;
    Gun gun;
    Build build; // the gun and what is fitted to it
    boolean katana, aiming, empty; // empty: the reload started without a single round left
    int missing, kind, shots;
    private float quick = 1; // how much faster than usual this reload goes
    float left; // what was left of the last kick when the next one came

    private float at(int i) { return Mth.lerp(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false), before[i], now[i]); }
    float fired() { return at(FIRED); }
    float reloaded() { return at(RELOAD); }
    float cut() { return at(CUT); }
    float struck() { return at(STRUCK); }
    /** How far a strike with the gun is out, from 0 to 1. */
    float bash() { float t = at(BASH) / 8; return t >= 1 ? 0 : t < 0.3F ? Moves.smooth(t / 0.3F) : 1 - Moves.smooth((t - 0.3F) / 0.7F); }
    float out() { return at(OUT); }
    float aim() { return Moves.smooth(at(AIM)); }
    float run() { return Moves.smooth(at(RUN)); }
    float guard() { return Moves.smooth(at(GUARD)); }
    boolean reloading() { return now[RELOAD] >= 0; }
    float sinceShot() { return now[FIRED]; }
    float reloadTime() { return build == null ? 1 : build.reloadTime(missing); }

    static Holding get(int player) { return PLAYERS.get(player); }
    static Holding of(Player player) { return PLAYERS.computeIfAbsent(player.getId(), id -> new Holding()); }

    public static void tickAll() {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            PLAYERS.clear();
            return;
        }
        for (Player player : level.players()) of(player).tick(player);
        Casings.tick();
        PLAYERS.keySet().removeIf(id -> level.getEntity(id) == null);
    }

    private void tick(Player player) {
        System.arraycopy(now, 0, before, 0, now.length);
        float time = TimeSlow.speed(player);
        Item held = player.getMainHandItem().getItem();
        if (held != item) {
            item = held;
            gun = held instanceof GunItem weapon ? weapon.gun : null;
            boolean drawn = held instanceof KatanaItem;
            if (drawn && !katana) sound(player, ModSounds.KATANA_DRAW.get(), 0.5F, 1);
            katana = drawn;
            aiming = false;
            start(FIRED, NEVER);
            start(RELOAD, -1);
            start(CUT, NEVER);
            start(OUT, 0);
            left = 0;
        }
        if (gun != null) build = Build.of(player.getMainHandItem());
        if (gun == null && !katana) return;
        for (int i : new int[] {FIRED, CUT, STRUCK, OUT, BASH}) now[i] = Math.min(NEVER, now[i] + time);
        boolean fast = player.isSprinting() && player.position().subtract(player.xo, player.yo, player.zo).horizontalDistance() > 0.1 * time && !player.isSwimming();
        ease(AIM, aiming && !reloading() || aiming && gun == Gun.SHOTGUN && now[RELOAD] < 1, 0.24F * time);
        ease(RUN, fast && !aiming && !reloading() && now[FIRED] > 8 && !Moves.cutting(now[CUT]), 0.16F * time);
        ease(GUARD, katana && KatanaItem.guarding(player), 0.34F * time);
        if (gun != null) gunTick(player, time);
        else swingTick(player, time);
    }

    private void ease(int i, boolean on, float step) { now[i] = Math.clamp(now[i] + (on ? step : -step), 0, 1); }

    private void start(int i, float value) { now[i] = before[i] = value; }

    private void gunTick(Player player, float time) {
        if (gun == Gun.SHOTGUN && passed(FIRED, Moves.PUMP_FROM) && now[RELOAD] < 0) {
            sound(player, ModSounds.PUMP.get(), 0.7F, 1);
            if (player == Minecraft.getInstance().player) Casings.eject(this);
        }
        if (gun == Gun.SNIPER && now[RELOAD] < 0) {
            if (passed(FIRED, Moves.BOLT_FROM)) sound(player, ModSounds.BOLT.get(), 0.75F, 1);
            if (passed(FIRED, 14) && player == Minecraft.getInstance().player) Casings.eject(this);
        }
        if (now[RELOAD] < 0) return;
        reloadBefore = now[RELOAD];
        now[RELOAD] += time * quick;
        float all = reloadTime();
        if (gun == Gun.SHOTGUN) {
            for (int i = 0; i < missing; i++) if (reaches(Gun.SHELL_START + Gun.SHELL_EACH * (i + 0.55F))) sound(player, ModSounds.SHELL_IN.get(), 0.7F, 0.95F + 0.04F * i);
            if (reaches(all - Gun.SHELL_END)) sound(player, ModSounds.PUMP.get(), 0.7F, 1);
        } else if (gun == Gun.REVOLVER) {
            if (reaches(all * 0.09F)) sound(player, ModSounds.CYLINDER.get(), 0.7F, 1.1F);
            if (reaches(all * 0.60F)) sound(player, ModSounds.SHELL_IN.get(), 0.8F, 0.85F);
            if (reaches(all * 0.76F)) sound(player, ModSounds.CYLINDER.get(), 0.8F, 0.85F);
        } else {
            boolean small = gun == Gun.PISTOL;
            if (reaches(all * 0.13F)) sound(player, ModSounds.MAG_OUT.get(), 0.7F, small ? 1.1F : 0.92F);
            if (reaches(all * 0.62F)) sound(player, ModSounds.MAG_IN.get(), 0.8F, small ? 1.1F : 0.9F);
            if (reaches(all * 0.79F)) sound(player, gun == Gun.SNIPER ? ModSounds.BOLT.get() : ModSounds.RACK.get(), 0.75F, small ? 1.1F : 0.92F);
        }
        if (now[RELOAD] >= all) {
            now[RELOAD] = -1;
            before[RELOAD] = -1;
        }
    }

    private boolean reaches(float moment) { return reloadBefore < moment && now[RELOAD] >= moment; }
    private boolean passed(int clock, float moment) { return before[clock] < moment && now[clock] >= moment; }

    /** Notices the game's own swing, and turns it into one of four cuts. */
    private void swingTick(Player player, float time) {
        var swing = player.getCurrentSwing();
        float progress = swing == null ? 1 : player.getSwingAnimation(1);
        if (swing != null && progress >= 1 && swingBefore + 1.05F / Math.max(1, swing.durationTicks()) < 1) progress = 0;
        if (swing != null && progress < swingBefore - 0.001F) {
            kind = cuts++ % 4;
            before[CUT] = 0;
            now[CUT] = time;
            sound(player, ModSounds.KATANA_SWING.get(), 0.55F, (kind == Moves.SPLIT ? 0.88F : 0.98F) + 0.06F * player.getRandom().nextFloat());
        }
        swingBefore = progress;
    }

    /** A shot, right now: sound, flash and kick. */
    void fire(Player player) {
        left = now[FIRED] >= NEVER ? 0 : Moves.recoil(now[FIRED], left);
        before[FIRED] = 0;
        now[FIRED] = 0;
        shots++;
        SoundEvent sound = switch (gun) {
            case PISTOL -> ModSounds.PISTOL_FIRE.get();
            case SHOTGUN -> ModSounds.SHOTGUN_FIRE.get();
            case SMART_RIFLE -> ModSounds.SMART_FIRE.get();
            case SMG -> ModSounds.SMG_SHOT.get();
            case REVOLVER -> ModSounds.REVOLVER_FIRE.get();
            case SNIPER -> ModSounds.SNIPER_FIRE.get();
        };
        if (build != null && build.silent()) sound(player, ModSounds.SILENCED_FIRE.get(), 0.6F, (gun == Gun.SNIPER ? 0.8F : 1) + 0.06F * player.getRandom().nextFloat());
        else sound(player, sound, gun == Gun.SMART_RIFLE ? 1.6F : gun == Gun.SMG ? 2 : gun == Gun.SNIPER ? 5 : 2.6F, 0.96F + 0.08F * player.getRandom().nextFloat()); // loud sounds carry further
    }

    void stopReload() { start(RELOAD, -1); }

    static void sound(Player player, SoundEvent sound, float volume, float pitch) {
        player.level().playLocalSound(player.getX(), player.getEyeY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch, false);
    }

    /** News from the server. */
    public static void receive(int id, Gunner.Act act, int count) {
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(id) instanceof Player player)) return;
        Holding who = of(player);
        if (act == Gunner.Act.DEFLECT) {
            who.start(STRUCK, 0);
            return;
        }
        if (!(player.getMainHandItem().getItem() instanceof GunItem weapon)) return;
        if (who.gun != weapon.gun) who.tick(player); // the shot came before we noticed the gun
        switch (act) {
            case FIRE -> who.fire(player);
            case DRY -> sound(player, ModSounds.DRY_FIRE.get(), 0.6F, 1);
            case RELOAD -> {
                who.missing = count & 255;
                who.quick = Math.max(0.5F, (count >> 8) / 100F);
                who.empty = GunItem.loaded(player.getMainHandItem()) == 0;
                who.start(RELOAD, 0);
            }
            case STOP -> who.stopReload();
            case BASH -> who.start(BASH, 0);
            case AIM -> who.aiming = true;
            case LOWER -> who.aiming = false;
            default -> {}
        }
    }
}
