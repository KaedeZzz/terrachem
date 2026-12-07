package com.terrachem.mod.blockentity;

import com.terrachem.mod.block.MachineStatus;
import com.terrachem.mod.menu.IndustrialMachineMenu;
import com.terrachem.mod.multiblock.MultiblockReport;
import com.terrachem.mod.recipe.ChemicalRecipe;
import com.terrachem.mod.registry.ModRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

/**
 * Shared engine for physical-topology modular chemical controllers (Pyrolysis, Fractionator, Fermenter).
 * Handles JSON recipes, recipe-filtered mixed-bus item ports, dynamic buffer tank expansion,
 * real-time Green/Yellow/Red LED status updates, and the unified IndustrialMachineMenu GUI.
 */
public abstract class AbstractChemicalMachineBlockEntity extends BlockEntity implements MenuProvider, ChemicalMachineAccess {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_PRIMARY_OUT = 1;
    public static final int SLOT_SECONDARY_OUT = 2;
    public static final int BASE_TANK_CAP = 8000;

    protected final ItemStackHandler inventory = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == SLOT_INPUT && isRecipeValidItem(stack);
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
            if (slot != SLOT_INPUT || !isRecipeValidItem(stack)) return stack;
            return inventory.insertItem(slot, stack, simulate);
        }
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot == SLOT_INPUT) return ItemStack.EMPTY;
            return inventory.extractItem(slot, amount, simulate);
        }
        @Override
        public int getSlotLimit(int slot) { return inventory.getSlotLimit(slot); }
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == SLOT_INPUT && isRecipeValidItem(stack);
        }
    };

    protected final FluidTank inputTank = new FluidTank(BASE_TANK_CAP, this::isRecipeValidFluid) {
        @Override
        protected void onContentsChanged() { setChanged(); }
    };

    protected final FluidTank outputTank = new FluidTank(BASE_TANK_CAP) {
        @Override
        protected void onContentsChanged() { setChanged(); }
    };

    private final IFluidHandler combinedFluidHandler = new IFluidHandler() {
        @Override
        public int getTanks() { return 2; }
        @Override
        public FluidStack getFluidInTank(int tank) { return tank == 0 ? inputTank.getFluid() : outputTank.getFluid(); }
        @Override
        public int getTankCapacity(int tank) { return tank == 0 ? inputTank.getCapacity() : outputTank.getCapacity(); }
        @Override
        public boolean isFluidValid(int tank, FluidStack stack) { return tank == 0 && isRecipeValidFluid(stack); }
        @Override
        public int fill(FluidStack resource, FluidAction action) { return inputTank.fill(resource, action); }
        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) { return outputTank.drain(resource, action); }
        @Override
        public FluidStack drain(int maxDrain, FluidAction action) { return outputTank.drain(maxDrain, action); }
    };

    protected double progressAcc = 0.0;
    protected int currentMaxTicks = 100;
    protected MachineStatus currentStatus = MachineStatus.IDLE;
    protected MultiblockReport lastReport = MultiblockReport.invalid("正在扫描物理拓扑...", Set.of());
    protected String syncedDiagnostic = "";
    private int tickCounter = 0;

    private final ContainerData containerData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case IndustrialMachineMenu.IDX_PROGRESS -> (int) progressAcc;
                case IndustrialMachineMenu.IDX_MAX_PROGRESS -> currentMaxTicks;
                case IndustrialMachineMenu.IDX_STATUS -> currentStatus.ordinal();
                case IndustrialMachineMenu.IDX_SPEED_X10 -> (int) Math.round(lastReport.speedMultiplier() * 10.0);
                case IndustrialMachineMenu.IDX_MODULES -> lastReport.primaryModuleCount();
                case IndustrialMachineMenu.IDX_IN_FLUID_AMT -> inputTank.getFluidAmount();
                case IndustrialMachineMenu.IDX_IN_FLUID_CAP -> inputTank.getCapacity();
                case IndustrialMachineMenu.IDX_IN_FLUID_ID -> ChemicalMachineAccess.encodeFluidId(inputTank.getFluid());
                case IndustrialMachineMenu.IDX_OUT_FLUID_AMT -> outputTank.getFluidAmount();
                case IndustrialMachineMenu.IDX_OUT_FLUID_CAP -> outputTank.getCapacity();
                case IndustrialMachineMenu.IDX_OUT_FLUID_ID -> ChemicalMachineAccess.encodeFluidId(outputTank.getFluid());
                case IndustrialMachineMenu.IDX_VALID -> lastReport.valid() ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() { return IndustrialMachineMenu.DATA_COUNT; }
    };

    protected AbstractChemicalMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public abstract String getMachineTypeId();
    protected abstract MultiblockReport scanTopology(Level level, BlockPos pos);
    protected abstract EnumProperty<MachineStatus> getStatusProperty();
    protected abstract Component getMachineDisplayName();

    public IItemHandler getItemHandler(@Nullable Direction side) { return sidedItemHandler; }
    public IFluidHandler getFluidHandler(@Nullable Direction side) { return combinedFluidHandler; }
    @Override
    public IItemHandler getGuiItemHandler() { return inventory; }
    @Override
    public String getDiagnosticText() { return syncedDiagnostic.isEmpty() ? lastReport.diagnostic() : syncedDiagnostic; }
    public FluidTank getInputTank() { return inputTank; }
    public FluidTank getOutputTank() { return outputTank; }
    public MultiblockReport getLastReport() { return lastReport; }

    public boolean isRecipeValidItem(ItemStack stack) {
        if (level == null || stack.isEmpty()) return false;
        String mType = getMachineTypeId();
        for (RecipeHolder<ChemicalRecipe> holder : level.getRecipeManager().getAllRecipesFor(ModRecipes.CHEMICAL_TYPE.get())) {
            if (holder.value().matchesItemOnly(mType, stack)) return true;
        }
        return false;
    }

    public boolean isRecipeValidFluid(FluidStack stack) {
        if (level == null || stack.isEmpty()) return false;
        String mType = getMachineTypeId();
        for (RecipeHolder<ChemicalRecipe> holder : level.getRecipeManager().getAllRecipesFor(ModRecipes.CHEMICAL_TYPE.get())) {
            if (holder.value().matchesFluidOnly(mType, stack)) return true;
        }
        return false;
    }

    @Nullable
    protected ChemicalRecipe findMatchingRecipe() {
        if (level == null) return null;
        ChemicalRecipe.ChemicalInput input = new ChemicalRecipe.ChemicalInput(
                getMachineTypeId(),
                inventory.getStackInSlot(SLOT_INPUT),
                inputTank.getFluid()
        );
        List<RecipeHolder<ChemicalRecipe>> all = level.getRecipeManager().getAllRecipesFor(ModRecipes.CHEMICAL_TYPE.get());
        for (RecipeHolder<ChemicalRecipe> holder : all) {
            if (holder.value().matches(input, level)) {
                return holder.value();
            }
        }
        return null;
    }

    protected boolean canFitOutputs(ChemicalRecipe recipe) {
        if (!recipe.primaryOutput().isEmpty() && !canFitSlot(SLOT_PRIMARY_OUT, recipe.primaryOutput())) return false;
        if (!recipe.secondaryOutput().isEmpty() && !canFitSlot(SLOT_SECONDARY_OUT, recipe.secondaryOutput())) return false;
        if (!recipe.fluidOutput().isEmpty()) {
            int filled = outputTank.fill(recipe.fluidOutput().copy(), IFluidHandler.FluidAction.SIMULATE);
            if (filled < recipe.fluidOutput().getAmount()) return false;
        }
        return true;
    }

    private boolean canFitSlot(int slot, ItemStack toAdd) {
        ItemStack cur = inventory.getStackInSlot(slot);
        return cur.isEmpty() || (ItemStack.isSameItemSameComponents(cur, toAdd)
                && cur.getCount() + toAdd.getCount() <= cur.getMaxStackSize());
    }

    private void addToSlot(int slot, ItemStack toAdd) {
        if (toAdd.isEmpty()) return;
        ItemStack cur = inventory.getStackInSlot(slot);
        if (cur.isEmpty()) {
            inventory.setStackInSlot(slot, toAdd.copy());
        } else {
            cur.grow(toAdd.getCount());
            inventory.setStackInSlot(slot, cur);
        }
    }

    protected void tickMachine(Level level, BlockPos pos, BlockState state) {
        tickCounter++;
        // Periodic lightweight physical topology scan (every 20 ticks = 1s)
        if (tickCounter == 1 || tickCounter % 20 == 0) {
            MultiblockReport rep = scanTopology(level, pos);
            boolean diagChanged = !rep.diagnostic().equals(syncedDiagnostic);
            lastReport = rep;
            syncedDiagnostic = rep.diagnostic();
            int targetCap = BASE_TANK_CAP + rep.bonusTankCapacity();
            if (inputTank.getCapacity() != targetCap) inputTank.setCapacity(targetCap);
            if (outputTank.getCapacity() != targetCap) outputTank.setCapacity(targetCap);
            if (diagChanged) {
                level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
            }
        }

        MachineStatus nextStatus;
        if (!lastReport.valid()) {
            nextStatus = MachineStatus.BLOCKED;
            progressAcc = 0;
        } else {
            ChemicalRecipe recipe = findMatchingRecipe();
            if (recipe == null) {
                nextStatus = MachineStatus.IDLE;
                progressAcc = 0;
            } else if (!canFitOutputs(recipe)) {
                nextStatus = MachineStatus.BLOCKED;
            } else {
                currentMaxTicks = Math.max(1, recipe.processTicks());
                nextStatus = lastReport.warning() ? MachineStatus.IDLE : MachineStatus.RUNNING;
                progressAcc += Math.max(0.2, lastReport.speedMultiplier());
                if (progressAcc >= currentMaxTicks) {
                    progressAcc -= currentMaxTicks;
                    if (recipe.itemInputCount() > 0) {
                        inventory.extractItem(SLOT_INPUT, recipe.itemInputCount(), false);
                    }
                    if (!recipe.fluidInput().isEmpty()) {
                        inputTank.drain(recipe.fluidInput().getAmount(), IFluidHandler.FluidAction.EXECUTE);
                    }
                    addToSlot(SLOT_PRIMARY_OUT, recipe.primaryOutput());
                    addToSlot(SLOT_SECONDARY_OUT, recipe.secondaryOutput());
                    if (!recipe.fluidOutput().isEmpty()) {
                        outputTank.fill(recipe.fluidOutput().copy(), IFluidHandler.FluidAction.EXECUTE);
                    }
                    setChanged();
                }
            }
        }

        if (nextStatus != currentStatus) {
            currentStatus = nextStatus;
            EnumProperty<MachineStatus> prop = getStatusProperty();
            if (state.hasProperty(prop) && state.getValue(prop) != nextStatus) {
                level.setBlock(pos, state.setValue(prop, nextStatus), Block.UPDATE_ALL);
            }
            setChanged();
        }

        // Auto-push output fluid from controller or any attached Fluid Ports every 10 ticks
        if (tickCounter % 10 == 0 && !outputTank.isEmpty()) {
            pushFluidOut(level, pos);
            for (BlockPos member : lastReport.members()) {
                if (!member.equals(pos) && level.getBlockEntity(member) instanceof com.terrachem.mod.multiblock.MultiblockPortBlockEntity) {
                    pushFluidOut(level, member);
                }
            }
        }
    }

    private void pushFluidOut(Level level, BlockPos fromPos) {
        if (outputTank.isEmpty()) return;
        for (Direction dir : Direction.values()) {
            BlockPos targetPos = fromPos.relative(dir);
            if (lastReport.members().contains(targetPos)) continue;
            IFluidHandler neighbor = level.getCapability(Capabilities.FluidHandler.BLOCK, targetPos, dir.getOpposite());
            if (neighbor != null) {
                FluidStack sim = outputTank.drain(500, IFluidHandler.FluidAction.SIMULATE);
                if (!sim.isEmpty()) {
                    int accepted = neighbor.fill(sim, IFluidHandler.FluidAction.EXECUTE);
                    if (accepted > 0) {
                        outputTank.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
                        if (outputTank.isEmpty()) return;
                    }
                }
            }
        }
    }

    public void dropContents() {
        if (level == null) return;
        SimpleContainer c = new SimpleContainer(inventory.getSlots());
        for (int i = 0; i < inventory.getSlots(); i++) {
            c.setItem(i, inventory.getStackInSlot(i));
        }
        Containers.dropContents(level, worldPosition, c);
    }

    @Override
    public Component getDisplayName() {
        return getMachineDisplayName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new IndustrialMachineMenu(containerId, playerInventory, this, containerData);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.put("InputTank", inputTank.writeToNBT(registries, new CompoundTag()));
        tag.put("OutputTank", outputTank.writeToNBT(registries, new CompoundTag()));
        tag.putDouble("ProgressAcc", progressAcc);
        tag.putString("Diagnostic", syncedDiagnostic);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Inventory")) inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        if (tag.contains("InputTank")) inputTank.readFromNBT(registries, tag.getCompound("InputTank"));
        if (tag.contains("OutputTank")) outputTank.readFromNBT(registries, tag.getCompound("OutputTank"));
        progressAcc = tag.getDouble("ProgressAcc");
        syncedDiagnostic = tag.getString("Diagnostic");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Diagnostic", syncedDiagnostic);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider lookupProvider) {
        syncedDiagnostic = tag.getString("Diagnostic");
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
