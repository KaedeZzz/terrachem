package com.terrachem.mod.logistics;

import com.terrachem.mod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/**
 * 1x1 Vertical Bucket Elevator Shaft (垂直斗式提升机):
 * - Lifts bulk solids straight up tall towers without needing huge conveyor ramps!
 * - Auto-pulls from adjacent belts/silos/ports if empty, relays upward through stacked elevator shafts,
 *   and ejects out the top (above or horizontally adjacent) into chutes, silos, belts, or multiblock ports.
 */
public class BucketElevatorBlockEntity extends BlockEntity {
    private static final int LIFT_TICKS = 4;

    private final ItemStackHandler buffer = new ItemStackHandler(1) {
        @Override
        public int getSlotLimit(int slot) { return 16; }
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }
    };

    private int tickCounter = 0;

    public BucketElevatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BUCKET_ELEVATOR.get(), pos, state);
    }

    public IItemHandler getItemHandler(@Nullable Direction side) { return buffer; }
    public ItemStackHandler getBuffer() { return buffer; }

    public void dropContents() {
        if (level == null) return;
        ItemStack st = buffer.getStackInSlot(0);
        if (!st.isEmpty()) {
            Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, st);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BucketElevatorBlockEntity be) {
        be.tickCounter++;
        if (be.tickCounter % LIFT_TICKS != 0) return;
        if (level.hasNeighborSignal(pos)) return;

        boolean hasElevatorBelow = level.getBlockEntity(pos.below()) instanceof BucketElevatorBlockEntity;
        boolean hasElevatorAbove = level.getBlockEntity(pos.above()) instanceof BucketElevatorBlockEntity;

        // Base segment pulls from horizontal neighbors if empty
        if (!hasElevatorBelow && be.buffer.getStackInSlot(0).isEmpty()) {
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos nb = pos.relative(dir);
                if (level.getBlockEntity(nb) instanceof BucketElevatorBlockEntity) continue;
                IItemHandler src = level.getCapability(Capabilities.ItemHandler.BLOCK, nb, dir.getOpposite());
                if (src != null) {
                    for (int i = 0; i < src.getSlots(); i++) {
                        ItemStack sim = src.extractItem(i, 8, true);
                        if (!sim.isEmpty()) {
                            ItemStack rem = be.buffer.insertItem(0, sim, false);
                            int moved = sim.getCount() - rem.getCount();
                            if (moved > 0) {
                                src.extractItem(i, moved, false);
                                break;
                            }
                        }
                    }
                    if (!be.buffer.getStackInSlot(0).isEmpty()) break;
                }
            }
        }

        ItemStack held = be.buffer.getStackInSlot(0);
        if (held.isEmpty()) return;

        // Try pushing UP first (into next elevator shaft, silo, or chute)
        IItemHandler aboveDst = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.above(), Direction.DOWN);
        if (aboveDst != null) {
            ItemStack rem = ItemHandlerHelper.insertItemStacked(aboveDst, held.copy(), false);
            if (rem.getCount() != held.getCount()) {
                be.buffer.setStackInSlot(0, rem);
                return;
            }
        }

        // Top segment ejects horizontally into adjacent chutes, conveyors, silos, or multiblock ports
        if (!hasElevatorAbove) {
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos nb = pos.relative(dir);
                if (level.getBlockEntity(nb) instanceof BucketElevatorBlockEntity) continue;
                IItemHandler dst = level.getCapability(Capabilities.ItemHandler.BLOCK, nb, dir.getOpposite());
                if (dst != null) {
                    ItemStack rem = ItemHandlerHelper.insertItemStacked(dst, held.copy(), false);
                    if (rem.getCount() != held.getCount()) {
                        be.buffer.setStackInSlot(0, rem);
                        if (rem.isEmpty()) return;
                        held = rem;
                    }
                }
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Buffer", buffer.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Buffer")) buffer.deserializeNBT(registries, tag.getCompound("Buffer"));
    }
}
