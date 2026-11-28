package catgirlclaude.slayersim.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CombatXpManagerTest {

    @Test
    void verifiesSkyblockCombatXpMilestones() {
        assertEquals(0.0, CombatXpManager.getXpForLevel(0), 1e-6);
        assertEquals(50.0, CombatXpManager.getXpForLevel(1), 1e-6);
        assertEquals(9_925.0, CombatXpManager.getXpForLevel(10), 1e-6);
        assertEquals(522_425.0, CombatXpManager.getXpForLevel(20), 1e-6);
        assertEquals(25_522_425.0, CombatXpManager.getXpForLevel(40), 1e-6);
        assertEquals(55_172_425.0, CombatXpManager.getXpForLevel(50), 1e-6);
        assertEquals(111_672_425.0, CombatXpManager.getXpForLevel(60), 1e-6);
    }

    @Test
    void resolvesLevelsAtExactBoundaries() {
        assertEquals(0, CombatXpManager.getLevelForXp(0.0));
        assertEquals(0, CombatXpManager.getLevelForXp(49.9));
        assertEquals(1, CombatXpManager.getLevelForXp(50.0));
        assertEquals(10, CombatXpManager.getLevelForXp(9_925.0));
        assertEquals(60, CombatXpManager.getLevelForXp(111_672_425.0));
        assertEquals(60, CombatXpManager.getLevelForXp(500_000_000.0));
    }

    @Test
    void computesCombatSkillBonusesAndWisdomScaling() {
        assertEquals(200.0, CombatXpManager.getCombatDamageBonusPercent(50), 1e-6);
        assertEquals(210.0, CombatXpManager.getCombatDamageBonusPercent(60), 1e-6);
        assertEquals(30.0, CombatXpManager.getCombatCritChanceBonus(60), 1e-6);
        assertEquals(150.0, CombatXpManager.computeScaledXp(100.0, 50.0), 1e-6);
    }
}
