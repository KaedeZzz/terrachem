package com.terrachem.mod.logistics;

import com.terrachem.mod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Bulk Industrial Metal Storage Silo (27 slots = 1,728 items per block):
 * - Stacks vertically: upper silo segments gravity-feed items downward into lower silos!
 * - Outputs Vanilla Redstone Comparator signal (0..15) proportional to fill level.
 */
public class StorageSiloBlockEntity extends BlockEntity {
    public static final int SLOTS = 27;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }
    };

    private int tickCounter = 0;
    private int lastSignal = 0;

    public StorageSiloBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STORAGE_SILO.get(), pos, state);
    }

    public IItemHandler getItemHandler(@Nullable Direction side) { return inventory; }
    public ItemStackHandler getInventory() { return inventory; }

    public int getTotalItemCount() {
        int total = 0;
        for (int i = 0; i < SLOTS; i++) {
            total += inventory.getStackInSlot(i).getCount();
        }
        return total;
    }

    public int getComparatorSignal() {
        float fill = 0f;
        for (int i = 0; i < SLOTS; i++) {
            ItemStack st = inventory.getStackInSlot(i);
            if (!st.isEmpty()) {
                fill += (float) st.getCount() / (float) st.getMaxStackSize();
            }
        }
        if (fill <= 0f) return 0;
        return Math.max(1, Math.min(15, (int) Math.floor((fill / SLOTS) * 14f) + 1));
    }

    public void dropContents() {
        if (level == null) return;
        SimpleContainer c = new SimpleContainer(SLOTS);
        for (int i = 0; i < SLOTS; i++) c.setItem(i, inventory.getStackInSlot(i));
        Containers.dropContents(level, worldPosition, c);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, StorageSiloBlockEntity be) {
        be.tickCounter++;
        // Gravity-feed into stacked Silo directly below
        if (be.tickCounter % 6 == 0 && level.getBlockEntity(pos.below()) instanceof StorageSiloBlockEntity lower) {
            for (int i = 0; i < SLOTS; i++) {
                ItemStack st = be.inventory.getStackInSlot(i);
                if (!st.isEmpty()) {
                    ItemStack toMove = st.copyWithCount(Math.min(16, st.getCount()));
                    ItemStack rem = ItemHandlerHelper.insertItemStacked(lower.inventory, toMove, false);
                    int moved = toMove.getCount() - rem.getCount();
                    if (moved > 0) {
                        be.inventory.extractItem(i, moved, false);
                        break;
                    }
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
        tag.put("Inventory", inventory.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Inventory")) inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
    }
}
