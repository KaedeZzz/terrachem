package com.terrachem.mod.data;

import com.terrachem.mod.TerraChemMod;
import com.terrachem.mod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * World-level economy, outpost throughput, orbital contract, and patent state.
 * Stored in the Overworld DataStorage so all players and dimensions share one frontier ledger.
 */
public class TerraChemSavedData extends SavedData {
    private static final String DATA_NAME = TerraChemMod.MODID + "_frontier_ledger";

    // Currencies & Progression
    private int credits = 100;
    private int researchData = 0;
    private int outpostLevel = 1;
    private int outpostProsperity = 100; // 0 .. 1000
    private int fuelThroughputPct = 0;   // 0 .. 100
    private int nutrientThroughputPct = 0; // 0 .. 100
    private boolean tier2Unlocked = false;

    // Active Orbital Contract
    private int contractIndex = 0;
    private int contractProgress = 0;

    // Optional registered orbital launch pad for drop delivery
    @Nullable
    private BlockPos lastLaunchPadPos = null;

    // Recent Orbital Telex bulletins (newest first, max 6)
    private final List<String> telexLog = new ArrayList<>();

    public record ContractDef(String id, String itemId, int targetAmount, int rewardCredits, int bonusPrecisionCores, String labelKey) {}

    public static final List<ContractDef> CONTRACTS = List.of(
            new ContractDef("bitumen_batch", "terrachem:heavy_bitumen", 16, 260, 1, "contract.terrachem.bitumen_batch"),
            new ContractDef("coke_shipment", "terrachem:coke", 32, 220, 0, "contract.terrachem.coke_shipment"),
            new ContractDef("synfuel_reserve", "terrachem:synthetic_fuel", 16, 340, 1, "contract.terrachem.synfuel_reserve"),
            new ContractDef("steel_quota", "terrachem:industrial_steel_ingot", 16, 380, 1, "contract.terrachem.steel_quota"),
            new ContractDef("nutrient_export", "terrachem:nutrient_pack", 24, 300, 0, "contract.terrachem.nutrient_export")
    );

    // Closed whitelist of TerraChem processed goods accepted by Orbital Launch Pad
    public static final Map<String, Integer> WHITELIST_UNIT_CREDITS = Map.of(
            "terrachem:coke", 6,
            "terrachem:heavy_bitumen", 14,
            "terrachem:synthetic_fuel", 18,
            "terrachem:industrial_steel_ingot", 22,
            "terrachem:nutrient_pack", 12,
            "terrachem:bio_ethanol_bucket", 28,
            "terrachem:brine_bucket", 10
    );

    public static final int PRECISION_CORE_COST_CREDITS = 200;
    public static final int TIER2_PATENT_COST_CREDITS = 500;
    public static final int TIER2_PATENT_COST_RESEARCH = 250;

    public TerraChemSavedData() {
        addTelex("[ORBITAL] Frontier Charter initialized. Establish steady Outpost throughput.");
        addTelex("[MARKET] Priority Contract posted: Heavy Bitumen refining batch.");
    }

