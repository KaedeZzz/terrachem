package com.terrachem.mod.blockentity;

import com.terrachem.mod.block.FractionatorBlock;
import com.terrachem.mod.block.MachineStatus;
import com.terrachem.mod.multiblock.MultiblockReport;
import com.terrachem.mod.multiblock.MultiblockTopologyScanner;
import com.terrachem.mod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public class FractionatorBlockEntity extends AbstractChemicalMachineBlockEntity {
    public FractionatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FRACTIONATOR.get(), pos, state);
    }

    @Override
    public String getMachineTypeId() {
        return "fractionation";
    }

    @Override
    protected MultiblockReport scanTopology(Level level, BlockPos pos) {
        return MultiblockTopologyScanner.scanFractionator(level, pos);
    }

    @Override
    protected EnumProperty<MachineStatus> getStatusProperty() {
        return FractionatorBlock.STATUS;
    }

    @Override
    protected Component getMachineDisplayName() {
        return Component.translatable("block.terrachem.fractionator");
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FractionatorBlockEntity be) {
        be.tickMachine(level, pos, state);
    }
}
