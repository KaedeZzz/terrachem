package com.terrachem.mod.network;

import com.terrachem.mod.TerraChemMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record TelexActionPayload(int actionId) implements CustomPacketPayload {
    public static final int ACTION_ORDER_CORE = 1;
    public static final int ACTION_UNLOCK_TIER2 = 2;
    public static final int ACTION_CYCLE_CONTRACT = 3;

    public static final Type<TelexActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(TerraChemMod.MODID, "telex_action"));

    public static final StreamCodec<FriendlyByteBuf, TelexActionPayload> STREAM_CODEC = StreamCodec.of(
            (buf, msg) -> buf.writeVarInt(msg.actionId),
            buf -> new TelexActionPayload(buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
