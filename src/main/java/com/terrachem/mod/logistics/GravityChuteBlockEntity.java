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
 * Unpowered Gravity Chute with Redstone Shutoff Gate (重力溜槽):
 * Pulls bulk items from UP and drops/inserts straight DOWN into multiblocks, silos, or belts.
 * Closes its internal gate when powered by Redstone.
 */
public class GravityChuteBlockEntity extends BlockEntity {
    private static final int STEP_TICKS = 4;

    private final ItemStackHandler buffer = new ItemStackHandler(1) {
        @Override
        public int getSlotLimit(int slot) { return 16; }
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }
    };

    private int tickCounter = 0;

    public GravityChuteBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GRAVITY_CHUTE.get(), pos, state);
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

    public static void serverTick(Level level, BlockPos pos, BlockState state, GravityChuteBlockEntity be) {
        be.tickCounter++;
        if (be.tickCounter % STEP_TICKS != 0) return;
        if (level.hasNeighborSignal(pos)) return;

        // Pull from container directly above if empty
        if (be.buffer.getStackInSlot(0).isEmpty()) {
            IItemHandler upSrc = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.above(), Direction.DOWN);
            if (upSrc != null) {
                for (int i = 0; i < upSrc.getSlots(); i++) {
                    ItemStack sim = upSrc.extractItem(i, 8, true);
                    if (!sim.isEmpty()) {
                        ItemStack rem = be.buffer.insertItem(0, sim, false);
                        int moved = sim.getCount() - rem.getCount();
                        if (moved > 0) {
                            upSrc.extractItem(i, moved, false);
                            break;
                        }
                    }
                }
            }
        }

        // Drop/insert straight down
        ItemStack held = be.buffer.getStackInSlot(0);
        if (!held.isEmpty()) {
            IItemHandler downDst = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.below(), Direction.UP);
            if (downDst != null) {
                ItemStack rem = ItemHandlerHelper.insertItemStacked(downDst, held.copy(), false);
                if (rem.getCount() != held.getCount()) {
                    be.buffer.setStackInSlot(0, rem);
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
