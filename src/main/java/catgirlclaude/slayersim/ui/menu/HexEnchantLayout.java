package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Pure filtering, sorting, pagination, slot-placement, and conflict-detection helpers
 * for The Hex enchantment selection screens ({@link HexGui}).
 */
public final class HexEnchantLayout {

    public static final int ENCHANTS_PER_PAGE = 15;

    public static final int[] GRID_SLOTS = {
            12, 13, 14, 15, 16,
            21, 22, 23, 24, 25,
            30, 31, 32, 33, 34
    };

    public enum SortMode {
        DEFAULT("Default"),
        MISSING_FIRST("Missing Enchantments First"),
        A_TO_Z("A to Z"),
        Z_TO_A("Z to A");

        private final String displayName;

        SortMode(String displayName) {
            this.displayName = displayName;
        }

        public String displayName() {
            return displayName;
        }

        public SortMode next() {
            SortMode[] vals = values();
            return vals[(ordinal() + 1) % vals.length];
        }

        public SortMode previous() {
            SortMode[] vals = values();
            return vals[(ordinal() - 1 + vals.length) % vals.length];
        }
    }

    private HexEnchantLayout() {
    }

    public static List<Enchant> filterAndSort(
            ItemCategory category,
            ItemData data,
            boolean ultimateOnly,
            SortMode mode
    ) {
        if (category == null) {
            return List.of();
        }
        SortMode effectiveMode = mode == null ? SortMode.MISSING_FIRST : mode;
        List<Enchant> filtered = new ArrayList<>();
        for (Enchant enchant : Enchant.values()) {
            if (enchant.isApplicableTo(category) && enchant.isUltimate() == ultimateOnly) {
                filtered.add(enchant);
            }
        }
        switch (effectiveMode) {
            case DEFAULT -> {
                // Preserve enum order.
            }
            case MISSING_FIRST -> filtered.sort(Comparator.comparingInt(
                    e -> (data != null && data.getEnchantLevel(e) > 0) ? 1 : 0
            ));
            case A_TO_Z -> filtered.sort(Comparator.comparing(
                    e -> e.getDisplayName().toLowerCase(java.util.Locale.ROOT)
            ));
            case Z_TO_A -> filtered.sort(Comparator.<Enchant, String>comparing(
                    e -> e.getDisplayName().toLowerCase(java.util.Locale.ROOT)
            ).reversed());
        }
        return List.copyOf(filtered);
    }

    public static int totalPages(int totalEnchants) {
        if (totalEnchants <= 0) {
            return 1;
        }
        return Math.max(1, (totalEnchants + ENCHANTS_PER_PAGE - 1) / ENCHANTS_PER_PAGE);
    }

    public static List<Enchant> slicePage(List<Enchant> sorted, int page) {
        if (sorted == null || sorted.isEmpty()) {
            return List.of();
        }
        int totalPages = totalPages(sorted.size());
        int clampedPage = Math.clamp(page, 0, totalPages - 1);
        int start = clampedPage * ENCHANTS_PER_PAGE;
        int end = Math.min(sorted.size(), start + ENCHANTS_PER_PAGE);
        return List.copyOf(sorted.subList(start, end));
    }

    public static int[] levelSlotsForMaxLevel(int maxLevel) {
        if (maxLevel <= 0) {
            return new int[0];
        }
        return switch (maxLevel) {
            case 1 -> new int[]{23};
            case 2 -> new int[]{22, 24};
            case 3 -> new int[]{22, 23, 24};
            case 4 -> new int[]{22, 23, 24, 31};
            case 5 -> new int[]{22, 23, 24, 31, 32};
            case 6 -> new int[]{22, 23, 24, 31, 32, 33};
            case 7 -> new int[]{13, 14, 15, 22, 23, 24, 31};
            case 8 -> new int[]{13, 14, 15, 22, 23, 24, 31, 32};
            case 9 -> new int[]{13, 14, 15, 22, 23, 24, 31, 32, 33};
            default -> Arrays.copyOf(GRID_SLOTS, Math.min(maxLevel, GRID_SLOTS.length));
        };
    }

    public static List<Enchant> findActiveConflicts(Enchant target, ItemData data) {
        if (target == null || data == null) {
            return List.of();
        }
        Set<Enchant> conflicts = new LinkedHashSet<>();
        if (target.isUltimate()) {
            for (String key : data.enchants().keySet()) {
                Enchant existing = Enchant.fromId(key);
                if (existing != null && existing != target && existing.isUltimate() && data.getEnchantLevel(existing) > 0) {
                    conflicts.add(existing);
                }
            }
        }
        for (Enchant candidate : target.getConflicts()) {
            if (data.getEnchantLevel(candidate) > 0) {
                conflicts.add(candidate);
            }
        }
        return List.copyOf(conflicts);
    }
}
