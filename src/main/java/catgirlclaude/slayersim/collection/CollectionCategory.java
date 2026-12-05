package catgirlclaude.slayersim.collection;

import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Top-level SkyBlock Collection categories matching {@code reference/guis/100_collections.md}.
 */
public enum CollectionCategory {
    FARMING("farming", "Farming Collections", "Farming", 20, Items.GOLDEN_HOE, ChatFormatting.GREEN, false),
    MINING("mining", "Mining Collections", "Mining", 21, Items.STONE_PICKAXE, ChatFormatting.GREEN, false),
    COMBAT("combat", "Combat Collections", "Combat", 22, Items.STONE_SWORD, ChatFormatting.GREEN, false),
    FORAGING("foraging", "Foraging Collections", "Foraging", 23, Items.JUNGLE_SAPLING, ChatFormatting.GREEN, false),
    FISHING("fishing", "Fishing Collections", "Fishing", 24, Items.FISHING_ROD, ChatFormatting.GREEN, false),
    BOSS("boss", "Boss Collections", "Boss", 31, Items.WITHER_SKELETON_SKULL, ChatFormatting.DARK_PURPLE, true),
    RIFT("rift", "Rift Collections", "Rift", 32, Items.MYCELIUM, ChatFormatting.GREEN, false);

    private final String id;
    private final String displayName;
    private final String shortName;
    private final int menuSlot;
    private final Item iconItem;
    private final ChatFormatting titleColor;
    private final boolean boss;

    CollectionCategory(
            String id,
            String displayName,
            String shortName,
            int menuSlot,
            Item iconItem,
            ChatFormatting titleColor,
            boolean boss
    ) {
        this.id = id;
        this.displayName = displayName;
        this.shortName = shortName;
        this.menuSlot = menuSlot;
        this.iconItem = iconItem;
        this.titleColor = titleColor;
        this.boss = boss;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getShortName() {
        return shortName;
    }

    public int getMenuSlot() {
        return menuSlot;
    }

    public Item getIconItem() {
        return iconItem;
    }

    public ChatFormatting getTitleColor() {
        return titleColor;
    }

    public boolean isBoss() {
        return boss;
    }

    public static CollectionCategory fromId(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        for (CollectionCategory cat : values()) {
            if (cat.id.equalsIgnoreCase(raw)
                    || cat.name().equalsIgnoreCase(raw)
                    || cat.shortName.equalsIgnoreCase(raw)
                    || cat.displayName.equalsIgnoreCase(raw)) {
                return cat;
            }
        }
        return null;
    }
}
