package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.stats.StatBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

import java.util.List;

/**
 * Immutable data-driven {@link SkyblockItem} + {@link WearableItem} for armor and equipment
 * loaded from {@code collection_items.json}.
 */
public final class SimpleWearableItem implements SkyblockItem, WearableItem {

    /**
     * Numeric stat line parsed from item lore for stats outside the core {@link catgirlclaude.slayersim.stats.Stat} enum
     * (e.g., Farming Fortune, Sea Creature Chance, Mining Speed, Sweep).
     */
    public record DisplayStat(String name, double value, String unit, ChatFormatting color) {
    }

    private final String skyblockId;
    private final String displayName;
    private final Item vanillaItem;
    private final Rarity baseRarity;
    private final ItemCategory category;
    private final String categorySubtitle;
    private final boolean glint;
    private final String skullTextureHash;
    private final Identifier itemModelId;
    private final Integer leatherColor;
    private final String setId;
    private final String setDisplayName;
    private final StatBlock baseStats;
    private final List<DisplayStat> extraDisplayStats;
    private final List<Component> statBlockExtraLines;
    private final List<Component> extraLoreLines;
    private final List<Component> requirementLoreLines;
    private final List<ItemRequirement> requirements;
    private final boolean stackable;

    public SimpleWearableItem(
            String skyblockId,
            String displayName,
            Item vanillaItem,
            Rarity baseRarity,
            ItemCategory category,
            String categorySubtitle,
            boolean glint,
            String skullTextureHash,
            Identifier itemModelId,
            Integer leatherColor,
            String setId,
            String setDisplayName,
            StatBlock baseStats,
            List<DisplayStat> extraDisplayStats,
            List<Component> statBlockExtraLines,
            List<Component> extraLoreLines,
            List<Component> requirementLoreLines,
            boolean stackable
    ) {
        this(skyblockId, displayName, vanillaItem, baseRarity, category, categorySubtitle, glint,
                skullTextureHash, itemModelId, leatherColor, setId, setDisplayName, baseStats,
                extraDisplayStats, statBlockExtraLines, extraLoreLines, requirementLoreLines, List.of(), stackable);
    }

    public SimpleWearableItem(
            String skyblockId,
            String displayName,
            Item vanillaItem,
            Rarity baseRarity,
            ItemCategory category,
            String categorySubtitle,
            boolean glint,
            String skullTextureHash,
            Identifier itemModelId,
            Integer leatherColor,
            String setId,
            String setDisplayName,
            StatBlock baseStats,
            List<DisplayStat> extraDisplayStats,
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
        this.leatherColor = leatherColor;
        this.setId = setId;
        this.setDisplayName = setDisplayName;
        this.baseStats = baseStats == null ? StatBlock.empty() : baseStats;
        this.extraDisplayStats = extraDisplayStats == null ? List.of() : List.copyOf(extraDisplayStats);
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

    public List<DisplayStat> getExtraDisplayStats() {
        return extraDisplayStats;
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
    public Integer getLeatherColor() {
        return leatherColor;
    }

    @Override
    public String getSetId() {
        return setId;
    }

    @Override
    public String getSetDisplayName() {
        return setDisplayName;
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
