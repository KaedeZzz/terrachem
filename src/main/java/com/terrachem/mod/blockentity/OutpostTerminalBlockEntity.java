package com.terrachem.mod.blockentity;

import com.terrachem.mod.block.MachineStatus;
import com.terrachem.mod.block.OutpostTerminalBlock;
import com.terrachem.mod.data.TerraChemSavedData;
import com.terrachem.mod.registry.ModBlockEntities;
import com.terrachem.mod.registry.ModFluids;
import com.terrachem.mod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Outpost Supply Terminal (前哨供应终端 - 内需流量引擎):
 * - Consumes steady flows of Fuel (Synthetic Fuel / Coke) and Nutrient (Nutrient Solution fluid or Nutrient Pack).
 * - Reports continuous throughput fulfillment every 5 seconds (100 ticks) to TerraChemSavedData.
 * - Emits Vanilla Redstone Comparator signal (0..15) proportional to SUPPLY DEFICIT so vanilla redstone can auto-start factories!
 */
public class OutpostTerminalBlockEntity extends BlockEntity {
    public static final int SLOT_FUEL = 0;
    public static final int SLOT_NUTRIENT_PACK = 1;
    public static final int FUEL_BUFFER_MAX = 2000;
    public static final int NUTRIENT_TANK_MAX = 8000;
    private static final int CYCLE_TICKS = 100; // 5 seconds per flow cycle

    private final ItemStackHandler inventory = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == SLOT_FUEL) return isFuelItem(stack);
            if (slot == SLOT_NUTRIENT_PACK) return stack.is(ModItems.NUTRIENT_PACK.get());
            return false;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final FluidTank nutrientTank = new FluidTank(NUTRIENT_TANK_MAX,
            fluid -> fluid.getFluid().isSame(ModFluids.NUTRIENT_SOLUTION_SOURCE.get())) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    private int fuelBuffer = 0;
    private int tickCounter = 0;
    private int lastRedstoneSignal = 0;

    public OutpostTerminalBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.OUTPOST_TERMINAL.get(), pos, state);
    }

    public static boolean isFuelItem(ItemStack stack) {
        return stack.is(ModItems.SYNTHETIC_FUEL.get()) || stack.is(ModItems.COKE.get());
    }

    public IItemHandler getItemHandler(@Nullable Direction side) { return inventory; }
    public IFluidHandler getFluidHandler(@Nullable Direction side) { return nutrientTank; }
    public ItemStackHandler getInventory() { return inventory; }
    public FluidTank getNutrientTank() { return nutrientTank; }
    public int getFuelBuffer() { return fuelBuffer; }

    /**
     * Comparator output (0..15) represents SUPPLY DEFICIT:
     * 15 = critically low fuel or nutrient (turn ON production!), 0 = fully buffered (standby).
     */
    public int getDeficitComparatorSignal() {
        double fuelFill = Math.min(1.0, (double) fuelBuffer / (double) FUEL_BUFFER_MAX);
        double nutFill = Math.min(1.0, (double) nutrientTank.getFluidAmount() / (double) NUTRIENT_TANK_MAX);
        double worstFill = Math.min(fuelFill, nutFill);
        double deficit = 1.0 - worstFill;
        return (int) Math.round(deficit * 15.0);
    }

    public void dropContents() {
        if (level == null) return;
        SimpleContainer container = new SimpleContainer(inventory.getSlots());
        for (int i = 0; i < inventory.getSlots(); i++) {
            container.setItem(i, inventory.getStackInSlot(i));
        }
        Containers.dropContents(level, worldPosition, container);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, OutpostTerminalBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        // Absorb solid fuel items into fuel buffer
        ItemStack fuelStack = be.inventory.getStackInSlot(SLOT_FUEL);
        if (!fuelStack.isEmpty()) {
            int value = fuelStack.is(ModItems.SYNTHETIC_FUEL.get()) ? 200 : 100;
            if (be.fuelBuffer + value <= FUEL_BUFFER_MAX) {
                be.inventory.extractItem(SLOT_FUEL, 1, false);
                be.fuelBuffer += value;
                be.setChanged();
            }
        }

        // Absorb packaged nutrient packs into nutrient fluid buffer
        ItemStack packStack = be.inventory.getStackInSlot(SLOT_NUTRIENT_PACK);
        if (!packStack.isEmpty() && be.nutrientTank.getSpace() >= 250) {
            be.inventory.extractItem(SLOT_NUTRIENT_PACK, 1, false);
            be.nutrientTank.fill(new FluidStack(ModFluids.NUTRIENT_SOLUTION_SOURCE.get(), 250), IFluidHandler.FluidAction.EXECUTE);
        }

        be.tickCounter++;
        if (be.tickCounter >= CYCLE_TICKS) {
            be.tickCounter = 0;
            TerraChemSavedData data = TerraChemSavedData.get(serverLevel);
            int tier = data.getOutpostLevel();

            int fuelDemand = 50 * tier;
            int fuelSupplied = Math.min(be.fuelBuffer, fuelDemand);
            be.fuelBuffer -= fuelSupplied;
            int fuelPct = (fuelSupplied * 100) / fuelDemand;

            int nutDemand = 125 * tier;
            FluidStack drained = be.nutrientTank.drain(nutDemand, IFluidHandler.FluidAction.EXECUTE);
            int nutPct = (drained.getAmount() * 100) / nutDemand;

            data.recordOutpostCycle(fuelPct, nutPct);
            int avg = (fuelPct + nutPct) / 2;
            MachineStatus status = avg >= 80 ? MachineStatus.RUNNING : (avg >= 40 ? MachineStatus.IDLE : MachineStatus.BLOCKED);
            if (state.hasProperty(OutpostTerminalBlock.STATUS) && state.getValue(OutpostTerminalBlock.STATUS) != status) {
                level.setBlock(pos, state.setValue(OutpostTerminalBlock.STATUS, status), net.minecraft.world.level.block.Block.UPDATE_ALL);
            }
            be.setChanged();
        }

        int newSignal = be.getDeficitComparatorSignal();
        if (newSignal != be.lastRedstoneSignal) {
            be.lastRedstoneSignal = newSignal;
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.put("NutrientTank", nutrientTank.writeToNBT(registries, new CompoundTag()));
        tag.putInt("FuelBuffer", fuelBuffer);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Inventory")) {
            inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        }
        if (tag.contains("NutrientTank")) {
            nutrientTank.readFromNBT(registries, tag.getCompound("NutrientTank"));
        }
        fuelBuffer = tag.getInt("FuelBuffer");
    }
}