    public static TerraChemSavedData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(TerraChemSavedData::new, TerraChemSavedData::load),
                DATA_NAME
        );
    }

    public static TerraChemSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        TerraChemSavedData data = new TerraChemSavedData();
        data.credits = tag.getInt("Credits");
        data.researchData = tag.getInt("ResearchData");
        data.outpostLevel = Math.max(1, tag.getInt("OutpostLevel"));
        data.outpostProsperity = tag.getInt("OutpostProsperity");
        data.fuelThroughputPct = tag.getInt("FuelThroughputPct");
        data.nutrientThroughputPct = tag.getInt("NutrientThroughputPct");
        data.tier2Unlocked = tag.getBoolean("Tier2Unlocked");
        data.contractIndex = Math.floorMod(tag.getInt("ContractIndex"), CONTRACTS.size());
        data.contractProgress = tag.getInt("ContractProgress");
        if (tag.contains("LastPadX")) {
            data.lastLaunchPadPos = new BlockPos(tag.getInt("LastPadX"), tag.getInt("LastPadY"), tag.getInt("LastPadZ"));
        }
        data.telexLog.clear();
        ListTag logList = tag.getList("TelexLog", Tag.TAG_STRING);
        for (int i = 0; i < logList.size(); i++) {
            data.telexLog.add(logList.getString(i));
        }
        if (data.telexLog.isEmpty()) {
            data.addTelex("[ORBITAL] Telemetry link restored.");
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("Credits", credits);
        tag.putInt("ResearchData", researchData);
        tag.putInt("OutpostLevel", outpostLevel);
        tag.putInt("OutpostProsperity", outpostProsperity);
        tag.putInt("FuelThroughputPct", fuelThroughputPct);
        tag.putInt("NutrientThroughputPct", nutrientThroughputPct);
        tag.putBoolean("Tier2Unlocked", tier2Unlocked);
        tag.putInt("ContractIndex", contractIndex);
        tag.putInt("ContractProgress", contractProgress);
        if (lastLaunchPadPos != null) {
            tag.putInt("LastPadX", lastLaunchPadPos.getX());
            tag.putInt("LastPadY", lastLaunchPadPos.getY());
            tag.putInt("LastPadZ", lastLaunchPadPos.getZ());
        }
        ListTag logList = new ListTag();
        for (String line : telexLog) {
            logList.add(StringTag.valueOf(line));
        }
        tag.put("TelexLog", logList);
        return tag;
    }

    public int getCredits() { return credits; }
    public int getResearchData() { return researchData; }
    public int getOutpostLevel() { return outpostLevel; }
    public int getOutpostProsperity() { return outpostProsperity; }
    public int getFuelThroughputPct() { return fuelThroughputPct; }
    public int getNutrientThroughputPct() { return nutrientThroughputPct; }
    public boolean isTier2Unlocked() { return tier2Unlocked; }
    public ContractDef getActiveContract() { return CONTRACTS.get(contractIndex); }
    public int getContractProgress() { return contractProgress; }
    @Nullable
    public BlockPos getLastLaunchPadPos() { return lastLaunchPadPos; }
    public List<String> getTelexLog() { return List.copyOf(telexLog); }

    public void setLastLaunchPadPos(BlockPos pos) {
        this.lastLaunchPadPos = pos;
        setDirty();
    }

    public void addTelex(String message) {
        telexLog.add(0, message);
        while (telexLog.size() > 6) {
            telexLog.remove(telexLog.size() - 1);
        }
        setDirty();
    }

    /**
     * Called by OutpostTerminalBlockEntity every 100 ticks (5 seconds) to report real throughput.
     */
    public void recordOutpostCycle(int fuelPct, int nutrientPct) {
        this.fuelThroughputPct = Math.clamp(fuelPct, 0, 100);
        this.nutrientThroughputPct = Math.clamp(nutrientPct, 0, 100);

        int avgFulfillment = (this.fuelThroughputPct + this.nutrientThroughputPct) / 2;
        if (avgFulfillment >= 80) {
            // Positive flow reward: prosperity climbs and research data generates continuously
            int gain = 10 + (outpostLevel * 4);
            outpostProsperity = Math.min(1000, outpostProsperity + gain);
            int rdGain = 4 * outpostLevel + (avgFulfillment >= 95 ? 2 : 0);
            researchData += rdGain;

            if (outpostLevel == 1 && outpostProsperity >= 400) {
                outpostLevel = 2;
                addTelex("[OUTPOST] Outpost upgraded to Tier II! Research output boosted.");
            } else if (outpostLevel == 2 && outpostProsperity >= 850) {
                outpostLevel = 3;
                addTelex("[OUTPOST] Outpost reached Tier III Industrial Hub status!");
            }
        } else if (avgFulfillment >= 40) {
            // Partial supply: small research trickle, steady prosperity
            researchData += outpostLevel;
        } else {
            // No destructive penalty: prosperity gently decays toward baseline
            if (outpostProsperity > 50) {
                outpostProsperity = Math.max(50, outpostProsperity - 6);
            }
        }
        setDirty();
    }

    public static boolean isOrbitalWhitelisted(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return WHITELIST_UNIT_CREDITS.containsKey(key.toString());
    }

    public static int getUnitCredits(Item item) {
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
        return WHITELIST_UNIT_CREDITS.getOrDefault(key.toString(), 0);
    }

    /**
     * Settles a launched batch of whitelisted chemical goods.
     * Returns bonus Precision Cores earned if a contract was completed.
     */
    public int settleOrbitalShipment(ItemStack stack) {
        if (!isOrbitalWhitelisted(stack)) return 0;
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String id = key.toString();
        int count = stack.getCount();
        int baseCredits = getUnitCredits(stack.getItem()) * count;
        credits += baseCredits;

        int bonusCores = 0;
        ContractDef active = getActiveContract();
        if (active.itemId().equals(id)) {
            contractProgress += count;
            if (contractProgress >= active.targetAmount()) {
                credits += active.rewardCredits();
                bonusCores += active.bonusPrecisionCores();
                addTelex("[CONTRACT] Completed " + active.id() + ": +" + active.rewardCredits() + " CR"
                        + (bonusCores > 0 ? " & +" + bonusCores + " Core" : ""));
                contractIndex = (contractIndex + 1) % CONTRACTS.size();
                contractProgress = 0;
                addTelex("[MARKET] New Contract assigned: " + getActiveContract().id());
            }
        }
        setDirty();
        return bonusCores;
    }

    public boolean cycleContract() {
        contractIndex = (contractIndex + 1) % CONTRACTS.size();
        contractProgress = 0;
        addTelex("[MARKET] Switched active contract to: " + getActiveContract().id());
        setDirty();
        return true;
    }

    public boolean spendForPrecisionCore() {
        if (credits < PRECISION_CORE_COST_CREDITS) return false;
        credits -= PRECISION_CORE_COST_CREDITS;
        addTelex("[DROP] Dispatched Precision Control Core (-" + PRECISION_CORE_COST_CREDITS + " CR).");
        setDirty();
        return true;
    }

    public boolean unlockTier2Patent() {
        if (tier2Unlocked) return false;
        if (credits < TIER2_PATENT_COST_CREDITS || researchData < TIER2_PATENT_COST_RESEARCH) return false;
        credits -= TIER2_PATENT_COST_CREDITS;
        researchData -= TIER2_PATENT_COST_RESEARCH;
        tier2Unlocked = true;
        addTelex("[PATENT] Tier II Acid-Alkali Patent UNLOCKED! Charter upgraded.");
        setDirty();
        return true;
    }

    public ItemStack createPrecisionCoreStack() {
        return new ItemStack(ModItems.PRECISION_CORE.get(), 1);
    }

    public ItemStack createTier2PatentStack() {
        return new ItemStack(ModItems.PATENT_CHIP_T2.get(), 1);
    }
}
