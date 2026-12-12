package catgirlclaude.slayersim.ui;

import catgirlclaude.slayersim.stats.Stat;
import net.minecraft.ChatFormatting;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkyblockIconsTest {

    @Test
    void defaultStatIconsMatchOfficialHypixelSkyblockResourcePack() {
        assertEquals("\uE010", SkyblockIcons.HEALTH);
        assertEquals("\uE008", SkyblockIcons.DEFENSE);
        assertEquals("\uE027", SkyblockIcons.TRUE_DEFENSE);
        assertEquals("\uE00D", SkyblockIcons.STRENGTH);
        assertEquals("\uE02C", SkyblockIcons.CRIT_CHANCE);
        assertEquals("\uE007", SkyblockIcons.CRIT_DAMAGE);
        assertEquals("\uE001", SkyblockIcons.ATTACK_SPEED);
        assertEquals("\uE00B", SkyblockIcons.FEROCITY);
        assertEquals("\uE003", SkyblockIcons.INTELLIGENCE);
        assertEquals("\uE002", SkyblockIcons.ABILITY_DAMAGE);
        assertEquals("\uE022", SkyblockIcons.SPEED);
        assertEquals("\uE011", SkyblockIcons.HEALTH_REGEN);
        assertEquals("\uE028", SkyblockIcons.VITALITY);
        assertEquals("\uE014", SkyblockIcons.MENDING);
        assertEquals("\uE01A", SkyblockIcons.MAGIC_FIND);
        assertEquals("\uE017", SkyblockIcons.OVERFLOW_MANA);
        assertEquals("\uE024", SkyblockIcons.SWING_RANGE);
        assertEquals("\uE013", SkyblockIcons.PET_GROWTH);
        assertEquals("\uE012", SkyblockIcons.HEAT_RESISTANCE);
        assertEquals("\uE006", SkyblockIcons.COLD_RESISTANCE);
        assertEquals("\uE01D", SkyblockIcons.RESPIRATION);
        assertEquals("\uE01B", SkyblockIcons.PRESSURE_RESISTANCE);
        assertEquals("\uE00A", SkyblockIcons.FEAR);
        assertEquals("\uE077", SkyblockIcons.TRACKING);
        assertEquals("\uE050", SkyblockIcons.DAMAGE);

        assertEquals("\u262F", SkyblockIcons.WISDOM);
        assertEquals("\u2E0E", SkyblockIcons.SOULFLOW);
        assertEquals("\uE067", SkyblockIcons.DUNGEON);
        assertEquals("\uE068", SkyblockIcons.FRAGMENTED);
        assertEquals("\u204D", SkyblockIcons.BULLET);
        assertEquals("\u2763", SkyblockIcons.HEART_EXCLAMATION);
        assertEquals("\u269A", SkyblockIcons.Unicode.FRAGMENTED);
    }

    @Test
    void unicodeFallbacksAndPuaRangesAreValid() {
        assertFalse(SkyblockIcons.Unicode.HEALTH.isEmpty());
        assertFalse(SkyblockIcons.Unicode.DEFENSE.isEmpty());
        assertFalse(SkyblockIcons.Unicode.SOULFLOW.isEmpty());
        assertFalse(SkyblockIcons.Unicode.SWING_RANGE.isEmpty());
        assertFalse(SkyblockIcons.Unicode.PET_GROWTH.isEmpty());
        assertFalse(SkyblockIcons.Unicode.COLD_RESISTANCE.isEmpty());
        assertTrue(SkyblockIcons.Pua.STAT_HEALTH >= SkyblockIcons.Pua.STAT_RANGE_START
                && SkyblockIcons.Pua.STAT_HEALTH <= SkyblockIcons.Pua.STAT_RANGE_END);
        assertTrue(SkyblockIcons.Pua.STAT_CRIT_CHANCE >= SkyblockIcons.Pua.STAT_RANGE_START
                && SkyblockIcons.Pua.STAT_CRIT_CHANCE <= SkyblockIcons.Pua.STAT_RANGE_END);
        assertTrue(SkyblockIcons.Pua.SKILL_COMBAT >= SkyblockIcons.Pua.SKILL_RANGE_START
                && SkyblockIcons.Pua.SKILL_COMBAT <= SkyblockIcons.Pua.SKILL_RANGE_END);
        assertTrue(SkyblockIcons.Pua.ICON_DUNGEON >= SkyblockIcons.Pua.ICON_RANGE_START
                && SkyblockIcons.Pua.ICON_DUNGEON <= SkyblockIcons.Pua.ICON_RANGE_END);
        assertTrue(SkyblockIcons.Pua.ICON_FRAGMENTED >= SkyblockIcons.Pua.ICON_RANGE_START
                && SkyblockIcons.Pua.ICON_FRAGMENTED <= SkyblockIcons.Pua.ICON_RANGE_END);
        assertTrue(SkyblockIcons.Pua.STAT_TRACKING >= SkyblockIcons.Pua.MOB_RANGE_START
                && SkyblockIcons.Pua.STAT_TRACKING <= SkyblockIcons.Pua.MOB_RANGE_END);
    }

    @Test
    void extendedStatsMatchExpectedColorsAndDefaults() {
        assertEquals(ChatFormatting.YELLOW, Stat.SWING_RANGE.getColor());
        assertEquals(3.0, Stat.SWING_RANGE.getBaseValue(), 1e-6);
        assertEquals(ChatFormatting.LIGHT_PURPLE, Stat.PET_GROWTH.getColor());
        assertEquals(ChatFormatting.AQUA, Stat.COLD_RESISTANCE.getColor());
        assertEquals(30.0, Stat.RESPIRATION.getBaseValue(), 1e-6);
        assertEquals(ChatFormatting.DARK_RED, Stat.VITALITY.getColor());
    }
}
