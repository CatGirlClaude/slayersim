package catgirlclaude.slayersim.items.armor;

import catgirlclaude.slayersim.items.DungeonFloor;
import catgirlclaude.slayersim.items.GemstoneSlot;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemRequirement;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.items.WearableItem;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Shadow Assassin Armor (base Epic set and Livid-Fragmented {@code } Legendary set).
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
        return create("BOOTS", "Shadow Assassin Boots", Items.LEATHER_BOOTS, ItemCategory.BOOTS, 125, 55, fragged);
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
        String name = fragged ? SkyblockIcons.FRAGMENTED + " " + baseName : baseName;
        StatBlock stats = StatBlock.builder()
                .set(Stat.HEALTH, hp + (fragged ? 10 : 0))
                .set(Stat.DEFENSE, def)
                .set(Stat.STRENGTH, 25 + (fragged ? 5 : 0))
                .set(Stat.CRIT_DAMAGE, 25)
                .set(Stat.SPEED, 7 + (fragged ? 1 : 0))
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
        return fragged
                ? List.of(GemstoneSlot.GemstoneSlotType.JASPER, GemstoneSlot.GemstoneSlotType.COMBAT)
                : List.of(GemstoneSlot.GemstoneSlotType.JASPER);
    }

    @Override
    public List<Component> getExtraLore(ItemData data) {
        List<Component> lines = new ArrayList<>();
        switch (category) {
            case HELMET -> {
                lines.add(MenuIcons.plain("Piece Bonus: Pursuit", ChatFormatting.GOLD));
                lines.add(MenuIcons.line(
                        MenuIcons.text("On teleport, gain ", ChatFormatting.GRAY),
                        MenuIcons.text("invisibility ", ChatFormatting.DARK_GRAY),
                        MenuIcons.text("and ", ChatFormatting.GRAY),
                        MenuIcons.text("+20" + SkyblockIcons.SPEED, ChatFormatting.WHITE)
                ));
                lines.add(MenuIcons.line(
                        MenuIcons.text("Speed ", ChatFormatting.WHITE),
                        MenuIcons.text("for ", ChatFormatting.GRAY),
                        MenuIcons.text("10 ", ChatFormatting.GREEN),
                        MenuIcons.text("seconds.", ChatFormatting.GRAY)
                ));
            }
            case CHESTPLATE -> {
                lines.add(MenuIcons.plain("Piece Bonus: Sinew", ChatFormatting.GOLD));
                lines.add(MenuIcons.line(
                        MenuIcons.text("On teleport, gain ", ChatFormatting.GRAY),
                        MenuIcons.text("+10" + SkyblockIcons.STRENGTH + " Strength ", ChatFormatting.RED),
                        MenuIcons.text("for", ChatFormatting.GRAY)
                ));
                lines.add(MenuIcons.line(
                        MenuIcons.text("10 ", ChatFormatting.GREEN),
                        MenuIcons.text("seconds.", ChatFormatting.GRAY)
                ));
            }
            case LEGGINGS -> {
                lines.add(MenuIcons.plain("Piece Bonus: Salubrious", ChatFormatting.GOLD));
                lines.add(MenuIcons.line(
                        MenuIcons.text("On kill, heal ", ChatFormatting.GRAY),
                        MenuIcons.text("+15" + SkyblockIcons.HEALTH, ChatFormatting.RED),
                        MenuIcons.text(".", ChatFormatting.GRAY)
                ));
            }
            case BOOTS -> {
                lines.add(MenuIcons.plain("Piece Bonus: Fluxation", ChatFormatting.GOLD));
                lines.add(MenuIcons.line(
                        MenuIcons.text("On teleport, regen ", ChatFormatting.GRAY),
                        MenuIcons.text("10" + SkyblockIcons.INTELLIGENCE + " Mana", ChatFormatting.AQUA),
                        MenuIcons.text(".", ChatFormatting.GRAY)
                ));
            }
            default -> {
            }
        }
        lines.add(MenuIcons.line(
                MenuIcons.text("Cooldown: ", ChatFormatting.DARK_GRAY),
                MenuIcons.text("3s", ChatFormatting.GREEN)
        ));
        lines.add(Component.empty());
        lines.add(MenuIcons.line(
                MenuIcons.text("Full Set Bonus: Shadow Assassin ", ChatFormatting.GOLD),
                MenuIcons.text("(0/4)", ChatFormatting.GRAY)
        ));
        lines.add(MenuIcons.line(
                MenuIcons.text("Grants ", ChatFormatting.GRAY),
                MenuIcons.text("+1" + SkyblockIcons.STRENGTH + " Strength ", ChatFormatting.RED),
                MenuIcons.text("for every mob", ChatFormatting.GRAY)
        ));
        lines.add(MenuIcons.line(
                MenuIcons.text("you kill in ", ChatFormatting.GRAY),
                MenuIcons.text("The Catacombs", ChatFormatting.RED),
                MenuIcons.text(".", ChatFormatting.GRAY)
        ));
        lines.add(MenuIcons.plain("(Strength resets after each run)", ChatFormatting.DARK_GRAY));
        return lines;
    }

    private static final List<ItemRequirement> REQUIREMENTS = List.of(
            ItemRequirement.dungeonFloor(DungeonFloor.F5)
    );

    @Override
    public List<ItemRequirement> getRequirements(ItemData data) {
        return REQUIREMENTS;
    }

    @Override
    public List<Component> getRequirementLore(ItemData data) {
        return List.of(
                MenuIcons.line(
                        MenuIcons.text(SkyblockIcons.HEART_EXCLAMATION + " ", ChatFormatting.DARK_RED),
                        MenuIcons.text("Requires The Catacombs Floor V Completion.", ChatFormatting.RED)
                )
        );
    }
}
