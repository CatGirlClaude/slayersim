package catgirlclaude.slayersim.slayer;

import catgirlclaude.slayersim.slayer.VoidgloomSeraphBoss.BossState;
import catgirlclaude.slayersim.slayer.VoidgloomSeraphBoss.Phase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VoidgloomSeraphTest {

    @Test
    void hitshieldCountsPerTierBreakTransitionsAndFerocityPenalty() {
        int[] expectedHits = {15, 30, 60, 100};
        for (int tier = 1; tier <= 4; tier++) {
            SlayerTierDef def = SlayerTierDef.get(SlayerType.ENDERMAN, tier);
            BossState state = new BossState(def, 100L);
            assertEquals(Phase.HITSHIELD, state.getPhase());
            assertTrue(state.isHitshieldActive());
            assertEquals(expectedHits[tier - 1], state.getHitsRemaining());
            assertEquals(200.0, state.getEffectiveFerocity(200.0), 1e-6);

            for (int i = 0; i < expectedHits[tier - 1] - 1; i++) {
                assertFalse(state.onHitDuringShield());
                assertEquals(Phase.HITSHIELD, state.getPhase());
            }
            assertTrue(state.onHitDuringShield());
            assertEquals(Phase.NORMAL, state.getPhase());
            assertEquals(0, state.getHitsRemaining());
            // -75% Ferocity when Hitshield is inactive
            assertEquals(50.0, state.getEffectiveFerocity(200.0), 1e-6);
        }
    }

    @Test
    void tier3And4HitshieldDpsRampsAndResetsOnBreak() {
        SlayerTierDef t2 = SlayerTierDef.get(SlayerType.ENDERMAN, 2);
        BossState state2 = new BossState(t2, 0L);
        state2.tickTimers(180L);
        assertEquals(0.0, state2.getShieldBonusDps(), 1e-6);

        SlayerTierDef t4 = SlayerTierDef.get(SlayerType.ENDERMAN, 4);
        BossState state4 = new BossState(t4, 0L);
        state4.tickTimers(60L);
        assertEquals(3_000.0, state4.getShieldBonusDps(), 1e-6);
        assertEquals(14_000.0, state4.getEffectiveDps(), 1e-6);
        state4.tickTimers(180L);
        assertEquals(9_000.0, state4.getShieldBonusDps(), 1e-6);

        for (int i = 0; i < 100; i++) {
            state4.onHitDuringShield();
        }
        assertEquals(Phase.NORMAL, state4.getPhase());
        assertEquals(0.0, state4.getShieldBonusDps(), 1e-6);
        assertEquals(11_000.0, state4.getEffectiveDps(), 1e-6);
    }

    @Test
    void hitshieldReTriggersAt66And33AndTier4LasersTriggerAt83And50And17() {
        SlayerTierDef t4 = SlayerTierDef.get(SlayerType.ENDERMAN, 4);
        double maxHp = t4.maxHealth();
        BossState state = new BossState(t4, 0L);

        // Break initial 100% Hitshield
        for (int i = 0; i < 100; i++) {
            state.onHitDuringShield();
        }
        assertEquals(Phase.NORMAL, state.getPhase());

        // 83% -> LASER for 150 ticks
        state.onHpUpdated(maxHp * 0.83, maxHp, 200L);
        assertEquals(Phase.LASER, state.getPhase());
        assertTrue(state.isLaserActive());
        state.tickTimers(349L);
        assertEquals(Phase.LASER, state.getPhase());
        state.tickTimers(350L);
        assertEquals(Phase.NORMAL, state.getPhase());

        // 66% -> HITSHIELD (not LASER)
        state.onHpUpdated(maxHp * 0.66, maxHp, 400L);
        assertEquals(Phase.HITSHIELD, state.getPhase());
        assertEquals(100, state.getHitsRemaining());
        for (int i = 0; i < 100; i++) {
            state.onHitDuringShield();
        }
        assertEquals(Phase.NORMAL, state.getPhase());

        // 50% -> LASER
        state.onHpUpdated(maxHp * 0.50, maxHp, 500L);
        assertEquals(Phase.LASER, state.getPhase());
        state.tickTimers(650L);
        assertEquals(Phase.NORMAL, state.getPhase());

        // 33% -> HITSHIELD
        state.onHpUpdated(maxHp * 0.33, maxHp, 700L);
        assertEquals(Phase.HITSHIELD, state.getPhase());
        for (int i = 0; i < 100; i++) {
            state.onHitDuringShield();
        }
        assertEquals(Phase.NORMAL, state.getPhase());

        // 17% -> LASER
        state.onHpUpdated(maxHp * 0.17, maxHp, 800L);
        assertEquals(Phase.LASER, state.getPhase());
        state.tickTimers(950L);
        assertEquals(Phase.NORMAL, state.getPhase());

        // T3 never enters LASER phase
        SlayerTierDef t3 = SlayerTierDef.get(SlayerType.ENDERMAN, 3);
        BossState state3 = new BossState(t3, 0L);
        for (int i = 0; i < 60; i++) {
            state3.onHitDuringShield();
        }
        state3.onHpUpdated(t3.maxHealth() * 0.80, t3.maxHealth(), 100L);
        assertEquals(Phase.NORMAL, state3.getPhase());
    }

    @Test
    void radiationHealingReductionYangGlyphAndNukekubiScaling() {
        assertEquals(1.0, BossState.computeHealingMultiplier(0), 1e-6);
        assertEquals(0.88, BossState.computeHealingMultiplier(1), 1e-6);
        assertEquals(0.64, BossState.computeHealingMultiplier(3), 1e-6);
        assertEquals(0.0, BossState.computeHealingMultiplier(10), 1e-6);

        // Yang Glyphs: T1 never, T2 <= 50%, T3/T4 <= 66% in NORMAL
        BossState t1 = new BossState(SlayerTierDef.get(SlayerType.ENDERMAN, 1), 0L);
        for (int i = 0; i < 15; i++) t1.onHitDuringShield();
        assertFalse(t1.isYangGlyphEligible(0.20));

        BossState t2 = new BossState(SlayerTierDef.get(SlayerType.ENDERMAN, 2), 0L);
        for (int i = 0; i < 30; i++) t2.onHitDuringShield();
        assertFalse(t2.isYangGlyphEligible(0.55));
        assertTrue(t2.isYangGlyphEligible(0.50));

        BossState t4 = new BossState(SlayerTierDef.get(SlayerType.ENDERMAN, 4), 0L);
        assertFalse(t4.isYangGlyphEligible(0.50)); // blocked during HITSHIELD
        for (int i = 0; i < 100; i++) t4.onHitDuringShield();
        assertFalse(t4.isYangGlyphEligible(0.70));
        assertTrue(t4.isYangGlyphEligible(0.66));

        // Nukekubi Fixations: T3/T4 <= 33% in NORMAL, exponential DPS
        assertFalse(t2.isNukekubiEligible(0.20));
        assertFalse(t4.isNukekubiEligible(0.40));
        assertTrue(t4.isNukekubiEligible(0.33));

        assertEquals(0.0, BossState.computeNukekubiDps(3, 0), 1e-6);
        assertEquals(800.0, BossState.computeNukekubiDps(3, 1), 1e-6);
        assertEquals(1_600.0, BossState.computeNukekubiDps(3, 2), 1e-6);
        assertEquals(6_400.0, BossState.computeNukekubiDps(3, 4), 1e-6);

        assertEquals(2_000.0, BossState.computeNukekubiDps(4, 1), 1e-6);
        assertEquals(4_000.0, BossState.computeNukekubiDps(4, 2), 1e-6);
        assertEquals(8_000.0, BossState.computeNukekubiDps(4, 3), 1e-6);
        assertEquals(16_000.0, BossState.computeNukekubiDps(4, 4), 1e-6);
    }
}
