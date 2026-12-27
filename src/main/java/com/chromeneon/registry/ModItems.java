package com.chromeneon.registry;

import com.chromeneon.ChromeNeon;
import com.chromeneon.cyberware.Augment;
import com.chromeneon.cyberware.Hack;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.item.AttachmentItem;
import com.chromeneon.item.AugmentItem;
import com.chromeneon.item.ContractItem;
import com.chromeneon.item.DatashardItem;
import com.chromeneon.item.PhoneItem;
import com.chromeneon.item.QuickhackItem;
import com.chromeneon.item.ImplantItem;
import com.chromeneon.item.MachineItem;
import com.chromeneon.item.NeuroblockerItem;
import com.chromeneon.weapon.Attachment;
import com.chromeneon.weapon.Gun;
import com.chromeneon.weapon.GunItem;
import com.chromeneon.weapon.KatanaItem;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Every item in the mod is listed here. */
public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ChromeNeon.MOD_ID);
    private static final Identifier STYLE = ChromeNeon.id("neon");

    public static final RegistryObject<Item> DATASHARD = ITEMS.register("datashard",
            () -> new DatashardItem(properties("datashard")
                    .stacksTo(16)
                    .rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> TECH_BENCH = machine("tech_bench", ModBlocks.TECH_BENCH);
    public static final RegistryObject<Item> RIPPERDOC_CHAIR = machine("ripperdoc_chair", ModBlocks.RIPPERDOC_CHAIR);

    public static final RegistryObject<Item> NEUROBLOCKER = ITEMS.register("neuroblocker",
            () -> new NeuroblockerItem(properties("neuroblocker").stacksTo(16)));

    public static final RegistryObject<Item> PISTOL = gun(Gun.PISTOL), SHOTGUN = gun(Gun.SHOTGUN), SMART_RIFLE = gun(Gun.SMART_RIFLE), SMG = gun(Gun.SMG), REVOLVER = gun(Gun.REVOLVER), SNIPER = gun(Gun.SNIPER);
    public static final RegistryObject<Item> KATANA = ITEMS.register("katana", () -> new KatanaItem("katana", KatanaItem.DAMAGE, KatanaItem.SPEED, KatanaItem.GUARD, properties("katana").rarity(Rarity.RARE)));
    /** Kessa Vale's own. */
    public static final RegistryObject<Item> STILL_BLADE = ITEMS.register("still_blade", () -> new KatanaItem("still_blade", 9, 2, 0.35F, properties("still_blade").rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> THROWING_KNIFE = ITEMS.register("throwing_knife", () -> new com.chromeneon.item.KnifeItem("throwing_knife", properties("throwing_knife")));
    public static final RegistryObject<Item> PISTOL_ROUNDS = item("pistol_rounds", new Item.Properties());
    public static final RegistryObject<Item> SHOTGUN_SHELLS = item("shotgun_shells", new Item.Properties());
    public static final RegistryObject<Item> SMART_ROUNDS = item("smart_rounds", new Item.Properties());
    public static final RegistryObject<Item> HEAVY_ROUNDS = item("heavy_rounds", new Item.Properties());

    /** What can be fitted to guns. */
    public static final Map<Attachment, RegistryObject<Item>> ATTACHMENTS = new EnumMap<>(Attachment.class);
    static { for (Attachment part : Attachment.values()) ATTACHMENTS.put(part, ITEMS.register(part.id(), () -> new AttachmentItem(part, properties(part.id()).stacksTo(16).rarity(part.rare() ? Rarity.EPIC : part.place == Attachment.Place.CHAMBER ? Rarity.RARE : Rarity.UNCOMMON)))); }

    public static final Map<com.chromeneon.weapon.Grenade.Kind, RegistryObject<Item>> GRENADES = new EnumMap<>(com.chromeneon.weapon.Grenade.Kind.class);
    static { for (var kind : com.chromeneon.weapon.Grenade.Kind.values()) GRENADES.put(kind, ITEMS.register(kind.id(), () -> new com.chromeneon.item.GrenadeItem(kind, properties(kind.id()).stacksTo(16).rarity(kind == com.chromeneon.weapon.Grenade.Kind.SEEKER ? Rarity.RARE : Rarity.UNCOMMON)))); }
    /** Medicine and boosters. */
    public static final Map<com.chromeneon.item.SupplyItem.Kind, RegistryObject<Item>> SUPPLIES = new EnumMap<>(com.chromeneon.item.SupplyItem.Kind.class);
    static { for (var kind : com.chromeneon.item.SupplyItem.Kind.values()) SUPPLIES.put(kind, ITEMS.register(kind.id(), () -> new com.chromeneon.item.SupplyItem(kind, properties(kind.id()).stacksTo(16).rarity(kind.ordinal() < 2 ? Rarity.COMMON : kind == com.chromeneon.item.SupplyItem.Kind.RED_HAZE ? Rarity.RARE : Rarity.UNCOMMON)))); }
    /** Street food. A steak gives 8 and 0.8. */
    public static final RegistryObject<Item> NOODLE_CUP = food("noodle_cup", 9, 0.8F, false), STREET_BURGER = food("street_burger", 10, 0.9F, false), STREET_SKEWER = food("street_skewer", 6, 0.7F, false), VOLT_COLA = food("volt_cola", 3, 0.3F, true);

    private static RegistryObject<Item> food(String name, int nutrition, float saturation, boolean drink) {
        var food = new net.minecraft.world.food.FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation);
        if (drink) food.alwaysEdible();
        var how = drink ? net.minecraft.world.item.component.Consumables.defaultDrink().onConsume(new net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SPEED, 600, 0))) : net.minecraft.world.item.component.Consumables.defaultFood();
        return ITEMS.register(name, () -> new com.chromeneon.item.GadgetItem(name, properties(name).stacksTo(drink ? 16 : 64).food(food.build(), how.build())));
    }

    /** One of a kind: the shard with Ashwing on it. */
    public static final RegistryObject<Item> ASHWING_SHARD = ITEMS.register("ashwing_shard", () -> new com.chromeneon.item.AshwingItem(properties("ashwing_shard").stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> BURNER_PHONE = ITEMS.register("burner_phone", () -> new PhoneItem(properties("burner_phone").stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> CONTRACT = ITEMS.register("contract", () -> new ContractItem("contract", false, properties("contract").stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> BLACK_CONTRACT = ITEMS.register("black_contract", () -> new ContractItem("black_contract", true, properties("black_contract").stacksTo(1).rarity(Rarity.EPIC)));

    /** The motorbike in each colour, in the order of ModBlocks.NEON. */
    public static final List<RegistryObject<Item>> BIKES = java.util.stream.IntStream.range(0, ModBlocks.NEON.length).mapToObj(i -> ITEMS.register(ModBlocks.NEON[i] + "_bike", () -> (Item) new com.chromeneon.item.BikeItem(i, properties(ModBlocks.NEON[i] + "_bike").stacksTo(1).rarity(Rarity.RARE)))).toList();

    /** Every implant in every tier: IMPLANTS.get(type).get(tier.ordinal()). */
    public static final Map<ImplantType, List<RegistryObject<Item>>> IMPLANTS = new EnumMap<>(ImplantType.class);

    public static final Map<Augment, RegistryObject<Item>> AUGMENTS = new EnumMap<>(Augment.class);

    public static final Map<Hack, RegistryObject<Item>> HACKS = new EnumMap<>(Hack.class);

    static {
        for (ImplantType type : ImplantType.values()) {
            List<RegistryObject<Item>> tiers = new ArrayList<>();
            if (type.unique()) { // the same thing for every tier
                RegistryObject<Item> only = ITEMS.register(type.id(), () -> new ImplantItem(type, Tier.NETHERITE, properties(type.id()).stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
                IMPLANTS.put(type, java.util.Collections.<RegistryObject<Item>>nCopies(5, only));
                continue;
            }
            for (Tier tier : Tier.values()) {
                String name = type.id() + "_" + tier.number();
                tiers.add(ITEMS.register(name, () -> {
                    var properties = properties(name).stacksTo(1);
                    return new ImplantItem(type, tier, tier == Tier.NETHERITE ? properties.fireResistant() : properties);
                }));
            }
            IMPLANTS.put(type, List.copyOf(tiers));
        }
        for (Augment augment : Augment.values()) AUGMENTS.put(augment, ITEMS.register(augment.id(), () -> new AugmentItem(augment, properties(augment.id()).stacksTo(16).rarity(augment.priced ? Rarity.RARE : Rarity.UNCOMMON))));
        for (Hack hack : Hack.values()) HACKS.put(hack, ITEMS.register("hack_" + hack.id(), () -> new QuickhackItem(hack, properties("hack_" + hack.id()).stacksTo(16).rarity(hack.group == Hack.Group.ULTIMATE ? Rarity.EPIC : hack.from > 2 ? Rarity.RARE : Rarity.UNCOMMON))));
        ModBlocks.CITY.forEach((name, block) -> ITEMS.register(name, () -> new net.minecraft.world.item.BlockItem(block.get(), new Item.Properties().setId(ITEMS.key(name)).useBlockDescriptionPrefix())));
        egg("ganger", ModEntities.GANGER);
        egg("security_drone", ModEntities.SECURITY_DRONE);
        egg("cyberpsycho", ModEntities.CYBERPSYCHO);
        egg("kiln", ModEntities.KILN);
        egg("rook", ModEntities.ROOK);
        egg("grist", ModEntities.GRIST);
        egg("vesper", ModEntities.VESPER);
        egg("kessa", ModEntities.KESSA);
        egg("matron", ModEntities.MATRON);
        egg("fixer", ModEntities.FIXER);
    }

    /** Eggs for creative players. */
    private static void egg(String name, Supplier<? extends EntityType<?>> type) {
        ITEMS.register(name + "_spawn_egg", () -> new SpawnEggItem(new Item.Properties().setId(ITEMS.key(name + "_spawn_egg")).component(DataComponents.ENTITY_DATA, TypedEntityData.of(type.get(), new CompoundTag()))));
    }

    /** The start of every item: its name, and the mod's own box behind its description. */
    private static Item.Properties properties(String name) {
        return new Item.Properties().setId(ITEMS.key(name)).component(DataComponents.TOOLTIP_STYLE, STYLE);
    }

    private static RegistryObject<Item> gun(Gun gun) {
        return ITEMS.register(gun.id(), () -> new GunItem(gun, properties(gun.id()).rarity(gun == Gun.SMART_RIFLE || gun == Gun.SNIPER ? Rarity.RARE : Rarity.UNCOMMON)
                .durability(gun.durability).enchantable(10).repairable(ItemTags.IRON_TOOL_MATERIALS)));
    }

    private static RegistryObject<Item> item(String name, Item.Properties properties) {
        return ITEMS.register(name, () -> new Item(properties.setId(ITEMS.key(name)).component(DataComponents.TOOLTIP_STYLE, STYLE)));
    }

    private static RegistryObject<Item> machine(String name, Supplier<? extends Block> block) {
        return ITEMS.register(name, () -> new MachineItem(name, block.get(), properties(name).useBlockDescriptionPrefix()));
    }

    private ModItems() {}
}
