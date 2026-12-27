package com.chromeneon.client;

import com.chromeneon.client.screen.Neon;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.entity.Bike;
import com.chromeneon.registry.ModSounds;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** What only your own game does for bikes: the speed and battery above the hotbar, the hum of the motor, and light behind the wheels. */
public final class BikeHud {
    private static float shown;

    private BikeHud() {}

    static void start(Bike bike) { Minecraft.getInstance().getSoundManager().play(new Hum(bike)); }

    /** For every bike nearby, every tick. */
    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        shown = mc.player.getVehicle() instanceof Bike mine ? shown + (mine.pace() * 72 - shown) * 0.3F : 0;
        if (ClientConfig.EFFECTS.get() == ClientConfig.Effects.MINIMAL) return;
        for (Bike bike : mc.level.getEntitiesOfClass(Bike.class, mc.player.getBoundingBox().inflate(40))) {
            float pace = bike.pace();
            if (pace < 0.3F || !bike.boosting() && mc.level.getRandom().nextInt(3) != 0) continue;
            Vec3 back = bike.position().subtract(Vec3.directionFromRotation(0, bike.getYRot()).scale(1.15));
            for (int i = 0; i < (bike.boosting() ? 3 : 1); i++) mc.level.addParticle(new DustParticleOptions(Bike.LIGHT[bike.paint()], bike.boosting() ? 1.2F : 0.8F), back.x + (mc.level.getRandom().nextFloat() - 0.5) * 0.3, back.y + 0.12 + mc.level.getRandom().nextFloat() * 0.3, back.z + (mc.level.getRandom().nextFloat() - 0.5) * 0.3, 0, 0, 0);
        }
    }

    static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.player.getVehicle() instanceof Bike bike)) return;
        float middle = g.guiWidth() / 2F, y = g.guiHeight() - 98, full = bike.charge() / (float) Bike.FULL;
        int light = 0xFF000000 | Bike.LIGHT[bike.paint()], colour = full <= 0 ? Neon.fade(Neon.RED, Neon.pulse(0.6F)) : full <= 0.1F ? 0xFFFFA23A : light;
        Neon.fadeLeft(g, middle - 62, y - 3, 62, 25, 0x90060910);
        Neon.fadeRight(g, middle, y - 3, 62, 25, 0x90060910);
        Component number = Component.literal(String.valueOf(Math.round(shown))), unit = Component.translatable("hud.chromeneon.bike.speed"), left = Component.literal(Math.round(full * 100) + "%");
        float wide = Neon.width(Neon.Type.TITLE, number);
        Neon.shadowed(g, Neon.Type.TITLE, number, middle - wide - 2, y, bike.boosting() ? light : Neon.TEXT);
        Neon.shadowed(g, Neon.Type.SMALL, unit, middle + 2, y + 1.5F, Neon.DIM);
        Neon.box(g, middle - 36, y + 13, 72, 2.5F, 0xE0141C2C);
        Neon.box(g, middle - 36, y + 13, 72 * full, 2.5F, colour);
        for (int i = 1; i < 10; i++) Neon.box(g, middle - 36 + i * 7.2F, y + 13, 0.5F, 2.5F, 0xFF0B0F19);
        Neon.shadowed(g, Neon.Type.SMALL, left, middle + 40, y + 11, colour);
    }

    /** The motor: silent when nobody is on it, and higher the faster it goes. */
    private static final class Hum extends AbstractTickableSoundInstance {
        private final Bike bike;

        Hum(Bike bike) {
            super(ModSounds.BIKE_HUM.get(), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
            this.bike = bike;
            looping = true;
            volume = 0;
            follow();
        }

        private void follow() {
            x = bike.getX();
            y = bike.getY();
            z = bike.getZ();
        }

        @Override public boolean canStartSilent() { return true; }

        @Override
        public void tick() {
            if (bike.isRemoved()) {
                stop();
                return;
            }
            follow();
            float pace = bike.pace(), want = bike.isVehicle() && bike.charge() > 0 ? 0.16F + Math.min(0.5F, pace * 0.6F) : 0;
            volume += (want - volume) * 0.15F;
            float tone = 0.62F + pace * 0.95F + (bike.boosting() ? 0.18F : 0);
            pitch += (tone - pitch) * 0.2F;
        }
    }
}
