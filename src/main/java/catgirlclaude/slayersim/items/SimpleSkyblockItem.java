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
    private final StatBlock baseStats;
    private final List<Component> statBlockExtraLines;
    private final List<Component> extraLoreLines;
    private final List<Component> requirementLoreLines;
    private final List<ItemRequirement> requirements;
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
                glint, skullTextureHash, null, StatBlock.empty(), List.of(), extraLoreLines, List.of(), List.of(), stackable);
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
        this(skyblockId, displayName, vanillaItem, baseRarity, category, categorySubtitle,
                glint, skullTextureHash, itemModelId, StatBlock.empty(), List.of(), extraLoreLines, List.of(), List.of(), stackable);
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
            StatBlock baseStats,
            List<Component> statBlockExtraLines,
            List<Component> extraLoreLines,
            List<Component> requirementLoreLines,
            boolean stackable
    ) {
        this(skyblockId, displayName, vanillaItem, baseRarity, category, categorySubtitle,
                glint, skullTextureHash, itemModelId, baseStats, statBlockExtraLines, extraLoreLines,
                requirementLoreLines, List.of(), stackable);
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
            StatBlock baseStats,
            List<Component> statBlockExtraLines,
            List<Component> extraLoreLines,
            List<Component> requirementLoreLines,
            List<ItemRequirement> requirements,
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
        this.baseStats = baseStats == null ? StatBlock.empty() : baseStats;
        this.statBlockExtraLines = statBlockExtraLines == null ? List.of() : List.copyOf(statBlockExtraLines);
        this.extraLoreLines = extraLoreLines == null ? List.of() : List.copyOf(extraLoreLines);
        this.requirementLoreLines = requirementLoreLines == null ? List.of() : List.copyOf(requirementLoreLines);
        this.requirements = requirements == null ? List.of() : List.copyOf(requirements);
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
        return baseStats;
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
    public List<Component> getStatBlockExtraLines(ItemData data) {
        return statBlockExtraLines;
    }

    @Override
    public List<Component> getExtraLore(ItemData data) {
        return extraLoreLines;
    }

    @Override
    public List<Component> getRequirementLore(ItemData data) {
        return requirementLoreLines;
    }

    @Override
    public List<ItemRequirement> getRequirements(ItemData data) {
        return requirements;
    }
}
