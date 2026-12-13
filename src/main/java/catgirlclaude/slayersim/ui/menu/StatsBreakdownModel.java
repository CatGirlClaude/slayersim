package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatModifier;
import catgirlclaude.slayersim.stats.StatModifierCategory;
import catgirlclaude.slayersim.stats.StatPipeline;
import net.minecraft.ChatFormatting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pure, server-free data model and aggregation/formatting helpers for the 4-tier Stats Breakdown UI.
 */
public final class StatsBreakdownModel {

    public enum BreakdownStage {
        FLAT("Flat Bonuses"),
        ADDITIVE("Additive Buffs"),
        MULTIPLICATIVE("Multiplicative Buffs"),
        CAP("Cap");

        private final String title;

        BreakdownStage(String title) {
            this.title = title;
        }

        public String getTitle() {
            return title;
        }
    }

    public record PipelinePlacement(int[] stageSlots, int[] arrowSlots) {
    }

    public record ResolvedEntry(
            String label,
            double value,
            StatModifierCategory category,
            String itemId,
            String flattenedFromName,
            ChatFormatting flattenedFromColor,
            List<StatModifier.SubModifier> breakdown
    ) {
        public String displayLabel() {
            return label == null || label.isBlank() ? "Unknown Source" : label;
        }
    }

    public record StageCard(
            boolean grouped,
            StatModifierCategory groupCategory,
            List<ResolvedEntry> items,
            double aggregateValue
    ) {
        public ResolvedEntry first() {
            return items.getFirst();
        }
    }

    private static final EnumMap<EquipmentGui.StatsCategory, List<Stat>> CATEGORY_STATS =
            new EnumMap<>(EquipmentGui.StatsCategory.class);

    static {
        CATEGORY_STATS.put(EquipmentGui.StatsCategory.COMBAT, List.of(
                Stat.HEALTH,
                Stat.DEFENSE,
                Stat.TRUE_DEFENSE,
                Stat.STRENGTH,
                Stat.CRIT_CHANCE,
                Stat.CRIT_DAMAGE,
                Stat.BONUS_ATTACK_SPEED,
                Stat.FEROCITY,
                Stat.SWING_RANGE,
                Stat.INTELLIGENCE,
                Stat.ABILITY_DAMAGE,
                Stat.HEALTH_REGEN,
                Stat.VITALITY,
                Stat.MENDING
        ));
        CATEGORY_STATS.put(EquipmentGui.StatsCategory.MINING, List.of(
                Stat.BREAKING_POWER,
                Stat.MINING_SPEED,
                Stat.MINING_SPREAD,
                Stat.GEMSTONE_SPREAD,
                Stat.PRISTINE,
                Stat.MINING_FORTUNE,
                Stat.ORE_FORTUNE,
                Stat.BLOCK_FORTUNE,
                Stat.DWARVEN_METAL_FORTUNE,
                Stat.GEMSTONE_FORTUNE
        ));
        CATEGORY_STATS.put(EquipmentGui.StatsCategory.FARMING, List.of(
                Stat.BONUS_PEST_CHANCE,
                Stat.OVERBLOOM,
                Stat.FARMING_FORTUNE,
                Stat.WHEAT_FORTUNE,
                Stat.CARROT_FORTUNE,
                Stat.POTATO_FORTUNE,
                Stat.PUMPKIN_FORTUNE,
                Stat.SUGAR_CANE_FORTUNE,
                Stat.MELON_SLICE_FORTUNE,
                Stat.CACTUS_FORTUNE,
                Stat.COCOA_BEANS_FORTUNE,
                Stat.MUSHROOM_FORTUNE,
                Stat.NETHER_WART_FORTUNE,
                Stat.SUNFLOWER_FORTUNE,
                Stat.MOONFLOWER_FORTUNE,
                Stat.WILD_ROSE_FORTUNE
        ));
        CATEGORY_STATS.put(EquipmentGui.StatsCategory.FORAGING, List.of(
                Stat.SWEEP,
                Stat.FORAGING_FORTUNE,
                Stat.FIG_FORTUNE,
                Stat.MANGROVE_FORTUNE,
                Stat.HELIX_FORTUNE,
                Stat.TIMBER
        ));
        CATEGORY_STATS.put(EquipmentGui.StatsCategory.FISHING, List.of(
                Stat.FISHING_SPEED,
                Stat.SEA_CREATURE_CHANCE,
                Stat.DOUBLE_HOOK_CHANCE,
                Stat.TROPHY_CHANCE,
                Stat.TREASURE_CHANCE
        ));
        CATEGORY_STATS.put(EquipmentGui.StatsCategory.MISC, List.of(
                Stat.SPEED,
                Stat.MAGIC_FIND,
                Stat.PET_GROWTH,
                Stat.HEAT_RESISTANCE,
                Stat.COLD_RESISTANCE,
                Stat.RESPIRATION,
                Stat.PRESSURE_RESISTANCE,
                Stat.FEAR,
                Stat.TRACKING
        ));
        CATEGORY_STATS.put(EquipmentGui.StatsCategory.HUNTING, List.of(
                Stat.PULL,
                Stat.HUNTING_FORTUNE,
                Stat.CHARM_CHANCE
        ));
        CATEGORY_STATS.put(EquipmentGui.StatsCategory.WISDOM, List.of(
                Stat.COMBAT_WISDOM,
                Stat.FARMING_WISDOM,
                Stat.FISHING_WISDOM,
                Stat.MINING_WISDOM,
                Stat.FORAGING_WISDOM,
                Stat.ENCHANTING_WISDOM,
                Stat.ALCHEMY_WISDOM,
                Stat.CARPENTRY_WISDOM,
                Stat.RUNECRAFTING_WISDOM,
                Stat.TAMING_WISDOM,
                Stat.SOCIAL_WISDOM,
                Stat.HUNTING_WISDOM
        ));
    }

