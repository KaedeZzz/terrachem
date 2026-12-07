package com.terrachem.mod.registry;

import com.terrachem.mod.TerraChemMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModFluids {
    private ModFluids() {}

    public static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, TerraChemMod.MODID);
    public static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(Registries.FLUID, TerraChemMod.MODID);

    // 1. Brine (含盐卤水 - pumped in Ocean/Beach biomes)
    public static final DeferredHolder<FluidType, FluidType> BRINE_TYPE = FLUID_TYPES.register("brine",
            () -> new FluidType(FluidType.Properties.create()
                    .density(1200)
                    .viscosity(1200)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));

    public static final DeferredHolder<Fluid, FlowingFluid> BRINE_SOURCE = FLUIDS.register("brine",
            () -> new BaseFlowingFluid.Source(brineProperties()));
    public static final DeferredHolder<Fluid, FlowingFluid> BRINE_FLOWING = FLUIDS.register("flowing_brine",
            () -> new BaseFlowingFluid.Flowing(brineProperties()));

    private static BaseFlowingFluid.Properties brineProperties() {
        return new BaseFlowingFluid.Properties(BRINE_TYPE, BRINE_SOURCE, BRINE_FLOWING)
                .slopeFindDistance(3)
                .levelDecreasePerBlock(2)
                .block(ModBlocks.BRINE_BLOCK)
                .bucket(ModItems.BRINE_BUCKET);
    }

    // 2. Crude Tar (粗焦油 - Pyrolysis byproduct)
    public static final DeferredHolder<FluidType, FluidType> CRUDE_TAR_TYPE = FLUID_TYPES.register("crude_tar",
            () -> new FluidType(FluidType.Properties.create()
                    .density(1400)
                    .viscosity(3500)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)));

    public static final DeferredHolder<Fluid, FlowingFluid> CRUDE_TAR_SOURCE = FLUIDS.register("crude_tar",
            () -> new BaseFlowingFluid.Source(crudeTarProperties()));
    public static final DeferredHolder<Fluid, FlowingFluid> CRUDE_TAR_FLOWING = FLUIDS.register("flowing_crude_tar",
            () -> new BaseFlowingFluid.Flowing(crudeTarProperties()));

    private static BaseFlowingFluid.Properties crudeTarProperties() {
        return new BaseFlowingFluid.Properties(CRUDE_TAR_TYPE, CRUDE_TAR_SOURCE, CRUDE_TAR_FLOWING)
                .slopeFindDistance(2)
                .levelDecreasePerBlock(3)
                .block(ModBlocks.CRUDE_TAR_BLOCK)
                .bucket(ModItems.CRUDE_TAR_BUCKET);
    }

    // 3. Bio-Ethanol (生物乙醇 - Sugar Cane fermentation product)
    public static final DeferredHolder<FluidType, FluidType> BIO_ETHANOL_TYPE = FLUID_TYPES.register("bio_ethanol",
            () -> new FluidType(FluidType.Properties.create()
                    .density(800)
                    .viscosity(900)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));

    public static final DeferredHolder<Fluid, FlowingFluid> BIO_ETHANOL_SOURCE = FLUIDS.register("bio_ethanol",
            () -> new BaseFlowingFluid.Source(bioEthanolProperties()));
    public static final DeferredHolder<Fluid, FlowingFluid> BIO_ETHANOL_FLOWING = FLUIDS.register("flowing_bio_ethanol",
            () -> new BaseFlowingFluid.Flowing(bioEthanolProperties()));

    private static BaseFlowingFluid.Properties bioEthanolProperties() {
        return new BaseFlowingFluid.Properties(BIO_ETHANOL_TYPE, BIO_ETHANOL_SOURCE, BIO_ETHANOL_FLOWING)
                .slopeFindDistance(4)
                .levelDecreasePerBlock(1)
                .block(ModBlocks.BIO_ETHANOL_BLOCK)
                .bucket(ModItems.BIO_ETHANOL_BUCKET);
    }

    // 4. Nutrient Solution (生态营养液 - Crop fermentation product, consumed by Outpost)
    public static final DeferredHolder<FluidType, FluidType> NUTRIENT_SOLUTION_TYPE = FLUID_TYPES.register("nutrient_solution",
            () -> new FluidType(FluidType.Properties.create()
                    .density(1050)
                    .viscosity(1100)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));

    public static final DeferredHolder<Fluid, FlowingFluid> NUTRIENT_SOLUTION_SOURCE = FLUIDS.register("nutrient_solution",
            () -> new BaseFlowingFluid.Source(nutrientSolutionProperties()));
    public static final DeferredHolder<Fluid, FlowingFluid> NUTRIENT_SOLUTION_FLOWING = FLUIDS.register("flowing_nutrient_solution",
            () -> new BaseFlowingFluid.Flowing(nutrientSolutionProperties()));

    private static BaseFlowingFluid.Properties nutrientSolutionProperties() {
        return new BaseFlowingFluid.Properties(NUTRIENT_SOLUTION_TYPE, NUTRIENT_SOLUTION_SOURCE, NUTRIENT_SOLUTION_FLOWING)
                .slopeFindDistance(4)
                .levelDecreasePerBlock(1)
                .block(ModBlocks.NUTRIENT_SOLUTION_BLOCK)
                .bucket(ModItems.NUTRIENT_SOLUTION_BUCKET);
    }
}
