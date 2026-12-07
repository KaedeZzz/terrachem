package com.terrachem.mod.multiblock;

import com.terrachem.mod.blockentity.FermenterBlockEntity;
import com.terrachem.mod.blockentity.FractionatorBlockEntity;
import com.terrachem.mod.blockentity.IndustrialPumpBlockEntity;
import com.terrachem.mod.blockentity.PyrolysisReactorBlockEntity;
import com.terrachem.mod.registry.ModBlockEntities;
import com.terrachem.mod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

/**
 * Modular Item/Fluid I/O Port BlockEntity:
 * Automatically locates its linked multiblock controller through adjacent TerraChem modules
 * and exposes the controller's recipe-filtered IItemHandler or IFluidHandler at any side!
 */
public class MultiblockPortBlockEntity extends BlockEntity {
    @Nullable
    private BlockPos cachedControllerPos = null;
    private long lastSearchTick = -100;

    public MultiblockPortBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MULTIBLOCK_PORT.get(), pos, state);
    }

    @Nullable
    public BlockEntity getLinkedController() {
        if (level == null) return null;
        if (cachedControllerPos != null) {
            BlockEntity be = level.getBlockEntity(cachedControllerPos);
            if (isController(be)) return be;
            cachedControllerPos = null;
        }
        long now = level.getGameTime();
        if (now - lastSearchTick < 20) return null;
        lastSearchTick = now;

        // Lightweight local BFS (max 48 blocks) through multiblock modules
        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        visited.add(worldPosition);
        queue.add(worldPosition);

        while (!queue.isEmpty() && visited.size() < 48) {
            BlockPos cur = queue.poll();
            for (Direction d : Direction.values()) {
                BlockPos next = cur.relative(d);
                if (!visited.add(next)) continue;
                BlockEntity be = level.getBlockEntity(next);
                if (isController(be)) {
                    cachedControllerPos = next;
                    return be;
                }
                if (isMultiblockConnector(level.getBlockState(next).getBlock())) {
                    queue.add(next);
                }
            }
        }
        return null;
    }

    private static boolean isController(@Nullable BlockEntity be) {
        return be instanceof PyrolysisReactorBlockEntity
                || be instanceof FractionatorBlockEntity
                || be instanceof FermenterBlockEntity
                || be instanceof IndustrialPumpBlockEntity;
    }

    private static boolean isMultiblockConnector(Block b) {
        return b == ModBlocks.REACTION_CHAMBER.get()
                || b == ModBlocks.HEATER_CHAMBER.get()
                || b == ModBlocks.COLUMN_SECTION.get()
                || b == ModBlocks.FERMENTER_VAT.get()
                || b == ModBlocks.BUFFER_TANK_MODULE.get()
                || b == ModBlocks.ITEM_PORT.get()
                || b == ModBlocks.FLUID_PORT.get();
    }

    @Nullable
    public IItemHandler getDelegatedItemHandler(@Nullable Direction side) {
        if (!getBlockState().is(ModBlocks.ITEM_PORT.get())) return null;
        BlockEntity ctrl = getLinkedController();
        if (ctrl instanceof PyrolysisReactorBlockEntity p) return p.getItemHandler(side);
        if (ctrl instanceof FractionatorBlockEntity f) return f.getItemHandler(side);
        if (ctrl instanceof FermenterBlockEntity ferm) return ferm.getItemHandler(side);
        return null;
    }

    @Nullable
    public IFluidHandler getDelegatedFluidHandler(@Nullable Direction side) {
        if (!getBlockState().is(ModBlocks.FLUID_PORT.get())) return null;
        BlockEntity ctrl = getLinkedController();
        if (ctrl instanceof PyrolysisReactorBlockEntity p) return p.getFluidHandler(side);
        if (ctrl instanceof FractionatorBlockEntity f) return f.getFluidHandler(side);
        if (ctrl instanceof FermenterBlockEntity ferm) return ferm.getFluidHandler(side);
        if (ctrl instanceof IndustrialPumpBlockEntity pump) return pump.getFluidHandler(side);
        return null;
    }
}
