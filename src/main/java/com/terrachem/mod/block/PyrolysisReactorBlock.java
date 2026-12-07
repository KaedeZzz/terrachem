package com.terrachem.mod.block;

import com.mojang.serialization.MapCodec;
import com.terrachem.mod.blockentity.PyrolysisReactorBlockEntity;
import com.terrachem.mod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.jetbrains.annotations.Nullable;

public class PyrolysisReactorBlock extends BaseEntityBlock {
    public static final MapCodec<PyrolysisReactorBlock> CODEC = simpleCodec(PyrolysisReactorBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public PyrolysisReactorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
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
        return new PyrolysisReactorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, ModBlockEntities.PYROLYSIS_REACTOR.get(), PyrolysisReactorBlockEntity::serverTick);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PyrolysisReactorBlockEntity be) {
            be.dropContents();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PyrolysisReactorBlockEntity reactor) {
            if (FluidUtil.interactWithFluidHandler(player, hand, level, pos, hitResult.getDirection())) {
                return ItemInteractionResult.SUCCESS;
            }
            if (PyrolysisReactorBlockEntity.isValidInput(stack)) {
                ItemStack remaining = reactor.getInventory().insertItem(PyrolysisReactorBlockEntity.SLOT_INPUT, stack.copy(), false);
                if (remaining.getCount() != stack.getCount()) {
                    player.setItemInHand(hand, remaining);
                    return ItemInteractionResult.SUCCESS;
                }
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PyrolysisReactorBlockEntity reactor) {
            ItemStack out = reactor.getInventory().extractItem(PyrolysisReactorBlockEntity.SLOT_OUTPUT, 64, false);
            if (!out.isEmpty()) {
                if (!player.addItem(out)) {
                    player.drop(out, false);
                }
            }
            ItemStack in = reactor.getInventory().getStackInSlot(PyrolysisReactorBlockEntity.SLOT_INPUT);
            int pct = (reactor.getProgress() * 100) / PyrolysisReactorBlockEntity.PROCESS_TICKS;
            String bonus = reactor.hasNetherBonus() ? " [Nether x2]" : "";
            player.displayClientMessage(Component.literal(
                    "[Pyrolysis" + bonus + "] In: " + (in.isEmpty() ? "Empty" : in.getCount() + "x " + in.getHoverName().getString())
                            + " | Progress: " + pct + "% | Crude Tar: " + reactor.getTarTank().getFluidAmount() + "/" + PyrolysisReactorBlockEntity.TANK_CAPACITY + " mB"
            ), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
