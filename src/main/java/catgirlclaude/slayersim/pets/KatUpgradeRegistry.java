package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.items.Rarity;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Registry of all Kat the Pet Sitter rarity upgrade paths, discounted coin costs,
 * required items, and real-time wait durations (with Kat Flower / Bouquet support).
 */
public final class KatUpgradeRegistry {

    public static final long HOUR_MS = 3_600_000L;
    public static final long DAY_MS = 86_400_000L;
    public static final long KAT_FLOWER_SKIP_MS = DAY_MS;
    public static final long KAT_BOUQUET_SKIP_MS = 5L * DAY_MS;

    public record Ingredient(String itemId, int count) {
    }

    public record KatUpgradeSpec(
            String petTypeId,
            Rarity fromRarity,
            Rarity toRarity,
            long baseCoins,
            long durationMs,
            List<Ingredient> materials
    ) {
        public long discountedCoins(int petLevel) {
            return computeDiscountedCoins(baseCoins, petLevel);
        }
    }

    private static final Map<String, KatUpgradeSpec> SPECS = new LinkedHashMap<>();

    static {
        registerAll();
    }

    private KatUpgradeRegistry() {
    }

    private static String key(String petTypeId, Rarity fromRarity) {
        return PetStorage.PetRecord.normalizeTypeId(petTypeId) + ":" + fromRarity.name();
    }

    private static void register(KatUpgradeSpec spec) {
        SPECS.put(key(spec.petTypeId(), spec.fromRarity()), spec);
    }

    public static KatUpgradeSpec getUpgrade(String petTypeId, Rarity fromRarity) {
        if (petTypeId == null || fromRarity == null) {
            return null;
        }
        return SPECS.get(key(petTypeId, fromRarity));
    }

    public static boolean hasUpgrade(PetType type, Rarity fromRarity) {
        return type != null && getUpgrade(type.id(), fromRarity) != null;
    }

    /**
     * Kat grants a 0.3% coin discount per pet level (up to 30% at Level 100).
     */
    public static long computeDiscountedCoins(long baseCoins, int petLevel) {
        if (baseCoins <= 0L) {
            return 0L;
        }
        int clamped = Math.clamp(petLevel, 1, 100);
        return Math.round(baseCoins * (1.0 - 0.003 * clamped));
    }

    public static String formatDuration(long durationMs) {
        if (durationMs <= 0L) {
            return "Ready!";
        }
        long totalSeconds = (durationMs + 999L) / 1000L;
        long days = totalSeconds / 86_400L;
        long hours = (totalSeconds % 86_400L) / 3_600L;
        long minutes = (totalSeconds % 3_600L) / 60L;
        long seconds = totalSeconds % 60L;

        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append("d ");
        if (hours > 0 || days > 0) sb.append(hours).append("h ");
        if (minutes > 0 || hours > 0 || days > 0) sb.append(minutes).append("m ");
        sb.append(seconds).append("s");
        return sb.toString().trim();
    }

    /**
     * Formats a duration in natural English units (e.g. {@code "4 days 12 hours"},
     * {@code "27 minutes"}, {@code "1 hour"}) matching Hypixel Kat's GUI text.
     */
    public static String formatNaturalDuration(long durationMs) {
        if (durationMs <= 0L) {
            return "Ready!";
        }
        long totalSeconds = (durationMs + 999L) / 1000L;
        long days = totalSeconds / 86_400L;
        long hours = (totalSeconds % 86_400L) / 3_600L;
        long minutes = (totalSeconds % 3_600L) / 60L;
        long seconds = totalSeconds % 60L;

        StringBuilder sb = new StringBuilder();
        appendNaturalUnit(sb, days, "day");
        appendNaturalUnit(sb, hours, "hour");
        appendNaturalUnit(sb, minutes, "minute");
        appendNaturalUnit(sb, seconds, "second");
        return sb.toString();
    }

    private static void appendNaturalUnit(StringBuilder sb, long amount, String singular) {
        if (amount <= 0L) {
            return;
        }
        if (!sb.isEmpty()) {
            sb.append(' ');
        }
        sb.append(amount).append(' ').append(singular);
        if (amount != 1L) {
            sb.append('s');
        }
    }

