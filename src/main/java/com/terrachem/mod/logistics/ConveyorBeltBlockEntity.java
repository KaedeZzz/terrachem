package com.terrachem.mod.logistics;

import com.terrachem.mod.multiblock.MultiblockPortBlockEntity;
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
 * Mixed-Bus Stainless-Steel Slat Conveyor (工业钢板链输送线):
 * - Supports mixed items traveling along one clean trunk line.
 * - Automatically diverts matching ingredients into adjacent recipe-filtered Item Ports / Controllers / Outpost / Orbital Pad!
 * - Non-matching items cleanly keep moving forward along FACING.
 * - Halts when powered by Redstone.
 */
public class ConveyorBeltBlockEntity extends BlockEntity {
    private static final int STEP_TICKS = 6;

    private final ItemStackHandler buffer = new ItemStackHandler(1) {
        @Override
        public int getSlotLimit(int slot) { return 8; }
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }
    };

    private int tickCounter = 0;

    public ConveyorBeltBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CONVEYOR_BELT.get(), pos, state);
    }

    public IItemHandler getItemHandler(@Nullable Direction side) { return buffer; }
    public ItemStackHandler getBuffer() { return buffer; }

    public void dropContents() {
        if (level == null) return;
        ItemStack st = buffer.getStackInSlot(0);
        if (!st.isEmpty()) {
            Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.4, worldPosition.getZ() + 0.5, st);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ConveyorBeltBlockEntity be) {
        be.tickCounter++;
        if (be.tickCounter % STEP_TICKS != 0) return;
        if (level.hasNeighborSignal(pos)) return;

        Direction facing = state.getValue(ConveyorBeltBlock.FACING);
        Direction back = facing.getOpposite();

        // 1. If buffer is empty, pull from a non-belt IItemHandler behind (machine output / silo / port)
        if (be.buffer.getStackInSlot(0).isEmpty()) {
            BlockPos backPos = pos.relative(back);
            if (!(level.getBlockEntity(backPos) instanceof ConveyorBeltBlockEntity)) {
                IItemHandler src = level.getCapability(Capabilities.ItemHandler.BLOCK, backPos, facing);
                if (src != null) {
                    for (int i = 0; i < src.getSlots(); i++) {
                        ItemStack sim = src.extractItem(i, 4, true);
                        if (!sim.isEmpty()) {
                            ItemStack rem = be.buffer.insertItem(0, sim, false);
                            int moved = sim.getCount() - rem.getCount();
                            if (moved > 0) {
                                src.extractItem(i, moved, false);
                                break;
                            }
                        }
                    }
                }
            }
        }

        // 2. Push held item: first try side-adjacent filtered Ports / Machines, then move forward along FACING
        ItemStack held = be.buffer.getStackInSlot(0);
        if (held.isEmpty()) return;

        // Check left/right adjacent recipe-filtered ports or terminals first (mixed-bus auto-sort!)
        Direction[] sideOrder = {facing.getClockWise(), facing.getCounterClockWise()};
        for (Direction sideDir : sideOrder) {
            BlockPos sidePos = pos.relative(sideDir);
            BlockEntity sideBe = level.getBlockEntity(sidePos);
            if (sideBe instanceof MultiblockPortBlockEntity
                    || sideBe instanceof com.terrachem.mod.blockentity.AbstractChemicalMachineBlockEntity
                    || sideBe instanceof com.terrachem.mod.blockentity.OutpostTerminalBlockEntity
                    || sideBe instanceof com.terrachem.mod.blockentity.OrbitalLaunchPadBlockEntity) {
                IItemHandler dst = level.getCapability(Capabilities.ItemHandler.BLOCK, sidePos, sideDir.getOpposite());
                if (dst != null) {
                    ItemStack rem = ItemHandlerHelper.insertItemStacked(dst, held.copy(), false);
                    if (rem.getCount() != held.getCount()) {
                        be.buffer.setStackInSlot(0, rem);
                        held = rem;
                        if (held.isEmpty()) return;
                    }
                }
            }
        }

        // Move forward along FACING (into next belt, bucket elevator, silo, port, or machine)
        BlockPos frontPos = pos.relative(facing);
        IItemHandler frontDst = level.getCapability(Capabilities.ItemHandler.BLOCK, frontPos, back);
        if (frontDst != null) {
            ItemStack rem = ItemHandlerHelper.insertItemStacked(frontDst, held.copy(), false);
            if (rem.getCount() != held.getCount()) {
                be.buffer.setStackInSlot(0, rem);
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
