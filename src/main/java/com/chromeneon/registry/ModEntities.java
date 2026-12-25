package com.chromeneon.registry;

import com.chromeneon.ChromeNeon;
import com.chromeneon.entity.Burst;
import com.chromeneon.entity.ChairSeat;
import com.chromeneon.entity.ScanPulse;
import com.chromeneon.entity.TimeField;
import com.chromeneon.weapon.Bullet;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Every entity in the mod. Effects that live in the world are entities too, so nearby players see them. */
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ChromeNeon.MOD_ID);

    public static final RegistryObject<EntityType<ScanPulse>> SCAN_PULSE = ENTITIES.register("scan_pulse",
            () -> EntityType.Builder.<ScanPulse>of(ScanPulse::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).noSave().noSummon().noLootTable().fireImmune()
                    .clientTrackingRange(4).updateInterval(20)
                    .build(ENTITIES.key("scan_pulse")));

    public static final RegistryObject<EntityType<TimeField>> TIME_FIELD = ENTITIES.register("time_field",
            () -> EntityType.Builder.<TimeField>of(TimeField::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).noSummon().noLootTable().fireImmune()
                    .clientTrackingRange(8).updateInterval(10)
                    .build(ENTITIES.key("time_field")));

    public static final RegistryObject<EntityType<ChairSeat>> CHAIR_SEAT = ENTITIES.register("chair_seat",
            () -> EntityType.Builder.<ChairSeat>of(ChairSeat::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).noSummon().noLootTable().fireImmune().passengerAttachments(0F)
                    .clientTrackingRange(6).updateInterval(20)
                    .build(ENTITIES.key("chair_seat")));

    public static final RegistryObject<EntityType<Burst>> BURST = ENTITIES.register("burst",
            () -> EntityType.Builder.<Burst>of(Burst::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).noSummon().noLootTable().fireImmune()
                    .clientTrackingRange(6).updateInterval(20)
                    .build(ENTITIES.key("burst")));

    /** Everyone's own game works out the flight, so the server only has to say when something changes. */
    public static final RegistryObject<EntityType<Bullet>> BULLET = ENTITIES.register("bullet",
            () -> EntityType.Builder.<Bullet>of(Bullet::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).noSave().noSummon().noLootTable().fireImmune()
                    .clientTrackingRange(8).updateInterval(20)
                    .build(ENTITIES.key("bullet")));

    private ModEntities() {}
}
