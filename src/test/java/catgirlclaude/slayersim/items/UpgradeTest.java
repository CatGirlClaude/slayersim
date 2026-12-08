package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UpgradeTest {

    @Test
    void potatoBooksAndArtOfWarScaleByItemCategory() {
        StatBlock weaponBooks = Upgrade.computePotatoBookStats(ItemCategory.SWORD, 15);
        assertEquals(30.0, weaponBooks.get(Stat.DAMAGE), 1e-6);
        assertEquals(30.0, weaponBooks.get(Stat.STRENGTH), 1e-6);

        StatBlock armorBooks = Upgrade.computePotatoBookStats(ItemCategory.CHESTPLATE, 15);
        assertEquals(60.0, armorBooks.get(Stat.HEALTH), 1e-6);
        assertEquals(30.0, armorBooks.get(Stat.DEFENSE), 1e-6);

        assertEquals(5.0, Upgrade.computeArtOfWarStats(ItemCategory.SWORD, true).get(Stat.STRENGTH), 1e-6);
        assertEquals(0.0, Upgrade.computeArtOfWarStats(ItemCategory.HELMET, true).get(Stat.STRENGTH), 1e-6);
    }

    @Test
    void gemstoneStatsScaleWithQualityAndRarity() {
        assertEquals(16.0, Upgrade.getGemstoneStatValue(GemstoneType.JASPER, GemstoneQuality.PERFECT, Rarity.MYTHIC), 1e-6);
        assertEquals(13.0, Upgrade.getGemstoneStatValue(GemstoneType.JASPER, GemstoneQuality.PERFECT, Rarity.LEGENDARY), 1e-6);
        assertEquals(13.0, Upgrade.getGemstoneStatValue(GemstoneType.OPAL, GemstoneQuality.PERFECT, Rarity.MYTHIC), 1e-6);
        assertEquals(30.0, Upgrade.getGemstoneStatValue(GemstoneType.RUBY, GemstoneQuality.PERFECT, Rarity.MYTHIC), 1e-6);
    }
}