    private static void registerAll() {
        // Scatha (0.28 Common -> Legendary)
        register(new KatUpgradeSpec("SCATHA", Rarity.COMMON, Rarity.UNCOMMON, 50_000L, HOUR_MS,
                List.of(new Ingredient("GEMSTONE_MIXTURE", 4))));
        register(new KatUpgradeSpec("SCATHA", Rarity.UNCOMMON, Rarity.RARE, 100_000L, 6L * HOUR_MS,
                List.of(new Ingredient("GEMSTONE_MIXTURE", 8))));
        register(new KatUpgradeSpec("SCATHA", Rarity.RARE, Rarity.EPIC, 250_000L, DAY_MS,
                List.of(new Ingredient("GEMSTONE_MIXTURE", 16))));
        register(new KatUpgradeSpec("SCATHA", Rarity.EPIC, Rarity.LEGENDARY, 500_000L, 7L * DAY_MS,
                List.of(new Ingredient("GEMSTONE_MIXTURE", 32))));

        // Ender Dragon
        register(new KatUpgradeSpec("ENDER_DRAGON", Rarity.EPIC, Rarity.LEGENDARY, 400_000_000L, 30L * DAY_MS,
                List.of(new Ingredient("SUMMONING_EYE", 8))));

        // Black Cat
        register(new KatUpgradeSpec("BLACK_CAT", Rarity.LEGENDARY, Rarity.MYTHIC, 1_000_000L, HOUR_MS,
                List.of(new Ingredient("BLACK_WOOLEN_YARN", 1))));

        // Phoenix
        register(new KatUpgradeSpec("PHOENIX", Rarity.SPECIAL, Rarity.VERY_SPECIAL, 100_000_000L, 20L * DAY_MS,
                List.of(new Ingredient("ENCHANTED_BLAZE_POWDER", 1024))));

        // Bal
        register(new KatUpgradeSpec("BAL", Rarity.COMMON, Rarity.UNCOMMON, 50_000L, HOUR_MS,
                List.of(new Ingredient("YOGGIE", 10))));
        register(new KatUpgradeSpec("BAL", Rarity.UNCOMMON, Rarity.RARE, 150_000L, 6L * HOUR_MS,
                List.of(new Ingredient("YOGGIE", 25))));
        register(new KatUpgradeSpec("BAL", Rarity.RARE, Rarity.EPIC, 500_000L, DAY_MS,
                List.of(new Ingredient("YOGGIE", 50))));
        register(new KatUpgradeSpec("BAL", Rarity.EPIC, Rarity.LEGENDARY, 2_000_000L, 10L * DAY_MS,
                List.of(new Ingredient("YOGGIE", 100))));

        // Glacite Golem
        register(new KatUpgradeSpec("GLACITE_GOLEM", Rarity.COMMON, Rarity.UNCOMMON, 250_000L, DAY_MS,
                List.of(new Ingredient("ENCHANTED_GLACITE", 128))));
        register(new KatUpgradeSpec("GLACITE_GOLEM", Rarity.UNCOMMON, Rarity.RARE, 500_000L, 2L * DAY_MS,
                List.of(new Ingredient("ENCHANTED_GLACITE", 256))));
        register(new KatUpgradeSpec("GLACITE_GOLEM", Rarity.RARE, Rarity.EPIC, 1_000_000L, 3L * DAY_MS,
                List.of(new Ingredient("ENCHANTED_GLACITE", 512))));
        register(new KatUpgradeSpec("GLACITE_GOLEM", Rarity.EPIC, Rarity.LEGENDARY, 2_500_000L, 5L * DAY_MS,
                List.of(new Ingredient("GLACITE_AMALGAMATION", 8))));

        // Enderman
        register(new KatUpgradeSpec("ENDERMAN", Rarity.COMMON, Rarity.UNCOMMON, 1_000L, DAY_MS, List.of()));
        register(new KatUpgradeSpec("ENDERMAN", Rarity.UNCOMMON, Rarity.RARE, 5_000L, 2L * DAY_MS, List.of()));
        register(new KatUpgradeSpec("ENDERMAN", Rarity.RARE, Rarity.EPIC, 10_000L, 6L * DAY_MS, List.of()));
        register(new KatUpgradeSpec("ENDERMAN", Rarity.EPIC, Rarity.LEGENDARY, 40_000_000L, 12L * DAY_MS,
                List.of(new Ingredient("ENCHANTED_EYE_OF_ENDER", 8))));
        register(new KatUpgradeSpec("ENDERMAN", Rarity.LEGENDARY, Rarity.MYTHIC, 1_000_000L, HOUR_MS,
                List.of(new Ingredient("ENDERMAN_CORTEX_REWRITER", 1))));

        // Blaze
        register(new KatUpgradeSpec("BLAZE", Rarity.COMMON, Rarity.UNCOMMON, 5_000L, DAY_MS,
                List.of(new Ingredient("ENCHANTED_BLAZE_POWDER", 64))));
        register(new KatUpgradeSpec("BLAZE", Rarity.UNCOMMON, Rarity.RARE, 250_000L, 2L * DAY_MS,
                List.of(new Ingredient("ENCHANTED_BLAZE_POWDER", 128))));
        register(new KatUpgradeSpec("BLAZE", Rarity.RARE, Rarity.EPIC, 500_000L, 3L * DAY_MS,
                List.of(new Ingredient("ENCHANTED_BLAZE_POWDER", 256))));
        register(new KatUpgradeSpec("BLAZE", Rarity.EPIC, Rarity.LEGENDARY, 1_000_000L, 5L * DAY_MS,
                List.of(new Ingredient("ENCHANTED_BLAZE_ROD", 5))));

        // Parrot
        register(new KatUpgradeSpec("PARROT", Rarity.EPIC, Rarity.LEGENDARY, 15_000_000L, 10L * DAY_MS,
                List.of(new Ingredient("ENCHANTED_FEATHER", 16))));
    }
}
