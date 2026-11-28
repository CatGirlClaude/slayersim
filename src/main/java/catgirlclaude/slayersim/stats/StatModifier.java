package catgirlclaude.slayersim.stats;

/**
 * A single stat contribution flowing through {@link StatPipeline}.
 */
public record StatModifier(
        Stat stat,
        double value,
        ModifierType type,
        String source
) {
    public enum ModifierType {
        FLAT,
        ADDITIVE_PERCENT,
        MULTIPLICATIVE
    }
}
