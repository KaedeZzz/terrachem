package com.terrachem.mod.blockentity;

import com.terrachem.mod.registry.ModFluids;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Common interface implemented by modular chemical controllers so the unified IndustrialMachineMenu/Screen
 * can display slots, live fluid levels, and physical topology diagnostics.
 */
public interface ChemicalMachineAccess {
    IItemHandler getGuiItemHandler();
    String getDiagnosticText();

    static int encodeFluidId(FluidStack fluid) {
        if (fluid.isEmpty()) return 0;
        if (fluid.getFluid().isSame(Fluids.WATER)) return 1;
        if (fluid.getFluid().isSame(ModFluids.BRINE_SOURCE.get())) return 2;
        if (fluid.getFluid().isSame(ModFluids.CRUDE_TAR_SOURCE.get())) return 3;
        if (fluid.getFluid().isSame(ModFluids.BIO_ETHANOL_SOURCE.get())) return 4;
        if (fluid.getFluid().isSame(ModFluids.NUTRIENT_SOLUTION_SOURCE.get())) return 5;
        return 1;
    }

    static int fluidColor(int id) {
        return switch (id) {
            case 1 -> 0xFF3E8EE0; // Fresh Water
            case 2 -> 0xFF7FA8A6; // Brine
            case 3 -> 0xFF3A2E28; // Crude Tar
            case 4 -> 0xFFE8D59E; // Bio-Ethanol
            case 5 -> 0xFF5CE07A; // Nutrient Solution
            default -> 0xFF1A2026;
        };
    }

    static String fluidLabel(int id) {
        return switch (id) {
            case 1 -> "淡水";
            case 2 -> "含盐卤水";
            case 3 -> "粗焦油";
            case 4 -> "生物乙醇";
            case 5 -> "生态营养液";
            default -> "空";
        };
    }
}
