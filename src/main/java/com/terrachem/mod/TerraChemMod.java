package com.terrachem.mod;

import com.mojang.logging.LogUtils;
import com.terrachem.mod.blockentity.OrbitalLaunchPadBlockEntity;
import com.terrachem.mod.client.ClientTelexCache;
import com.terrachem.mod.data.TerraChemSavedData;
import com.terrachem.mod.network.TelexActionPayload;
import com.terrachem.mod.network.TelexSyncPayload;
import com.terrachem.mod.registry.ModBlockEntities;
import com.terrachem.mod.registry.ModBlocks;
import com.terrachem.mod.registry.ModFluids;
import com.terrachem.mod.registry.ModItems;
import com.terrachem.mod.registry.ModMenuTypes;
import com.terrachem.mod.registry.ModRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

@Mod(TerraChemMod.MODID)
public class TerraChemMod {
    public static final String MODID = "terrachem";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TERRACHEM_TAB =
            CREATIVE_TABS.register("terrachem_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.terrachem"))
                    .icon(() -> new ItemStack(ModBlocks.TELEX_TERMINAL.get()))
                    .displayItems((params, output) -> {
                        // Supply-Demand Terminals
                        output.accept(ModBlocks.OUTPOST_TERMINAL.get());
                        output.accept(ModBlocks.ORBITAL_LAUNCH_PAD.get());
                        output.accept(ModBlocks.TELEX_TERMINAL.get());

                        // Multiblock Controllers
                        output.accept(ModBlocks.INDUSTRIAL_PUMP.get());
                        output.accept(ModBlocks.PYROLYSIS_REACTOR.get());
                        output.accept(ModBlocks.FRACTIONATOR.get());
                        output.accept(ModBlocks.FERMENTER.get());

                        // Physical-Topology Multiblock Modules
                        output.accept(ModBlocks.REACTION_CHAMBER.get());
                        output.accept(ModBlocks.HEATER_CHAMBER.get());
                        output.accept(ModBlocks.EXHAUST_FLUE.get());
                        output.accept(ModBlocks.COLUMN_SECTION.get());
                        output.accept(ModBlocks.CONDENSER_FIN.get());
                        output.accept(ModBlocks.FERMENTER_VAT.get());
                        output.accept(ModBlocks.INTAKE_GRATE.get());
                        output.accept(ModBlocks.BUFFER_TANK_MODULE.get());
                        output.accept(ModBlocks.ITEM_PORT.get());
                        output.accept(ModBlocks.FLUID_PORT.get());

                        // Tier 1 Stratified Logistics
                        output.accept(ModBlocks.INDUSTRIAL_PIPE.get());
                        output.accept(ModBlocks.INDUSTRIAL_TANK.get());
                        output.accept(ModBlocks.FLUID_VALVE.get());
                        output.accept(ModBlocks.CONVEYOR_BELT.get());
                        output.accept(ModBlocks.BUCKET_ELEVATOR.get());
                        output.accept(ModBlocks.GRAVITY_CHUTE.get());
                        output.accept(ModBlocks.STORAGE_SILO.get());

                        // Items & Buckets
                        output.accept(ModItems.MACHINE_FRAME.get());
                        output.accept(ModItems.INDUSTRIAL_STEEL_INGOT.get());
                        output.accept(ModItems.COKE.get());
                        output.accept(ModItems.SYNTHETIC_FUEL.get());
                        output.accept(ModItems.HEAVY_BITUMEN.get());
                        output.accept(ModItems.NUTRIENT_PACK.get());
                        output.accept(ModItems.PRECISION_CORE.get());
                        output.accept(ModItems.PATENT_CHIP_T2.get());

                        output.accept(ModItems.BRINE_BUCKET.get());
                        output.accept(ModItems.CRUDE_TAR_BUCKET.get());
                        output.accept(ModItems.BIO_ETHANOL_BUCKET.get());
                        output.accept(ModItems.NUTRIENT_SOLUTION_BUCKET.get());
                    })
                    .build());

    public TerraChemMod(IEventBus modEventBus, ModContainer modContainer) {
        ModFluids.FLUID_TYPES.register(modEventBus);
        ModFluids.FLUIDS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModMenuTypes.MENUS.register(modEventBus);
        ModRecipes.RECIPE_TYPES.register(modEventBus);
        ModRecipes.RECIPE_SERIALIZERS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);

        modEventBus.addListener(this::registerCapabilities);
        modEventBus.addListener(this::registerPayloads);
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.INDUSTRIAL_PUMP.get(),
                (be, side) -> be.getFluidHandler(side));

        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.PYROLYSIS_REACTOR.get(),
                (be, side) -> be.getItemHandler(side));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.PYROLYSIS_REACTOR.get(),
                (be, side) -> be.getFluidHandler(side));

        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.FRACTIONATOR.get(),
                (be, side) -> be.getItemHandler(side));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.FRACTIONATOR.get(),
                (be, side) -> be.getFluidHandler(side));

        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.FERMENTER.get(),
                (be, side) -> be.getItemHandler(side));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.FERMENTER.get(),
                (be, side) -> be.getFluidHandler(side));

        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.OUTPOST_TERMINAL.get(),
                (be, side) -> be.getItemHandler(side));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.OUTPOST_TERMINAL.get(),
                (be, side) -> be.getFluidHandler(side));

        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.ORBITAL_LAUNCH_PAD.get(),
                (be, side) -> be.getItemHandler(side));

        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.MULTIBLOCK_PORT.get(),
                (be, side) -> be.getDelegatedItemHandler(side));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.MULTIBLOCK_PORT.get(),
                (be, side) -> be.getDelegatedFluidHandler(side));

        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.INDUSTRIAL_PIPE.get(),
                (be, side) -> be.getFluidHandler(side));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.INDUSTRIAL_TANK.get(),
                (be, side) -> be.getFluidHandler(side));

        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.CONVEYOR_BELT.get(),
                (be, side) -> be.getItemHandler(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.BUCKET_ELEVATOR.get(),
                (be, side) -> be.getItemHandler(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.GRAVITY_CHUTE.get(),
                (be, side) -> be.getItemHandler(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.STORAGE_SILO.get(),
                (be, side) -> be.getItemHandler(side));
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(TelexSyncPayload.TYPE, TelexSyncPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientTelexCache.handleSync(payload)));
        registrar.playToServer(TelexActionPayload.TYPE, TelexActionPayload.STREAM_CODEC,
                this::handleTelexAction);
    }

    private void handleTelexAction(TelexActionPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            ServerLevel level = player.serverLevel();
            TerraChemSavedData data = TerraChemSavedData.get(level);

            switch (payload.actionId()) {
                case TelexActionPayload.ACTION_CYCLE_CONTRACT -> data.cycleContract();
                case TelexActionPayload.ACTION_ORDER_CORE -> {
                    if (data.spendForPrecisionCore()) {
                        deliverOrbitalDrop(level, player, data, data.createPrecisionCoreStack());
                    }
                }
                case TelexActionPayload.ACTION_UNLOCK_TIER2 -> {
                    if (data.unlockTier2Patent()) {
                        deliverOrbitalDrop(level, player, data, data.createTier2PatentStack());
                    }
                }
                default -> {}
            }

            PacketDistributor.sendToPlayer(player, TelexSyncPayload.fromData(data, false));
        });
    }

    private static void deliverOrbitalDrop(ServerLevel level, ServerPlayer player, TerraChemSavedData data, ItemStack drop) {
        BlockPos padPos = data.getLastLaunchPadPos();
        ServerLevel overworld = level.getServer().overworld();
        if (padPos != null && overworld.isLoaded(padPos)
                && overworld.getBlockEntity(padPos) instanceof OrbitalLaunchPadBlockEntity pad
                && pad.receiveOrbitalDrop(drop)) {
            player.displayClientMessage(Component.translatable("message.terrachem.drop_delivered_pad", drop.getHoverName()), false);
            return;
        }
        if (!player.addItem(drop)) {
            player.drop(drop, false);
        }
        player.displayClientMessage(Component.translatable("message.terrachem.drop_delivered_inv", drop.getHoverName()), false);
    }
}
