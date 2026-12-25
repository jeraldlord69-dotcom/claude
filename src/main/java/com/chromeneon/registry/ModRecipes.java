package com.chromeneon.registry;

import com.chromeneon.ChromeNeon;
import com.chromeneon.recipe.StationRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The blueprint recipe type used by the Tech Bench, and later by the Ripperdoc Chair. */
public final class ModRecipes {
    public static final DeferredRegister<RecipeType<?>> TYPES =
            DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, ChromeNeon.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, ChromeNeon.MOD_ID);

    public static final RegistryObject<RecipeType<StationRecipe>> STATION =
            TYPES.register("station", () -> RecipeType.simple(ChromeNeon.id("station")));
    public static final RegistryObject<RecipeSerializer<StationRecipe>> STATION_SERIALIZER =
            SERIALIZERS.register("station", () -> new RecipeSerializer<>(StationRecipe.CODEC, StationRecipe.STREAM));

    private ModRecipes() {}
}
