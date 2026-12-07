package com.terrachem.mod.registry;

import com.terrachem.mod.TerraChemMod;
import com.terrachem.mod.blockentity.FermenterBlockEntity;
import com.terrachem.mod.blockentity.FractionatorBlockEntity;
import com.terrachem.mod.blockentity.IndustrialPumpBlockEntity;
import com.terrachem.mod.blockentity.OrbitalLaunchPadBlockEntity;
import com.terrachem.mod.blockentity.OutpostTerminalBlockEntity;
import com.terrachem.mod.blockentity.PyrolysisReactorBlockEntity;
import com.terrachem.mod.logistics.BucketElevatorBlockEntity;
import com.terrachem.mod.logistics.ConveyorBeltBlockEntity;
import com.terrachem.mod.logistics.FluidValveBlockEntity;
import com.terrachem.mod.logistics.GravityChuteBlockEntity;
import com.terrachem.mod.logistics.IndustrialPipeBlockEntity;
import com.terrachem.mod.logistics.IndustrialTankBlockEntity;
import com.terrachem.mod.logistics.StorageSiloBlockEntity;
import com.terrachem.mod.multiblock.MultiblockPortBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    private ModBlockEntities() {}

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TerraChemMod.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<IndustrialPumpBlockEntity>> INDUSTRIAL_PUMP =
            BLOCK_ENTITIES.register("industrial_pump",
                    () -> BlockEntityType.Builder.of(IndustrialPumpBlockEntity::new, ModBlocks.INDUSTRIAL_PUMP.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PyrolysisReactorBlockEntity>> PYROLYSIS_REACTOR =
            BLOCK_ENTITIES.register("pyrolysis_reactor",
                    () -> BlockEntityType.Builder.of(PyrolysisReactorBlockEntity::new, ModBlocks.PYROLYSIS_REACTOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FractionatorBlockEntity>> FRACTIONATOR =
            BLOCK_ENTITIES.register("fractionator",
                    () -> BlockEntityType.Builder.of(FractionatorBlockEntity::new, ModBlocks.FRACTIONATOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FermenterBlockEntity>> FERMENTER =
            BLOCK_ENTITIES.register("fermenter",
                    () -> BlockEntityType.Builder.of(FermenterBlockEntity::new, ModBlocks.FERMENTER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OutpostTerminalBlockEntity>> OUTPOST_TERMINAL =
            BLOCK_ENTITIES.register("outpost_terminal",
                    () -> BlockEntityType.Builder.of(OutpostTerminalBlockEntity::new, ModBlocks.OUTPOST_TERMINAL.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OrbitalLaunchPadBlockEntity>> ORBITAL_LAUNCH_PAD =
            BLOCK_ENTITIES.register("orbital_launch_pad",
                    () -> BlockEntityType.Builder.of(OrbitalLaunchPadBlockEntity::new, ModBlocks.ORBITAL_LAUNCH_PAD.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MultiblockPortBlockEntity>> MULTIBLOCK_PORT =
            BLOCK_ENTITIES.register("multiblock_port",
                    () -> BlockEntityType.Builder.of(MultiblockPortBlockEntity::new,
                            ModBlocks.ITEM_PORT.get(), ModBlocks.FLUID_PORT.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<IndustrialPipeBlockEntity>> INDUSTRIAL_PIPE =
            BLOCK_ENTITIES.register("industrial_pipe",
                    () -> BlockEntityType.Builder.of(IndustrialPipeBlockEntity::new, ModBlocks.INDUSTRIAL_PIPE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<IndustrialTankBlockEntity>> INDUSTRIAL_TANK =
            BLOCK_ENTITIES.register("industrial_tank",
                    () -> BlockEntityType.Builder.of(IndustrialTankBlockEntity::new, ModBlocks.INDUSTRIAL_TANK.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FluidValveBlockEntity>> FLUID_VALVE =
            BLOCK_ENTITIES.register("fluid_valve",
                    () -> BlockEntityType.Builder.of(FluidValveBlockEntity::new, ModBlocks.FLUID_VALVE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ConveyorBeltBlockEntity>> CONVEYOR_BELT =
            BLOCK_ENTITIES.register("conveyor_belt",
                    () -> BlockEntityType.Builder.of(ConveyorBeltBlockEntity::new, ModBlocks.CONVEYOR_BELT.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BucketElevatorBlockEntity>> BUCKET_ELEVATOR =
            BLOCK_ENTITIES.register("bucket_elevator",
                    () -> BlockEntityType.Builder.of(BucketElevatorBlockEntity::new, ModBlocks.BUCKET_ELEVATOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GravityChuteBlockEntity>> GRAVITY_CHUTE =
            BLOCK_ENTITIES.register("gravity_chute",
                    () -> BlockEntityType.Builder.of(GravityChuteBlockEntity::new, ModBlocks.GRAVITY_CHUTE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StorageSiloBlockEntity>> STORAGE_SILO =
            BLOCK_ENTITIES.register("storage_silo",
                    () -> BlockEntityType.Builder.of(StorageSiloBlockEntity::new, ModBlocks.STORAGE_SILO.get()).build(null));
}
