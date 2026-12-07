package com.terrachem.mod.block;

import com.terrachem.mod.data.TerraChemSavedData;
import com.terrachem.mod.network.TelexSyncPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Orbital Telex Terminal (轨道电传终端):
 * Right-click opens the retro-CRT Frontier Charter management screen.
 */
public class TelexTerminalBlock extends Block {
    public TelexTerminalBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            TerraChemSavedData data = TerraChemSavedData.get(serverLevel);
            PacketDistributor.sendToPlayer(serverPlayer, TelexSyncPayload.fromData(data, true));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
