package catgirlclaude.slayersim.items.armor;

import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemRequirement;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.items.WearableItem;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;

/**
 * Final Destination Armor set (Helmet, Chestplate, Leggings, Boots) with Enderman kill scaling.
 */
public final class FinalDestinationArmorItem implements SkyblockItem, WearableItem {

    public static final String SET_ID = "FINAL_DESTINATION";
    private static final String HELMET_SKULL_HASH = "6217c56bbd77f647b8403803ed7ed982dd7afcf8a2ca4133d2c357ee0896efe2";
    private static final int DARK_LEATHER_COLOR = 0x0A0011;
    private static final int LEGGINGS_LEATHER_COLOR = 0xFF75FF;

    // Kill milestones -> bonus Defense against Endermen (stored on piece for lore & Phase 6 combat hook)
    private static final long[] KILL_MILESTONES = {100, 300, 500, 1000, 2500, 5000, 10000, 15000, 25000, 50000, 75000, 100000};
    private static final double[] KILL_BONUS_DEF = {20, 40, 60, 80, 100, 120, 150, 175, 200, 230, 270, 310};

    private final String skyblockId;
    private final String displayName;
    private final Item vanillaItem;
    private final ItemCategory category;
    private final StatBlock baseStats;
    private final Integer leatherColor;

    private FinalDestinationArmorItem(
            String skyblockId,
            String displayName,
            Item vanillaItem,
            ItemCategory category,
            StatBlock baseStats,
            Integer leatherColor
    ) {
        this.skyblockId = skyblockId;
        this.displayName = displayName;
        this.vanillaItem = vanillaItem;
        this.category = category;
        this.baseStats = baseStats;
        this.leatherColor = leatherColor;
    }

    public static FinalDestinationArmorItem helmet() {
        return new FinalDestinationArmorItem(
                "FINAL_DESTINATION_HELMET",
                "Final Destination Helmet",
                Items.PLAYER_HEAD,
                ItemCategory.HELMET,
                StatBlock.builder()
                        .set(Stat.HEALTH, 140)
                        .set(Stat.DEFENSE, 100)
                        .set(Stat.INTELLIGENCE, 100)
                        .build(),
                null
        );
    }

    public static FinalDestinationArmorItem chestplate() {
        return new FinalDestinationArmorItem(
                "FINAL_DESTINATION_CHESTPLATE",
                "Final Destination Chestplate",
                Items.LEATHER_CHESTPLATE,
                ItemCategory.CHESTPLATE,
                StatBlock.builder()
                        .set(Stat.HEALTH, 200)
                        .set(Stat.DEFENSE, 100)
                        .set(Stat.INTELLIGENCE, 100)
                        .build(),
                DARK_LEATHER_COLOR
        );
    }

    public static FinalDestinationArmorItem leggings() {
        return new FinalDestinationArmorItem(
                "FINAL_DESTINATION_LEGGINGS",
                "Final Destination Leggings",
                Items.LEATHER_LEGGINGS,
                ItemCategory.LEGGINGS,
                StatBlock.builder()
                        .set(Stat.HEALTH, 160)
                        .set(Stat.DEFENSE, 100)
                        .set(Stat.INTELLIGENCE, 100)
                        .build(),
                LEGGINGS_LEATHER_COLOR
        );
    }

    public static FinalDestinationArmorItem boots() {
        return new FinalDestinationArmorItem(
                "FINAL_DESTINATION_BOOTS",
                "Final Destination Boots",
                Items.LEATHER_BOOTS,
                ItemCategory.BOOTS,
                StatBlock.builder()
                        .set(Stat.HEALTH, 100)
                        .set(Stat.DEFENSE, 100)
                        .set(Stat.INTELLIGENCE, 100)
                        .build(),
                DARK_LEATHER_COLOR
        );
    }

    public static double getEndermanDefenseBonus(long kills) {
        double bonus = 0.0;
        for (int i = 0; i < KILL_MILESTONES.length; i++) {
            if (kills >= KILL_MILESTONES[i]) {
                bonus = KILL_BONUS_DEF[i];
            } else {
                break;
            }
        }
        return bonus;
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
        return Rarity.LEGENDARY;
    }

