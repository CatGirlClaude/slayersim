package catgirlclaude.slayersim.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkyblockIconsTest {

    @Test
    void standardIconsAreNonEmpty() {
        assertFalse(SkyblockIcons.HEALTH.isEmpty());
        assertFalse(SkyblockIcons.DEFENSE.isEmpty());
        assertFalse(SkyblockIcons.TRUE_DEFENSE.isEmpty());
        assertFalse(SkyblockIcons.STRENGTH.isEmpty());
        assertFalse(SkyblockIcons.CRIT_CHANCE.isEmpty());
        assertFalse(SkyblockIcons.CRIT_DAMAGE.isEmpty());
        assertFalse(SkyblockIcons.FEROCITY.isEmpty());
        assertFalse(SkyblockIcons.VITALITY.isEmpty());
        assertFalse(SkyblockIcons.MENDING.isEmpty());
        assertFalse(SkyblockIcons.SOULFLOW.isEmpty());
    }

    @Test
    void puaGlyphsStayWithinDocumentedRanges() {
        assertTrue(SkyblockIcons.Pua.STAT_HEALTH >= SkyblockIcons.Pua.STAT_RANGE_START
                && SkyblockIcons.Pua.STAT_HEALTH <= SkyblockIcons.Pua.STAT_RANGE_END);
        assertTrue(SkyblockIcons.Pua.STAT_SOULFLOW >= SkyblockIcons.Pua.STAT_RANGE_START
                && SkyblockIcons.Pua.STAT_SOULFLOW <= SkyblockIcons.Pua.STAT_RANGE_END);
        assertTrue(SkyblockIcons.Pua.SKILL_COMBAT >= SkyblockIcons.Pua.SKILL_RANGE_START
                && SkyblockIcons.Pua.SKILL_COMBAT <= SkyblockIcons.Pua.SKILL_RANGE_END);
    }
}
