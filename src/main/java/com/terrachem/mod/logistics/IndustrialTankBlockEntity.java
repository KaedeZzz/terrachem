package com.terrachem.mod.logistics;

import com.terrachem.mod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.Nullable;

/**
 * Large 16,000 mB Industrial Fluid Buffer Tank:
 * - Stacks vertically (upper tanks gravity-drain into lower tanks).
 * - Emits Vanilla Redstone Comparator signal (0..15) proportional to fluid level.
 */
public class IndustrialTankBlockEntity extends BlockEntity {
    public static final int CAPACITY = 16000;

    private final FluidTank tank = new FluidTank(CAPACITY) {
        @Override
        protected void onContentsChanged() { setChanged(); }
    };

    private int tickCounter = 0;
    private int lastSignal = 0;

    public IndustrialTankBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.INDUSTRIAL_TANK.get(), pos, state);
    }

    public IFluidHandler getFluidHandler(@Nullable Direction side) { return tank; }
    public FluidTank getTank() { return tank; }

    public int getComparatorSignal() {
        if (tank.isEmpty()) return 0;
        return Math.max(1, (int) Math.round(15.0 * tank.getFluidAmount() / CAPACITY));
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, IndustrialTankBlockEntity be) {
        be.tickCounter++;
        // Gravity drain into stacked tank below
        if (be.tickCounter % 5 == 0 && !be.tank.isEmpty()) {
            if (level.getBlockEntity(pos.below()) instanceof IndustrialTankBlockEntity lower) {
                FluidStack sim = be.tank.drain(1000, IFluidHandler.FluidAction.SIMULATE);
                if (!sim.isEmpty()) {
                    int accepted = lower.tank.fill(sim, IFluidHandler.FluidAction.EXECUTE);
                    if (accepted > 0) be.tank.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
                }
            }
        }

        int sig = be.getComparatorSignal();
        if (sig != be.lastSignal) {
            be.lastSignal = sig;
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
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
