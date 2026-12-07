package com.terrachem.mod.multiblock;

import net.minecraft.core.BlockPos;

import java.util.Set;

/**
 * Result of a physical-topology scan for a modular TerraChem industrial multiblock.
 */
public record MultiblockReport(
        boolean valid,
        boolean warning,
        double speedMultiplier,
        int bonusTankCapacity,
        int primaryModuleCount,
        int secondaryModuleCount,
        String diagnostic,
        Set<BlockPos> members
) {
    public static MultiblockReport invalid(String diagnostic, Set<BlockPos> members) {
        return new MultiblockReport(false, false, 0.0, 0, 0, 0, diagnostic, members);
    }
}
