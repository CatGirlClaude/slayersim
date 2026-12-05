package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.stats.Stat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReforgeAndEnchantTest {

    @Test
    void reforgeStatsScaleByRarityAndCategory() {
        assertEquals(135.0, Reforge.WITHERED.getStats(Rarity.LEGENDARY).get(Stat.STRENGTH), 1e-6);
        assertEquals(170.0, Reforge.WITHERED.getStats(Rarity.MYTHIC).get(Stat.STRENGTH), 1e-6);
        assertEquals(200.0, Reforge.NECROTIC.getStats(Rarity.MYTHIC).get(Stat.INTELLIGENCE), 1e-6);
        assertEquals(7.0, Reforge.WAXED.getStats(Rarity.MYTHIC).get(Stat.CRIT_CHANCE), 1e-6);

        assertTrue(Reforge.WITHERED.isApplicableTo(ItemCategory.SWORD));
        assertFalse(Reforge.WITHERED.isApplicableTo(ItemCategory.BOW));
        assertTrue(Reforge.SPIRITUAL.isApplicableTo(ItemCategory.SHORTBOW));
        assertTrue(Reforge.LOVING.isApplicableTo(ItemCategory.CHESTPLATE));
        assertFalse(Reforge.LOVING.isApplicableTo(ItemCategory.HELMET));
    }

    @Test
    void enchantDamageAndHealingMathMatchesWiki() {
        assertEquals(50.0, Enchant.SHARPNESS.getSharpnessBonusPercent(7), 1e-6);
        assertEquals(80.0, Enchant.ENDER_SLAYER.getEnderSlayerBonusPercent(6), 1e-6);
        assertEquals(100.0, Enchant.ENDER_SLAYER.getEnderSlayerBonusPercent(7), 1e-6);
        assertEquals(30.0, Enchant.SMOLDERING.getSmolderingBonusPercent(5), 1e-6);
        assertEquals(65.0, Enchant.GIANT_KILLER.getGiantKillerBonusPercent(7, 2_000.0, 100_000_000.0), 1e-6);
        assertEquals(100.0, Enchant.PROSECUTE.getProsecuteBonusPercent(6, 1000.0, 1000.0), 1e-6);
        assertEquals(62.5, Enchant.EXECUTE.getExecuteBonusPercent(6, 500.0, 1000.0), 1e-6);

        // Syphon V: 0.6% max HP per 100 CD capped at 1000 CD -> 6% of 2000 HP = 120
        assertEquals(120.0, Enchant.SYPHON.getSyphonHealAmount(5, 2_000.0, 1_500.0), 1e-6);
        assertEquals(0.5, Enchant.getUltimateWiseManaMultiplier(5), 1e-6);
    }

    @Test
    void enchantRomanNumeralsConvertExactValues() {
        assertEquals("I", Enchant.toRoman(1));
        assertEquals("IV", Enchant.toRoman(4));
        assertEquals("IX", Enchant.toRoman(9));
        assertEquals("X", Enchant.toRoman(10));
        assertEquals("XIV", Enchant.toRoman(14));
        assertEquals("XIX", Enchant.toRoman(19));
        assertEquals("XL", Enchant.toRoman(40));
        assertEquals("L", Enchant.toRoman(50));
        assertEquals("LX", Enchant.toRoman(60));
    }
}
