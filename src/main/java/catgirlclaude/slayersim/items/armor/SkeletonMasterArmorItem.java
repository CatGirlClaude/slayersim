package catgirlclaude.slayersim.items.armor;

import catgirlclaude.slayersim.items.GemstoneSlot;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.items.WearableItem;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Skeleton Master Armor — Catacombs Dungeon Mob Armor supporting variable Stat Boost (0–50%)
 * and Floor of Origin selection in the Centauri Item Catalog.
 */
public final class SkeletonMasterArmorItem implements SkyblockItem, WearableItem {

    public static final String SET_ID = "SKELETON_MASTER";
    private static final int LEATHER_COLOR = 0xFF6B0B;

    private final String skyblockId;
    private final String displayName;
    private final Item vanillaItem;
    private final ItemCategory category;
    private final StatBlock baseStats;

    private SkeletonMasterArmorItem(
            String skyblockId,
            String displayName,
            Item vanillaItem,
            ItemCategory category,
            StatBlock baseStats
    ) {
        this.skyblockId = skyblockId;
        this.displayName = displayName;
        this.vanillaItem = vanillaItem;
        this.category = category;
        this.baseStats = baseStats;
    }

    public static SkeletonMasterArmorItem helmet() {
        return create("SKELETON_MASTER_HELMET", "Skeleton Master Helmet", Items.LEATHER_HELMET, ItemCategory.HELMET, 105, 55);
    }

    public static SkeletonMasterArmorItem chestplate() {
        return create("SKELETON_MASTER_CHESTPLATE", "Skeleton Master Chestplate", Items.LEATHER_CHESTPLATE, ItemCategory.CHESTPLATE, 150, 80);
    }

    public static SkeletonMasterArmorItem leggings() {
        return create("SKELETON_MASTER_LEGGINGS", "Skeleton Master Leggings", Items.LEATHER_LEGGINGS, ItemCategory.LEGGINGS, 130, 65);
    }

    public static SkeletonMasterArmorItem boots() {
        return create("SKELETON_MASTER_BOOTS", "Skeleton Master Boots", Items.LEATHER_BOOTS, ItemCategory.BOOTS, 95, 45);
    }

    private static SkeletonMasterArmorItem create(
            String id,
            String name,
            Item vanillaItem,
            ItemCategory category,
            double hp,
            double def
    ) {
        StatBlock stats = StatBlock.builder()
                .set(Stat.HEALTH, hp)
                .set(Stat.DEFENSE, def)
                .set(Stat.CRIT_CHANCE, 15)
                .set(Stat.CRIT_DAMAGE, 45)
                .build();
        return new SkeletonMasterArmorItem(id, name, vanillaItem, category, stats);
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
        return Rarity.EPIC;
    }

    @Override
    public ItemCategory getCategory() {
        return category;
    }

    @Override
    public String getCategorySubtitle() {
        return "DUNGEON " + category.getDisplayName();
    }

    @Override
    public StatBlock getBaseStats() {
        return baseStats;
    }

    @Override
    public String getSetId() {
        return SET_ID;
    }

    @Override
    public boolean isDungeonMobArmor() {
        return true;
    }

    @Override
    public Integer getLeatherColor() {
        return LEATHER_COLOR;
    }

    @Override
    public List<GemstoneSlot.GemstoneSlotType> getGemstoneSlotTypes() {
        return List.of(GemstoneSlot.GemstoneSlotType.COMBAT);
    }

    @Override
    public List<Component> getExtraLore(ItemData data) {
        return List.of(
                Component.literal("Full Set Bonus: Skeleton Master")
                        .setStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.GOLD)),
                Component.literal("Increases the damage of your bows by 25%.")
                        .setStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.GRAY))
        );
    }
}