    private StatsBreakdownModel() {
    }

    public static List<Stat> statsForCategory(EquipmentGui.StatsCategory category) {
        return CATEGORY_STATS.getOrDefault(category, List.of());
    }

    public static List<Stat> allBreakdownStats() {
        List<Stat> all = new ArrayList<>(75);
        for (EquipmentGui.StatsCategory category : EquipmentGui.StatsCategory.values()) {
            all.addAll(statsForCategory(category));
        }
        return List.copyOf(all);
    }

    public static List<Stat> filterVisibleStats(
            EquipmentGui.StatsCategory category,
            StatPipeline.DetailedStats detailed,
            boolean showAllStats
    ) {
        List<Stat> all = statsForCategory(category);
        if (showAllStats) {
            return all;
        }
        List<Stat> visible = new ArrayList<>(all.size());
        for (Stat stat : all) {
            StatPipeline.StatEntry entry = detailed.entry(stat);
            if (entry != null && Math.abs(entry.finalValue()) > 1e-9) {
                visible.add(stat);
            }
        }
        return visible;
    }

    public static double effectiveCap(Stat stat, StatPipeline.DetailedStats detailed) {
        if (stat == Stat.SPEED && detailed != null) {
            return Stat.SPEED.getMaxValue() + Math.max(0.0, detailed.speedCapBonus());
        }
        if (stat == Stat.FISHING_SPEED && detailed != null) {
            return detailed.fishingSpeedCap();
        }
        return stat.getMaxValue();
    }

    public static boolean hasPipelineOverview(StatPipeline.StatEntry entry) {
        if (entry == null) {
            return false;
        }
        if (entry.stat().hasCap()) {
            return true;
        }
        if (Math.abs(entry.additivePercent()) > 1e-9 || Math.abs(entry.multiplicative() - 1.0) > 1e-9) {
            return true;
        }
        for (StatModifier mod : entry.modifiers()) {
            if (mod.type() == StatModifier.ModifierType.ADDITIVE_PERCENT
                    || mod.type() == StatModifier.ModifierType.MULTIPLICATIVE) {
                return true;
            }
        }
        return false;
    }

    public static List<BreakdownStage> resolveStages(StatPipeline.StatEntry entry) {
        if (entry == null) {
            return List.of();
        }
        boolean hasFlat = Math.abs(entry.base() + entry.flat()) > 1e-9;
        boolean hasAdditive = false;
        boolean hasMult = false;
        for (StatModifier mod : entry.modifiers()) {
            switch (mod.type()) {
                case FLAT -> hasFlat = true;
                case ADDITIVE_PERCENT -> hasAdditive = true;
                case MULTIPLICATIVE -> hasMult = true;
            }
        }
        List<BreakdownStage> stages = new ArrayList<>(4);
        if (hasFlat) {
            stages.add(BreakdownStage.FLAT);
        }
        if (hasAdditive) {
            stages.add(BreakdownStage.ADDITIVE);
        }
        if (hasMult) {
            stages.add(BreakdownStage.MULTIPLICATIVE);
        }
        if (entry.stat().hasCap()) {
            stages.add(BreakdownStage.CAP);
        }
        return List.copyOf(stages);
    }

    /**
     * Computes centered row-2 slots (19..25) for {@code stageCount} stages separated by {@code ➭} arrows.
     */
    public static PipelinePlacement computePipelineSlots(int stageCount) {
        if (stageCount <= 0) {
            return new PipelinePlacement(new int[0], new int[0]);
        }
        int clamped = Math.min(4, stageCount);
        int startSlot = 22 - (clamped - 1);
        int[] stages = new int[clamped];
        int[] arrows = new int[clamped - 1];
        for (int i = 0; i < clamped; i++) {
            stages[i] = startSlot + i * 2;
            if (i < clamped - 1) {
                arrows[i] = startSlot + i * 2 + 1;
            }
        }
        return new PipelinePlacement(stages, arrows);
    }

