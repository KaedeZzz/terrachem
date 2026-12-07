package com.terrachem.mod.menu;

import com.terrachem.mod.blockentity.ChemicalMachineAccess;
import com.terrachem.mod.registry.ModMenuTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * Unified container menu for modular TerraChem chemical controllers (Pyrolysis, Fractionator, Fermenter).
 * Exposes 3 machine slots (input, primary output, secondary output) + live fluid/topology telemetry via ContainerData.
 */
public class IndustrialMachineMenu extends AbstractContainerMenu {
    public static final int DATA_COUNT = 12;
    public static final int IDX_PROGRESS = 0;
    public static final int IDX_MAX_PROGRESS = 1;
    public static final int IDX_STATUS = 2;
    public static final int IDX_SPEED_X10 = 3;
    public static final int IDX_MODULES = 4;
    public static final int IDX_IN_FLUID_AMT = 5;
    public static final int IDX_IN_FLUID_CAP = 6;
    public static final int IDX_IN_FLUID_ID = 7;
    public static final int IDX_OUT_FLUID_AMT = 8;
    public static final int IDX_OUT_FLUID_CAP = 9;
    public static final int IDX_OUT_FLUID_ID = 10;
    public static final int IDX_VALID = 11;

    private final BlockPos blockPos;
    private final BlockEntity blockEntity;
    private final ContainerData data;

    public IndustrialMachineMenu(int windowId, Inventory playerInv, FriendlyByteBuf extraData) {
        this(windowId, playerInv, playerInv.player.level().getBlockEntity(extraData.readBlockPos()), new SimpleContainerData(DATA_COUNT));
    }

    public IndustrialMachineMenu(int windowId, Inventory playerInv, BlockEntity be, ContainerData data) {
        super(ModMenuTypes.INDUSTRIAL_MACHINE.get(), windowId);
        this.blockEntity = be;
        this.blockPos = be != null ? be.getBlockPos() : BlockPos.ZERO;
        this.data = data;

        if (be instanceof ChemicalMachineAccess machine) {
            IItemHandler handler = machine.getGuiItemHandler();
            // Slot 0: Item Input (left-center)
            addSlot(new SlotItemHandler(handler, 0, 56, 46));
            // Slot 1: Primary Output (right-center top)
            addSlot(new SlotItemHandler(handler, 1, 114, 36) {
                @Override
                public boolean mayPlace(ItemStack stack) { return false; }
            });
            // Slot 2: Secondary Output (right-center bottom)
            addSlot(new SlotItemHandler(handler, 2, 114, 56) {
                @Override
                public boolean mayPlace(ItemStack stack) { return false; }
            });
        }

        // Player Inventory (3 rows x 9)
        int invTop = 104;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, invTop + row * 18));
            }
        }
        // Hotbar
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, 8 + col * 18, invTop + 58));
        }

        addDataSlots(data);
    }

    public BlockEntity getBlockEntity() { return blockEntity; }
    public BlockPos getBlockPos() { return blockPos; }
    public ContainerData getData() { return data; }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            int machineSlots = 3;
            if (index < machineSlots) {
                if (!moveItemStackTo(stack, machineSlots, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!moveItemStackTo(stack, 0, 1, false)) {
                    return ItemStack.EMPTY;
                }
            }
            if (stack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        if (blockEntity == null || blockEntity.isRemoved()) return false;
        return player.distanceToSqr(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5) <= 64.0;
    }
}
