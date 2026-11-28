package catgirlclaude.slayersim.combat;

/**
 * Evaluated output of a single {@link DamageEngine} calculation.
 */
public record DamageResult(
        DamageType type,
        double rawDamage,
        double finalDamage,
        boolean critical,
        int ferocityExtraHits,
        double mitigationFraction,
        String breakdown
) {
}
