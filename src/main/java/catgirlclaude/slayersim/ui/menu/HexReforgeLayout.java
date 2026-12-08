package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemLoreBuilder;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.Reforge;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Pure filtering, slot-placement, random basic reforge rolling, and SkyBlock lore helpers
 * for The Hex Reforges and Reforge Guide screens ({@link HexGui}).
 */
public final class HexReforgeLayout {

    public static final int STONES_PER_PAGE = 15;

    private static final int[] ROW_1 = {12, 13, 14, 15, 16};
    private static final int[] ROW_2 = {21, 22, 23, 24, 25};

    private HexReforgeLayout() {
    }

    public static List<Reforge> stonesForItem(SkyblockItem item) {
        if (item == null || !item.isReforgeable()) {
            return List.of();
        }
        List<Reforge> stones = new ArrayList<>();
        for (Reforge reforge : Reforge.values()) {
            if (reforge.isReforgeStone() && reforge.isApplicableTo(item)) {
                stones.add(reforge);
            }
        }
        return List.copyOf(stones);
    }

    public static List<Reforge> basicReforgesForItem(SkyblockItem item) {
        if (item == null || !item.isReforgeable()) {
            return List.of();
        }
        return basicReforgesForCategory(item.getCategory());
    }

    public static List<Reforge> stonesForCategory(ItemCategory category) {
        if (category == null) {
            return List.of();
        }
        List<Reforge> stones = new ArrayList<>();
        for (Reforge reforge : Reforge.values()) {
            if (reforge.isReforgeStone() && reforge.isApplicableTo(category)) {
                stones.add(reforge);
            }
        }
        return List.copyOf(stones);
    }

    public static List<Reforge> basicReforgesForCategory(ItemCategory category) {
        if (category == null) {
            return List.of();
        }
        List<Reforge> basics = new ArrayList<>();
        for (Reforge reforge : Reforge.values()) {
            if (reforge.isBasicReforge() && reforge.isApplicableTo(category)) {
                basics.add(reforge);
            }
        }
        return List.copyOf(basics);
    }

    /**
     * Rolls a random basic reforge for {@code item}, excluding {@code current} whenever more than
     * one basic reforge is eligible.
     */
    public static Reforge rollRandomBasicReforge(SkyblockItem item, Reforge current, RandomGenerator rng) {
        List<Reforge> pool = basicReforgesForItem(item);
        if (pool.isEmpty()) {
            return null;
        }
        if (pool.size() == 1) {
            return pool.getFirst();
        }
        List<Reforge> candidates = new ArrayList<>(pool.size());
        for (Reforge r : pool) {
            if (r != current) {
                candidates.add(r);
            }
        }
        if (candidates.isEmpty()) {
            candidates = pool;
        }
        return candidates.get(rng.nextInt(candidates.size()));
    }

    public static int totalPages(int totalStones) {
        if (totalStones <= 0) {
            return 1;
        }
        return Math.max(1, (totalStones + STONES_PER_PAGE - 1) / STONES_PER_PAGE);
    }

    public static List<Reforge> slicePage(List<Reforge> stones, int page) {
        if (stones == null || stones.isEmpty()) {
            return List.of();
        }
        int totalPages = totalPages(stones.size());
        int clampedPage = Math.clamp(page, 0, totalPages - 1);
        int start = clampedPage * STONES_PER_PAGE;
        int end = Math.min(stones.size(), start + STONES_PER_PAGE);
        return List.copyOf(stones.subList(start, end));
    }

    /**
     * Returns slot indices within {@link HexEnchantLayout#GRID_SLOTS} matching
     * {@code reference/guis/393_the_hex_reforges.md} (7 stones -> 21, 22, 23, 24, 25, 31, 33).
     */
    public static int[] stoneSlotsForCount(int countOnPage) {
        if (countOnPage <= 0) {
            return new int[0];
        }
        int clamped = Math.min(countOnPage, STONES_PER_PAGE);
        if (clamped <= 5) {
            return centeredRow2Slots(clamped);
        }
        if (clamped <= 10) {
            int[] row3 = centeredRow3Slots(clamped - 5);
            int[] result = new int[5 + row3.length];
            System.arraycopy(ROW_2, 0, result, 0, 5);
            System.arraycopy(row3, 0, result, 5, row3.length);
            return result;
        }
        int[] row3 = centeredRow3Slots(clamped - 10);
        int[] result = new int[10 + row3.length];
        System.arraycopy(ROW_1, 0, result, 0, 5);
        System.arraycopy(ROW_2, 0, result, 5, 5);
        System.arraycopy(row3, 0, result, 10, row3.length);
        return result;
    }

    private static int[] centeredRow2Slots(int count) {
        return switch (count) {
            case 1 -> new int[]{23};
            case 2 -> new int[]{22, 24};
            case 3 -> new int[]{22, 23, 24};
            case 4 -> new int[]{21, 22, 24, 25};
            default -> ROW_2.clone();
        };
    }

