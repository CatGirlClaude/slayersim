package catgirlclaude.slayersim.stats;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.ui.menu.SkillsGui;
import catgirlclaude.slayersim.ui.menu.SkyblockMenuGui;
import catgirlclaude.slayersim.world.BreakableBlockManager;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkillRewardsTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ItemRegistry.registerDefaults();
    }

    @Test
    void maxLevelStatTotalsMatchHypixelSkyblockForEverySkill() {
        StatBlock combat = SkillRewards.computeSkillStats(SkillType.COMBAT, 60);
        assertEquals(30.0, combat.get(Stat.CRIT_CHANCE), 1e-6);
        assertEquals(20.0, combat.get(Stat.MAGIC_FIND), 1e-6);

        StatBlock farming = SkillRewards.computeSkillStats(SkillType.FARMING, 60);
        assertEquals(242.0, farming.get(Stat.HEALTH), 1e-6);
        assertEquals(240.0, farming.get(Stat.FARMING_FORTUNE), 1e-6);

        StatBlock fishing = SkillRewards.computeSkillStats(SkillType.FISHING, 50);
        assertEquals(192.0, fishing.get(Stat.HEALTH), 1e-6);
        assertEquals(5.0, fishing.get(Stat.TREASURE_CHANCE), 1e-6);

        StatBlock mining = SkillRewards.computeSkillStats(SkillType.MINING, 60);
        assertEquals(106.0, mining.get(Stat.DEFENSE), 1e-6);
        assertEquals(240.0, mining.get(Stat.MINING_FORTUNE), 1e-6);

        StatBlock foraging = SkillRewards.computeSkillStats(SkillType.FORAGING, 50);
        assertEquals(86.0, foraging.get(Stat.STRENGTH), 1e-6);
        assertEquals(200.0, foraging.get(Stat.FORAGING_FORTUNE), 1e-6);

        StatBlock enchanting = SkillRewards.computeSkillStats(SkillType.ENCHANTING, 60);
        assertEquals(30.0, enchanting.get(Stat.ABILITY_DAMAGE), 1e-6);
        assertEquals(106.0, enchanting.get(Stat.INTELLIGENCE), 1e-6);

        StatBlock alchemy = SkillRewards.computeSkillStats(SkillType.ALCHEMY, 50);
        assertEquals(86.0, alchemy.get(Stat.INTELLIGENCE), 1e-6);

        StatBlock carpentry = SkillRewards.computeSkillStats(SkillType.CARPENTRY, 50);
        assertEquals(50.0, carpentry.get(Stat.HEALTH), 1e-6);

        StatBlock taming = SkillRewards.computeSkillStats(SkillType.TAMING, 60);
        assertEquals(60.0, taming.get(Stat.PET_GROWTH), 1e-6);

        StatBlock hunting = SkillRewards.computeSkillStats(SkillType.HUNTING, 50);
        assertEquals(50.0, hunting.get(Stat.HUNTING_FORTUNE), 1e-6);
        assertEquals(2.0, hunting.get(Stat.CHARM_CHANCE), 1e-6);

        StatBlock dungeoneering = SkillRewards.computeSkillStats(SkillType.DUNGEONEERING, 50);
        assertEquals(100.0, dungeoneering.get(Stat.HEALTH), 1e-6);

        StatBlock runecrafting = SkillRewards.computeSkillStats(SkillType.RUNECRAFTING, 25);
        StatBlock social = SkillRewards.computeSkillStats(SkillType.SOCIAL, 25);
        for (Stat stat : Stat.values()) {
            assertEquals(0.0, runecrafting.get(stat), 1e-6);
            assertEquals(0.0, social.get(stat), 1e-6);
        }
    }

    @Test
    void statPipelineCombinesAllMaxedSkillRewardsAccurately() {
        SkyblockProfile profile = SkyblockProfile.createDefault();
        for (SkillType skill : SkillType.values()) {
            profile.setSkillXp(skill, skill.getXpForLevel(skill.getMaxLevel()));
        }

        StatPipeline.Accumulator acc = new StatPipeline.Accumulator();
        StatPipeline.contributeSkillStats(profile, acc);
        StatBlock total = StatPipeline.compute(StatBlock.basePlayerStats(), acc.getModifiers());

        // Health: 100 base + 242 Farming + 192 Fishing + 50 Carpentry + 100 Dungeoneering = 684
        assertEquals(684.0, total.get(Stat.HEALTH), 1e-6);
        assertEquals(106.0, total.get(Stat.DEFENSE), 1e-6);
        assertEquals(86.0, total.get(Stat.STRENGTH), 1e-6);
        // Crit Chance: 30 base + 30 Combat = 60
        assertEquals(60.0, total.get(Stat.CRIT_CHANCE), 1e-6);
        assertEquals(20.0, total.get(Stat.MAGIC_FIND), 1e-6);
        // Intelligence: 106 Enchanting + 86 Alchemy = 192
        assertEquals(192.0, total.get(Stat.INTELLIGENCE), 1e-6);
        assertEquals(30.0, total.get(Stat.ABILITY_DAMAGE), 1e-6);
        assertEquals(60.0, total.get(Stat.PET_GROWTH), 1e-6);
        assertEquals(240.0, total.get(Stat.FARMING_FORTUNE), 1e-6);
        assertEquals(240.0, total.get(Stat.MINING_FORTUNE), 1e-6);
        assertEquals(200.0, total.get(Stat.FORAGING_FORTUNE), 1e-6);
        assertEquals(5.0, total.get(Stat.TREASURE_CHANCE), 1e-6);
        assertEquals(50.0, total.get(Stat.HUNTING_FORTUNE), 1e-6);
        assertEquals(2.0, total.get(Stat.CHARM_CHANCE), 1e-6);
    }

    @Test
    void skyblockMenuComputeSkyblockXpSumsAllNonCosmeticSkillsAndCatacombs() {
        SkyblockProfile profile = SkyblockProfile.createDefault();

        profile.setSkillXp(SkillType.RUNECRAFTING, SkillType.RUNECRAFTING.getXpForLevel(25));
        profile.setSkillXp(SkillType.SOCIAL, SkillType.SOCIAL.getXpForLevel(25));
        assertEquals(0, SkyblockMenuGui.computeSkyblockXp(profile));

        for (SkillType skill : SkillType.values()) {
            profile.setSkillXp(skill, skill.getXpForLevel(skill.getMaxLevel()));
        }
        // 5 max-60 skills * 1,000 + 5 max-50 skills * 700 + Catacombs 50 (39*20 + 11*40 = 1,220) = 9,720 -> Level 97
        assertEquals(9720, SkyblockMenuGui.computeSkyblockXp(profile));
        assertEquals(97, SkyblockMenuGui.computeSkyblockLevel(profile));
    }

    @Test
    void catacombsStatBoostMatchesLiveCaptures() {
        assertEquals(10, SkillRewards.getCatacombsStatBoostPercent(0));
        assertEquals(15, SkillRewards.getCatacombsStatBoostPercent(1));
        assertEquals(35, SkillRewards.getCatacombsStatBoostPercent(5));
        assertEquals(85, SkillRewards.getCatacombsStatBoostPercent(10));
        assertEquals(245, SkillRewards.getCatacombsStatBoostPercent(26));
        assertEquals(255, SkillRewards.getCatacombsStatBoostPercent(27));
        assertEquals(335, SkillRewards.getCatacombsStatBoostPercent(35));
        assertEquals(445, SkillRewards.getCatacombsStatBoostPercent(46));
        assertEquals(485, SkillRewards.getCatacombsStatBoostPercent(50));
    }

    @Test
    void breakableBlockFortuneMultiplierScalesDropsDeterministically() {
        assertEquals(1, BreakableBlockManager.computeFortuneMultiplier(0.0, 0.0));
        assertEquals(1, BreakableBlockManager.computeFortuneMultiplier(50.0, 0.50));
        assertEquals(2, BreakableBlockManager.computeFortuneMultiplier(50.0, 0.49));
        assertEquals(2, BreakableBlockManager.computeFortuneMultiplier(100.0, 0.99));
        assertEquals(3, BreakableBlockManager.computeFortuneMultiplier(240.0, 0.50));
        assertEquals(4, BreakableBlockManager.computeFortuneMultiplier(240.0, 0.39));
    }

    @Test
    void skillsGuiCoversAllLevelsAndGeneratesRewardLinesForAllThirteenSkills() {
        for (SkillType skill : SkillType.values()) {
            int maxScrollCol = SkillsGui.maxScrollCol(skill);
            Set<Integer> coveredByStep = collectCoveredLevelsByScrollStep(skill, SkillsGui.SCROLL_STEP);
            Set<Integer> coveredByFastStep = collectCoveredLevelsByScrollStep(skill, SkillsGui.FAST_SCROLL_STEP);

            for (int lvl = 0; lvl <= skill.getMaxLevel(); lvl++) {
                assertTrue(coveredByStep.contains(lvl), skill.name() + " missing level " + lvl + " when scrolling by SCROLL_STEP");
                assertTrue(coveredByFastStep.contains(lvl), skill.name() + " missing level " + lvl + " when scrolling by FAST_SCROLL_STEP");
                if (lvl >= 1) {
                    List<Component> lines = SkillsGui.buildLevelRewardLines(skill, lvl);
                    assertFalse(lines.isEmpty(), skill.name() + " level " + lvl + " should have reward lines");
                }
            }

            // Ensure no slot collisions occur inside any valid viewport
            for (int scrollCol = 0; scrollCol <= maxScrollCol; scrollCol++) {
                Set<Integer> usedSlots = new HashSet<>();
                for (int lvl = 0; lvl <= skill.getMaxLevel(); lvl++) {
                    int slot = SkillsGui.trackSlotFor(lvl, scrollCol);
                    if (slot >= 0) {
                        assertTrue(usedSlots.add(slot),
                                skill.name() + " slot collision at slot " + slot + " (scrollCol=" + scrollCol + ", lvl=" + lvl + ")");
                    }
                }
            }
        }

        assertEquals(16, SkillsGui.maxScrollCol(SkillType.COMBAT));
        assertEquals(12, SkillsGui.maxScrollCol(SkillType.CARPENTRY));
        assertEquals(12, SkillsGui.maxScrollCol(SkillType.ALCHEMY));
        assertEquals(12, SkillsGui.maxScrollCol(SkillType.DUNGEONEERING));
        assertEquals(2, SkillsGui.maxScrollCol(SkillType.RUNECRAFTING));
        assertEquals(2, SkillsGui.maxScrollCol(SkillType.SOCIAL));
    }

    @Test
    void skillsGuiSerpentineTrackIsContinuousAndPlacesMilestonesOnCorners() {
        Set<String> seenCoords = new HashSet<>();
        for (int lvl = 0; lvl <= 60; lvl++) {
            int row = SkillsGui.trackRow(lvl);
            int col = SkillsGui.trackWorldCol(lvl);
            assertTrue(row >= 0 && row <= 3, "Row out of 0..3 bounds for level " + lvl);
            assertTrue(seenCoords.add(row + ":" + col), "Duplicate track coordinates at level " + lvl);

            if (lvl < 60) {
                int nextRow = SkillsGui.trackRow(lvl + 1);
                int nextCol = SkillsGui.trackWorldCol(lvl + 1);
                int manhattan = Math.abs(nextRow - row) + Math.abs(nextCol - col);
                assertEquals(1, manhattan, "Track should step orthogonally between " + lvl + " and " + (lvl + 1));
            }

            if (lvl > 0 && lvl % 10 == 5) {
                assertEquals(0, row, "Odd 5-milestone level " + lvl + " must sit on top row (row 0)");
                assertEquals(1, SkillsGui.trackRow(lvl - 1));
                assertEquals(col, SkillsGui.trackWorldCol(lvl - 1));
                assertEquals(0, SkillsGui.trackRow(lvl + 1));
                assertEquals(col + 1, SkillsGui.trackWorldCol(lvl + 1));
            } else if (lvl > 0 && lvl % 10 == 0) {
                assertEquals(3, row, "Even 5-milestone level " + lvl + " must sit on bottom row (row 3)");
                assertEquals(2, SkillsGui.trackRow(lvl - 1));
                assertEquals(col, SkillsGui.trackWorldCol(lvl - 1));
                if (lvl < 60) {
                    assertEquals(3, SkillsGui.trackRow(lvl + 1));
                    assertEquals(col + 1, SkillsGui.trackWorldCol(lvl + 1));
                }
            }
        }
    }

    @Test
    void skillsGuiSlotMappingsMatchLiveHypixelCaptures() {
        // scrollCol = 0 (055_combat_skill.md / 083_social_skill.md)
        Map<Integer, Integer> expectedCol0 = Map.of(
                0, 27, 1, 28, 2, 29, 3, 20, 4, 11,
                5, 2, 10, 31, 15, 6, 20, 35, 21, -1
        );
        expectedCol0.forEach((lvl, expectedSlot) ->
                assertEquals(expectedSlot, SkillsGui.trackSlotFor(lvl, 0), "scrollCol=0 lvl=" + lvl));
        Set<Integer> emptyCol0Slots = Set.of(0, 1, 9, 10, 18, 19);
        for (int lvl = 0; lvl <= 60; lvl++) {
            int slot = SkillsGui.trackSlotFor(lvl, 0);
            assertFalse(emptyCol0Slots.contains(slot), "Slot " + slot + " should stay empty at scrollCol=0");
        }

        // scrollCol = 2 (076_runecrafting_skill.md)
        Map.of(2, 27, 5, 0, 10, 29, 15, 4, 20, 33, 25, 8)
                .forEach((lvl, expectedSlot) ->
                        assertEquals(expectedSlot, SkillsGui.trackSlotFor(lvl, 2), "scrollCol=2 lvl=" + lvl));

        // scrollCol = 10 (059_fishing_skill.md / 086_hunting_skill.md)
        Map.of(22, 27, 25, 0, 30, 29, 33, 22, 35, 4, 40, 33, 45, 8)
                .forEach((lvl, expectedSlot) ->
                        assertEquals(expectedSlot, SkillsGui.trackSlotFor(lvl, 10), "scrollCol=10 lvl=" + lvl));

        // scrollCol = 12 (071_alchemy_skill.md / 091_catacombs_rewards.md)
        Map.of(27, 0, 30, 27, 35, 2, 40, 31, 45, 6, 50, 35)
                .forEach((lvl, expectedSlot) ->
                        assertEquals(expectedSlot, SkillsGui.trackSlotFor(lvl, 12), "scrollCol=12 lvl=" + lvl));

        // scrollCol = 16 (044_combat_skill.md / 053_farming_skill.md)
        Map.of(37, 0, 40, 27, 45, 2, 50, 31, 55, 6, 60, 35)
                .forEach((lvl, expectedSlot) ->
                        assertEquals(expectedSlot, SkillsGui.trackSlotFor(lvl, 16), "scrollCol=16 lvl=" + lvl));
    }

    @Test
    void skillsGuiDefaultScrollColCentersAroundCurrentTier() {
        assertEquals(0, SkillsGui.defaultScrollCol(SkillType.COMBAT, 0));
        assertEquals(0, SkillsGui.defaultScrollCol(SkillType.SOCIAL, 8));
        assertEquals(10, SkillsGui.defaultScrollCol(SkillType.FISHING, 32));
        assertEquals(10, SkillsGui.defaultScrollCol(SkillType.HUNTING, 34));
        assertEquals(12, SkillsGui.defaultScrollCol(SkillType.FORAGING, 37));
        assertEquals(12, SkillsGui.defaultScrollCol(SkillType.DUNGEONEERING, 46));
        assertEquals(2, SkillsGui.defaultScrollCol(SkillType.RUNECRAFTING, 25));
        assertEquals(16, SkillsGui.defaultScrollCol(SkillType.COMBAT, 60));
    }

    private static Set<Integer> collectCoveredLevelsByScrollStep(SkillType skill, int step) {
        int maxCol = SkillsGui.maxScrollCol(skill);
        Set<Integer> covered = new HashSet<>();
        int col = 0;
        while (true) {
            for (int lvl = 0; lvl <= skill.getMaxLevel(); lvl++) {
                if (SkillsGui.trackSlotFor(lvl, col) >= 0) {
                    covered.add(lvl);
                }
            }
            if (col >= maxCol) {
                break;
            }
            col = Math.min(maxCol, col + step);
        }
        return covered;
    }
}
