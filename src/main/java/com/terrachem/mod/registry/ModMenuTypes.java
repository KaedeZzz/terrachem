package com.terrachem.mod.registry;

import com.terrachem.mod.TerraChemMod;
import com.terrachem.mod.menu.IndustrialMachineMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenuTypes {
    private ModMenuTypes() {}

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, TerraChemMod.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<IndustrialMachineMenu>> INDUSTRIAL_MACHINE =
            MENUS.register("industrial_machine",
                    () -> IMenuTypeExtension.create((windowId, inv, buf) -> new IndustrialMachineMenu(windowId, inv, buf)));
}
