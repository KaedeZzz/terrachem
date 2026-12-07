package com.terrachem.mod.logistics;

import com.terrachem.mod.blockentity.IndustrialPumpBlockEntity;
import com.terrachem.mod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.Nullable;

/**
 * 3D Overhead Industrial Fluid Pipe segment (1,000 mB internal buffer):
 * - Equalizes fluid smoothly across connected pipe networks.
 * - Pushes fluid cleanly into connected machines, ports, tanks, and valves.
 */
public class IndustrialPipeBlockEntity extends BlockEntity {
    public static final int CAPACITY = 1000;
    private static final int TRANSFER_PER_STEP = 250;

    private final FluidTank tank = new FluidTank(CAPACITY) {
        @Override
        protected void onContentsChanged() { setChanged(); }
    };

    private int tickCounter = 0;

    public IndustrialPipeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.INDUSTRIAL_PIPE.get(), pos, state);
    }

    public IFluidHandler getFluidHandler(@Nullable Direction side) { return tank; }
    public FluidTank getTank() { return tank; }

    public static void serverTick(Level level, BlockPos pos, BlockState state, IndustrialPipeBlockEntity be) {
        be.tickCounter++;
        if (be.tickCounter % 4 != 0 || be.tank.isEmpty()) return;

        // First push into non-pipe fluid destinations (machines, tanks, ports, valves)
        for (Direction dir : Direction.values()) {
            if (be.tank.isEmpty()) break;
            BlockPos nbPos = pos.relative(dir);
            BlockEntity nbBe = level.getBlockEntity(nbPos);
            if (nbBe instanceof IndustrialPipeBlockEntity || nbBe instanceof IndustrialPumpBlockEntity) continue;
            IFluidHandler target = level.getCapability(Capabilities.FluidHandler.BLOCK, nbPos, dir.getOpposite());
            if (target != null) {
                FluidStack sim = be.tank.drain(TRANSFER_PER_STEP, IFluidHandler.FluidAction.SIMULATE);
                if (!sim.isEmpty()) {
                    int accepted = target.fill(sim, IFluidHandler.FluidAction.EXECUTE);
                    if (accepted > 0) {
                        be.tank.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
                    }
                }
            }
        }

        // Then equalize with adjacent pipe segments that hold less fluid
        if (!be.tank.isEmpty()) {
            for (Direction dir : Direction.values()) {
                if (be.tank.isEmpty()) break;
                BlockPos nbPos = pos.relative(dir);
                if (level.getBlockEntity(nbPos) instanceof IndustrialPipeBlockEntity nbPipe) {
                    int diff = be.tank.getFluidAmount() - nbPipe.tank.getFluidAmount();
                    if (diff > 20) {
                        int move = Math.min(TRANSFER_PER_STEP, diff / 2);
                        FluidStack sim = be.tank.drain(move, IFluidHandler.FluidAction.SIMULATE);
                        if (!sim.isEmpty()) {
                            int accepted = nbPipe.tank.fill(sim, IFluidHandler.FluidAction.EXECUTE);
                            if (accepted > 0) {
                                be.tank.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
                            }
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
