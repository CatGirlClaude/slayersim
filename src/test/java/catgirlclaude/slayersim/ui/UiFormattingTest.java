package catgirlclaude.slayersim.ui;

import catgirlclaude.slayersim.combat.DamageNumbers;
import catgirlclaude.slayersim.commands.HelpCommand;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UiFormattingTest {

    @Test
    void actionBarFormatsHealthDefenseManaOverflowAndSoulflow() {
        Component bar = ActionBarManager.formatActionBar(
                1500.0, 2000.0, 600.0, 900.0, 1200.0, 250.0, 500, null
        );
        String text = bar.getString();
        assertTrue(text.contains("1,500/2,000"));
        assertTrue(text.contains("600 Defense"));
        assertTrue(text.contains("900/1,200"));
        assertTrue(text.contains("250" + SkyblockIcons.OVERFLOW_MANA));
        assertTrue(text.contains(SkyblockIcons.SOULFLOW + " 500"));

        Component overrideBar = ActionBarManager.formatActionBar(
                2000.0, 2000.0, 500.0, 1000.0, 1200.0, 0.0, 0,
                Component.literal("-200 Mana (Soulcry)").withStyle(ChatFormatting.AQUA)
        );
        assertTrue(overrideBar.getString().contains("Soulcry"));
    }

    @Test
    void scoreboardFormatsTimeDateAndStaysWithinFifteenLines() {
        assertEquals("Early Spring 1st", ScoreboardManager.formatSkyblockDate(0L));
        assertEquals("6:00am", ScoreboardManager.formatSkyblockTime(0L));
        assertEquals("12:00pm", ScoreboardManager.formatSkyblockTime(6_000L));

        List<Component> lines = ScoreboardManager.buildLines(
                "Early Summer 14th",
                "12:40pm",
                "Void Sepulture",
                125_000.0,
                1500,
                "Voidgloom Seraph IV",
                "Slay the boss!"
        );
        assertTrue(lines.size() <= ScoreboardManager.MAX_LINES);
        assertTrue(lines.stream().anyMatch(c -> c.getString().contains("Void Sepulture")));
        assertTrue(lines.stream().anyMatch(c -> c.getString().contains("Voidgloom Seraph IV")));
    }

    @Test
    void tabListSlotsHaveOrderedUsernamesAndUniqueUuids() {
        assertEquals(0, TabListManager.slotIndex(0, 0));
        assertEquals(19, TabListManager.slotIndex(0, 19));
        assertEquals(20, TabListManager.slotIndex(1, 0));
        assertEquals(79, TabListManager.slotIndex(3, 19));

        Set<UUID> uuids = new HashSet<>();
        for (int i = 0; i < TabListManager.TOTAL_SLOTS; i++) {
            uuids.add(TabListManager.slotUuid(i));
            if (i > 0) {
                assertTrue(TabListManager.slotUsername(i - 1).compareTo(TabListManager.slotUsername(i)) < 0);
            }
        }
        assertEquals(80, uuids.size());
    }

    @Test
    void damageNumbersUseClassicNametagFlagsWithoutShadow() {
        assertTrue((DamageNumbers.NAMETAG_FLAGS & Display.TextDisplay.FLAG_USE_DEFAULT_BACKGROUND) != 0);
        assertTrue((DamageNumbers.NAMETAG_FLAGS & Display.TextDisplay.FLAG_SEE_THROUGH) != 0);
        assertEquals(0, DamageNumbers.NAMETAG_FLAGS & Display.TextDisplay.FLAG_SHADOW);
    }

    @Test
    void helpCommandIncludesAllMajorCommandGroups() {
        String combined = HelpCommand.buildHelpLines().stream()
                .map(Component::getString)
                .reduce("", (a, b) -> a + "\n" + b);
        assertTrue(combined.contains("/sb"));
        assertTrue(combined.contains("/warp"));
        assertTrue(combined.contains("/sbitem"));
        assertTrue(combined.contains("/sb item"));
        assertTrue(combined.contains("/loadout"));
        assertTrue(combined.contains("/mob"));
        assertTrue(combined.contains("/slayersim"));
        assertTrue(combined.contains("/hex"));
        assertTrue(combined.contains("/centauri"));
        assertTrue(combined.contains("/npc"));
    }
}
