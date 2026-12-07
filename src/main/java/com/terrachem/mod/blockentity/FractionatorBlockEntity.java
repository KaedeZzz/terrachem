package com.terrachem.mod.blockentity;

import com.terrachem.mod.registry.ModBlockEntities;
import com.terrachem.mod.registry.ModFluids;
import com.terrachem.mod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Fractionation Column (精馏塔):
 * - 500 mB Crude Tar -> 1x Synthetic Fuel (主产物) + 1x Heavy Bitumen (副产物)
 * - 500 mB Bio-Ethanol -> 2x Synthetic Fuel (生物质路线替代!)
 * - Cold Biome Bonus: Natural condensation runs 2x faster in cold/snowy biomes!
 */
public class FractionatorBlockEntity extends BlockEntity {
    public static final int SLOT_FUEL_OUT = 0;
    public static final int SLOT_BITUMEN_OUT = 1;
    public static final int TANK_CAPACITY = 8000;
    public static final int PROCESS_TICKS = 100;

    private final FluidTank inputTank = new FluidTank(TANK_CAPACITY,
            fluid -> fluid.getFluid().isSame(ModFluids.CRUDE_TAR_SOURCE.get())
                    || fluid.getFluid().isSame(ModFluids.BIO_ETHANOL_SOURCE.get())) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    private final ItemStackHandler outputInventory = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private int progress = 0;

    public FractionatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FRACTIONATOR.get(), pos, state);
    }

    public IFluidHandler getFluidHandler(@Nullable Direction side) {
        return inputTank;
    }

    public IItemHandler getItemHandler(@Nullable Direction side) {
        return outputInventory;
    }

    public FluidTank getInputTank() { return inputTank; }
    public ItemStackHandler getOutputInventory() { return outputInventory; }
    public int getProgress() { return progress; }

    public boolean hasCryoBonus() {
        if (level == null) return false;
        Holder<Biome> biome = level.getBiome(worldPosition);
        return biome.value().getBaseTemperature() <= 0.15f;
    }

    public void dropContents() {
        if (level == null) return;
        SimpleContainer container = new SimpleContainer(outputInventory.getSlots());
        for (int i = 0; i < outputInventory.getSlots(); i++) {
            container.setItem(i, outputInventory.getStackInSlot(i));
        }
        Containers.dropContents(level, worldPosition, container);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FractionatorBlockEntity be) {
        if (be.canProcess()) {
            int speed = be.hasCryoBonus() ? 2 : 1;
            be.progress += speed;
            if (be.progress >= PROCESS_TICKS) {
                be.processBatch();
                be.progress = 0;
            }
            be.setChanged();
        } else if (be.progress > 0) {
            be.progress = 0;
            be.setChanged();
        }
    }

    private boolean canProcess() {
        FluidStack fluid = inputTank.getFluid();
        if (fluid.getAmount() < 500) return false;

        if (fluid.getFluid().isSame(ModFluids.CRUDE_TAR_SOURCE.get())) {
            return canFit(SLOT_FUEL_OUT, new ItemStack(ModItems.SYNTHETIC_FUEL.get(), 1))
                    && canFit(SLOT_BITUMEN_OUT, new ItemStack(ModItems.HEAVY_BITUMEN.get(), 1));
        } else if (fluid.getFluid().isSame(ModFluids.BIO_ETHANOL_SOURCE.get())) {
            return canFit(SLOT_FUEL_OUT, new ItemStack(ModItems.SYNTHETIC_FUEL.get(), 2));
        }
        return false;
    }

    private boolean canFit(int slot, ItemStack toAdd) {
        ItemStack existing = outputInventory.getStackInSlot(slot);
        return existing.isEmpty() || (ItemStack.isSameItemSameComponents(existing, toAdd)
                && existing.getCount() + toAdd.getCount() <= existing.getMaxStackSize());
    }

    private void addOutput(int slot, ItemStack toAdd) {
        ItemStack existing = outputInventory.getStackInSlot(slot);
        if (existing.isEmpty()) {
            outputInventory.setStackInSlot(slot, toAdd);
        } else {
            existing.grow(toAdd.getCount());
            outputInventory.setStackInSlot(slot, existing);
        }
    }

    private void processBatch() {
        FluidStack fluid = inputTank.getFluid();
        if (fluid.getFluid().isSame(ModFluids.CRUDE_TAR_SOURCE.get())) {
            inputTank.drain(500, IFluidHandler.FluidAction.EXECUTE);
            addOutput(SLOT_FUEL_OUT, new ItemStack(ModItems.SYNTHETIC_FUEL.get(), 1));
            addOutput(SLOT_BITUMEN_OUT, new ItemStack(ModItems.HEAVY_BITUMEN.get(), 1));
        } else if (fluid.getFluid().isSame(ModFluids.BIO_ETHANOL_SOURCE.get())) {
            inputTank.drain(500, IFluidHandler.FluidAction.EXECUTE);
            addOutput(SLOT_FUEL_OUT, new ItemStack(ModItems.SYNTHETIC_FUEL.get(), 2));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("InputTank", inputTank.writeToNBT(registries, new CompoundTag()));
        tag.put("OutputInv", outputInventory.serializeNBT(registries));
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("InputTank")) {
            inputTank.readFromNBT(registries, tag.getCompound("InputTank"));
        }
        if (tag.contains("OutputInv")) {
            outputInventory.deserializeNBT(registries, tag.getCompound("OutputInv"));
        }
        progress = tag.getInt("Progress");
    }
}
