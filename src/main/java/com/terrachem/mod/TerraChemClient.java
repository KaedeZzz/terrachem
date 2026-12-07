package com.terrachem.mod;

import com.terrachem.mod.client.IndustrialMachineScreen;
import com.terrachem.mod.registry.ModFluids;
import com.terrachem.mod.registry.ModMenuTypes;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@Mod(value = TerraChemMod.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = TerraChemMod.MODID, value = Dist.CLIENT)
public class TerraChemClient {
    private static final ResourceLocation WATER_STILL = ResourceLocation.withDefaultNamespace("block/water_still");
    private static final ResourceLocation WATER_FLOW = ResourceLocation.withDefaultNamespace("block/water_flow");

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.INDUSTRIAL_MACHINE.get(), IndustrialMachineScreen::new);
    }

    @SubscribeEvent
    static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        registerTintedFluid(event, ModFluids.BRINE_TYPE.get(), 0xFF7FA8A6);
        registerTintedFluid(event, ModFluids.CRUDE_TAR_TYPE.get(), 0xFF231D1A);
        registerTintedFluid(event, ModFluids.BIO_ETHANOL_TYPE.get(), 0xFFE8D59E);
        registerTintedFluid(event, ModFluids.NUTRIENT_SOLUTION_TYPE.get(), 0xFF5CE07A);
    }

    private static void registerTintedFluid(RegisterClientExtensionsEvent event,
                                            net.neoforged.neoforge.fluids.FluidType fluidType,
                                            int argbTint) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() { return WATER_STILL; }
            @Override
            public ResourceLocation getFlowingTexture() { return WATER_FLOW; }
            @Override
            public int getTintColor() { return argbTint; }
        }, fluidType);
    }
}
