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
import java.util.Locale;

/**
 * Final Destination Armor set (Helmet, Chestplate, Leggings, Boots) with Enderman kill scaling.
 */
public final class FinalDestinationArmorItem implements SkyblockItem, WearableItem {

    public static final String SET_ID = "FINAL_DESTINATION";
    private static final int DARK_ENDER_LEATHER_COLOR = 0x1D0A2E;

    // Kill milestones -> bonus Defense against Endermen (stored on piece for lore & Phase 6 combat hook)
    private static final long[] KILL_MILESTONES = {100, 300, 500, 1000, 2500, 5000, 10000, 15000, 25000, 50000, 75000, 100000};
    private static final double[] KILL_BONUS_DEF = {20, 40, 60, 80, 100, 120, 150, 175, 200, 230, 270, 310};

    private final String skyblockId;
    private final String displayName;
    private final Item vanillaItem;
    private final ItemCategory category;
    private final StatBlock baseStats;

    private FinalDestinationArmorItem(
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

    public static FinalDestinationArmorItem helmet() {
        return new FinalDestinationArmorItem(
                "FINAL_DESTINATION_HELMET",
                "Final Destination Helmet",
                Items.LEATHER_HELMET,
                ItemCategory.HELMET,
                StatBlock.builder()
                        .set(Stat.HEALTH, 105)
                        .set(Stat.DEFENSE, 120)
                        .set(Stat.INTELLIGENCE, 75)
                        .build()
        );
    }

    public static FinalDestinationArmorItem chestplate() {
        return new FinalDestinationArmorItem(
                "FINAL_DESTINATION_CHESTPLATE",
                "Final Destination Chestplate",
                Items.LEATHER_CHESTPLATE,
                ItemCategory.CHESTPLATE,
                StatBlock.builder()
                        .set(Stat.HEALTH, 145)
                        .set(Stat.DEFENSE, 180)
                        .set(Stat.INTELLIGENCE, 75)
                        .build()
        );
    }

    public static FinalDestinationArmorItem leggings() {
        return new FinalDestinationArmorItem(
                "FINAL_DESTINATION_LEGGINGS",
                "Final Destination Leggings",
                Items.LEATHER_LEGGINGS,
                ItemCategory.LEGGINGS,
                StatBlock.builder()
                        .set(Stat.HEALTH, 125)
                        .set(Stat.DEFENSE, 150)
                        .set(Stat.INTELLIGENCE, 75)
                        .build()
        );
    }

    public static FinalDestinationArmorItem boots() {
        return new FinalDestinationArmorItem(
                "FINAL_DESTINATION_BOOTS",
                "Final Destination Boots",
                Items.LEATHER_BOOTS,
                ItemCategory.BOOTS,
                StatBlock.builder()
                        .set(Stat.HEALTH, 95)
                        .set(Stat.DEFENSE, 100)
                        .set(Stat.INTELLIGENCE, 75)
                        .build()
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
        return Rarity.EPIC;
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
    public Integer getLeatherColor() {
        return DARK_ENDER_LEATHER_COLOR;
    }

    @Override
    public List<GemstoneSlot.GemstoneSlotType> getGemstoneSlotTypes() {
        return List.of(GemstoneSlot.GemstoneSlotType.RUBY, GemstoneSlot.GemstoneSlotType.COMBAT);
    }

    @Override
    public List<Component> getExtraLore(ItemData data) {
        double bonusDef = getEndermanDefenseBonus(data.kills());
        return List.of(
                Component.literal("Full Set Bonus: Vivacious Darkness")
                        .setStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.GOLD)),
                Component.literal("Costs 2 Soulflow per 5s while sneaking in combat.")
                        .setStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal(String.format(
                        Locale.ROOT,
                        "Enderman Kills: %,d (+%.0f Defense vs Endermen)",
                        data.kills(), bonusDef
                )).setStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.GREEN))
        );
    }
}
