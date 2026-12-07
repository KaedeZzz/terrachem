package com.terrachem.mod.network;

import com.terrachem.mod.TerraChemMod;
import com.terrachem.mod.data.TerraChemSavedData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public record TelexSyncPayload(
        boolean openScreen,
        int credits,
        int researchData,
        int outpostLevel,
        int outpostProsperity,
        int fuelThroughputPct,
        int nutrientThroughputPct,
        boolean tier2Unlocked,
        String contractItemId,
        String contractLabelKey,
        int contractProgress,
        int contractTarget,
        int contractRewardCredits,
        int contractBonusCores,
        List<String> telexLog
) implements CustomPacketPayload {

    public static final Type<TelexSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(TerraChemMod.MODID, "telex_sync"));

    public static final StreamCodec<FriendlyByteBuf, TelexSyncPayload> STREAM_CODEC = StreamCodec.of(
            TelexSyncPayload::encode,
            TelexSyncPayload::decode
    );

    public static TelexSyncPayload fromData(TerraChemSavedData data, boolean openScreen) {
        TerraChemSavedData.ContractDef c = data.getActiveContract();
        return new TelexSyncPayload(
                openScreen,
                data.getCredits(),
                data.getResearchData(),
                data.getOutpostLevel(),
                data.getOutpostProsperity(),
                data.getFuelThroughputPct(),
                data.getNutrientThroughputPct(),
                data.isTier2Unlocked(),
                c.itemId(),
                c.labelKey(),
                data.getContractProgress(),
                c.targetAmount(),
                c.rewardCredits(),
                c.bonusPrecisionCores(),
                data.getTelexLog()
        );
    }

    private static void encode(FriendlyByteBuf buf, TelexSyncPayload msg) {
        buf.writeBoolean(msg.openScreen);
        buf.writeVarInt(msg.credits);
        buf.writeVarInt(msg.researchData);
        buf.writeVarInt(msg.outpostLevel);
        buf.writeVarInt(msg.outpostProsperity);
        buf.writeVarInt(msg.fuelThroughputPct);
        buf.writeVarInt(msg.nutrientThroughputPct);
        buf.writeBoolean(msg.tier2Unlocked);
        buf.writeUtf(msg.contractItemId);
        buf.writeUtf(msg.contractLabelKey);
        buf.writeVarInt(msg.contractProgress);
        buf.writeVarInt(msg.contractTarget);
        buf.writeVarInt(msg.contractRewardCredits);
        buf.writeVarInt(msg.contractBonusCores);
        buf.writeVarInt(msg.telexLog.size());
        for (String s : msg.telexLog) {
            buf.writeUtf(s);
        }
    }

    private static TelexSyncPayload decode(FriendlyByteBuf buf) {
        boolean open = buf.readBoolean();
        int credits = buf.readVarInt();
        int rd = buf.readVarInt();
        int level = buf.readVarInt();
        int prosperity = buf.readVarInt();
        int fuelPct = buf.readVarInt();
        int nutPct = buf.readVarInt();
        boolean t2 = buf.readBoolean();
        String cItem = buf.readUtf();
        String cLabel = buf.readUtf();
        int cProg = buf.readVarInt();
        int cTarget = buf.readVarInt();
        int cReward = buf.readVarInt();
        int cBonus = buf.readVarInt();
        int logSize = buf.readVarInt();
        List<String> logs = new ArrayList<>(logSize);
        for (int i = 0; i < logSize; i++) {
            logs.add(buf.readUtf());
        }
        return new TelexSyncPayload(open, credits, rd, level, prosperity, fuelPct, nutPct, t2,
                cItem, cLabel, cProg, cTarget, cReward, cBonus, logs);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
