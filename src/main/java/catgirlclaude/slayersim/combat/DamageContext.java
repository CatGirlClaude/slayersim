package catgirlclaude.slayersim.combat;

/**
 * Input parameters for evaluating a single hit through {@link DamageEngine}.
 */
public record DamageContext(
        DamageType type,
        double baseDamage,
        double abilityScaling,
        double additiveBonusPercent,
        double multiplicativeMultiplier,
        boolean canCrit,
        boolean allowFerocity,
        double targetDefense,
        double targetTrueDefense
) {
    public static DamageContext melee(
            double weaponDamage,
            double additiveBonusPercent,
            double multiplicativeMultiplier,
            double targetDefense
    ) {
        return new DamageContext(
                DamageType.MELEE,
                weaponDamage,
                0.0,
                additiveBonusPercent,
                multiplicativeMultiplier,
                true,
                true,
                targetDefense,
                0.0
        );
    }

    public static DamageContext bow(
            double weaponDamage,
            double additiveBonusPercent,
            double multiplicativeMultiplier,
            boolean canCrit,
            double targetDefense
    ) {
        return new DamageContext(
                DamageType.BOW,
                weaponDamage,
                0.0,
                additiveBonusPercent,
                multiplicativeMultiplier,
                canCrit,
                true,
                targetDefense,
                0.0
        );
    }

    public static DamageContext ability(
            double baseAbilityDamage,
            double abilityScaling,
            double additiveBonusPercent,
            double multiplicativeMultiplier,
            double targetDefense
    ) {
        return new DamageContext(
                DamageType.ABILITY,
                baseAbilityDamage,
                abilityScaling,
                additiveBonusPercent,
                multiplicativeMultiplier,
                false,
                false,
                targetDefense,
                0.0
        );
    }

    public static DamageContext trueDamage(double rawTrueDamage, double targetTrueDefense) {
        return new DamageContext(
                DamageType.TRUE_DAMAGE,
                rawTrueDamage,
                0.0,
                0.0,
                1.0,
                false,
                false,
                0.0,
                targetTrueDefense
        );
    }
}
