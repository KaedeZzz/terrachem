package com.terrachem.mod.registry;

import com.terrachem.mod.TerraChemMod;
import com.terrachem.mod.recipe.ChemicalRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    private ModRecipes() {}

    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, TerraChemMod.MODID);

    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, TerraChemMod.MODID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<ChemicalRecipe>> CHEMICAL_TYPE =
            RECIPE_TYPES.register("chemical_processing",
                    () -> RecipeType.simple(ResourceLocation.fromNamespaceAndPath(TerraChemMod.MODID, "chemical_processing")));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ChemicalRecipe>> CHEMICAL_SERIALIZER =
            RECIPE_SERIALIZERS.register("chemical_processing", ChemicalRecipe.Serializer::new);
}
