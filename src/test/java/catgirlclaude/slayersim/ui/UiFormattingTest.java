package catgirlclaude.slayersim.ui;

import catgirlclaude.slayersim.combat.DamageNumbers;
import catgirlclaude.slayersim.commands.HelpCommand;
import catgirlclaude.slayersim.stats.PlayerBuffManager;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatModifier;
import com.mojang.authlib.properties.Property;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

    @Test
    void tabListFakeProfilesUseSignedEmptyGraySkin() {
        for (int i = 0; i < TabListManager.TOTAL_SLOTS; i++) {
            Collection<Property> textures = TabListManager.slotProfile(i).properties().get("textures");
            assertEquals(1, textures.size());
            Property prop = textures.iterator().next();
            assertEquals(TabListManager.EMPTY_GRAY_SKIN_VALUE, prop.value());
            assertEquals(TabListManager.EMPTY_GRAY_SKIN_SIGNATURE, prop.signature());
            String decoded = new String(Base64.getDecoder().decode(prop.value()), StandardCharsets.UTF_8);
            assertTrue(decoded.contains("a8f74018292b14f313d0e25367ddaf303afa6ce85a714df1825bc27eaa4ac3ae"));
        }
    }

    @Test
    void tabListFooterFormatsActiveEffectsCookieBuffAndCommands() {
        String emptySandbox = TabListManager.buildFooter(List.of(), true, true).getString();
        assertTrue(emptySandbox.contains("Active Effects"));
        assertTrue(emptySandbox.contains("No effects active"));
        assertTrue(emptySandbox.contains("Cookie Buff"));
        assertTrue(emptySandbox.contains("Active (Sandbox)"));
        assertTrue(emptySandbox.contains("/sb"));
        assertTrue(emptySandbox.contains("/warps"));
        assertTrue(emptySandbox.contains("/hex (Free)"));
        assertTrue(emptySandbox.contains("/centauri"));
        assertTrue(emptySandbox.contains("/loadout"));
        assertTrue(emptySandbox.contains("SLAYERSIM.LOCAL"));

        List<PlayerBuffManager.ActiveEffect> effects = List.of(
                new PlayerBuffManager.ActiveEffect("wand_heal", "Huge Heal", 140L),
                new PlayerBuffManager.ActiveEffect("soulcry_ferocity", "Soulcry", 60L)
        );
        String withEffects = TabListManager.buildFooter(effects, false, false).getString();
        assertTrue(withEffects.contains("You have 2 active effects."));
        assertTrue(withEffects.contains("Huge Heal 7s"));
        assertTrue(withEffects.contains("Soulcry 3s"));
        assertTrue(withEffects.contains("Not active!"));
        assertFalse(withEffects.contains("(Free)"));
    }

    @Test
    void playerBuffManagerReturnsUnexpiredActiveEffects() {
        UUID playerId = UUID.randomUUID();
        try {
            PlayerBuffManager.addStatBuff(
                    playerId,
                    "soulcry_ferocity",
                    Stat.FEROCITY,
                    400.0,
                    StatModifier.ModifierType.FLAT,
                    200L
            );
            PlayerBuffManager.addHealOverTime(playerId, "wand_heal", 170.0, 100L, 140L);
            PlayerBuffManager.addStatBuff(
                    playerId,
                    "expired_buff",
                    Stat.STRENGTH,
                    50.0,
                    StatModifier.ModifierType.FLAT,
                    90L
            );

            List<PlayerBuffManager.ActiveEffect> active = PlayerBuffManager.getActiveEffects(playerId, 110L);
            assertEquals(2, active.size());
            assertEquals("wand_heal", active.get(0).id());
            assertEquals("Huge Heal", active.get(0).displayName());
            assertEquals(130L, active.get(0).remainingTicks());
            assertEquals("soulcry_ferocity", active.get(1).id());
            assertEquals("Soulcry", active.get(1).displayName());
            assertEquals(90L, active.get(1).remainingTicks());
        } finally {
            PlayerBuffManager.clearPlayer(playerId);
        }
    }
}
