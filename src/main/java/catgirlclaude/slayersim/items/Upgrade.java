package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;

import java.util.List;

/**
 * Pure stat calculations for item upgrades: Hot/Fuming Potato Books, The Art of War,
 * and socketed Gemstones.
 */
public final class Upgrade {

    public static final int MAX_HOT_POTATO_BOOKS = 10;
    public static final int MAX_FUMING_POTATO_BOOKS = 5;
    public static final int MAX_TOTAL_POTATO_BOOKS = MAX_HOT_POTATO_BOOKS + MAX_FUMING_POTATO_BOOKS;

    // Columns: COMMON, UNCOMMON, RARE, EPIC, LEGENDARY, MYTHIC
    private static final double[][] JASPER_TABLE = {
            {1, 1, 1, 2, 3, 4},      // Rough
            {2, 2, 3, 4, 4, 5},      // Flawed
            {3, 3, 4, 5, 6, 7},      // Fine
            {5, 6, 7, 8, 10, 12},    // Flawless
            {6, 7, 9, 11, 13, 16}    // Perfect
    };

    private static final double[][] OPAL_TABLE = {
            {1, 1, 1, 2, 2, 3},
            {2, 2, 2, 3, 3, 4},
            {3, 3, 3, 4, 4, 5},
            {4, 4, 5, 6, 8, 9},
            {5, 6, 7, 9, 11, 13}
    };

    private static final double[][] RUBY_AMETHYST_TABLE = {
            {1, 2, 3, 4, 5, 7},
            {3, 4, 5, 6, 8, 10},
            {4, 5, 6, 8, 10, 14},
            {5, 7, 10, 14, 18, 22},
            {6, 9, 13, 18, 24, 30}
    };

    private static final double[][] SAPPHIRE_TABLE = {
            {2, 3, 4, 5, 6, 7},
            {5, 5, 6, 7, 8, 10},
            {7, 8, 9, 10, 11, 12},
            {10, 11, 12, 14, 17, 20},
            {12, 14, 17, 20, 24, 30}
    };

    private static final double[][] ONYX_TABLE = {
            {1, 1, 2, 2, 3, 4},
            {2, 2, 3, 3, 4, 6},
            {3, 3, 4, 5, 6, 8},
            {4, 5, 6, 7, 8, 10},
            {5, 6, 7, 8, 10, 12}
    };

    private Upgrade() {
    }

    public static StatBlock computePotatoBookStats(ItemCategory category, int totalBooks) {
        int clamped = Math.clamp(totalBooks, 0, MAX_TOTAL_POTATO_BOOKS);
        if (clamped == 0 || category == null) {
            return StatBlock.empty();
        }
        if (category.isWeapon()) {
            return StatBlock.builder()
                    .set(Stat.DAMAGE, clamped * 2.0)
                    .set(Stat.STRENGTH, clamped * 2.0)
                    .build();
        }
        if (category.isArmor()) {
            return StatBlock.builder()
                    .set(Stat.HEALTH, clamped * 4.0)
                    .set(Stat.DEFENSE, clamped * 2.0)
                    .build();
        }
        return StatBlock.empty();
    }

    public static StatBlock computeArtOfWarStats(ItemCategory category, boolean applied) {
        if (!applied || category == null || !category.isWeapon()) {
            return StatBlock.empty();
        }
        return StatBlock.builder().set(Stat.STRENGTH, 5.0).build();
    }

    public static StatBlock computeGemstoneStats(List<GemstoneSlot> slots, Rarity effectiveRarity) {
        if (slots == null || slots.isEmpty()) {
            return StatBlock.empty();
        }
        StatBlock.Builder builder = StatBlock.builder();
        for (GemstoneSlot slot : slots) {
            if (slot.isPopulated()) {
                double val = getGemstoneStatValue(slot.appliedType(), slot.quality(), effectiveRarity);
                builder.add(slot.appliedType().getStat(), val);
            }
        }
        return builder.build();
    }

    public static double getGemstoneStatValue(GemstoneType type, GemstoneQuality quality, Rarity effectiveRarity) {
        if (type == null || quality == null || effectiveRarity == null) {
            return 0.0;
        }
        int rarityIdx = Math.min(effectiveRarity.ordinal(), Rarity.MYTHIC.ordinal());
        int qualityIdx = quality.ordinal();
        return switch (type) {
            case JASPER -> JASPER_TABLE[qualityIdx][rarityIdx];
            case OPAL -> OPAL_TABLE[qualityIdx][rarityIdx];
            case RUBY, AMETHYST -> RUBY_AMETHYST_TABLE[qualityIdx][rarityIdx];
            case SAPPHIRE -> SAPPHIRE_TABLE[qualityIdx][rarityIdx];
            case ONYX -> ONYX_TABLE[qualityIdx][rarityIdx];
        };
    }
}
