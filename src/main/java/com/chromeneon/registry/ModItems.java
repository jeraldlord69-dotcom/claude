package com.chromeneon.registry;

import com.chromeneon.ChromeNeon;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.item.ContractItem;
import com.chromeneon.item.DatashardItem;
import com.chromeneon.item.GadgetItem;
import com.chromeneon.item.PhoneItem;
import com.chromeneon.item.ImplantItem;
import com.chromeneon.item.MachineItem;
import com.chromeneon.item.NeuroblockerItem;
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
import net.minecraft.world.item.BlockItem;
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
                    .stacksTo(1)
                    .rarity(Rarity.UNCOMMON)));

    // Materials, from most common to rarest
    public static final RegistryObject<Item> SCRAP = item("scrap", new Item.Properties());
    public static final RegistryObject<Item> CIRCUIT = item("circuit", new Item.Properties());
    public static final RegistryObject<Item> RAW_CHROME = item("raw_chrome", new Item.Properties());
    public static final RegistryObject<Item> CHROME_INGOT = item("chrome_ingot", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final RegistryObject<Item> CHROME_ALLOY = item("chrome_alloy", new Item.Properties().rarity(Rarity.RARE).fireResistant());

    public static final RegistryObject<Item> SCRAP_ORE = blockItem("scrap_ore", ModBlocks.SCRAP_ORE);
    public static final RegistryObject<Item> DEEPSLATE_SCRAP_ORE = blockItem("deepslate_scrap_ore", ModBlocks.DEEPSLATE_SCRAP_ORE);
    public static final RegistryObject<Item> CHROME_ORE = blockItem("chrome_ore", ModBlocks.CHROME_ORE);
    public static final RegistryObject<Item> DEEPSLATE_CHROME_ORE = blockItem("deepslate_chrome_ore", ModBlocks.DEEPSLATE_CHROME_ORE);

    public static final RegistryObject<Item> TECH_BENCH = machine("tech_bench", ModBlocks.TECH_BENCH);
    public static final RegistryObject<Item> RIPPERDOC_CHAIR = machine("ripperdoc_chair", ModBlocks.RIPPERDOC_CHAIR);

    public static final RegistryObject<Item> NEUROBLOCKER = ITEMS.register("neuroblocker",
            () -> new NeuroblockerItem(properties("neuroblocker").stacksTo(16)));

    public static final RegistryObject<Item> PISTOL = gun(Gun.PISTOL), SHOTGUN = gun(Gun.SHOTGUN), SMART_RIFLE = gun(Gun.SMART_RIFLE);
    public static final RegistryObject<Item> KATANA = ITEMS.register("katana", () -> new KatanaItem(properties("katana").rarity(Rarity.RARE)));
    public static final RegistryObject<Item> PISTOL_ROUNDS = item("pistol_rounds", new Item.Properties());
    public static final RegistryObject<Item> SHOTGUN_SHELLS = item("shotgun_shells", new Item.Properties());
    public static final RegistryObject<Item> SMART_ROUNDS = item("smart_rounds", new Item.Properties());

    public static final RegistryObject<Item> BURNER_PHONE = ITEMS.register("burner_phone", () -> new PhoneItem(properties("burner_phone").stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> CONTRACT = ITEMS.register("contract", () -> new ContractItem(properties("contract").stacksTo(1).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> GANG_TAG = ITEMS.register("gang_tag", () -> new GadgetItem("gang_tag", properties("gang_tag")));

    /** Every implant in every tier: IMPLANTS.get(type).get(tier.ordinal()). */
    public static final Map<ImplantType, List<RegistryObject<Item>>> IMPLANTS = new EnumMap<>(ImplantType.class);

    static {
        for (ImplantType type : ImplantType.values()) {
            List<RegistryObject<Item>> tiers = new ArrayList<>();
            for (Tier tier : Tier.values()) {
                String name = type.id() + "_" + tier.number();
                tiers.add(ITEMS.register(name, () -> {
                    var properties = properties(name).stacksTo(1);
                    return new ImplantItem(type, tier, tier == Tier.NETHERITE ? properties.fireResistant() : properties);
                }));
            }
            IMPLANTS.put(type, List.copyOf(tiers));
        }
        egg("ganger", ModEntities.GANGER);
        egg("security_drone", ModEntities.SECURITY_DRONE);
        egg("cyberpsycho", ModEntities.CYBERPSYCHO);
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
        return ITEMS.register(gun.id(), () -> new GunItem(gun, properties(gun.id()).rarity(gun == Gun.SMART_RIFLE ? Rarity.RARE : Rarity.UNCOMMON)
                .durability(gun.durability).enchantable(10).repairable(ItemTags.IRON_TOOL_MATERIALS)));
    }

    private static RegistryObject<Item> item(String name, Item.Properties properties) {
        return ITEMS.register(name, () -> new Item(properties.setId(ITEMS.key(name)).component(DataComponents.TOOLTIP_STYLE, STYLE)));
    }

    private static RegistryObject<Item> blockItem(String name, Supplier<? extends Block> block) {
        return ITEMS.register(name, () -> new BlockItem(block.get(), properties(name).useBlockDescriptionPrefix()));
    }

    private static RegistryObject<Item> machine(String name, Supplier<? extends Block> block) {
        return ITEMS.register(name, () -> new MachineItem(name, block.get(), properties(name).useBlockDescriptionPrefix()));
    }

    private ModItems() {}
}
