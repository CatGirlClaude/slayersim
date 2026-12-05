package catgirlclaude.slayersim.crafting;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Recipe Book categories matching {@code reference/guis/133_recipe_book.md} 1:1.
 */
public enum RecipeCategory {
    FARMING("farming", "Farming Recipes", 13, Items.GOLDEN_HOE),
    MINING("mining", "Mining Recipes", 20, Items.STONE_PICKAXE),
    COMBAT("combat", "Combat Recipes", 21, Items.STONE_SWORD),
    FISHING("fishing", "Fishing Recipes", 22, Items.FISHING_ROD),
    FORAGING("foraging", "Foraging Recipes", 23, Items.JUNGLE_SAPLING),
    ENCHANTING("enchanting", "Enchanting Recipes", 24, Items.ENCHANTING_TABLE),
    ALCHEMY("alchemy", "Alchemy Recipes", 29, Items.BREWING_STAND),
    CARPENTRY("carpentry", "Carpentry Recipes", 30, Items.CRAFTING_TABLE),
    HUNTING("hunting", "Hunting Recipes", 31, Items.LEAD),
    SLAYER("slayer", "Slayer Recipes", 32, Items.BOW),
    SPECIAL("special", "Special Recipes", 33, Items.NETHER_STAR);

    private final String id;
    private final String displayName;
    private final int menuSlot;
    private final Item iconItem;

    RecipeCategory(String id, String displayName, int menuSlot, Item iconItem) {
        this.id = id;
        this.displayName = displayName;
        this.menuSlot = menuSlot;
        this.iconItem = iconItem;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getMenuSlot() {
        return menuSlot;
    }

    public Item getIconItem() {
        return iconItem;
    }

    public static RecipeCategory fromId(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        for (RecipeCategory cat : values()) {
            if (cat.id.equalsIgnoreCase(raw) || cat.name().equalsIgnoreCase(raw)) {
                return cat;
            }
        }
        return null;
    }
}
