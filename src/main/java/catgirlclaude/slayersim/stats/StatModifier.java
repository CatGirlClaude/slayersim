package catgirlclaude.slayersim.stats;

import net.minecraft.ChatFormatting;

import java.util.List;

/**
 * A single stat contribution flowing through {@link StatPipeline}, optionally carrying
 * category metadata and per-axis sub-modifiers for item breakdown inspection.
 */
public record StatModifier(
        Stat stat,
        double value,
        ModifierType type,
        String source,
        StatModifierCategory category,
        String itemId,
        String parentDisplayName,
        ChatFormatting parentColor,
        List<SubModifier> breakdown
) {
    public enum ModifierType {
        FLAT,
        ADDITIVE_PERCENT,
        MULTIPLICATIVE
    }

    /**
     * Individual axis contribution inside a composite item modifier (e.g. Base Value, Reforge, Enchant, Gemstone).
     */
    public record SubModifier(String label, double value, StatModifierCategory category) {
    }

    public StatModifier {
        category = category != null ? category : StatModifierCategory.inferFromSource(source);
        breakdown = breakdown == null ? List.of() : List.copyOf(breakdown);
    }

    public StatModifier(Stat stat, double value, ModifierType type, String source) {
        this(stat, value, type, source, StatModifierCategory.inferFromSource(source), null, null, null, List.of());
    }

    public static StatModifier flat(Stat stat, double value, String source, StatModifierCategory category) {
        return new StatModifier(stat, value, ModifierType.FLAT, source, category, null, null, null, List.of());
    }

    public static StatModifier flatItem(
            Stat stat,
            double value,
            String source,
            StatModifierCategory category,
            String itemId,
            String parentDisplayName,
            ChatFormatting parentColor,
            List<SubModifier> breakdown
    ) {
        return new StatModifier(stat, value, ModifierType.FLAT, source, category, itemId, parentDisplayName, parentColor, breakdown);
    }

    public static StatModifier additive(Stat stat, double percent, String source, StatModifierCategory category) {
        return new StatModifier(stat, percent, ModifierType.ADDITIVE_PERCENT, source, category, null, null, null, List.of());
    }

    public static StatModifier multiplicative(Stat stat, double factor, String source, StatModifierCategory category) {
        return new StatModifier(stat, factor, ModifierType.MULTIPLICATIVE, source, category, null, null, null, List.of());
    }
}
