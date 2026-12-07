package com.terrachem.mod.blockentity;

import com.terrachem.mod.registry.ModBlockEntities;
import com.terrachem.mod.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.Nullable;

/**
 * Biome-aware Industrial Pump:
 * - Requires a water source block directly below or horizontally adjacent.
 * - In Ocean or Beach biomes, extracts Brine (含盐卤水); elsewhere extracts Fresh Water.
 * - Auto-pushes extracted fluid to adjacent IFluidHandler blocks (e.g. Fermenter, tanks).
 */
public class IndustrialPumpBlockEntity extends BlockEntity {
    public static final int TANK_CAPACITY = 8000;
    private static final int PUMP_INTERVAL_TICKS = 20;
    private static final int PUMP_AMOUNT_MB = 250;

    private final FluidTank tank = new FluidTank(TANK_CAPACITY) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    private int tickCounter = 0;

    public IndustrialPumpBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.INDUSTRIAL_PUMP.get(), pos, state);
    }

    public IFluidHandler getFluidHandler(@Nullable Direction side) {
        return tank;
    }

    public FluidTank getTank() {
        return tank;
    }

    public boolean isBrineBiome() {
        if (level == null) return false;
        Holder<Biome> biome = level.getBiome(worldPosition);
        return biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH);
    }

    public boolean hasWaterSource() {
        if (level == null) return false;
        if (level.getFluidState(worldPosition.below()).isSourceOfType(Fluids.WATER)) {
            return true;
        }
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (level.getFluidState(worldPosition.relative(dir)).isSourceOfType(Fluids.WATER)) {
                return true;
            }
        }
        return false;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, IndustrialPumpBlockEntity be) {
        be.tickCounter++;
        if (be.tickCounter % PUMP_INTERVAL_TICKS == 0) {
            if (be.hasWaterSource()) {
                Fluid targetFluid = be.isBrineBiome() ? ModFluids.BRINE_SOURCE.get() : Fluids.WATER;
                FluidStack toFill = new FluidStack(targetFluid, PUMP_AMOUNT_MB);
                be.tank.fill(toFill, IFluidHandler.FluidAction.EXECUTE);
            }
        }

        // Auto-push fluids to adjacent compatible fluid handlers every 10 ticks
        if (be.tickCounter % 10 == 0 && !be.tank.isEmpty()) {
            for (Direction dir : Direction.values()) {
                if (dir == Direction.DOWN) continue;
                BlockPos targetPos = pos.relative(dir);
                IFluidHandler neighbor = level.getCapability(Capabilities.FluidHandler.BLOCK, targetPos, dir.getOpposite());
                if (neighbor != null && !(level.getBlockEntity(targetPos) instanceof IndustrialPumpBlockEntity)) {
                    FluidStack simDrain = be.tank.drain(500, IFluidHandler.FluidAction.SIMULATE);
                    if (!simDrain.isEmpty()) {
                        int accepted = neighbor.fill(simDrain, IFluidHandler.FluidAction.EXECUTE);
                        if (accepted > 0) {
                            be.tank.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
                            if (be.tank.isEmpty()) break;
                        }
                    }
                }
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Tank")) {
            tank.readFromNBT(registries, tag.getCompound("Tank"));
        }
    }
}
