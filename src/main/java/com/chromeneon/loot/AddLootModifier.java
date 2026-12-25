package com.chromeneon.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

/** Adds one of our items to existing chests and mob drops without replacing them, so other mods' loot still works. */
public class AddLootModifier extends LootModifier {
    public static final MapCodec<AddLootModifier> CODEC = RecordCodecBuilder.mapCodec(b -> codecStart(b).and(b.group(
            ItemStackTemplate.CODEC.fieldOf("item").forGetter(m -> m.item),
            Codec.INT.fieldOf("min").forGetter(m -> m.min),
            Codec.INT.fieldOf("max").forGetter(m -> m.max),
            Codec.floatRange(0, 1).fieldOf("chance").forGetter(m -> m.chance))).apply(b, AddLootModifier::new));

    private final ItemStackTemplate item;
    private final int min;
    private final int max;
    private final float chance;

    public AddLootModifier(LootItemCondition[] conditions, ItemStackTemplate item, int min, int max, float chance) {
        super(conditions);
        this.item = item;
        this.min = min;
        this.max = max;
        this.chance = chance;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(LootTable table, ObjectArrayList<ItemStack> loot, LootContext context) {
        var random = context.getRandom();
        if (random.nextFloat() < chance) loot.add(item.withCount(random.nextIntBetweenInclusive(min, max)).create());
        return loot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
