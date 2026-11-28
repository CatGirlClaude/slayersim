package catgirlclaude.slayersim.ui;

import catgirlclaude.slayersim.stats.Stat;
import net.minecraft.ChatFormatting;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkyblockIconsTest {

    @Test
    void defaultStatIconsUseSkyblockFontPuaGlyphs() {
        assertEquals(String.valueOf(SkyblockIcons.Pua.STAT_HEALTH), SkyblockIcons.HEALTH);
        assertEquals(String.valueOf(SkyblockIcons.Pua.STAT_DEFENSE), SkyblockIcons.DEFENSE);
        assertEquals(String.valueOf(SkyblockIcons.Pua.STAT_STRENGTH), SkyblockIcons.STRENGTH);
        assertEquals(String.valueOf(SkyblockIcons.Pua.STAT_SOULFLOW), SkyblockIcons.SOULFLOW);
        assertEquals(String.valueOf(SkyblockIcons.Pua.STAT_SWING_RANGE), SkyblockIcons.SWING_RANGE);
        assertEquals(String.valueOf(SkyblockIcons.Pua.STAT_PET_LUCK), SkyblockIcons.PET_LUCK);
        assertEquals(String.valueOf(SkyblockIcons.Pua.STAT_COLD_RESISTANCE), SkyblockIcons.COLD_RESISTANCE);
        assertEquals(String.valueOf(SkyblockIcons.Pua.STAT_TRACKING), SkyblockIcons.TRACKING);
    }

    @Test
    void unicodeFallbacksAndPuaRangesAreValid() {
        assertFalse(SkyblockIcons.Unicode.HEALTH.isEmpty());
        assertFalse(SkyblockIcons.Unicode.DEFENSE.isEmpty());
        assertFalse(SkyblockIcons.Unicode.SOULFLOW.isEmpty());
        assertFalse(SkyblockIcons.Unicode.SWING_RANGE.isEmpty());
        assertFalse(SkyblockIcons.Unicode.PET_LUCK.isEmpty());
        assertFalse(SkyblockIcons.Unicode.COLD_RESISTANCE.isEmpty());
        assertTrue(SkyblockIcons.Pua.STAT_HEALTH >= SkyblockIcons.Pua.STAT_RANGE_START
                && SkyblockIcons.Pua.STAT_HEALTH <= SkyblockIcons.Pua.STAT_RANGE_END);
        assertTrue(SkyblockIcons.Pua.STAT_TRACKING >= SkyblockIcons.Pua.STAT_RANGE_START
                && SkyblockIcons.Pua.STAT_TRACKING <= SkyblockIcons.Pua.STAT_RANGE_END);
        assertTrue(SkyblockIcons.Pua.SKILL_COMBAT >= SkyblockIcons.Pua.SKILL_RANGE_START
                && SkyblockIcons.Pua.SKILL_COMBAT <= SkyblockIcons.Pua.SKILL_RANGE_END);
    }

    @Test
    void extendedStatsMatchExpectedColorsAndDefaults() {
        assertEquals(ChatFormatting.YELLOW, Stat.SWING_RANGE.getColor());
        assertEquals(3.0, Stat.SWING_RANGE.getBaseValue(), 1e-6);
        assertEquals(ChatFormatting.LIGHT_PURPLE, Stat.PET_LUCK.getColor());
        assertEquals(ChatFormatting.AQUA, Stat.COLD_RESISTANCE.getColor());
        assertEquals(30.0, Stat.RESPIRATION.getBaseValue(), 1e-6);
        assertEquals(ChatFormatting.DARK_RED, Stat.VITALITY.getColor());
    }
}