    @Override
    public ItemCategory getCategory() {
        return category;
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
    public String getSkullTextureHash() {
        return category == ItemCategory.HELMET ? HELMET_SKULL_HASH : null;
    }

    @Override
    public Integer getLeatherColor() {
        return leatherColor;
    }

    @Override
    public List<Component> getExtraLore(ItemData data) {
        long kills = Math.max(0L, data.kills());
        double bonusDef = getEndermanDefenseBonus(kills);

        Long nextMilestone = null;
        double nextBonusDef = 0.0;
        for (int i = 0; i < KILL_MILESTONES.length; i++) {
            if (kills < KILL_MILESTONES[i]) {
                nextMilestone = KILL_MILESTONES[i];
                nextBonusDef = KILL_BONUS_DEF[i];
                break;
            }
        }

        Component nextUpgradeLine = nextMilestone != null
                ? MenuIcons.line(
                        MenuIcons.text("Next Upgrade: ", ChatFormatting.GRAY),
                        MenuIcons.text(String.format(Locale.ROOT, "+%.0f%s ", nextBonusDef, SkyblockIcons.DEFENSE), ChatFormatting.GREEN),
                        MenuIcons.text("(", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.format(Locale.ROOT, "%,d", kills), ChatFormatting.GREEN),
                        MenuIcons.text("/", ChatFormatting.GRAY),
                        MenuIcons.text(String.format(Locale.ROOT, "%,d", nextMilestone), ChatFormatting.RED),
                        MenuIcons.text(")", ChatFormatting.DARK_GRAY)
                )
                : MenuIcons.line(
                        MenuIcons.text("MAXED OUT! ", ChatFormatting.GREEN),
                        MenuIcons.text("(", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.format(Locale.ROOT, "%,d", kills), ChatFormatting.GREEN),
                        MenuIcons.text(")", ChatFormatting.DARK_GRAY)
                );

        return List.of(
                MenuIcons.line(
                        MenuIcons.text("Full Set Bonus: Vivacious Darkness ", ChatFormatting.GOLD),
                        MenuIcons.text("(0/4)", ChatFormatting.GRAY)
                ),
                MenuIcons.line(
                        MenuIcons.text("Costs ", ChatFormatting.GRAY),
                        MenuIcons.text("2" + SkyblockIcons.SOULFLOW + " Soulflow ", ChatFormatting.DARK_AQUA),
                        MenuIcons.text("per 5s in combat", ChatFormatting.GRAY)
                ),
                MenuIcons.line(
                        MenuIcons.text("while ", ChatFormatting.GRAY),
                        MenuIcons.text("sneaking", ChatFormatting.GREEN),
                        MenuIcons.text(":", ChatFormatting.GRAY)
                ),
                MenuIcons.line(
                        MenuIcons.text(SkyblockIcons.BULLET + " ", ChatFormatting.DARK_AQUA),
                        MenuIcons.text("+30" + SkyblockIcons.STRENGTH + " Strength", ChatFormatting.RED)
                ),
                MenuIcons.line(
                        MenuIcons.text(SkyblockIcons.BULLET + " ", ChatFormatting.DARK_AQUA),
                        MenuIcons.text("+20" + SkyblockIcons.ATTACK_SPEED + " Attack Speed", ChatFormatting.YELLOW)
                ),
                MenuIcons.line(
                        MenuIcons.text(SkyblockIcons.BULLET + " ", ChatFormatting.DARK_AQUA),
                        MenuIcons.text("+10" + SkyblockIcons.SPEED + " Speed", ChatFormatting.WHITE)
                ),
                MenuIcons.line(
                        MenuIcons.text(SkyblockIcons.BULLET + " ", ChatFormatting.DARK_AQUA),
                        MenuIcons.text("Multiply ", ChatFormatting.GRAY),
                        MenuIcons.text(SkyblockIcons.INTELLIGENCE + " Intelligence ", ChatFormatting.AQUA),
                        MenuIcons.text("by ", ChatFormatting.GRAY),
                        MenuIcons.text("1.25x", ChatFormatting.AQUA)
                ),
                MenuIcons.line(
                        MenuIcons.text(SkyblockIcons.BULLET + " ", ChatFormatting.DARK_AQUA),
                        MenuIcons.text("+200" + SkyblockIcons.FEROCITY + " Ferocity ", ChatFormatting.RED),
                        MenuIcons.text("against Endermen", ChatFormatting.GRAY)
                ),
                MenuIcons.line(
                        MenuIcons.text(SkyblockIcons.BULLET + " ", ChatFormatting.DARK_AQUA),
                        MenuIcons.text("+100% ", ChatFormatting.GREEN),
                        MenuIcons.text("damage against Endermen", ChatFormatting.GRAY)
                ),
                Component.empty(),
                MenuIcons.plain("Piece Bonus: Enderman Bulwark", ChatFormatting.GOLD),
                MenuIcons.plain("Kill Endermen to accumulate defense", ChatFormatting.GRAY),
                MenuIcons.plain("against them.", ChatFormatting.GRAY),
                MenuIcons.line(
                        MenuIcons.text("Piece Bonus: ", ChatFormatting.GRAY),
                        MenuIcons.text(String.format(Locale.ROOT, "+%.0f%s", bonusDef, SkyblockIcons.DEFENSE), ChatFormatting.GREEN)
                ),
                nextUpgradeLine
        );
    }

    private static final List<ItemRequirement> REQUIREMENTS = List.of(
            ItemRequirement.slayer(SlayerType.ENDERMAN, 3)
    );

    @Override
    public List<ItemRequirement> getRequirements(ItemData data) {
        return REQUIREMENTS;
    }

    @Override
    public List<Component> getRequirementLore(ItemData data) {
        return List.of(
                MenuIcons.line(
                        MenuIcons.text(SkyblockIcons.SKULL + " ", ChatFormatting.DARK_RED),
                        MenuIcons.text("Requires ", ChatFormatting.RED),
                        MenuIcons.text("Enderman Slayer 3", ChatFormatting.DARK_PURPLE),
                        MenuIcons.text(".", ChatFormatting.RED)
                )
        );
    }
}