    public static List<ResolvedEntry> resolveFlatEntries(StatPipeline.StatEntry entry, boolean flatten) {
        if (entry == null) {
            return List.of();
        }
        List<ResolvedEntry> out = new ArrayList<>();
        if (Math.abs(entry.base()) > 1e-9) {
            out.add(new ResolvedEntry(
                    "Base Value",
                    entry.base(),
                    StatModifierCategory.INNATE,
                    null,
                    null,
                    null,
                    List.of()
            ));
        }
        for (StatModifier mod : entry.modifiers()) {
            if (mod.type() != StatModifier.ModifierType.FLAT) {
                continue;
            }
            if (!flatten || mod.breakdown().isEmpty()) {
                out.add(new ResolvedEntry(
                        mod.source(),
                        mod.value(),
                        mod.category(),
                        mod.itemId(),
                        null,
                        null,
                        mod.breakdown()
                ));
            } else {
                String parentName = mod.parentDisplayName() != null ? mod.parentDisplayName() : mod.source();
                for (StatModifier.SubModifier sub : mod.breakdown()) {
                    out.add(new ResolvedEntry(
                            sub.label(),
                            sub.value(),
                            sub.category(),
                            mod.itemId(),
                            parentName,
                            mod.parentColor(),
                            List.of()
                    ));
                }
            }
        }
        out.sort(Comparator.comparingDouble((ResolvedEntry e) -> Math.abs(e.value())).reversed()
                .thenComparing(ResolvedEntry::displayLabel, String.CASE_INSENSITIVE_ORDER));
        return out;
    }

    public static List<ResolvedEntry> resolveAdditiveEntries(StatPipeline.StatEntry entry) {
        if (entry == null) {
            return List.of();
        }
        List<ResolvedEntry> out = new ArrayList<>();
        for (StatModifier mod : entry.modifiers()) {
            if (mod.type() == StatModifier.ModifierType.ADDITIVE_PERCENT) {
                out.add(new ResolvedEntry(
                        mod.source(),
                        mod.value(),
                        mod.category(),
                        mod.itemId(),
                        null,
                        null,
                        List.of()
                ));
            }
        }
        out.sort(Comparator.comparingDouble((ResolvedEntry e) -> Math.abs(e.value())).reversed()
                .thenComparing(ResolvedEntry::displayLabel, String.CASE_INSENSITIVE_ORDER));
        return out;
    }

    public static List<ResolvedEntry> resolveMultiplicativeEntries(StatPipeline.StatEntry entry) {
        if (entry == null) {
            return List.of();
        }
        List<ResolvedEntry> out = new ArrayList<>();
        for (StatModifier mod : entry.modifiers()) {
            if (mod.type() == StatModifier.ModifierType.MULTIPLICATIVE) {
                out.add(new ResolvedEntry(
                        mod.source(),
                        mod.value(),
                        mod.category(),
                        mod.itemId(),
                        null,
                        null,
                        List.of()
                ));
            }
        }
        out.sort(Comparator.comparingDouble((ResolvedEntry e) -> Math.abs(e.value() - 1.0)).reversed()
                .thenComparing(ResolvedEntry::displayLabel, String.CASE_INSENSITIVE_ORDER));
        return out;
    }

    public static List<ResolvedEntry> resolveStageEntries(
            StatPipeline.StatEntry entry,
            BreakdownStage stage,
            boolean flatten
    ) {
        return switch (stage) {
            case FLAT -> resolveFlatEntries(entry, flatten);
            case ADDITIVE -> resolveAdditiveEntries(entry);
            case MULTIPLICATIVE -> resolveMultiplicativeEntries(entry);
            case CAP -> List.of();
        };
    }

    public static List<StageCard> groupEntries(List<ResolvedEntry> entries, BreakdownStage stage) {
        if (entries == null || entries.isEmpty()) {
            return List.of();
        }
        Map<StatModifierCategory, List<ResolvedEntry>> byCat = new LinkedHashMap<>();
        for (ResolvedEntry e : entries) {
            byCat.computeIfAbsent(e.category(), k -> new ArrayList<>()).add(e);
        }
        List<StageCard> cards = new ArrayList<>(byCat.size());
        for (Map.Entry<StatModifierCategory, List<ResolvedEntry>> entry : byCat.entrySet()) {
            List<ResolvedEntry> list = entry.getValue();
            if (list.size() >= 2) {
                double agg = computeAggregate(list, stage);
                cards.add(new StageCard(true, entry.getKey(), List.copyOf(list), agg));
            } else {
                ResolvedEntry single = list.getFirst();
                cards.add(new StageCard(false, entry.getKey(), List.of(single), single.value()));
            }
        }
        cards.sort(Comparator.comparingDouble((StageCard c) -> sortKey(c, stage)).reversed()
                .thenComparing(c -> c.grouped() ? c.groupCategory().getDisplayName() : c.first().displayLabel(),
                        String.CASE_INSENSITIVE_ORDER));
        return cards;
    }

