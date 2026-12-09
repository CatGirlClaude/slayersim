package catgirlclaude.slayersim.stats;

import catgirlclaude.slayersim.combat.CombatXpManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.ui.menu.SkillsGui;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkillTypeTest {

    @Test
    void skillCapsAndCosmeticFlagsMatchSkyblock() {
        assertEquals(60, SkillType.COMBAT.getMaxLevel());
        assertEquals(60, SkillType.FARMING.getMaxLevel());
        assertEquals(50, SkillType.FISHING.getMaxLevel());
        assertEquals(25, SkillType.RUNECRAFTING.getMaxLevel());
        assertEquals(25, SkillType.SOCIAL.getMaxLevel());
        assertTrue(SkillType.RUNECRAFTING.isCosmetic());
        assertTrue(SkillType.SOCIAL.isCosmetic());
        assertFalse(SkillType.DUNGEONEERING.countsForSkillAverage());

        long avgCount = java.util.Arrays.stream(SkillType.values()).filter(SkillType::countsForSkillAverage).count();
        assertEquals(SkillsGui.NON_COSMETIC_SKILL_COUNT, avgCount);
    }

    @Test
    void profileSyncsCombatXpAndComputesMultiSkillAverage() {
        SkyblockProfile profile = SkyblockProfile.createDefault();
        assertEquals(0.0, SkillsGui.computeSkillAverage(profile), 1e-6);

        profile.setSkillXp(SkillType.COMBAT, SkillType.COMBAT.getXpForLevel(60));
        assertEquals(CombatXpManager.getXpForLevel(60), profile.getCombatXp(), 1e-6);
        assertEquals(60, profile.getSkillLevel(SkillType.COMBAT));

        profile.setCombatXp(CombatXpManager.getXpForLevel(30));
        assertEquals(30, profile.getSkillLevel(SkillType.COMBAT));
        assertEquals(CombatXpManager.getXpForLevel(30), profile.getSkillXp(SkillType.COMBAT), 1e-6);

        for (SkillType skill : SkillType.values()) {
            profile.setSkillXp(skill, skill.getXpForLevel(skill.getMaxLevel()));
        }
        // 5 skills at 60 (Combat, Farming, Mining, Enchanting, Taming) + 5 skills at 50 (Fishing, Foraging, Alchemy, Carpentry, Hunting) = 550 / 10 = 55.0
        assertEquals(55.0, SkillsGui.computeSkillAverage(profile), 1e-6);

        assertEquals(0.0, SkillType.COMBAT.getOverflowXp(0.0), 1e-6);
        assertEquals(0.0, SkillType.COMBAT.getOverflowXp(SkillType.COMBAT.getXpForLevel(59)), 1e-6);
        double combatMaxXp = SkillType.COMBAT.getXpForLevel(60);
        assertEquals(0.0, SkillType.COMBAT.getOverflowXp(combatMaxXp), 1e-6);
        assertEquals(42_500.5, SkillType.COMBAT.getOverflowXp(combatMaxXp + 42_500.5), 1e-6);

        double alchemyMaxXp = SkillType.ALCHEMY.getXpForLevel(50);
        assertEquals(1_234.0, SkillType.ALCHEMY.getOverflowXp(alchemyMaxXp + 1_234.0), 1e-6);
    }
}
