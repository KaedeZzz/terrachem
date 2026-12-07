package com.terrachem.mod.logistics;

import com.mojang.serialization.MapCodec;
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
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

public class StorageSiloBlock extends BaseEntityBlock {
    public static final MapCodec<StorageSiloBlock> CODEC = simpleCodec(StorageSiloBlock::new);

    public StorageSiloBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StorageSiloBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, ModBlockEntities.STORAGE_SILO.get(), StorageSiloBlockEntity::serverTick);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof StorageSiloBlockEntity silo) {
            return silo.getComparatorSignal();
        }
        return 0;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof StorageSiloBlockEntity be) {
            be.dropContents();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof StorageSiloBlockEntity silo && !stack.isEmpty()) {
            ItemStack rem = ItemHandlerHelper.insertItemStacked(silo.getInventory(), stack.copy(), false);
            if (rem.getCount() != stack.getCount()) {
                player.setItemInHand(hand, rem);
                return ItemInteractionResult.SUCCESS;
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof StorageSiloBlockEntity silo) {
            if (player.isShiftKeyDown()) {
                for (int i = 0; i < StorageSiloBlockEntity.SLOTS; i++) {
                    ItemStack out = silo.getInventory().extractItem(i, 64, false);
                    if (!out.isEmpty()) {
                        if (!player.addItem(out)) player.drop(out, false);
                        break;
                    }
                }
            }
            player.displayClientMessage(Component.literal(
                    "[金属料仓] 存量: " + silo.getTotalItemCount() + " 件 (潜行右键取出一组)"
            ), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