    private static double sortKey(StageCard card, BreakdownStage stage) {
        return stage == BreakdownStage.MULTIPLICATIVE
                ? Math.abs(card.aggregateValue() - 1.0)
                : Math.abs(card.aggregateValue());
    }

    public static double computeAggregate(List<ResolvedEntry> items, BreakdownStage stage) {
        if (stage == BreakdownStage.MULTIPLICATIVE) {
            double prod = 1.0;
            for (ResolvedEntry item : items) {
                prod *= item.value();
            }
            return prod;
        }
        double sum = 0.0;
        for (ResolvedEntry item : items) {
            sum += item.value();
        }
        return sum;
    }

    /**
     * Formats SkyBlock Fortune / Spread drop chance descriptions matching Hypixel's tiered thresholds:
     * <ul>
     *     <li>{@code <= 0}: empty</li>
     *     <li>{@code 0 < v < 100}: single "double" line</li>
     *     <li>{@code 100 <= v < 200}: "double" 100% + "triple" rem%</li>
     *     <li>{@code 200 <= v < 300}: "triple" 100% + "quadruple" rem%</li>
     *     <li>{@code v >= 300}: "Bonus drops/blocks: +N!" + "Chance for 1 more: rem%"</li>
     * </ul>
     */
    public static List<String> formatFortuneOrSpreadLines(double value, String unitPlural, boolean isSpread) {
        if (value <= 1e-9) {
            return List.of();
        }
        if (value >= 300.0) {
            int guaranteed = (int) Math.floor(value / 100.0);
            double rem = value - guaranteed * 100.0;
            String label = isSpread ? "Bonus " + unitPlural + ": " : "Bonus " + unitPlural + ": ";
            List<String> lines = new ArrayList<>(2);
            lines.add(label + "+" + guaranteed + "!");
            if (rem > 1e-6) {
                lines.add("Chance for 1 more: " + String.format(Locale.ROOT, "%.0f%%", rem));
            }
            return lines;
        }
        if (value >= 200.0) {
            double rem = value - 200.0;
            List<String> lines = new ArrayList<>(2);
            lines.add("Chance for triple " + unitPlural + ": 100%");
            if (rem > 1e-6) {
                lines.add("Chance for quadruple " + unitPlural + ": " + MenuIcons.formatStatNumber(rem) + "%");
            }
            return lines;
        }
        if (value >= 100.0) {
            double rem = value - 100.0;
            List<String> lines = new ArrayList<>(2);
            lines.add("Chance for double " + unitPlural + ": 100%");
            if (rem > 1e-6) {
                lines.add("Chance for triple " + unitPlural + ": " + MenuIcons.formatStatNumber(rem) + "%");
            }
            return lines;
        }
        return List.of("Chance for double " + unitPlural + ": " + MenuIcons.formatStatNumber(value) + "%");
    }

    public static int rgbForFormatting(ChatFormatting color) {
        if (color == null) {
            return 0xFFFFFF;
        }
        return switch (color) {
            case YELLOW -> 15066419;
            case BLUE, DARK_BLUE -> 3361970;
            case RED -> 10040115;
            case DARK_RED -> 6704179;
            case AQUA -> 6724056;
            case DARK_AQUA -> 25279;
            case GOLD -> 14188339;
            case GREEN -> 52224;
            case DARK_GREEN -> 39168;
            case DARK_PURPLE -> 8339378;
            case LIGHT_PURPLE -> 15892389;
            case GRAY -> 11184810;
            case DARK_GRAY -> 5592405;
            default -> 16777215;
        };
    }

    public static String arrowTextureForColor(ChatFormatting color) {
        if (color == null) {
            return MenuIcons.TEX_ARROW_WHITE;
        }
        return switch (color) {
            case DARK_GREEN -> MenuIcons.TEX_ARROW_DARK_GREEN;
            case GOLD -> MenuIcons.TEX_ARROW_GOLD;
            case BLUE, DARK_BLUE -> MenuIcons.TEX_ARROW_BLUE;
            case GREEN -> MenuIcons.TEX_ARROW_GREEN;
            case AQUA, DARK_AQUA -> MenuIcons.TEX_ARROW_AQUA;
            case RED, DARK_RED -> MenuIcons.TEX_ARROW_RED;
            case YELLOW -> MenuIcons.TEX_ARROW_YELLOW;
            default -> MenuIcons.TEX_ARROW_WHITE;
        };
    }
}
