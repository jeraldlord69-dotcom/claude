package com.chromeneon.recipe;

import com.chromeneon.registry.ModRecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Comparator;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * A blueprint: pay these items at a station, wait, and get the result.
 * They live in data/chromeneon/recipe as "chromeneon:station" files, so they are easy to change.
 * "station" is the id of the block that makes it, "tab" the page it is on, and "order" its place in the list.
 */
public record StationRecipe(Identifier station, String tab, int order, List<Cost> costs, ItemStackTemplate result, int ticks)
        implements Recipe<RecipeInput> {

    /** One line of the price: an item, or a group of items, and how many. */
    public record Cost(Ingredient ingredient, int count) {
        static final Codec<Cost> CODEC = RecordCodecBuilder.create(b -> b.group(
                Ingredient.CODEC.fieldOf("item").forGetter(Cost::ingredient),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(Cost::count)).apply(b, Cost::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Cost> STREAM = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, Cost::ingredient, ByteBufCodecs.VAR_INT, Cost::count, Cost::new);
    }

    public static final MapCodec<StationRecipe> CODEC = RecordCodecBuilder.mapCodec(b -> b.group(
            Identifier.CODEC.fieldOf("station").forGetter(StationRecipe::station),
            Codec.STRING.optionalFieldOf("tab", "gear").forGetter(StationRecipe::tab),
            Codec.INT.optionalFieldOf("order", 100).forGetter(StationRecipe::order),
            Cost.CODEC.listOf(1, 6).fieldOf("costs").forGetter(StationRecipe::costs),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(StationRecipe::result),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("ticks", 60).forGetter(StationRecipe::ticks)).apply(b, StationRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, StationRecipe> STREAM = StreamCodec.composite(
            Identifier.STREAM_CODEC, StationRecipe::station, ByteBufCodecs.STRING_UTF8, StationRecipe::tab, ByteBufCodecs.VAR_INT, StationRecipe::order,
            Cost.STREAM.apply(ByteBufCodecs.list()), StationRecipe::costs,
            ItemStackTemplate.STREAM_CODEC, StationRecipe::result, ByteBufCodecs.VAR_INT, StationRecipe::ticks, StationRecipe::new);

    /** Every blueprint for one station, in list order. */
    public static List<RecipeHolder<StationRecipe>> forStation(ServerLevel level, Identifier station) {
        return level.getServer().getRecipeManager().getRecipes().stream()
                .filter(holder -> holder.value() instanceof StationRecipe recipe && recipe.station().equals(station))
                .map(StationRecipe::cast)
                .sorted(Comparator.comparingInt((RecipeHolder<StationRecipe> h) -> h.value().order())
                        .thenComparing(h -> h.id().identifier().toString()))
                .toList();
    }

    @SuppressWarnings("unchecked")
    private static RecipeHolder<StationRecipe> cast(RecipeHolder<?> holder) {
        return (RecipeHolder<StationRecipe>) holder;
    }

    // Stations check the player's items themselves, so the normal crafting grid never uses these.
    @Override public boolean matches(RecipeInput input, Level level) { return false; }
    @Override public ItemStack assemble(RecipeInput input) { return result.create(); }
    @Override public boolean isSpecial() { return true; }
    @Override public boolean showNotification() { return false; }
    @Override public String group() { return ""; }
    @Override public RecipeSerializer<StationRecipe> getSerializer() { return ModRecipes.STATION_SERIALIZER.get(); }
    @Override public RecipeType<StationRecipe> getType() { return ModRecipes.STATION.get(); }
    @Override public PlacementInfo placementInfo() { return PlacementInfo.NOT_PLACEABLE; }
    @Override public RecipeBookCategory recipeBookCategory() { return RecipeBookCategories.CRAFTING_MISC; }
}
