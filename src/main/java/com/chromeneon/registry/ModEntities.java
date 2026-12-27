package com.chromeneon.registry;

import com.chromeneon.ChromeNeon;
import com.chromeneon.entity.Burst;
import com.chromeneon.entity.ChairSeat;
import com.chromeneon.entity.ScanPulse;
import com.chromeneon.entity.TimeField;
import com.chromeneon.mob.Cyberpsycho;
import com.chromeneon.mob.Fixer;
import com.chromeneon.mob.Ganger;
import com.chromeneon.mob.SecurityDrone;
import com.chromeneon.weapon.Bullet;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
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

    public static final RegistryObject<EntityType<com.chromeneon.entity.Ashwing>> ASHWING = ENTITIES.register("ashwing",
            () -> EntityType.Builder.<com.chromeneon.entity.Ashwing>of(com.chromeneon.entity.Ashwing::new, MobCategory.MISC)
                    .sized(0.4F, 0.3F).noSave().noSummon().noLootTable().fireImmune()
                    .clientTrackingRange(8).updateInterval(100000) // her own player's computer moves her
                    .build(ENTITIES.key("ashwing")));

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

    public static final RegistryObject<EntityType<com.chromeneon.weapon.Rocket>> ROCKET = ENTITIES.register("rocket",
            () -> EntityType.Builder.<com.chromeneon.weapon.Rocket>of(com.chromeneon.weapon.Rocket::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).noSave().noSummon().noLootTable().fireImmune()
                    .clientTrackingRange(8).updateInterval(4)
                    .build(ENTITIES.key("rocket")));

    public static final RegistryObject<EntityType<com.chromeneon.weapon.Grenade>> GRENADE = ENTITIES.register("grenade",
            () -> EntityType.Builder.<com.chromeneon.weapon.Grenade>of(com.chromeneon.weapon.Grenade::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).noSave().noSummon().noLootTable().fireImmune()
                    .clientTrackingRange(8).updateInterval(2)
                    .build(ENTITIES.key("grenade")));

    public static final RegistryObject<EntityType<com.chromeneon.weapon.ThrownKnife>> THROWN_KNIFE = ENTITIES.register("thrown_knife",
            () -> EntityType.Builder.<com.chromeneon.weapon.ThrownKnife>of(com.chromeneon.weapon.ThrownKnife::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F).noSave().noSummon().noLootTable().fireImmune()
                    .clientTrackingRange(8).updateInterval(4)
                    .build(ENTITIES.key("thrown_knife")));

    /** Two seats, a little behind the middle. Its size is that of a player, so it fits wherever you do. */
    public static final RegistryObject<EntityType<com.chromeneon.entity.Bike>> BIKE = ENTITIES.register("bike",
            () -> EntityType.Builder.<com.chromeneon.entity.Bike>of(com.chromeneon.entity.Bike::new, MobCategory.MISC)
                    .sized(0.95F, 1.2F).eyeHeight(1).noLootTable().passengerAttachments(new net.minecraft.world.phys.Vec3(0, 0.98, -0.22), new net.minecraft.world.phys.Vec3(0, 1.08, -0.80))
                    .clientTrackingRange(10).updateInterval(2)
                    .build(ENTITIES.key("bike")));

    // The people of the city. How strong they are is in their own classes
    public static final RegistryObject<EntityType<Ganger>> GANGER = ENTITIES.register("ganger",
            () -> EntityType.Builder.<Ganger>of(Ganger::new, MobCategory.MONSTER).sized(0.6F, 1.95F).eyeHeight(1.7F).clientTrackingRange(8).build(ENTITIES.key("ganger")));
    public static final RegistryObject<EntityType<SecurityDrone>> SECURITY_DRONE = ENTITIES.register("security_drone",
            () -> EntityType.Builder.<SecurityDrone>of(SecurityDrone::new, MobCategory.MONSTER).sized(0.95F, 0.6F).eyeHeight(0.25F).clientTrackingRange(8).updateInterval(2).build(ENTITIES.key("security_drone")));
    public static final RegistryObject<EntityType<Cyberpsycho>> CYBERPSYCHO = ENTITIES.register("cyberpsycho",
            () -> EntityType.Builder.<Cyberpsycho>of(Cyberpsycho::new, MobCategory.MONSTER).sized(0.7F, 2.1F).eyeHeight(1.85F).fireImmune().clientTrackingRange(10).updateInterval(2).build(ENTITIES.key("cyberpsycho")));
    public static final RegistryObject<EntityType<com.chromeneon.mob.Kiln>> KILN = ENTITIES.register("kiln",
            () -> EntityType.Builder.<com.chromeneon.mob.Kiln>of(com.chromeneon.mob.Kiln::new, MobCategory.MONSTER).sized(1F, 2.7F).eyeHeight(2.3F).fireImmune().clientTrackingRange(10).updateInterval(2).build(ENTITIES.key("kiln")));
    public static final RegistryObject<EntityType<com.chromeneon.mob.Rook>> ROOK = ENTITIES.register("rook",
            () -> EntityType.Builder.<com.chromeneon.mob.Rook>of(com.chromeneon.mob.Rook::new, MobCategory.MONSTER).sized(0.8F, 2.5F).eyeHeight(2.2F).fireImmune().clientTrackingRange(10).updateInterval(2).build(ENTITIES.key("rook")));
    // The bosses of the small places
    public static final RegistryObject<EntityType<com.chromeneon.mob.Grist>> GRIST = ENTITIES.register("grist",
            () -> EntityType.Builder.<com.chromeneon.mob.Grist>of(com.chromeneon.mob.Grist::new, MobCategory.MONSTER).sized(1.1F, 2.8F).eyeHeight(2.4F).fireImmune().clientTrackingRange(10).updateInterval(2).build(ENTITIES.key("grist")));
    public static final RegistryObject<EntityType<com.chromeneon.mob.Vesper>> VESPER = ENTITIES.register("vesper",
            () -> EntityType.Builder.<com.chromeneon.mob.Vesper>of(com.chromeneon.mob.Vesper::new, MobCategory.MONSTER).sized(0.7F, 2.1F).eyeHeight(1.8F).fireImmune().clientTrackingRange(10).updateInterval(2).build(ENTITIES.key("vesper")));
    public static final RegistryObject<EntityType<com.chromeneon.mob.Kessa>> KESSA = ENTITIES.register("kessa",
            () -> EntityType.Builder.<com.chromeneon.mob.Kessa>of(com.chromeneon.mob.Kessa::new, MobCategory.MONSTER).sized(0.7F, 2.0F).eyeHeight(1.75F).fireImmune().clientTrackingRange(10).updateInterval(2).build(ENTITIES.key("kessa")));
    public static final RegistryObject<EntityType<com.chromeneon.mob.Matron>> MATRON = ENTITIES.register("matron",
            () -> EntityType.Builder.<com.chromeneon.mob.Matron>of(com.chromeneon.mob.Matron::new, MobCategory.MONSTER).sized(1.9F, 2.0F).eyeHeight(1.2F).fireImmune().clientTrackingRange(10).updateInterval(2).build(ENTITIES.key("matron")));
    public static final RegistryObject<EntityType<Fixer>> FIXER = ENTITIES.register("fixer",
            () -> EntityType.Builder.<Fixer>of(Fixer::new, MobCategory.MISC).sized(0.6F, 1.95F).eyeHeight(1.75F).clientTrackingRange(10).build(ENTITIES.key("fixer")));

    /** Tells the game how strong each of them is, and where they may appear by themselves. */
    public static void listen() {
        // The game ignores a right click with an item that is recharging, and that is exactly what you hold after calling the fixer
        net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific.BUS.addListener((net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific event) -> {
            if (!(event.getTarget() instanceof com.chromeneon.mob.Fixer fixer) || !event.getEntity().getCooldowns().isOnCooldown(event.getItemStack())) return false;
            event.setCancellationResult(fixer.interact(event.getEntity(), event.getHand(), event.getLocalPos()));
            return true;
        });
        EntityAttributeCreationEvent.BUS.addListener((EntityAttributeCreationEvent event) -> {
            event.put(GANGER.get(), Ganger.attributes().build());
            event.put(SECURITY_DRONE.get(), SecurityDrone.attributes().build());
            event.put(CYBERPSYCHO.get(), Cyberpsycho.attributes().build());
            event.put(KILN.get(), com.chromeneon.mob.Kiln.attributes().build());
            event.put(ROOK.get(), com.chromeneon.mob.Rook.attributes().build());
            event.put(GRIST.get(), com.chromeneon.mob.Grist.attributes().build());
            event.put(VESPER.get(), com.chromeneon.mob.Vesper.attributes().build());
            event.put(KESSA.get(), com.chromeneon.mob.Kessa.attributes().build());
            event.put(MATRON.get(), com.chromeneon.mob.Matron.attributes().build());
            event.put(FIXER.get(), Fixer.attributes().build());
        });
        SpawnPlacementRegisterEvent.BUS.addListener((SpawnPlacementRegisterEvent event) -> {
            event.register(GANGER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Ganger::maySpawn, SpawnPlacementRegisterEvent.Operation.REPLACE);
            event.register(SECURITY_DRONE.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Ganger::maySpawn, SpawnPlacementRegisterEvent.Operation.REPLACE);
        });
    }

    private ModEntities() {}
}