    private static int[] centeredRow3Slots(int count) {
        return switch (count) {
            case 1 -> new int[]{32};
            case 2 -> new int[]{31, 33};
            case 3 -> new int[]{31, 32, 33};
            case 4 -> new int[]{30, 31, 33, 34};
            default -> new int[]{30, 31, 32, 33, 34};
        };
    }

    public static List<Component> buildAppliesHeaderLines(
            Reforge reforge,
            Rarity effectiveRarity,
            ItemCategory category
    ) {
        Rarity rarity = effectiveRarity == null ? Rarity.COMMON : effectiveRarity;
        String article = (rarity == Rarity.UNCOMMON || rarity == Rarity.EPIC) ? "an " : "a ";
        CategoryLabel catLabel = categoryLabel(reforge, category);

        String fullPlain = reforge.getDisplayName() + " applies the following stats to "
                + article + rarity.getDisplayName() + " " + catLabel.label() + ".";
        boolean wrapBeforeTo = fullPlain.length() > 41;

        Component boldRarity = Component.literal(rarity.getDisplayName() + " ")
                .setStyle(Style.EMPTY.withItalic(false).withColor(rarity.getColor()).withBold(true));
        Component coloredCategory = MenuIcons.text(catLabel.label(), catLabel.color());

        if (wrapBeforeTo) {
            return List.of(
                    MenuIcons.line(
                            MenuIcons.text(reforge.getDisplayName() + " ", ChatFormatting.BLUE),
                            MenuIcons.text("applies the following stats", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("to " + article, ChatFormatting.GRAY),
                            boldRarity,
                            coloredCategory,
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
        }
        return List.of(
                MenuIcons.line(
                        MenuIcons.text(reforge.getDisplayName() + " ", ChatFormatting.BLUE),
                        MenuIcons.text("applies the following stats to", ChatFormatting.GRAY)
                ),
                MenuIcons.line(
                        MenuIcons.text(article, ChatFormatting.GRAY),
                        boldRarity,
                        coloredCategory,
                        MenuIcons.text(".", ChatFormatting.GRAY)
                )
        );
    }

    public static List<Component> buildStatLines(
            Reforge reforge,
            Rarity effectiveRarity,
            SkyblockProfile profile
    ) {
        if (reforge == null) {
            return List.of();
        }
        StatBlock stats = reforge.getStats(effectiveRarity);
        int cataLevel = profile != null ? profile.getSkillLevel(SkillType.DUNGEONEERING) : 0;

        List<Component> lines = new ArrayList<>();
        for (Stat stat : ItemLoreBuilder.getLoreStatOrder()) {
            double val = stats.get(stat);
            if (reforge == Reforge.WITHERED && stat == Stat.STRENGTH) {
                val += cataLevel;
            } else if (reforge == Reforge.ANCIENT && stat == Stat.CRIT_DAMAGE) {
                val += cataLevel;
            }
            if (Math.abs(val) < 1e-6) {
                continue;
            }
            lines.add(formatReforgeStatLine(stat, val));
        }
        return lines;
    }

    public static Component formatReforgeStatLine(Stat stat, double value) {
        String sign = value >= 0.0 ? "+" : "";
        String suffix = stat.isPercentage() ? "%" : "";
        String valuePart = sign + MenuIcons.formatStatNumber(value) + suffix + " ";
        String statPart = stat.getIcon() + " " + stat.getDisplayName();
        return MenuIcons.line(
                MenuIcons.text(valuePart, stat.getColor()),
                MenuIcons.text(statPart, stat.getColor())
        );
    }

    private record CategoryLabel(String label, ChatFormatting color) {
    }

    private static CategoryLabel categoryLabel(Reforge reforge, ItemCategory category) {
        if (category == null) {
            return new CategoryLabel("Item", ChatFormatting.GRAY);
        }
        if (category.isMeleeWeapon()) {
            return new CategoryLabel("Melee Weapon", ChatFormatting.RED);
        }
        if (category.isBow()) {
            return new CategoryLabel("Bow", ChatFormatting.RED);
        }
        if (reforge == Reforge.LOVING && category == ItemCategory.CHESTPLATE) {
            return new CategoryLabel("Chestplate", ChatFormatting.RED);
        }
        if (reforge == Reforge.RIDICULOUS && category == ItemCategory.HELMET) {
            return new CategoryLabel("Helmet", ChatFormatting.RED);
        }
        if (category.isArmor()) {
            return new CategoryLabel("Armor Piece", ChatFormatting.RED);
        }
        if (reforge == Reforge.BLOOD_SOAKED && category == ItemCategory.CLOAK) {
            return new CategoryLabel("Cloak", ChatFormatting.BLUE);
        }
        if (reforge == Reforge.BLOODSHOT && category == ItemCategory.BELT) {
            return new CategoryLabel("Belt", ChatFormatting.BLUE);
        }
        if (category.isEquipment()) {
            return new CategoryLabel("Equipment", ChatFormatting.BLUE);
        }
        return new CategoryLabel(category.getDisplayName(), ChatFormatting.GRAY);
    }
}
