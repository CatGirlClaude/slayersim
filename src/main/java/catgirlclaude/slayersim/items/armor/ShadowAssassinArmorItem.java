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
 * Shadow Assassin Armor (base Epic set and Livid-Fragmented {@code ⚚} Legendary set).
 */
public final class ShadowAssassinArmorItem implements SkyblockItem, WearableItem {

    public static final String BASE_SET_ID = "SHADOW_ASSASSIN";
    public static final String FRAGGED_SET_ID = "STARRED_SHADOW_ASSASSIN";
    private static final String HELMET_SKULL_HASH = "a1aa14de9c158d3513949c85cabb9e37848b984ec3fb5b44a3219f4fb58a00da";
    private static final int LEATHER_COLOR = 0x000000;

    private final String skyblockId;
    private final String displayName;
    private final Item vanillaItem;
    private final ItemCategory category;
    private final StatBlock baseStats;
    private final boolean fragged;

    private ShadowAssassinArmorItem(
            String skyblockId,
            String displayName,
            Item vanillaItem,
            ItemCategory category,
            StatBlock baseStats,
            boolean fragged
    ) {
        this.skyblockId = skyblockId;
        this.displayName = displayName;
        this.vanillaItem = vanillaItem;
        this.category = category;
        this.baseStats = baseStats;
        this.fragged = fragged;
    }

    public static ShadowAssassinArmorItem helmet(boolean fragged) {
        return create("HELMET", "Shadow Assassin Helmet", Items.PLAYER_HEAD, ItemCategory.HELMET, 160, 70, fragged);
    }

    public static ShadowAssassinArmorItem chestplate(boolean fragged) {
        return create("CHESTPLATE", "Shadow Assassin Chestplate", Items.LEATHER_CHESTPLATE, ItemCategory.CHESTPLATE, 240, 110, fragged);
    }

    public static ShadowAssassinArmorItem leggings(boolean fragged) {
        return create("LEGGINGS", "Shadow Assassin Leggings", Items.LEATHER_LEGGINGS, ItemCategory.LEGGINGS, 210, 95, fragged);
    }

    public static ShadowAssassinArmorItem boots(boolean fragged) {
        return create("BOOTS", "Shadow Assassin Boots", Items.LEATHER_BOOTS, ItemCategory.BOOTS, 140, 55, fragged);
    }

    private static ShadowAssassinArmorItem create(
            String pieceSuffix,
            String baseName,
            Item vanillaItem,
            ItemCategory category,
            double hp,
            double def,
            boolean fragged
    ) {
        String prefix = fragged ? "STARRED_SHADOW_ASSASSIN_" : "SHADOW_ASSASSIN_";
        String name = fragged ? "⚚ " + baseName : baseName;
        StatBlock stats = StatBlock.builder()
                .set(Stat.HEALTH, hp + (fragged ? 10 : 0))
                .set(Stat.DEFENSE, def + (fragged ? 5 : 0))
                .set(Stat.STRENGTH, 25 + (fragged ? 5 : 0))
                .set(Stat.CRIT_DAMAGE, 25)
                .set(Stat.SPEED, 7)
                .build();
        return new ShadowAssassinArmorItem(prefix + pieceSuffix, name, vanillaItem, category, stats, fragged);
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
        return fragged ? Rarity.LEGENDARY : Rarity.EPIC;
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
        return fragged ? FRAGGED_SET_ID : BASE_SET_ID;
    }

    @Override
    public String getBaseSetId() {
        return BASE_SET_ID;
    }

    @Override
    public boolean isFragged() {
        return fragged;
    }

    @Override
    public String getSkullTextureHash() {
        return category == ItemCategory.HELMET ? HELMET_SKULL_HASH : null;
    }

    @Override
    public Integer getLeatherColor() {
        return category == ItemCategory.HELMET ? null : LEATHER_COLOR;
    }

    @Override
    public List<GemstoneSlot.GemstoneSlotType> getGemstoneSlotTypes() {
        return List.of(GemstoneSlot.GemstoneSlotType.JASPER, GemstoneSlot.GemstoneSlotType.COMBAT);
    }

    @Override
    public List<Component> getExtraLore(ItemData data) {
        return List.of(
                Component.literal("Full Set Bonus: Shadow Assassin")
                        .setStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.GOLD)),
                Component.literal("Collect the shadows of the enemies you kill")
                        .setStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("increasing your damage for the rest of the dungeon.")
                        .setStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.GRAY))
        );
    }
}
