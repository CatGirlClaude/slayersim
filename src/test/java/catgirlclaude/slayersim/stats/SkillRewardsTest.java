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
        assertEquals(60.0, taming.get(Stat.PET_LUCK), 1e-6);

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
        assertEquals(60.0, total.get(Stat.PET_LUCK), 1e-6);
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
            int[] starts = SkillsGui.pageStartsFor(skill);
            Set<Integer> covered = new HashSet<>();
            for (int start : starts) {
                for (int i = 0; i < SkillsGui.TRACK_SLOTS.length; i++) {
                    int lvl = start + i;
                    if (lvl <= skill.getMaxLevel()) {
                        covered.add(lvl);
                    }
                }
            }
            for (int lvl = 1; lvl <= skill.getMaxLevel(); lvl++) {
                assertTrue(covered.contains(lvl), skill.name() + " missing level " + lvl + " on track pages");
                List<Component> lines = SkillsGui.buildLevelRewardLines(skill, lvl);
                assertFalse(lines.isEmpty(), skill.name() + " level " + lvl + " should have reward lines");
            }
        }
        // Specifically verify Carpentry 25 and 50 are covered
        assertTrue(SkillsGui.pageStartsFor(SkillType.CARPENTRY).length == 3);
    }
}
