package com.terrachem.mod.blockentity;

import com.terrachem.mod.block.FermenterBlock;
import com.terrachem.mod.block.MachineStatus;
import com.terrachem.mod.multiblock.MultiblockReport;
import com.terrachem.mod.multiblock.MultiblockTopologyScanner;
import com.terrachem.mod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public class FermenterBlockEntity extends AbstractChemicalMachineBlockEntity {
    public FermenterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FERMENTER.get(), pos, state);
    }

    @Override
    public String getMachineTypeId() {
        return "fermentation";
    }

    @Override
    protected MultiblockReport scanTopology(Level level, BlockPos pos) {
        return MultiblockTopologyScanner.scanFermenter(level, pos);
    }

    @Override
    protected EnumProperty<MachineStatus> getStatusProperty() {
        return FermenterBlock.STATUS;
    }

    @Override
    protected Component getMachineDisplayName() {
        return Component.translatable("block.terrachem.fermenter");
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FermenterBlockEntity be) {
        be.tickMachine(level, pos, state);
    }
}
