package com.terrachem.mod.registry;

import com.terrachem.mod.TerraChemMod;
import com.terrachem.mod.block.FermenterBlock;
import com.terrachem.mod.block.FractionatorBlock;
import com.terrachem.mod.block.IndustrialPumpBlock;
import com.terrachem.mod.block.OrbitalLaunchPadBlock;
import com.terrachem.mod.block.OutpostTerminalBlock;
import com.terrachem.mod.block.PyrolysisReactorBlock;
import com.terrachem.mod.block.TelexTerminalBlock;
import com.terrachem.mod.logistics.BucketElevatorBlock;
import com.terrachem.mod.logistics.ConveyorBeltBlock;
import com.terrachem.mod.logistics.FluidValveBlock;
import com.terrachem.mod.logistics.GravityChuteBlock;
import com.terrachem.mod.logistics.IndustrialPipeBlock;
import com.terrachem.mod.logistics.IndustrialTankBlock;
import com.terrachem.mod.logistics.StorageSiloBlock;
import com.terrachem.mod.multiblock.ConnectedMultiblockBlock;
import com.terrachem.mod.multiblock.MultiblockPartBlock;
import com.terrachem.mod.multiblock.MultiblockPortBlock;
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

    private static BlockBehaviour.Properties nonOpaqueMachineProps() {
        return machineProps().noOcclusion();
    }

    // Core Supply-Demand Terminals
    public static final DeferredBlock<OutpostTerminalBlock> OUTPOST_TERMINAL = registerBlockWithItem(
            "outpost_terminal", () -> new OutpostTerminalBlock(machineProps()));

    public static final DeferredBlock<OrbitalLaunchPadBlock> ORBITAL_LAUNCH_PAD = registerBlockWithItem(
            "orbital_launch_pad", () -> new OrbitalLaunchPadBlock(machineProps()));

    public static final DeferredBlock<TelexTerminalBlock> TELEX_TERMINAL = registerBlockWithItem(
            "telex_terminal", () -> new TelexTerminalBlock(machineProps()));

    // Modular Multiblock Controllers
    public static final DeferredBlock<IndustrialPumpBlock> INDUSTRIAL_PUMP = registerBlockWithItem(
            "industrial_pump", () -> new IndustrialPumpBlock(machineProps()));

    public static final DeferredBlock<PyrolysisReactorBlock> PYROLYSIS_REACTOR = registerBlockWithItem(
            "pyrolysis_reactor", () -> new PyrolysisReactorBlock(machineProps()));

    public static final DeferredBlock<FractionatorBlock> FRACTIONATOR = registerBlockWithItem(
            "fractionator", () -> new FractionatorBlock(machineProps()));

    public static final DeferredBlock<FermenterBlock> FERMENTER = registerBlockWithItem(
            "fermenter", () -> new FermenterBlock(machineProps()));

    // Physical-Topology Multiblock Modules (Native Connected Textures + Transparent Glass!)
    public static final DeferredBlock<ConnectedMultiblockBlock> REACTION_CHAMBER = registerBlockWithItem(
            "reaction_chamber", () -> new ConnectedMultiblockBlock(machineProps(), "tooltip.terrachem.reaction_chamber", false));

    public static final DeferredBlock<ConnectedMultiblockBlock> HEATER_CHAMBER = registerBlockWithItem(
            "heater_chamber", () -> new ConnectedMultiblockBlock(machineProps(), "tooltip.terrachem.heater_chamber", false));

    public static final DeferredBlock<MultiblockPartBlock> EXHAUST_FLUE = registerBlockWithItem(
            "exhaust_flue", () -> new MultiblockPartBlock(nonOpaqueMachineProps(), "tooltip.terrachem.exhaust_flue"));

    public static final DeferredBlock<ConnectedMultiblockBlock> COLUMN_SECTION = registerBlockWithItem(
            "column_section", () -> new ConnectedMultiblockBlock(nonOpaqueMachineProps(), "tooltip.terrachem.column_section", true));

    public static final DeferredBlock<MultiblockPartBlock> CONDENSER_FIN = registerBlockWithItem(
            "condenser_fin", () -> new MultiblockPartBlock(nonOpaqueMachineProps(), "tooltip.terrachem.condenser_fin"));

    public static final DeferredBlock<ConnectedMultiblockBlock> FERMENTER_VAT = registerBlockWithItem(
            "fermenter_vat", () -> new ConnectedMultiblockBlock(nonOpaqueMachineProps().sound(SoundType.GLASS), "tooltip.terrachem.fermenter_vat", true));

    public static final DeferredBlock<MultiblockPartBlock> INTAKE_GRATE = registerBlockWithItem(
            "intake_grate", () -> new MultiblockPartBlock(nonOpaqueMachineProps(), "tooltip.terrachem.intake_grate"));

    public static final DeferredBlock<ConnectedMultiblockBlock> BUFFER_TANK_MODULE = registerBlockWithItem(
            "buffer_tank_module", () -> new ConnectedMultiblockBlock(nonOpaqueMachineProps().sound(SoundType.GLASS), "tooltip.terrachem.buffer_tank_module", true));

    public static final DeferredBlock<MultiblockPortBlock> ITEM_PORT = registerBlockWithItem(
            "item_port", () -> new MultiblockPortBlock(machineProps()));

    public static final DeferredBlock<MultiblockPortBlock> FLUID_PORT = registerBlockWithItem(
            "fluid_port", () -> new MultiblockPortBlock(machineProps()));

    // Tier 1 Natural-Metal Fluid & Solid Logistics
    public static final DeferredBlock<IndustrialPipeBlock> INDUSTRIAL_PIPE = registerBlockWithItem(
            "industrial_pipe", () -> new IndustrialPipeBlock(nonOpaqueMachineProps()));

    public static final DeferredBlock<IndustrialTankBlock> INDUSTRIAL_TANK = registerBlockWithItem(
            "industrial_tank", () -> new IndustrialTankBlock(nonOpaqueMachineProps()));

    public static final DeferredBlock<FluidValveBlock> FLUID_VALVE = registerBlockWithItem(
            "fluid_valve", () -> new FluidValveBlock(nonOpaqueMachineProps()));

    public static final DeferredBlock<ConveyorBeltBlock> CONVEYOR_BELT = registerBlockWithItem(
            "conveyor_belt", () -> new ConveyorBeltBlock(nonOpaqueMachineProps()));

    public static final DeferredBlock<BucketElevatorBlock> BUCKET_ELEVATOR = registerBlockWithItem(
            "bucket_elevator", () -> new BucketElevatorBlock(nonOpaqueMachineProps()));

    public static final DeferredBlock<GravityChuteBlock> GRAVITY_CHUTE = registerBlockWithItem(
            "gravity_chute", () -> new GravityChuteBlock(nonOpaqueMachineProps()));

    public static final DeferredBlock<StorageSiloBlock> STORAGE_SILO = registerBlockWithItem(
            "storage_silo", () -> new StorageSiloBlock(machineProps()));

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
