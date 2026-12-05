package catgirlclaude.slayersim.crafting;

import catgirlclaude.slayersim.items.Rarity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * SkyBlock menu Trades matching {@code reference/guis/143_trades.md}.
 */
public final class TradeRegistry {

    public record TradeCost(String itemId, String displayName, int count) {
    }

    public record SkyblockTrade(
            String id,
            String outputItemId,
            String displayName,
            Item iconItem,
            Rarity rarity,
            int outputCount,
            double coinCost,
            List<TradeCost> itemCosts,
            List<String> descriptionLines,
            boolean glint
    ) {
    }

    private static final List<SkyblockTrade> TRADES = List.of(
            trade("COAL", "Coal", Items.COAL, Rarity.COMMON, 2, 0,
                    List.of(cost("LOG", "Oak Log", 1)), List.of(), false),
            trade("GRASS", "Grass", Items.GRASS_BLOCK, Rarity.COMMON, 4, 0,
                    List.of(cost("DIRT", "Dirt", 4)), List.of(), false),
            trade("DIRT", "Dirt", Items.DIRT, Rarity.COMMON, 2, 0,
                    List.of(cost("SEEDS", "Seeds", 8)), List.of(), false),
            trade("CLAY_BALL", "Clay Ball", Items.CLAY_BALL, Rarity.COMMON, 1, 0,
                    List.of(cost("SEEDS", "Seeds", 12)), List.of(), false),
            trade("LEAVES", "Oak Leaves", Items.OAK_LEAVES, Rarity.COMMON, 1, 0,
                    List.of(cost("SAPLING", "Oak Sapling", 1)), List.of(), false),
            trade("LEAVES-1", "Spruce Leaves", Items.SPRUCE_LEAVES, Rarity.COMMON, 1, 0,
                    List.of(cost("SAPLING-1", "Spruce Sapling", 1)), List.of(), false),
            trade("LEAVES-2", "Birch Leaves", Items.BIRCH_LEAVES, Rarity.COMMON, 1, 0,
                    List.of(cost("SAPLING-2", "Birch Sapling", 1)), List.of(), false),
            trade("LEAVES-3", "Jungle Leaves", Items.JUNGLE_LEAVES, Rarity.COMMON, 1, 0,
                    List.of(cost("SAPLING-3", "Jungle Sapling", 1)), List.of(), false),
            trade("VINE", "Vines", Items.VINE, Rarity.COMMON, 1, 0,
                    List.of(cost("LEAVES-3", "Jungle Leaves", 5)), List.of(), false),
            trade("LEAVES_2", "Acacia Leaves", Items.ACACIA_LEAVES, Rarity.COMMON, 1, 0,
                    List.of(cost("SAPLING-4", "Acacia Sapling", 1)), List.of(), false),
            trade("LEAVES_2-1", "Dark Oak Leaves", Items.DARK_OAK_LEAVES, Rarity.COMMON, 1, 0,
                    List.of(cost("SAPLING-5", "Dark Oak Sapling", 1)), List.of(), false),
            trade("ENCHANTED_BONE_MEAL", "Enchanted Bone Meal", Items.BONE_MEAL, Rarity.COMMON, 1, 0,
                    List.of(cost("BONE", "Bone", 32)),
                    List.of("Instantly grows crops and saplings."), true),
            trade("LONG_GRASS-1", "Long Grass", Items.SHORT_GRASS, Rarity.COMMON, 1, 0,
                    List.of(cost("DIRT", "Dirt", 8)), List.of(), false),
            trade("LONG_GRASS-2", "Fern", Items.FERN, Rarity.COMMON, 1, 0,
                    List.of(cost("DIRT", "Dirt", 8)), List.of(), false),
            trade("DEAD_BUSH", "Dead Bush", Items.DEAD_BUSH, Rarity.COMMON, 1, 0,
                    List.of(cost("DIRT", "Dirt", 8)), List.of(), false),
            trade("DOUBLE_PLANT-2", "Double Tallgrass", Items.TALL_GRASS, Rarity.COMMON, 1, 0,
                    List.of(cost("DIRT", "Dirt", 8)), List.of(), false),
            trade("WATER_BUCKET", "Water Bucket", Items.WATER_BUCKET, Rarity.COMMON, 1, 12,
                    List.of(), List.of(), false),
            trade("LAVA_BUCKET", "Lava Bucket", Items.LAVA_BUCKET, Rarity.COMMON, 1, 20,
                    List.of(), List.of(), false),
            trade("MILK_BUCKET", "Milk Bucket", Items.MILK_BUCKET, Rarity.COMMON, 1, 50,
                    List.of(), List.of(), false),
            trade("SOUL_SAND", "Soul Sand", Items.SOUL_SAND, Rarity.COMMON, 1, 0,
                    List.of(cost("SAND", "Sand", 2), cost("FERMENTED_SPIDER_EYE", "Fermented Spider Eye", 1)),
                    List.of(), false),
            trade("NETHER_BRICK_ITEM", "Nether Brick", Items.NETHER_BRICK, Rarity.COMMON, 1, 0,
                    List.of(cost("NETHERRACK", "Netherrack", 1)), List.of(), false),
            trade("SPONGE", "Sponge", Items.SPONGE, Rarity.COMMON, 1, 0,
                    List.of(cost("WET_SPONGE", "Wet Sponge", 1)), List.of(), false),
            trade("TELEPORT_PAD", "Teleport Pad", Items.END_PORTAL_FRAME, Rarity.UNCOMMON, 2, 0,
                    List.of(cost("ENCHANTED_EYE_OF_ENDER", "Enchanted Eye of Ender", 1)),
                    List.of("Places a Teleport Pad down, allowing", "you to teleport to any other", "Teleport Pad on your private island!"), true)
    );

    private TradeRegistry() {
    }

    public static List<SkyblockTrade> all() {
        return TRADES;
    }

    private static TradeCost cost(String itemId, String displayName, int count) {
        return new TradeCost(itemId, displayName, count);
    }

    private static SkyblockTrade trade(
            String outputItemId,
            String displayName,
            Item iconItem,
            Rarity rarity,
            int outputCount,
            double coinCost,
            List<TradeCost> itemCosts,
            List<String> desc,
            boolean glint
    ) {
        return new SkyblockTrade(outputItemId, outputItemId, displayName, iconItem, rarity, outputCount, coinCost, itemCosts, desc, glint);
    }
}
