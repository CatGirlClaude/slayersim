package catgirlclaude.slayersim.stats;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StatPipelineTest {

    @Test
    void aggregatesFlatAdditiveAndMultiplicativeInCorrectOrder() {
        StatBlock base = StatBlock.basePlayerStats(); // Strength=0, Health=100, Speed=100
        List<StatModifier> mods = List.of(
                new StatModifier(Stat.STRENGTH, 100.0, StatModifier.ModifierType.FLAT, "Weapon"),
                new StatModifier(Stat.STRENGTH, 50.0, StatModifier.ModifierType.FLAT, "Armor"),
                new StatModifier(Stat.STRENGTH, 10.0, StatModifier.ModifierType.ADDITIVE_PERCENT, "Buff A"),
                new StatModifier(Stat.STRENGTH, 20.0, StatModifier.ModifierType.ADDITIVE_PERCENT, "Buff B"),
                new StatModifier(Stat.STRENGTH, 1.1, StatModifier.ModifierType.MULTIPLICATIVE, "Pet")
        );

        StatBlock result = StatPipeline.compute(base, mods);
        // (0 + 150) * (1 + 0.30) * 1.1 = 150 * 1.3 * 1.1 = 214.5
        assertEquals(214.5, result.get(Stat.STRENGTH), 1e-6);
        assertEquals(100.0, result.get(Stat.HEALTH), 1e-6);
        assertEquals(30.0, result.get(Stat.CRIT_CHANCE), 1e-6);
        assertEquals(50.0, result.get(Stat.CRIT_DAMAGE), 1e-6);
    }

    @Test
    void enforcesStatCapsAndFloors() {
        StatBlock base = StatBlock.basePlayerStats();
        List<StatModifier> mods = List.of(
                new StatModifier(Stat.FEROCITY, 700.0, StatModifier.ModifierType.FLAT, "Test"),
                new StatModifier(Stat.SPEED, 500.0, StatModifier.ModifierType.FLAT, "Test"),
                new StatModifier(Stat.BONUS_ATTACK_SPEED, 150.0, StatModifier.ModifierType.FLAT, "Test"),
                new StatModifier(Stat.HEALTH, -500.0, StatModifier.ModifierType.FLAT, "Test")
        );

        StatBlock result = StatPipeline.compute(base, mods);
        assertEquals(500.0, result.get(Stat.FEROCITY), 1e-6);
        assertEquals(400.0, result.get(Stat.SPEED), 1e-6);
        assertEquals(100.0, result.get(Stat.BONUS_ATTACK_SPEED), 1e-6);
        assertEquals(1.0, result.get(Stat.HEALTH), 1e-6);
    }

    @Test
    void computeDetailedPreservesSourcesAndFormulaComponents() {
        StatBlock base = StatBlock.basePlayerStats();
        List<StatModifier> mods = List.of(
                new StatModifier(Stat.INTELLIGENCE, 120.5, StatModifier.ModifierType.FLAT, "Armor"),
                new StatModifier(Stat.INTELLIGENCE, 10.0, StatModifier.ModifierType.ADDITIVE_PERCENT, "Buff"),
                new StatModifier(Stat.INTELLIGENCE, 1.05, StatModifier.ModifierType.MULTIPLICATIVE, "Pet")
        );

        StatPipeline.DetailedStats detailed = StatPipeline.computeDetailed(base, mods, 50.0);
        StatPipeline.StatEntry intel = detailed.entry(Stat.INTELLIGENCE);
        assertEquals(0.0, intel.base(), 1e-6);
        assertEquals(120.5, intel.flat(), 1e-6);
        assertEquals(10.0, intel.additivePercent(), 1e-6);
        assertEquals(1.05, intel.multiplicative(), 1e-6);
        assertEquals(120.5 * 1.1 * 1.05, intel.finalValue(), 1e-6);
        assertEquals(3, intel.modifiers().size());
        assertEquals(50.0, detailed.speedCapBonus(), 1e-6);
        // Max mana always floors
        assertEquals(100 + (int) Math.floor(intel.finalValue()), PlayerVitals.computeMaxMana(intel.finalValue()));
    }
}
