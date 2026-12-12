package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.stats.SkillType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PetLevelingTest {

    @Test
    void standardPetTotalXpMatchesHypixelTablesAcrossRarities() {
        PetType enderman = PetRegistry.get("ENDERMAN");
        assertEquals(5_624_785.0, PetLeveling.getTotalXpForLevel(enderman, Rarity.COMMON, 100), 1e-6);
        assertEquals(8_644_220.0, PetLeveling.getTotalXpForLevel(enderman, Rarity.UNCOMMON, 100), 1e-6);
        assertEquals(12_626_665.0, PetLeveling.getTotalXpForLevel(enderman, Rarity.RARE, 100), 1e-6);
        assertEquals(18_608_500.0, PetLeveling.getTotalXpForLevel(enderman, Rarity.EPIC, 100), 1e-6);
        assertEquals(25_353_230.0, PetLeveling.getTotalXpForLevel(enderman, Rarity.LEGENDARY, 100), 1e-6);
        assertEquals(25_353_230.0, PetLeveling.getTotalXpForLevel(enderman, Rarity.MYTHIC, 100), 1e-6);

        PetType phoenix = PetRegistry.get("PHOENIX");
        assertEquals(25_353_230.0, PetLeveling.getTotalXpForLevel(phoenix, Rarity.SPECIAL, 100), 1e-6);
        assertEquals(25_353_230.0, PetLeveling.getTotalXpForLevel(phoenix, Rarity.VERY_SPECIAL, 100), 1e-6);
    }

    @Test
    void goldenDragonLevel1To200CurveIsAccurate() {
        PetType gdrag = PetRegistry.get("GOLDEN_DRAGON");
        assertEquals(25_353_230.0, PetLeveling.getTotalXpForLevel(gdrag, Rarity.LEGENDARY, 100), 1e-6);
        assertEquals(25_353_230.0 + 1_886_700.0, PetLeveling.getTotalXpForLevel(gdrag, Rarity.LEGENDARY, 101), 1e-6);
        assertEquals(214_023_230.0, PetLeveling.getTotalXpForLevel(gdrag, Rarity.LEGENDARY, 200), 1e-6);

        assertEquals(1, PetLeveling.getLevelForXp(gdrag, Rarity.LEGENDARY, 0.0));
        assertEquals(100, PetLeveling.getLevelForXp(gdrag, Rarity.LEGENDARY, 25_353_230.0));
        assertEquals(101, PetLeveling.getLevelForXp(gdrag, Rarity.LEGENDARY, 25_353_230.0 + 1_886_700.0));
        assertEquals(200, PetLeveling.getLevelForXp(gdrag, Rarity.LEGENDARY, 214_023_230.0));
        assertTrue(PetLeveling.isMaxLevel(gdrag, Rarity.LEGENDARY, 214_023_230.0));
        assertFalse(PetLeveling.isMaxLevel(gdrag, Rarity.LEGENDARY, 214_023_229.0));
    }

    @Test
    void petGrowth028FormulaAndSkillMatchMultipliersWork() {
        // Matching skill = 1.0x, +60 player Pet Growth (Taming 60) + 60 Hephaestus Urn = +120% -> 2.2x
        double matching = PetLeveling.computePetXpGain(1000.0, SkillType.COMBAT, SkillType.COMBAT, 60.0, 60.0);
        assertEquals(2200.0, matching, 1e-6);

        // Non-matching standard skill = 1/3x
        double nonMatching = PetLeveling.computePetXpGain(900.0, SkillType.MINING, SkillType.COMBAT, 0.0, 0.0);
        assertEquals(300.0, nonMatching, 1e-6);

        // Non-matching Alchemy / Enchanting = 1/12x
        double alch = PetLeveling.computePetXpGain(1200.0, SkillType.COMBAT, SkillType.ALCHEMY, 0.0, 0.0);
        assertEquals(100.0, alch, 1e-6);
        double ench = PetLeveling.computePetXpGain(1200.0, SkillType.MINING, SkillType.ENCHANTING, 0.0, 0.0);
        assertEquals(100.0, ench, 1e-6);
    }

    @Test
    void expShareAndTamingXpRatesAreExact() {
        assertEquals(0.25, PetLeveling.computeExpShareRate(0, false), 1e-6);
        assertEquals(0.37, PetLeveling.computeExpShareRate(60, false), 1e-6);
        assertEquals(0.52, PetLeveling.computeExpShareRate(60, true), 1e-6);
        assertEquals(250.0, PetLeveling.computeTamingXpFromPetXp(1000.0), 1e-6);
    }
}
