package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.stats.StatBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

import java.util.List;

/**
 * Immutable data-driven {@link SkyblockItem} for materials, upgrade items, and Power Stones.
 */
public final class SimpleSkyblockItem implements SkyblockItem {

    private final String skyblockId;
    private final String displayName;
    private final Item vanillaItem;
    private final Rarity baseRarity;
    private final ItemCategory category;
    private final String categorySubtitle;
    private final boolean glint;
    private final String skullTextureHash;
    private final Identifier itemModelId;
    private final List<Component> extraLoreLines;
    private final boolean stackable;

    public SimpleSkyblockItem(
            String skyblockId,
            String displayName,
            Item vanillaItem,
            Rarity baseRarity,
            ItemCategory category,
            String categorySubtitle,
            boolean glint,
            String skullTextureHash,
            List<Component> extraLoreLines,
            boolean stackable
    ) {
        this(skyblockId, displayName, vanillaItem, baseRarity, category, categorySubtitle,
                glint, skullTextureHash, null, extraLoreLines, stackable);
    }

    public SimpleSkyblockItem(
            String skyblockId,
            String displayName,
            Item vanillaItem,
            Rarity baseRarity,
            ItemCategory category,
            String categorySubtitle,
            boolean glint,
            String skullTextureHash,
            Identifier itemModelId,
            List<Component> extraLoreLines,
            boolean stackable
    ) {
        this.skyblockId = skyblockId;
        this.displayName = displayName;
        this.vanillaItem = vanillaItem;
        this.baseRarity = baseRarity;
        this.category = category;
        this.categorySubtitle = categorySubtitle != null ? categorySubtitle : category.getDisplayName();
        this.glint = glint;
        this.skullTextureHash = skullTextureHash;
        this.itemModelId = itemModelId;
        this.extraLoreLines = extraLoreLines == null ? List.of() : List.copyOf(extraLoreLines);
        this.stackable = stackable;
    }

    @Override
    public String getSkyblockId() {
        return skyblockId;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public Item getVanillaItem() {
        return vanillaItem;
    }

    @Override
    public Rarity getBaseRarity() {
        return baseRarity;
    }

    @Override
    public ItemCategory getCategory() {
        return category;
    }

    @Override
    public String getCategorySubtitle() {
        return categorySubtitle;
    }

    @Override
    public StatBlock getBaseStats() {
        return StatBlock.empty();
    }

    @Override
    public boolean hasGlint() {
        return glint;
    }

    @Override
    public String getSkullTextureHash() {
        return skullTextureHash;
    }

    @Override
    public Identifier getItemModelId() {
        return itemModelId;
    }

    @Override
    public boolean isStackable() {
        return stackable;
    }

    @Override
    public List<Component> getExtraLore(ItemData data) {
        return extraLoreLines;
    }
}
