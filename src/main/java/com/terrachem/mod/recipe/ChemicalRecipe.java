package com.terrachem.mod.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.terrachem.mod.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Data-driven JSON chemical processing recipe shared by Pyrolysis, Fractionation, and Fermentation multiblocks.
 */
public record ChemicalRecipe(
        String machineType,
        Ingredient itemInput,
        int itemInputCount,
        FluidStack fluidInput,
        ItemStack primaryOutput,
        ItemStack secondaryOutput,
        FluidStack fluidOutput,
        int processTicks
) implements Recipe<ChemicalRecipe.ChemicalInput> {

    public record ChemicalInput(String machineType, ItemStack item, FluidStack fluid) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return index == 0 ? item : ItemStack.EMPTY;
        }

        @Override
        public int size() {
            return 1;
        }

        @Override
        public boolean isEmpty() {
            return item.isEmpty() && fluid.isEmpty();
        }
    }

    public boolean matchesItemOnly(String machine, ItemStack stack) {
        if (!this.machineType.equals(machine)) return false;
        if (this.itemInputCount <= 0 || this.itemInput.isEmpty()) return false;
        return this.itemInput.test(stack);
    }

    public boolean matchesFluidOnly(String machine, FluidStack stack) {
        if (!this.machineType.equals(machine)) return false;
        if (this.fluidInput.isEmpty()) return false;
        return FluidStack.isSameFluidSameComponents(this.fluidInput, stack);
    }

    @Override
    public boolean matches(ChemicalInput input, Level level) {
        if (!this.machineType.equals(input.machineType())) return false;
        if (this.itemInputCount > 0 && !this.itemInput.isEmpty()) {
            if (input.item().getCount() < this.itemInputCount || !this.itemInput.test(input.item())) {
                return false;
            }
        }
        if (!this.fluidInput.isEmpty()) {
            if (input.fluid().getAmount() < this.fluidInput.getAmount()
                    || !FluidStack.isSameFluidSameComponents(this.fluidInput, input.fluid())) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack assemble(ChemicalInput input, HolderLookup.Provider registries) {
        return primaryOutput.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return primaryOutput.copy();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.CHEMICAL_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.CHEMICAL_TYPE.get();
    }

    public static class Serializer implements RecipeSerializer<ChemicalRecipe> {
        public static final MapCodec<ChemicalRecipe> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
                Codec.STRING.fieldOf("machine").forGetter(ChemicalRecipe::machineType),
                Ingredient.CODEC.optionalFieldOf("item_input", Ingredient.EMPTY).forGetter(ChemicalRecipe::itemInput),
                Codec.INT.optionalFieldOf("item_input_count", 0).forGetter(ChemicalRecipe::itemInputCount),
                FluidStack.OPTIONAL_CODEC.optionalFieldOf("fluid_input", FluidStack.EMPTY).forGetter(ChemicalRecipe::fluidInput),
                ItemStack.OPTIONAL_CODEC.optionalFieldOf("primary_output", ItemStack.EMPTY).forGetter(ChemicalRecipe::primaryOutput),
                ItemStack.OPTIONAL_CODEC.optionalFieldOf("secondary_output", ItemStack.EMPTY).forGetter(ChemicalRecipe::secondaryOutput),
                FluidStack.OPTIONAL_CODEC.optionalFieldOf("fluid_output", FluidStack.EMPTY).forGetter(ChemicalRecipe::fluidOutput),
                Codec.INT.optionalFieldOf("process_ticks", 100).forGetter(ChemicalRecipe::processTicks)
        ).apply(inst, ChemicalRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, ChemicalRecipe> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public ChemicalRecipe decode(RegistryFriendlyByteBuf buf) {
                String machine = ByteBufCodecs.STRING_UTF8.decode(buf);
                Ingredient ing = Ingredient.CONTENTS_STREAM_CODEC.decode(buf);
                int count = ByteBufCodecs.VAR_INT.decode(buf);
                FluidStack fIn = FluidStack.OPTIONAL_STREAM_CODEC.decode(buf);
                ItemStack out1 = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
                ItemStack out2 = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
                FluidStack fOut = FluidStack.OPTIONAL_STREAM_CODEC.decode(buf);
                int ticks = ByteBufCodecs.VAR_INT.decode(buf);
                return new ChemicalRecipe(machine, ing, count, fIn, out1, out2, fOut, ticks);
            }

            @Override
            public void encode(RegistryFriendlyByteBuf buf, ChemicalRecipe r) {
                ByteBufCodecs.STRING_UTF8.encode(buf, r.machineType);
                Ingredient.CONTENTS_STREAM_CODEC.encode(buf, r.itemInput);
                ByteBufCodecs.VAR_INT.encode(buf, r.itemInputCount);
                FluidStack.OPTIONAL_STREAM_CODEC.encode(buf, r.fluidInput);
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, r.primaryOutput);
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, r.secondaryOutput);
                FluidStack.OPTIONAL_STREAM_CODEC.encode(buf, r.fluidOutput);
                ByteBufCodecs.VAR_INT.encode(buf, r.processTicks);
            }
        };

        @Override
        public MapCodec<ChemicalRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ChemicalRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
