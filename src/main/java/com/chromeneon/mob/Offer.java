package com.chromeneon.mob;

import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** One line on the fixer's list: what he wants, what he gives, how often, and on which page it stands. extra can be empty. */
public record Offer(ItemStack price, ItemStack extra, ItemStack goods, int stock, int page) {
    public static final int BUY = 0, SELL = 1;
    public static final StreamCodec<RegistryFriendlyByteBuf, Offer> STREAM = StreamCodec.composite(ItemStack.OPTIONAL_STREAM_CODEC, Offer::price, ItemStack.OPTIONAL_STREAM_CODEC, Offer::extra,
            ItemStack.OPTIONAL_STREAM_CODEC, Offer::goods, ByteBufCodecs.VAR_INT, Offer::stock, ByteBufCodecs.VAR_INT, Offer::page, Offer::new);
    public static final StreamCodec<RegistryFriendlyByteBuf, List<Offer>> LIST = STREAM.apply(ByteBufCodecs.list());

    private static ItemStack of(Item item, int count) { return new ItemStack(item, count); }
    private static Offer sells(int emeralds, Item goods, int count, int stock) { return new Offer(of(Items.EMERALD, emeralds), ItemStack.EMPTY, of(goods, count), stock, BUY); }
    private static Offer sells(int emeralds, Item extra, int extras, Item goods, int count, int stock) { return new Offer(of(Items.EMERALD, emeralds), of(extra, extras), of(goods, count), stock, BUY); }
    private static Offer wants(Item item, int count, int emeralds, int stock) { return new Offer(of(item, count), ItemStack.EMPTY, of(Items.EMERALD, emeralds), stock, SELL); }

    /**
     * What a fixer carries. The same seed always gives the same list. He pays about as badly as a villager does, and his implants are only the two lowest tiers:
     * a way to try something out early, never a way around the good ones.
     */
    public static List<Offer> list(long seed) {
        RandomSource random = RandomSource.create(seed);
        List<Offer> all = new ArrayList<>();
        all.add(sells(12, ModItems.CIRCUIT.get(), 4, ModItems.CONTRACT.get(), 1, 1));
        all.add(sells(1, ModItems.PISTOL_ROUNDS.get(), 20, 8));
        all.add(sells(1, ModItems.SHOTGUN_SHELLS.get(), 8, 8));
        all.add(sells(2, ModItems.SMART_ROUNDS.get(), 20, 6));
        all.add(sells(4, ModItems.NEUROBLOCKER.get(), 1, 4));
        List<ImplantType> kinds = new ArrayList<>(List.of(ImplantType.values()));
        for (int i = 0; i < 3; i++) {
            ImplantType kind = kinds.remove(random.nextInt(kinds.size()));
            boolean second = i == 2;
            all.add(second ? sells(24, ModItems.SCRAP.get(), 12, ModItems.IMPLANTS.get(kind).get(1).get(), 1, 1) : sells(12, ModItems.SCRAP.get(), 6, ModItems.IMPLANTS.get(kind).get(0).get(), 1, 1));
        }
        all.add(switch (random.nextInt(4)) {
            case 0 -> sells(2, Items.QUARTZ, 8, 4);
            case 1 -> sells(3, Items.ENDER_PEARL, 1, 4);
            case 2 -> sells(1, Items.AMETHYST_SHARD, 4, 6);
            default -> sells(1, Items.REDSTONE, 6, 6);
        });
        all.add(wants(ModItems.GANG_TAG.get(), 3, 2, 12));
        all.add(wants(ModItems.SCRAP.get(), 14, 1, 12));
        all.add(wants(ModItems.CIRCUIT.get(), 5, 1, 10));
        all.add(wants(ModItems.RAW_CHROME.get(), 1, 1, 8));
        all.add(switch (random.nextInt(3)) {
            case 0 -> wants(Items.COPPER_INGOT, 18, 1, 8);
            case 1 -> wants(Items.GUNPOWDER, 8, 1, 8);
            default -> wants(Items.GLASS, 14, 1, 8);
        });
        return List.copyOf(all);
    }
}
