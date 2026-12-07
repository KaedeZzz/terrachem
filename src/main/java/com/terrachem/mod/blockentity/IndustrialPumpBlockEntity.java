package com.terrachem.mod.blockentity;

import com.terrachem.mod.block.IndustrialPumpBlock;
import com.terrachem.mod.block.MachineStatus;
import com.terrachem.mod.multiblock.MultiblockReport;
import com.terrachem.mod.multiblock.MultiblockTopologyScanner;
import com.terrachem.mod.registry.ModBlockEntities;
import com.terrachem.mod.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Physical-topology Industrial Pump Station:
 * - Motor controller must stay DRY above water.
 * - Connects downward (directly or via vertical Industrial Pipes) to submerged Intake Grates.
 * - Each submerged Intake Grate adds +250 mB/s (up to 1000 mB/s); Ocean/Beach -> Brine, elsewhere -> Fresh Water.
 */
public class IndustrialPumpBlockEntity extends BlockEntity {
    public static final int TANK_CAPACITY = 8000;
    private static final int PUMP_INTERVAL_TICKS = 20;

    private final FluidTank tank = new FluidTank(TANK_CAPACITY) {
        @Override
        protected void onContentsChanged() { setChanged(); }
    };

    private int tickCounter = 0;
    private MachineStatus currentStatus = MachineStatus.IDLE;
    private MultiblockReport lastReport = MultiblockReport.invalid("正在扫描水下滤网...", Set.of());

    public IndustrialPumpBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.INDUSTRIAL_PUMP.get(), pos, state);
    }

    public IFluidHandler getFluidHandler(@Nullable Direction side) { return tank; }
    public FluidTank getTank() { return tank; }
    public MultiblockReport getLastReport() { return lastReport; }

    public boolean isBrineBiome() {
        if (level == null) return false;
        Holder<Biome> biome = level.getBiome(worldPosition);
        return biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, IndustrialPumpBlockEntity be) {
        be.tickCounter++;
        if (be.tickCounter == 1 || be.tickCounter % 20 == 0) {
            be.lastReport = MultiblockTopologyScanner.scanPumpStation(level, pos);
        }

        MachineStatus nextStatus;
        if (!be.lastReport.valid()) {
            nextStatus = MachineStatus.BLOCKED;
        } else {
            if (be.tickCounter % PUMP_INTERVAL_TICKS == 0) {
                int grates = Math.max(1, be.lastReport.primaryModuleCount());
                Fluid targetFluid = be.isBrineBiome() ? ModFluids.BRINE_SOURCE.get() : Fluids.WATER;
                be.tank.fill(new FluidStack(targetFluid, grates * 250), IFluidHandler.FluidAction.EXECUTE);
            }
            nextStatus = be.tank.getSpace() < 250 ? MachineStatus.IDLE : MachineStatus.RUNNING;
        }

        if (nextStatus != be.currentStatus) {
            be.currentStatus = nextStatus;
            if (state.hasProperty(IndustrialPumpBlock.STATUS) && state.getValue(IndustrialPumpBlock.STATUS) != nextStatus) {
                level.setBlock(pos, state.setValue(IndustrialPumpBlock.STATUS, nextStatus), Block.UPDATE_ALL);
            }
        }

        // Push fluid outward (horizontal & UP; never back down the intake pipe!)
        if (be.tickCounter % 10 == 0 && !be.tank.isEmpty()) {
            for (Direction dir : Direction.values()) {
                if (dir == Direction.DOWN) continue;
                BlockPos targetPos = pos.relative(dir);
                IFluidHandler neighbor = level.getCapability(Capabilities.FluidHandler.BLOCK, targetPos, dir.getOpposite());
                if (neighbor != null && !(level.getBlockEntity(targetPos) instanceof IndustrialPumpBlockEntity)) {
                    FluidStack simDrain = be.tank.drain(500, IFluidHandler.FluidAction.SIMULATE);
                    if (!simDrain.isEmpty()) {
                        int accepted = neighbor.fill(simDrain, IFluidHandler.FluidAction.EXECUTE);
                        if (accepted > 0) {
                            be.tank.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
                            if (be.tank.isEmpty()) break;
                        }
                    }
                }
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Tank")) tank.readFromNBT(registries, tag.getCompound("Tank"));
    }
}
