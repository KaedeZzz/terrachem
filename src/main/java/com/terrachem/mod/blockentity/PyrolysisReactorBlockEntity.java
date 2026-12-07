package com.terrachem.mod.blockentity;

import com.terrachem.mod.block.MachineStatus;
import com.terrachem.mod.block.PyrolysisReactorBlock;
import com.terrachem.mod.multiblock.MultiblockReport;
import com.terrachem.mod.multiblock.MultiblockTopologyScanner;
import com.terrachem.mod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public class PyrolysisReactorBlockEntity extends AbstractChemicalMachineBlockEntity {
    public PyrolysisReactorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PYROLYSIS_REACTOR.get(), pos, state);
    }

    @Override
    public String getMachineTypeId() {
        return "pyrolysis";
    }

    @Override
    protected MultiblockReport scanTopology(Level level, BlockPos pos) {
        return MultiblockTopologyScanner.scanPyrolysis(level, pos);
    }

    @Override
    protected EnumProperty<MachineStatus> getStatusProperty() {
        return PyrolysisReactorBlock.STATUS;
    }

    @Override
    protected Component getMachineDisplayName() {
        return Component.translatable("block.terrachem.pyrolysis_reactor");
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PyrolysisReactorBlockEntity be) {
        be.tickMachine(level, pos, state);
    }
}
