package com.terrachem.mod.registry;

import com.terrachem.mod.TerraChemMod;
import com.terrachem.mod.block.FermenterBlock;
import com.terrachem.mod.block.FractionatorBlock;
import com.terrachem.mod.block.IndustrialPumpBlock;
import com.terrachem.mod.block.OrbitalLaunchPadBlock;
import com.terrachem.mod.block.OutpostTerminalBlock;
import com.terrachem.mod.block.PyrolysisReactorBlock;
import com.terrachem.mod.block.TelexTerminalBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModBlocks {
    private ModBlocks() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TerraChemMod.MODID);

    private static BlockBehaviour.Properties machineProps() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(3.5f, 6.0f)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops();
    }

    // Core Supply-Demand Blocks
    public static final DeferredBlock<OutpostTerminalBlock> OUTPOST_TERMINAL = registerBlockWithItem(
            "outpost_terminal", () -> new OutpostTerminalBlock(machineProps()));

    public static final DeferredBlock<OrbitalLaunchPadBlock> ORBITAL_LAUNCH_PAD = registerBlockWithItem(
            "orbital_launch_pad", () -> new OrbitalLaunchPadBlock(machineProps()));

    public static final DeferredBlock<TelexTerminalBlock> TELEX_TERMINAL = registerBlockWithItem(
            "telex_terminal", () -> new TelexTerminalBlock(machineProps()));

    // MVP Chemical & Extraction Machines
    public static final DeferredBlock<IndustrialPumpBlock> INDUSTRIAL_PUMP = registerBlockWithItem(
            "industrial_pump", () -> new IndustrialPumpBlock(machineProps()));

    public static final DeferredBlock<PyrolysisReactorBlock> PYROLYSIS_REACTOR = registerBlockWithItem(
            "pyrolysis_reactor", () -> new PyrolysisReactorBlock(machineProps()));

    public static final DeferredBlock<FractionatorBlock> FRACTIONATOR = registerBlockWithItem(
            "fractionator", () -> new FractionatorBlock(machineProps()));

    public static final DeferredBlock<FermenterBlock> FERMENTER = registerBlockWithItem(
            "fermenter", () -> new FermenterBlock(machineProps()));

    // Fluid Blocks
    public static final DeferredBlock<LiquidBlock> BRINE_BLOCK = BLOCKS.register("brine_block",
            () -> new LiquidBlock(ModFluids.BRINE_SOURCE.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).noLootTable()));

    public static final DeferredBlock<LiquidBlock> CRUDE_TAR_BLOCK = BLOCKS.register("crude_tar_block",
            () -> new LiquidBlock(ModFluids.CRUDE_TAR_SOURCE.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).noLootTable()));

    public static final DeferredBlock<LiquidBlock> BIO_ETHANOL_BLOCK = BLOCKS.register("bio_ethanol_block",
            () -> new LiquidBlock(ModFluids.BIO_ETHANOL_SOURCE.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).noLootTable()));

    public static final DeferredBlock<LiquidBlock> NUTRIENT_SOLUTION_BLOCK = BLOCKS.register("nutrient_solution_block",
            () -> new LiquidBlock(ModFluids.NUTRIENT_SOLUTION_SOURCE.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).noLootTable()));

    private static <T extends Block> DeferredBlock<T> registerBlockWithItem(String name, Supplier<T> blockSupplier) {
        DeferredBlock<T> block = BLOCKS.register(name, blockSupplier);
        DeferredItem<BlockItem> ignored = ModItems.ITEMS.registerSimpleBlockItem(name, block);
        return block;
    }
}
