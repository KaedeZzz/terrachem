package com.terrachem.mod.blockentity;

import com.terrachem.mod.registry.ModBlockEntities;
import com.terrachem.mod.registry.ModFluids;
import com.terrachem.mod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Basic Fermenter (基础发酵罐):
 * Bridges Vanilla crop farms into TerraChem's chemical supply chain:
 * - 2x Sugar Cane + 250 mB Water -> 250 mB Bio-Ethanol (can refine into Synthetic Fuel!)
 * - 2x Wheat/Potato/Carrot/Beetroot + 250 mB Water -> 250 mB Nutrient Solution + 1x Nutrient Pack (feeds Outpost!)
 * Auto-pushes output fluid to adjacent Outpost Terminal or Fractionator!
 */
public class FermenterBlockEntity extends BlockEntity {
    public static final int SLOT_CROP_IN = 0;
    public static final int SLOT_PACK_OUT = 1;
    public static final int TANK_CAPACITY = 8000;
    public static final int PROCESS_TICKS = 80;

    private final ItemStackHandler inventory = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == SLOT_CROP_IN && isValidCrop(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final IItemHandler sidedItemHandler = new IItemHandler() {
        @Override
        public int getSlots() { return inventory.getSlots(); }
        @Override
        public ItemStack getStackInSlot(int slot) { return inventory.getStackInSlot(slot); }
        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != SLOT_CROP_IN) return stack;
            return inventory.insertItem(slot, stack, simulate);
        }
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != SLOT_PACK_OUT) return ItemStack.EMPTY;
            return inventory.extractItem(slot, amount, simulate);
        }
        @Override
        public int getSlotLimit(int slot) { return inventory.getSlotLimit(slot); }
        @Override
        public boolean isItemValid(int slot, ItemStack stack) { return slot == SLOT_CROP_IN && isValidCrop(stack); }
    };

    private final FluidTank waterTank = new FluidTank(TANK_CAPACITY,
            fluid -> fluid.getFluid().isSame(Fluids.WATER)) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    private final FluidTank outputTank = new FluidTank(TANK_CAPACITY) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    private final IFluidHandler combinedFluidHandler = new IFluidHandler() {
        @Override
        public int getTanks() { return 2; }
        @Override
        public FluidStack getFluidInTank(int tank) {
            return tank == 0 ? waterTank.getFluid() : outputTank.getFluid();
        }
        @Override
        public int getTankCapacity(int tank) { return TANK_CAPACITY; }
        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return tank == 0 && stack.getFluid().isSame(Fluids.WATER);
        }
        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return waterTank.fill(resource, action);
        }
        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return outputTank.drain(resource, action);
        }
        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return outputTank.drain(maxDrain, action);
        }
    };

    private int progress = 0;
    private int tickCounter = 0;

    public FermenterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FERMENTER.get(), pos, state);
    }

    public static boolean isSugarCrop(ItemStack stack) {
        return stack.is(Items.SUGAR_CANE);
    }

    public static boolean isNutrientCrop(ItemStack stack) {
        return stack.is(Items.WHEAT) || stack.is(Items.POTATO) || stack.is(Items.CARROT) || stack.is(Items.BEETROOT);
    }

    public static boolean isValidCrop(ItemStack stack) {
        return isSugarCrop(stack) || isNutrientCrop(stack);
    }

    public IItemHandler getItemHandler(@Nullable Direction side) { return sidedItemHandler; }
    public IFluidHandler getFluidHandler(@Nullable Direction side) { return combinedFluidHandler; }
    public ItemStackHandler getInventory() { return inventory; }
    public FluidTank getWaterTank() { return waterTank; }
    public FluidTank getOutputTank() { return outputTank; }
    public int getProgress() { return progress; }

    public void dropContents() {
        if (level == null) return;
        SimpleContainer container = new SimpleContainer(inventory.getSlots());
        for (int i = 0; i < inventory.getSlots(); i++) {
            container.setItem(i, inventory.getStackInSlot(i));
        }
        Containers.dropContents(level, worldPosition, container);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FermenterBlockEntity be) {
        be.tickCounter++;
        ItemStack crop = be.inventory.getStackInSlot(SLOT_CROP_IN);
        if (be.canProcess(crop)) {
            be.progress++;
            if (be.progress >= PROCESS_TICKS) {
                be.processCrop(crop);
                be.progress = 0;
            }
            be.setChanged();
        } else if (be.progress > 0) {
            be.progress = 0;
            be.setChanged();
        }

        // Auto-push output fluid (Bio-Ethanol or Nutrient Solution) to adjacent machines
        if (be.tickCounter % 10 == 0 && !be.outputTank.isEmpty()) {
            for (Direction dir : Direction.values()) {
                BlockPos targetPos = pos.relative(dir);
                BlockEntity targetBe = level.getBlockEntity(targetPos);
                if (targetBe instanceof FermenterBlockEntity || targetBe instanceof IndustrialPumpBlockEntity) {
                    continue;
                }
                IFluidHandler neighbor = level.getCapability(Capabilities.FluidHandler.BLOCK, targetPos, dir.getOpposite());
                if (neighbor != null) {
                    FluidStack simDrain = be.outputTank.drain(500, IFluidHandler.FluidAction.SIMULATE);
                    if (!simDrain.isEmpty()) {
                        int accepted = neighbor.fill(simDrain, IFluidHandler.FluidAction.EXECUTE);
                        if (accepted > 0) {
                            be.outputTank.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
                            if (be.outputTank.isEmpty()) break;
                        }
                    }
                }
            }
        }
    }

    private boolean canProcess(ItemStack crop) {
        if (crop.getCount() < 2 || waterTank.getFluidAmount() < 250) return false;
        if (isSugarCrop(crop)) {
            FluidStack prod = new FluidStack(ModFluids.BIO_ETHANOL_SOURCE.get(), 250);
            return outputTank.fill(prod, IFluidHandler.FluidAction.SIMULATE) == 250;
        }
        if (isNutrientCrop(crop)) {
            FluidStack prod = new FluidStack(ModFluids.NUTRIENT_SOLUTION_SOURCE.get(), 250);
            if (outputTank.fill(prod, IFluidHandler.FluidAction.SIMULATE) < 250) return false;
            ItemStack outSlot = inventory.getStackInSlot(SLOT_PACK_OUT);
            return outSlot.isEmpty() || (outSlot.is(ModItems.NUTRIENT_PACK.get()) && outSlot.getCount() < outSlot.getMaxStackSize());
        }
        return false;
    }

    private void processCrop(ItemStack crop) {
        waterTank.drain(250, IFluidHandler.FluidAction.EXECUTE);
        if (isSugarCrop(crop)) {
            inventory.extractItem(SLOT_CROP_IN, 2, false);
            outputTank.fill(new FluidStack(ModFluids.BIO_ETHANOL_SOURCE.get(), 250), IFluidHandler.FluidAction.EXECUTE);
        } else if (isNutrientCrop(crop)) {
            inventory.extractItem(SLOT_CROP_IN, 2, false);
            outputTank.fill(new FluidStack(ModFluids.NUTRIENT_SOLUTION_SOURCE.get(), 250), IFluidHandler.FluidAction.EXECUTE);
            ItemStack outSlot = inventory.getStackInSlot(SLOT_PACK_OUT);
            if (outSlot.isEmpty()) {
                inventory.setStackInSlot(SLOT_PACK_OUT, new ItemStack(ModItems.NUTRIENT_PACK.get(), 1));
            } else {
                outSlot.grow(1);
                inventory.setStackInSlot(SLOT_PACK_OUT, outSlot);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.put("WaterTank", waterTank.writeToNBT(registries, new CompoundTag()));
        tag.put("OutputTank", outputTank.writeToNBT(registries, new CompoundTag()));
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Inventory")) {
            inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        }
        if (tag.contains("WaterTank")) {
            waterTank.readFromNBT(registries, tag.getCompound("WaterTank"));
        }
        if (tag.contains("OutputTank")) {
            outputTank.readFromNBT(registries, tag.getCompound("OutputTank"));
        }
        progress = tag.getInt("Progress");
    }
}
