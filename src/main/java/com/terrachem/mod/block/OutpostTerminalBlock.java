package com.terrachem.mod.block;

import com.mojang.serialization.MapCodec;
import com.terrachem.mod.blockentity.OutpostTerminalBlockEntity;
import com.terrachem.mod.data.TerraChemSavedData;
import com.terrachem.mod.registry.ModBlockEntities;
import com.terrachem.mod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.jetbrains.annotations.Nullable;

public class OutpostTerminalBlock extends BaseEntityBlock {
    public static final MapCodec<OutpostTerminalBlock> CODEC = simpleCodec(OutpostTerminalBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<MachineStatus> STATUS = EnumProperty.create("status", MachineStatus.class);

    public OutpostTerminalBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(STATUS, MachineStatus.IDLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STATUS);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OutpostTerminalBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, ModBlockEntities.OUTPOST_TERMINAL.get(), OutpostTerminalBlockEntity::serverTick);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof OutpostTerminalBlockEntity outpost) {
            return outpost.getDeficitComparatorSignal();
        }
        return 0;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof OutpostTerminalBlockEntity be) {
            be.dropContents();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof OutpostTerminalBlockEntity outpost) {
            if (FluidUtil.interactWithFluidHandler(player, hand, level, pos, hitResult.getDirection())) {
                return ItemInteractionResult.SUCCESS;
            }
            if (OutpostTerminalBlockEntity.isFuelItem(stack)) {
                ItemStack rem = outpost.getInventory().insertItem(OutpostTerminalBlockEntity.SLOT_FUEL, stack.copy(), false);
                if (rem.getCount() != stack.getCount()) {
                    player.setItemInHand(hand, rem);
                    return ItemInteractionResult.SUCCESS;
                }
            }
            if (stack.is(ModItems.NUTRIENT_PACK.get())) {
                ItemStack rem = outpost.getInventory().insertItem(OutpostTerminalBlockEntity.SLOT_NUTRIENT_PACK, stack.copy(), false);
                if (rem.getCount() != stack.getCount()) {
                    player.setItemInHand(hand, rem);
                    return ItemInteractionResult.SUCCESS;
                }
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof OutpostTerminalBlockEntity outpost) {
            TerraChemSavedData data = TerraChemSavedData.get(serverLevel);
            player.displayClientMessage(Component.literal(
                    "[Outpost Lv." + data.getOutpostLevel() + "] Prosperity: " + data.getOutpostProsperity() + "/1000"
                            + " | Fuel Flow: " + data.getFuelThroughputPct() + "% (Buf " + outpost.getFuelBuffer() + ")"
                            + " | Nutrient Flow: " + data.getNutrientThroughputPct() + "% (" + outpost.getNutrientTank().getFluidAmount() + " mB)"
                            + " | RD: " + data.getResearchData()
            ), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
