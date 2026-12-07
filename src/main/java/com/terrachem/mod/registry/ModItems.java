package com.terrachem.mod.registry;

import com.terrachem.mod.TerraChemMod;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

public final class ModItems {
    private ModItems() {}

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TerraChemMod.MODID);

    // Chemical & Industrial Products
    public static final DeferredItem<Item> COKE = ITEMS.register("coke",
            () -> new BurnableItem(new Item.Properties(), 3200));

    public static final DeferredItem<Item> SYNTHETIC_FUEL = ITEMS.register("synthetic_fuel",
            () -> new BurnableItem(new Item.Properties(), 4800));

    public static final DeferredItem<Item> HEAVY_BITUMEN = ITEMS.registerSimpleItem("heavy_bitumen");

    public static final DeferredItem<Item> INDUSTRIAL_STEEL_INGOT = ITEMS.registerSimpleItem("industrial_steel_ingot");

    public static final DeferredItem<Item> MACHINE_FRAME = ITEMS.registerSimpleItem("machine_frame");

    public static final DeferredItem<Item> NUTRIENT_PACK = ITEMS.registerSimpleItem("nutrient_pack");

    // Orbital Import & Tech Progression Items
    public static final DeferredItem<Item> PRECISION_CORE = ITEMS.registerSimpleItem("precision_core",
            new Item.Properties().rarity(Rarity.UNCOMMON));

    public static final DeferredItem<Item> PATENT_CHIP_T2 = ITEMS.registerSimpleItem("patent_chip_t2",
            new Item.Properties().rarity(Rarity.RARE).stacksTo(1));

    // Fluid Buckets
    public static final DeferredItem<BucketItem> BRINE_BUCKET = ITEMS.register("brine_bucket",
            () -> new BucketItem(ModFluids.BRINE_SOURCE.get(),
                    new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    public static final DeferredItem<BucketItem> CRUDE_TAR_BUCKET = ITEMS.register("crude_tar_bucket",
            () -> new BucketItem(ModFluids.CRUDE_TAR_SOURCE.get(),
                    new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    public static final DeferredItem<BucketItem> BIO_ETHANOL_BUCKET = ITEMS.register("bio_ethanol_bucket",
            () -> new BucketItem(ModFluids.BIO_ETHANOL_SOURCE.get(),
                    new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    public static final DeferredItem<BucketItem> NUTRIENT_SOLUTION_BUCKET = ITEMS.register("nutrient_solution_bucket",
            () -> new BucketItem(ModFluids.NUTRIENT_SOLUTION_SOURCE.get(),
                    new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    public static class BurnableItem extends Item {
        private final int burnTicks;

        public BurnableItem(Properties properties, int burnTicks) {
            super(properties);
            this.burnTicks = burnTicks;
        }

        @Override
        public int getBurnTime(ItemStack itemStack, @Nullable RecipeType<?> recipeType) {
            return this.burnTicks;
        }
    }
}
