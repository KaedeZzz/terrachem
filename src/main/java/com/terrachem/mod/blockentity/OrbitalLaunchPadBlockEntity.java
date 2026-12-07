package com.terrachem.mod.blockentity;

import com.terrachem.mod.block.MachineStatus;
import com.terrachem.mod.block.OrbitalLaunchPadBlock;
import com.terrachem.mod.data.TerraChemSavedData;
import com.terrachem.mod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Orbital Launch Pad (轨道货运发射台 - 外需合同与空投接收):
 * - Slots 0..3: Closed-whitelist cargo bay (accepts ONLY TerraChem processed goods).
 * - Slot 4: Orbital Drop Receiving Bay (receives Precision Cores & Patent Chips dropped from orbit).
 * - Periodically launches cargo pods to orbit, settling credits and advancing active contracts.
 * - Comparator output (0..15): signals active contract demand so vanilla redstone can automate loading.
 */
public class OrbitalLaunchPadBlockEntity extends BlockEntity {
    public static final int CARGO_SLOTS = 4;
    public static final int SLOT_DROP_BAY = 4;
    private static final int LAUNCH_INTERVAL_TICKS = 160; // 8 seconds

    private final ItemStackHandler inventory = new ItemStackHandler(5) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < CARGO_SLOTS && TerraChemSavedData.isOrbitalWhitelisted(stack);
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
            if (slot >= CARGO_SLOTS || !TerraChemSavedData.isOrbitalWhitelisted(stack)) return stack;
            return inventory.insertItem(slot, stack, simulate);
        }
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != SLOT_DROP_BAY) return ItemStack.EMPTY;
            return inventory.extractItem(slot, amount, simulate);
        }
        @Override
        public int getSlotLimit(int slot) { return inventory.getSlotLimit(slot); }
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < CARGO_SLOTS && TerraChemSavedData.isOrbitalWhitelisted(stack);
        }
    };

    private int launchTimer = 0;
    private int lastRedstoneSignal = 0;

    public OrbitalLaunchPadBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ORBITAL_LAUNCH_PAD.get(), pos, state);
    }

    public IItemHandler getItemHandler(@Nullable Direction side) { return sidedHandler; }
    public ItemStackHandler getInventory() { return inventory; }

    public boolean receiveOrbitalDrop(ItemStack dropStack) {
        ItemStack existing = inventory.getStackInSlot(SLOT_DROP_BAY);
        if (existing.isEmpty()) {
            inventory.setStackInSlot(SLOT_DROP_BAY, dropStack.copy());
        } else if (ItemStack.isSameItemSameComponents(existing, dropStack)
                && existing.getCount() + dropStack.getCount() <= existing.getMaxStackSize()) {
            existing.grow(dropStack.getCount());
            inventory.setStackInSlot(SLOT_DROP_BAY, existing);
        } else {
            return false;
        }
        if (level instanceof ServerLevel serverLevel) {
            spawnDropEffect(serverLevel, worldPosition);
        }
        setChanged();
        return true;
    }

    public static void spawnDropEffect(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.7f, 1.4f);
        for (int y = 0; y < 14; y++) {
            level.sendParticles(ParticleTypes.END_ROD,
                    pos.getX() + 0.5, pos.getY() + 1.0 + y * 0.6, pos.getZ() + 0.5,
                    3, 0.15, 0.1, 0.15, 0.02);
        }
    }

    private static void spawnLaunchEffect(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.BLOCKS, 1.0f, 0.8f);
        for (int y = 0; y < 10; y++) {
            level.sendParticles(ParticleTypes.FLAME,
                    pos.getX() + 0.5, pos.getY() + 1.1 + y * 0.5, pos.getZ() + 0.5,
                    4, 0.2, 0.1, 0.2, 0.05);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    pos.getX() + 0.5, pos.getY() + 1.0 + y * 0.3, pos.getZ() + 0.5,
                    2, 0.25, 0.1, 0.25, 0.02);
        }
    }

    public int getContractDemandSignal() {
        if (!(level instanceof ServerLevel serverLevel)) return 0;
        boolean hasFreeCargoSlot = false;
        for (int i = 0; i < CARGO_SLOTS; i++) {
            ItemStack st = inventory.getStackInSlot(i);
            if (st.isEmpty() || st.getCount() < st.getMaxStackSize()) {
                hasFreeCargoSlot = true;
                break;
            }
        }
        if (!hasFreeCargoSlot) return 0;
        TerraChemSavedData data = TerraChemSavedData.get(serverLevel);
        int remaining = Math.max(0, data.getActiveContract().targetAmount() - data.getContractProgress());
        return remaining > 0 ? 15 : 8;
    }

    public void dropContents() {
        if (level == null) return;
        SimpleContainer container = new SimpleContainer(inventory.getSlots());
        for (int i = 0; i < inventory.getSlots(); i++) {
            container.setItem(i, inventory.getStackInSlot(i));
        }
        Containers.dropContents(level, worldPosition, container);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, OrbitalLaunchPadBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        TerraChemSavedData data = TerraChemSavedData.get(serverLevel);
        if (!pos.equals(data.getLastLaunchPadPos()) && level.dimension() == Level.OVERWORLD) {
            data.setLastLaunchPadPos(pos);
        }

        boolean hasCargo = false;
        for (int i = 0; i < CARGO_SLOTS; i++) {
            if (!be.inventory.getStackInSlot(i).isEmpty()) {
                hasCargo = true;
                break;
            }
        }

        MachineStatus nextStatus = hasCargo ? MachineStatus.RUNNING : MachineStatus.IDLE;
        if (state.hasProperty(OrbitalLaunchPadBlock.STATUS) && state.getValue(OrbitalLaunchPadBlock.STATUS) != nextStatus) {
            level.setBlock(pos, state.setValue(OrbitalLaunchPadBlock.STATUS, nextStatus), net.minecraft.world.level.block.Block.UPDATE_ALL);
        }

        if (hasCargo) {
            be.launchTimer++;
            if (be.launchTimer >= LAUNCH_INTERVAL_TICKS) {
                be.launchTimer = 0;
                be.launchCargo(serverLevel, data);
            }
        } else {
            be.launchTimer = 0;
        }

        int signal = be.getContractDemandSignal();
        if (signal != be.lastRedstoneSignal) {
            be.lastRedstoneSignal = signal;
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
        }
    }

    public int launchCargo(ServerLevel serverLevel, TerraChemSavedData data) {
        int totalBonusCores = 0;
        boolean launchedAny = false;
        for (int i = 0; i < CARGO_SLOTS; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (!stack.isEmpty() && TerraChemSavedData.isOrbitalWhitelisted(stack)) {
                totalBonusCores += data.settleOrbitalShipment(stack);
                inventory.setStackInSlot(i, ItemStack.EMPTY);
                launchedAny = true;
            }
        }
        if (launchedAny) {
            spawnLaunchEffect(serverLevel, worldPosition);
            if (totalBonusCores > 0) {
                ItemStack coreDrop = data.createPrecisionCoreStack();
                coreDrop.setCount(totalBonusCores);
                if (!receiveOrbitalDrop(coreDrop)) {
                    Containers.dropItemStack(serverLevel, worldPosition.getX() + 0.5, worldPosition.getY() + 1.2, worldPosition.getZ() + 0.5, coreDrop);
                }
            }
            setChanged();
        }
        return totalBonusCores;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.putInt("LaunchTimer", launchTimer);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Inventory")) {
            inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        }
        launchTimer = tag.getInt("LaunchTimer");
    }
}
