package catgirlclaude.slayersim.stats;

import catgirlclaude.slayersim.data.AccessoryBag;
import catgirlclaude.slayersim.items.Rarity;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MagicalPowerTest {

    @Test
    void rarityMpValuesAndFamilyDeduplicationMatchWiki() {
        assertEquals(3, MagicalPower.mpForRarity(Rarity.COMMON));
        assertEquals(5, MagicalPower.mpForRarity(Rarity.UNCOMMON));
        assertEquals(8, MagicalPower.mpForRarity(Rarity.RARE));
        assertEquals(12, MagicalPower.mpForRarity(Rarity.EPIC));
        assertEquals(16, MagicalPower.mpForRarity(Rarity.LEGENDARY));
        assertEquals(22, MagicalPower.mpForRarity(Rarity.MYTHIC));

        int total = MagicalPower.computeAccessoryBagMp(List.of(
                new MagicalPower.AccessoryEntry("ender_artifact_line", Rarity.EPIC),
                new MagicalPower.AccessoryEntry("ender_artifact_line", Rarity.MYTHIC),
                new MagicalPower.AccessoryEntry("hegemony", Rarity.LEGENDARY)
        ));
        assertEquals(38, total);
    }

    @Test
    void statsMultiplierAndPowerStonesScaleCorrectly() {
        assertEquals(0.0, MagicalPower.computeStatsMultiplier(0), 1e-6);
        double mult1000 = MagicalPower.computeStatsMultiplier(1000);
        assertEquals(32.312, mult1000, 0.05);

        StatBlock hurtful = PowerStone.HURTFUL.computeStats(1000);
        assertEquals(194.0, hurtful.get(Stat.STRENGTH), 2.0);
        assertEquals(775.0, hurtful.get(Stat.CRIT_DAMAGE), 2.0);
        assertEquals(15.0, hurtful.get(Stat.BONUS_ATTACK_SPEED), 1e-6);

        StatBlock sighted = PowerStone.SIGHTED.computeStats(1000);
        assertEquals(1454.0, sighted.get(Stat.INTELLIGENCE), 3.0);
        assertEquals(3.0, sighted.get(Stat.ABILITY_DAMAGE), 1e-6);

        StatBlock scorching = PowerStone.SCORCHING.computeStats(1000);
        assertEquals(7.0, scorching.get(Stat.FEROCITY), 1e-6);
        assertTrue(scorching.get(Stat.BONUS_ATTACK_SPEED) > 80.0);
    }

    @Test
    void tuningPointsRespectCapAndPerPointValues() {
        assertEquals(100, MagicalPower.getMaxTuningPoints(1000));
        StatBlock stats = MagicalPower.computeTuningStats(Map.of(
                TuningStat.HEALTH.getId(), 10,
                TuningStat.SPEED.getId(), 10,
                TuningStat.CRIT_CHANCE.getId(), 10,
                TuningStat.BONUS_ATTACK_SPEED.getId(), 10
        ), 35);

        assertEquals(50.0, stats.get(Stat.HEALTH), 1e-6);
        assertEquals(15.0, stats.get(Stat.SPEED), 1e-6);
        assertEquals(2.0, stats.get(Stat.CRIT_CHANCE), 1e-6);
        assertEquals(1.5, stats.get(Stat.BONUS_ATTACK_SPEED), 1e-6);

        AccessoryBag bag = AccessoryBag.empty();
        bag.setSandboxMagicalPowerOverride(1000);
        bag.setSelectedPowerStone("slender");
        bag.adjustTuningPoints(TuningStat.STRENGTH, 150, 100);
        assertEquals(100, bag.getTuningPoints(TuningStat.STRENGTH));
        StatBlock total = MagicalPower.computeTotalThaumaturgyStats(bag);
        assertTrue(total.get(Stat.DEFENSE) > 300.0);
        assertTrue(total.get(Stat.STRENGTH) > 250.0);
    }
}
