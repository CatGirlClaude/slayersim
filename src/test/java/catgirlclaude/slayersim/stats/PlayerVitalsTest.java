package catgirlclaude.slayersim.stats;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerVitalsTest {

    @Test
    void computesMaxManaAndNaturalRegen() {
        assertEquals(100.0, PlayerVitals.computeMaxMana(0.0), 1e-6);
        assertEquals(2100.0, PlayerVitals.computeMaxMana(2000.0), 1e-6);
        assertEquals(42.0, PlayerVitals.computeNaturalManaRegen(2100.0), 1e-6);
    }

    @Test
    void scalesHealthRegenAndHealingByVitality() {
        // Max HP 1000 -> base regen = (1000/100 + 1.5) = 11.5
        // With HealthRegen=100, Vitality=150, healMultiplier=1.0 -> 11.5 * 1.0 * 1.5 = 17.25
        assertEquals(17.25, PlayerVitals.computeNaturalHealthRegen(1000.0, 100.0, 150.0, 1.0), 1e-6);
        // With 50% Broken Heart Radiation healing reduction -> 8.625
        assertEquals(8.625, PlayerVitals.computeNaturalHealthRegen(1000.0, 100.0, 150.0, 0.5), 1e-6);
        assertEquals(300.0, PlayerVitals.computeHealingAmount(200.0, 150.0, 1.0), 1e-6);
    }

    @Test
    void stateDamageUsesAbsorptionFirstAndDetectsLethal() {
        StatBlock stats = StatBlock.basePlayerStats(); // 100 HP, 0 Int -> 100 Mana
        PlayerVitals.State state = PlayerVitals.State.full(stats);
        state.setAbsorption(40.0);

        assertFalse(state.applyDamage(30.0));
        assertEquals(10.0, state.getAbsorption(), 1e-6);
        assertEquals(100.0, state.getCurrentHealth(), 1e-6);

        assertFalse(state.applyDamage(60.0));
        assertEquals(0.0, state.getAbsorption(), 1e-6);
        assertEquals(50.0, state.getCurrentHealth(), 1e-6);

        assertTrue(state.applyDamage(50.0));
        assertEquals(0.0, state.getCurrentHealth(), 1e-6);
    }

    @Test
    void manaConsumptionFallsBackToOverflowMana() {
        StatBlock stats = StatBlock.basePlayerStats(); // 100 Mana
        PlayerVitals.State state = PlayerVitals.State.full(stats);
        state.setOverflowMana(200.0);

        assertTrue(state.consumeMana(150.0));
        assertEquals(0.0, state.getCurrentMana(), 1e-6);
        assertEquals(150.0, state.getOverflowMana(), 1e-6);

        assertFalse(state.consumeMana(200.0));
        assertEquals(150.0, state.getOverflowMana(), 1e-6);
    }

    @Test
    void invulnerabilityRespectsTickBoundariesAndSurvivesResetToFull() {
        StatBlock stats = StatBlock.basePlayerStats();
        PlayerVitals.State state = PlayerVitals.State.full(stats);

        assertFalse(state.isInvulnerable(0L));
        state.grantInvulnerability(100L, 60L);
        assertEquals(160L, state.getInvulnerableUntilTick());

        assertTrue(state.isInvulnerable(100L));
        assertTrue(state.isInvulnerable(159L));
        assertFalse(state.isInvulnerable(160L));

        state.resetToFull(stats);
        assertTrue(state.isInvulnerable(120L));

        // Shorter window must not shorten an existing longer window
        state.grantInvulnerability(110L, 20L);
        assertEquals(160L, state.getInvulnerableUntilTick());
        assertTrue(state.isInvulnerable(150L));
    }
}
