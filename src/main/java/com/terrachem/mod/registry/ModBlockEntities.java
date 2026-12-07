package com.terrachem.mod.registry;

import com.terrachem.mod.TerraChemMod;
import com.terrachem.mod.blockentity.FermenterBlockEntity;
import com.terrachem.mod.blockentity.FractionatorBlockEntity;
import com.terrachem.mod.blockentity.IndustrialPumpBlockEntity;
import com.terrachem.mod.blockentity.OrbitalLaunchPadBlockEntity;
import com.terrachem.mod.blockentity.OutpostTerminalBlockEntity;
import com.terrachem.mod.blockentity.PyrolysisReactorBlockEntity;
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
}
