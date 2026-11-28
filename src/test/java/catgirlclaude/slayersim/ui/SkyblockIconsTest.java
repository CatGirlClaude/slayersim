package catgirlclaude.slayersim.ui;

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
    }

    @Test
    void unicodeFallbacksAndPuaRangesAreValid() {
        assertFalse(SkyblockIcons.Unicode.HEALTH.isEmpty());
        assertFalse(SkyblockIcons.Unicode.DEFENSE.isEmpty());
        assertFalse(SkyblockIcons.Unicode.SOULFLOW.isEmpty());
        assertTrue(SkyblockIcons.Pua.STAT_HEALTH >= SkyblockIcons.Pua.STAT_RANGE_START
                && SkyblockIcons.Pua.STAT_HEALTH <= SkyblockIcons.Pua.STAT_RANGE_END);
        assertTrue(SkyblockIcons.Pua.SKILL_COMBAT >= SkyblockIcons.Pua.SKILL_RANGE_START
                && SkyblockIcons.Pua.SKILL_COMBAT <= SkyblockIcons.Pua.SKILL_RANGE_END);
    }
}
