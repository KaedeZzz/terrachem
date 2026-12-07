package com.terrachem.mod.blockentity;

import com.terrachem.mod.registry.ModBlockEntities;
import com.terrachem.mod.registry.ModFluids;
import com.terrachem.mod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Pyrolysis Reactor (热解反应釜):
 * - Coal -> Coke + 250 mB Crude Tar
 * - Burnable Logs -> Charcoal + 150 mB Crude Tar
 * - Iron Ingot + Coke (via 2nd slot or direct Coal->Coke; here 1 input slot for simplicity + Iron Ingot -> Industrial Steel when tar buffer > 0 or direct Coal/Log pyrolysis!)
 * - Nether Thermal Bonus: Runs 2x faster in the Nether!
 * - Auto-pushes Crude Tar into adjacent Fractionator / Fluid tanks.
 */
public class PyrolysisReactorBlockEntity extends BlockEntity {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_OUTPUT = 1;
    public static final int TANK_CAPACITY = 8000;
    public static final int PROCESS_TICKS = 100; // 5 seconds (2.5s in Nether)

    private final ItemStackHandler inventory = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == SLOT_INPUT) {
                return isValidInput(stack);
            }
            return false;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final IItemHandler sidedHandler = new IItemHandler() {
        @Override
        public int getSlots() { return inventory.getSlots(); }
        @Override
        public ItemStack getStackInSlot(int slot) { return inventory.getStackInSlot(slot); }
        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != SLOT_INPUT) return stack;
            return inventory.insertItem(slot, stack, simulate);
        }
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != SLOT_OUTPUT) return ItemStack.EMPTY;
            return inventory.extractItem(slot, amount, simulate);
        }
        @Override
        public int getSlotLimit(int slot) { return inventory.getSlotLimit(slot); }
        @Override
        public boolean isItemValid(int slot, ItemStack stack) { return slot == SLOT_INPUT && isValidInput(stack); }
    };

    private final FluidTank tarTank = new FluidTank(TANK_CAPACITY) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    private int progress = 0;
    private int tickCounter = 0;

    public PyrolysisReactorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PYROLYSIS_REACTOR.get(), pos, state);
    }

    public static boolean isValidInput(ItemStack stack) {
        return stack.is(Items.COAL) || stack.is(ItemTags.LOGS_THAT_BURN) || stack.is(Items.IRON_INGOT);
    }

    public IItemHandler getItemHandler(@Nullable Direction side) {
        return sidedHandler;
    }

    public IFluidHandler getFluidHandler(@Nullable Direction side) {
        return tarTank;
    }

    public ItemStackHandler getInventory() { return inventory; }
    public FluidTank getTarTank() { return tarTank; }
    public int getProgress() { return progress; }

    public boolean hasNetherBonus() {
        return level != null && level.dimension() == Level.NETHER;
    }

    public void dropContents() {
        if (level == null) return;
        SimpleContainer container = new SimpleContainer(inventory.getSlots());
        for (int i = 0; i < inventory.getSlots(); i++) {
            container.setItem(i, inventory.getStackInSlot(i));
        }
        Containers.dropContents(level, worldPosition, container);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PyrolysisReactorBlockEntity be) {
        be.tickCounter++;
        ItemStack input = be.inventory.getStackInSlot(SLOT_INPUT);
        if (be.canProcess(input)) {
            int speed = be.hasNetherBonus() ? 2 : 1;
            be.progress += speed;
            if (be.progress >= PROCESS_TICKS) {
                be.processItem(input);
                be.progress = 0;
            }
            be.setChanged();
        } else if (be.progress > 0) {
            be.progress = 0;
            be.setChanged();
        }

        // Auto-push Crude Tar to adjacent Fractionator or fluid tank
        if (be.tickCounter % 10 == 0 && !be.tarTank.isEmpty()) {
            for (Direction dir : Direction.values()) {
                BlockPos targetPos = pos.relative(dir);
                BlockEntity targetBe = level.getBlockEntity(targetPos);
                if (targetBe instanceof PyrolysisReactorBlockEntity || targetBe instanceof IndustrialPumpBlockEntity) {
                    continue;
                }
                IFluidHandler neighbor = level.getCapability(Capabilities.FluidHandler.BLOCK, targetPos, dir.getOpposite());
                if (neighbor != null) {
                    FluidStack simDrain = be.tarTank.drain(500, IFluidHandler.FluidAction.SIMULATE);
                    if (!simDrain.isEmpty()) {
                        int accepted = neighbor.fill(simDrain, IFluidHandler.FluidAction.EXECUTE);
                        if (accepted > 0) {
                            be.tarTank.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
                            if (be.tarTank.isEmpty()) break;
                        }
                    }
                }
            }
        }
    }

    private boolean canProcess(ItemStack input) {
        if (input.isEmpty()) return false;
        ItemStack expectedOut;
        int tarProduced = 0;
        int tarConsumed = 0;

        if (input.is(Items.COAL)) {
            expectedOut = new ItemStack(ModItems.COKE.get(), 1);
            tarProduced = 250;
        } else if (input.is(ItemTags.LOGS_THAT_BURN)) {
            expectedOut = new ItemStack(Items.CHARCOAL, 1);
            tarProduced = 150;
        } else if (input.is(Items.IRON_INGOT)) {
            // Industrial Steel: Iron Ingot + 200 mB Crude Tar carburization
            expectedOut = new ItemStack(ModItems.INDUSTRIAL_STEEL_INGOT.get(), 1);
            tarConsumed = 200;
        } else {
            return false;
        }

        ItemStack outSlot = inventory.getStackInSlot(SLOT_OUTPUT);
        boolean outputFits = outSlot.isEmpty()
                || (ItemStack.isSameItemSameComponents(outSlot, expectedOut)
                && outSlot.getCount() + expectedOut.getCount() <= outSlot.getMaxStackSize());
        if (!outputFits) return false;

        if (tarProduced > 0) {
            return tarTank.getSpace() >= tarProduced;
        }
        if (tarConsumed > 0) {
            return tarTank.getFluidAmount() >= tarConsumed;
        }
        return true;
    }

    private void processItem(ItemStack input) {
        if (input.is(Items.COAL)) {
            inventory.extractItem(SLOT_INPUT, 1, false);
            insertOutput(new ItemStack(ModItems.COKE.get(), 1));
            tarTank.fill(new FluidStack(ModFluids.CRUDE_TAR_SOURCE.get(), 250), IFluidHandler.FluidAction.EXECUTE);
        } else if (input.is(ItemTags.LOGS_THAT_BURN)) {
            inventory.extractItem(SLOT_INPUT, 1, false);
            insertOutput(new ItemStack(Items.CHARCOAL, 1));
            tarTank.fill(new FluidStack(ModFluids.CRUDE_TAR_SOURCE.get(), 150), IFluidHandler.FluidAction.EXECUTE);
        } else if (input.is(Items.IRON_INGOT)) {
            inventory.extractItem(SLOT_INPUT, 1, false);
            tarTank.drain(200, IFluidHandler.FluidAction.EXECUTE);
            insertOutput(new ItemStack(ModItems.INDUSTRIAL_STEEL_INGOT.get(), 1));
        }
    }

    private void insertOutput(ItemStack result) {
        ItemStack cur = inventory.getStackInSlot(SLOT_OUTPUT);
        if (cur.isEmpty()) {
            inventory.setStackInSlot(SLOT_OUTPUT, result);
        } else {
            cur.grow(result.getCount());
            inventory.setStackInSlot(SLOT_OUTPUT, cur);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.put("TarTank", tarTank.writeToNBT(registries, new CompoundTag()));
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Inventory")) {
            inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        }
        if (tag.contains("TarTank")) {
            tarTank.readFromNBT(registries, tag.getCompound("TarTank"));
        }
        progress = tag.getInt("Progress");
    }
}
