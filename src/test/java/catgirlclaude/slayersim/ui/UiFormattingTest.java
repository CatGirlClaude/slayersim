package catgirlclaude.slayersim.ui;

import catgirlclaude.slayersim.combat.DamageNumbers;
import catgirlclaude.slayersim.commands.HelpCommand;
import catgirlclaude.slayersim.stats.PlayerBuffManager;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatModifier;
import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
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
    void actionBarFormatsHealthDefenseManaAndOverflowWithoutSoulflow() {
        Component bar = ActionBarManager.formatActionBar(
                1500.0, 2000.0, 600.0, 900.0, 1200.0, 250.0, 500, null
        );
        String text = bar.getString();
        assertTrue(text.contains("1,500/2,000" + SkyblockIcons.HEALTH));
        assertTrue(text.contains("600" + SkyblockIcons.DEFENSE + " Defense"));
        assertTrue(text.contains("900/1,200" + SkyblockIcons.INTELLIGENCE + " Mana"));
        assertTrue(text.contains("250" + SkyblockIcons.OVERFLOW_MANA));
        assertFalse(text.contains(SkyblockIcons.SOULFLOW));

        Component overrideBar = ActionBarManager.formatActionBar(
                2000.0, 2000.0, 500.0, 1000.9, 1200.9, 0.9, 0,
                Component.literal("-200 Mana (Soulcry)").withStyle(ChatFormatting.AQUA)
        );
        assertTrue(overrideBar.getString().contains("Soulcry"));
        assertTrue(overrideBar.getString().contains("1,000/1,200" + SkyblockIcons.INTELLIGENCE + " Mana"));
        assertFalse(overrideBar.getString().contains(SkyblockIcons.OVERFLOW_MANA));
    }

    @Test
    void skillXpNoticeFormatsProgressAndMaxedOverflowAcrossSkillCaps() {
        TextColor darkAqua = TextColor.fromLegacyFormat(ChatFormatting.DARK_AQUA);

        Component combatProgress = ActionBarManager.formatSkillXpNotice(SkillType.COMBAT, 12.5, 62.5);
        assertEquals("+12.5 Combat (13/125)", combatProgress.getString());
        assertEquals(darkAqua, combatProgress.getStyle().getColor());

        double combatMax = SkillType.COMBAT.getXpForLevel(SkillType.COMBAT.getMaxLevel());
        Component combatOverflow = ActionBarManager.formatSkillXpNotice(
                SkillType.COMBAT, 45.0, combatMax + 987_654.0
        );
        assertEquals("+45.0 Combat (987,654/0)", combatOverflow.getString());
        assertEquals(darkAqua, combatOverflow.getStyle().getColor());

        double carpentryMax = SkillType.CARPENTRY.getXpForLevel(SkillType.CARPENTRY.getMaxLevel());
        Component carpentryOverflow = ActionBarManager.formatSkillXpNotice(
                SkillType.CARPENTRY, 150.0, carpentryMax + 1_500.0
        );
        assertEquals("+150.0 Carpentry (1,500/0)", carpentryOverflow.getString());
        assertEquals(darkAqua, carpentryOverflow.getStyle().getColor());

        double runecraftingMax = SkillType.RUNECRAFTING.getXpForLevel(SkillType.RUNECRAFTING.getMaxLevel());
        Component runecraftingAtCap = ActionBarManager.formatSkillXpNotice(
                SkillType.RUNECRAFTING, 10.0, runecraftingMax
        );
        assertEquals("+10.0 Runecrafting (0/0)", runecraftingAtCap.getString());
        assertEquals(darkAqua, runecraftingAtCap.getStyle().getColor());

        Component fullBar = ActionBarManager.formatActionBar(
                2000.0, 2000.0, 500.0, 1000.0, 1200.0, 0.0, 0, combatOverflow
        );
        assertTrue(fullBar.getString().contains("+45.0 Combat (987,654/0)"));
    }

    @Test
    void scoreboardFormatsTimeDateAndStaysWithinFifteenLines() {
        assertEquals("Early Spring 1st", ScoreboardManager.formatSkyblockDate(0L));
        assertEquals("6:00am", ScoreboardManager.formatSkyblockTime(0L));
        assertEquals("12:00pm", ScoreboardManager.formatSkyblockTime(6_000L));
        assertTrue(ScoreboardManager.isDaytime(0L));
        assertFalse(ScoreboardManager.isDaytime(13_500L));

        List<Component> lines = ScoreboardManager.buildLines(
                "Early Summer 14th",
                "12:40pm",
                true,
                "Void Sepulture",
                ChatFormatting.LIGHT_PURPLE,
                125_000.0,
                0,
                "Voidgloom Seraph IV",
                "Slay the boss!"
        );
        assertTrue(lines.size() <= ScoreboardManager.MAX_LINES);
        assertTrue(lines.stream().anyMatch(c -> c.getString().contains("mini1A")));
        assertTrue(lines.stream().anyMatch(c -> c.getString().contains(SkyblockIcons.SUN)));
        assertTrue(lines.stream().anyMatch(c -> c.getString().contains("Void Sepulture")));
        assertTrue(lines.stream().anyMatch(c -> c.getString().contains("Bits: 0")));
        assertTrue(lines.stream().anyMatch(c -> c.getString().contains("Voidgloom Seraph IV")));
        assertTrue(lines.stream().anyMatch(c -> c.getString().contains("www.hypixel.net")));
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
    void tabListFooterFormatsActiveEffectsCookieBuffAndBanner() {
        String activeCookie = TabListManager.buildFooter(List.of(), true, true).getString();
        assertTrue(activeCookie.contains("Active Effects"));
        assertTrue(activeCookie.contains("No effects active"));
        assertTrue(activeCookie.contains("Cookie Buff"));
        assertTrue(activeCookie.contains("You currently have a Booster Cookie active!"));
        assertTrue(activeCookie.contains("STORE.HYPIXEL.NET"));
        assertFalse(activeCookie.contains("SLAYERSIM"));

        List<PlayerBuffManager.ActiveEffect> effects = List.of(
                new PlayerBuffManager.ActiveEffect("wand_heal", "Huge Heal", 140L),
                new PlayerBuffManager.ActiveEffect("soulcry_ferocity", "Soulcry", 60L)
        );
        String withEffects = TabListManager.buildFooter(effects, false, false).getString();
        assertTrue(withEffects.contains("You have 2 active effects."));
        assertTrue(withEffects.contains("Huge Heal 7s"));
        assertTrue(withEffects.contains("Soulcry 3s"));
        assertTrue(withEffects.contains("Not active!"));
        assertTrue(withEffects.contains("STORE.HYPIXEL.NET"));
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

    @Test
    void buildPlayerSlotProfilePreservesSlotIdentityAndCopiesTextures() {
        Property tex = new Property("textures", "dummyVal", "dummySig");
        GameProfile source = new GameProfile(
                UUID.randomUUID(),
                "TestPlayer",
                new PropertyMap(ImmutableMultimap.of("textures", tex))
        );
        GameProfile built = TabListManager.buildPlayerSlotProfile(1, source);
        assertEquals(TabListManager.slotUuid(1), built.id());
        assertEquals(TabListManager.slotUsername(1), built.name());
        Property copied = built.properties().get("textures").iterator().next();
        assertEquals("dummyVal", copied.value());
        assertEquals("dummySig", copied.signature());

        GameProfile fallback = TabListManager.buildPlayerSlotProfile(1, null);
        assertEquals(TabListManager.slotProfile(1), fallback);
    }
}
