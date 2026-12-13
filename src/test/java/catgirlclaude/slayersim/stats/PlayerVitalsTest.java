package catgirlclaude.slayersim.stats;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerVitalsTest {

    @Test
    void computesMaxManaAndNaturalRegen() {
        assertEquals(100, PlayerVitals.computeMaxMana(0.0));
        assertEquals(200, PlayerVitals.computeMaxMana(100.9));
        assertEquals(2100, PlayerVitals.computeMaxMana(2000.0));
        assertEquals(42, PlayerVitals.computeNaturalManaRegen(2100.0));
        assertEquals(2, PlayerVitals.computeNaturalManaRegen(125, 1.0)); // 125 * 0.02 = 2.5 -> 2
        assertEquals(3, PlayerVitals.computeNaturalManaRegen(125, 1.4)); // 125 * 0.02 * 1.4 = 3.5 -> 3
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
        state.setOverflowMana(200.9);
        assertEquals(200, state.getOverflowMana());

        assertTrue(state.consumeMana(150.7)); // floors to 150
        assertEquals(0, state.getCurrentMana());
        assertEquals(150, state.getOverflowMana());

        assertFalse(state.consumeMana(200.0));
        assertEquals(150, state.getOverflowMana());

        state.restoreMana(19.9, 100); // floors to 19
        assertEquals(19, state.getCurrentMana());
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

    @Test
    void damageInvulnerabilityEnforcesHalfSecondHurtIframes() {
        StatBlock stats = StatBlock.basePlayerStats();
        PlayerVitals.State state = PlayerVitals.State.full(stats);

        assertFalse(state.isDamageInvulnerable(100L));
        state.grantDamageInvulnerability(100L, PlayerVitals.HURT_INVULNERABILITY_TICKS);
        assertEquals(110L, state.getDamageInvulnerableUntilTick());
        assertTrue(state.isDamageInvulnerable(100L));
        assertTrue(state.isDamageInvulnerable(109L));
        assertFalse(state.isDamageInvulnerable(110L));
    }

    @Test
    void quantizesVanillaVisualHealthWithoutHalfHeartStalling() {
        // Exact full HP and above always map to exact vanillaMax
        assertEquals(20.0f, PlayerVitals.computeVanillaVisualHealth(100.0, 100.0, 20.0f));
        assertEquals(38.0f, PlayerVitals.computeVanillaVisualHealth(1000.0, 1000.0, 38.0f));
        assertEquals(38.0f, PlayerVitals.computeVanillaVisualHealth(1200.0, 1000.0, 38.0f));

        // Zero or tiny positive HP clamps to 1.0f (half heart) so living player never hits 0 visual HP
        assertEquals(1.0f, PlayerVitals.computeVanillaVisualHealth(0.0, 100.0, 20.0f));
        assertEquals(1.0f, PlayerVitals.computeVanillaVisualHealth(0.001, 1000.0, 38.0f));

        // Clean half-heart quantization without float ceil overshoot on exact ratios
        assertEquals(7.0f, PlayerVitals.computeVanillaVisualHealth(1000.0 * (7.0 / 38.0), 1000.0, 38.0f));
        assertEquals(19.0f, PlayerVitals.computeVanillaVisualHealth(95.0, 100.0, 20.0f));
        assertEquals(20.0f, PlayerVitals.computeVanillaVisualHealth(95.1, 100.0, 20.0f));
        assertEquals(39.0f, PlayerVitals.computeVanillaVisualHealth(998.4, 1024.0, 40.0f));
        assertEquals(40.0f, PlayerVitals.computeVanillaVisualHealth(999.0, 1024.0, 40.0f));
    }

    @Test
    void naturalRegenVisualHeartsAdvanceMonotonicallyToFull() {
        verifyMonotonicRegenToFull(10.0, 100.0);
        verifyMonotonicRegenToFull(100.0, 1000.0);
    }

    private static void verifyMonotonicRegenToFull(double startHp, double maxHp) {
        float vanillaMax = PlayerVitals.computeVanillaMaxHearts(maxHp);
        double hp = startHp;
        float prevVisual = PlayerVitals.computeVanillaVisualHealth(hp, maxHp, vanillaMax);
        for (int step = 0; step < 200 && hp < maxHp; step++) {
            double regen = PlayerVitals.computeNaturalHealthRegen(maxHp, 100.0, 100.0, 1.0);
            hp = Math.min(maxHp, hp + regen);
            float nextVisual = PlayerVitals.computeVanillaVisualHealth(hp, maxHp, vanillaMax);
            assertEquals(nextVisual, Math.rint(nextVisual), "Visual health must be an integer half-heart");
            assertTrue(nextVisual >= prevVisual, "Visual health must not decrease during natural regen");
            prevVisual = nextVisual;
        }
        assertEquals(maxHp, hp, 1e-6);
        assertEquals(vanillaMax, prevVisual);
    }
}
