package com.terrachem.mod.block;

import com.mojang.serialization.MapCodec;
import com.terrachem.mod.blockentity.FermenterBlockEntity;
import com.terrachem.mod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.jetbrains.annotations.Nullable;

public class FermenterBlock extends BaseEntityBlock {
    public static final MapCodec<FermenterBlock> CODEC = simpleCodec(FermenterBlock::new);

    public FermenterBlock(Properties properties) {
        super(properties);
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
        return new FermenterBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, ModBlockEntities.FERMENTER.get(), FermenterBlockEntity::serverTick);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof FermenterBlockEntity be) {
            be.dropContents();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof FermenterBlockEntity fermenter) {
            if (FluidUtil.interactWithFluidHandler(player, hand, level, pos, hitResult.getDirection())) {
                return ItemInteractionResult.SUCCESS;
            }
            if (FermenterBlockEntity.isValidCrop(stack)) {
                ItemStack remaining = fermenter.getInventory().insertItem(FermenterBlockEntity.SLOT_CROP_IN, stack.copy(), false);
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
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof FermenterBlockEntity fermenter) {
            ItemStack out = fermenter.getInventory().extractItem(FermenterBlockEntity.SLOT_PACK_OUT, 64, false);
            if (!out.isEmpty() && !player.addItem(out)) {
                player.drop(out, false);
            }
            FluidStack outFluid = fermenter.getOutputTank().getFluid();
            String outName = outFluid.isEmpty() ? "Empty" : outFluid.getHoverName().getString() + " " + outFluid.getAmount() + " mB";
            player.displayClientMessage(Component.literal(
                    "[Fermenter] Water: " + fermenter.getWaterTank().getFluidAmount() + " mB | Out: " + outName
                            + " | Progress: " + ((fermenter.getProgress() * 100) / FermenterBlockEntity.PROCESS_TICKS) + "%"
            ), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
