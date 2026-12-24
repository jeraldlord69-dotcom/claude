package com.chromeneon.registry;

import com.chromeneon.ChromeNeon;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Every custom sound. The matching .ogg files are listed in assets/chromeneon/sounds.json. */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ChromeNeon.MOD_ID);

    public static final RegistryObject<SoundEvent> DATASHARD_SCAN = sound("item.datashard.scan");
    public static final RegistryObject<SoundEvent> DATASHARD_LOCK = sound("item.datashard.lock");
    public static final RegistryObject<SoundEvent> DATASHARD_CLEAR = sound("item.datashard.clear");

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ChromeNeon.id(name)));
    }

    private ModSounds() {}
}
