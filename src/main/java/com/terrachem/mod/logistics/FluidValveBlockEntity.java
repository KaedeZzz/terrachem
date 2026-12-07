package com.terrachem.mod.logistics;

import com.terrachem.mod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Dual-mode Fluid Control Valve:
 * - Redstone Shutoff Mode (default): Pulls fluid from BACK -> pushes to FRONT unless powered by Redstone.
 * - Priority Overflow Mode (Shift+Right-Click): Only opens when upstream fluid source is >= 75% full!
 */
public class FluidValveBlockEntity extends BlockEntity {
    private int tickCounter = 0;

    public FluidValveBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FLUID_VALVE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FluidValveBlockEntity be) {
        be.tickCounter++;
        if (be.tickCounter % 5 != 0) return;

        Direction front = state.getValue(FluidValveBlock.FACING);
        Direction back = front.getOpposite();
        boolean overflowMode = state.getValue(FluidValveBlock.OVERFLOW);
        boolean powered = level.hasNeighborSignal(pos);

        IFluidHandler src = level.getCapability(Capabilities.FluidHandler.BLOCK, pos.relative(back), front);
        IFluidHandler dst = level.getCapability(Capabilities.FluidHandler.BLOCK, pos.relative(front), back);

        boolean shouldOpen;
        if (powered) {
            shouldOpen = false;
        } else if (!overflowMode) {
            shouldOpen = true;
        } else {
            shouldOpen = isSourceAboveOverflowThreshold(src);
        }

        if (state.getValue(FluidValveBlock.OPEN) != shouldOpen) {
            level.setBlock(pos, state.setValue(FluidValveBlock.OPEN, shouldOpen), Block.UPDATE_ALL);
        }

        if (shouldOpen && src != null && dst != null) {
            FluidStack sim = src.drain(500, IFluidHandler.FluidAction.SIMULATE);
            if (!sim.isEmpty()) {
                int accepted = dst.fill(sim, IFluidHandler.FluidAction.EXECUTE);
                if (accepted > 0) {
                    src.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
                }
            }
        }
    }

    private static boolean isSourceAboveOverflowThreshold(IFluidHandler src) {
        if (src == null) return false;
        for (int i = 0; i < src.getTanks(); i++) {
            int cap = src.getTankCapacity(i);
            if (cap > 0 && src.getFluidInTank(i).getAmount() >= (cap * 3) / 4) {
                return true;
            }
        }
        return false;
    }
}
