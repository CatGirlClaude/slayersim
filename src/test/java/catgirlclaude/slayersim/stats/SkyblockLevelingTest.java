package catgirlclaude.slayersim.stats;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.SkyblockLevelingGui;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkyblockLevelingTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void healthAndStrengthRewardsMatchHypixelSkyblock() {
        assertEquals(0, SkyblockLevelRewards.getTotalHealthBonus(0));
        assertEquals(5, SkyblockLevelRewards.getTotalHealthBonus(1));
        assertEquals(25, SkyblockLevelRewards.getTotalHealthBonus(5));
        assertEquals(50, SkyblockLevelRewards.getTotalHealthBonus(10));
        assertEquals(2000, SkyblockLevelRewards.getTotalHealthBonus(400));

        assertEquals(0, SkyblockLevelRewards.getTotalStrengthBonus(0));
        assertEquals(0, SkyblockLevelRewards.getTotalStrengthBonus(4));
        assertEquals(1, SkyblockLevelRewards.getTotalStrengthBonus(5));
        assertEquals(2, SkyblockLevelRewards.getTotalStrengthBonus(10));
        assertEquals(80, SkyblockLevelRewards.getTotalStrengthBonus(400));

        assertEquals(5, SkyblockLevelRewards.sumHealthReward(399, 400));
        assertEquals(1, SkyblockLevelRewards.sumStrengthReward(399, 400));
        assertEquals(25, SkyblockLevelRewards.sumHealthReward(0, 5));
        assertEquals(1, SkyblockLevelRewards.sumStrengthReward(0, 5));

        SkyblockProfile profile = SkyblockProfile.createDefault();
        profile.setBonusSkyblockXp(1000); // Level 10 -> +50 Health, +2 Strength
        StatPipeline.Accumulator acc = new StatPipeline.Accumulator();
        StatPipeline.contributeSkyblockLevelStats(profile, acc);
        StatBlock stats = StatPipeline.compute(StatBlock.basePlayerStats(), acc.getModifiers());
        assertEquals(150.0, stats.get(Stat.HEALTH), 1e-6);
        assertEquals(2.0, stats.get(Stat.STRENGTH), 1e-6);
    }

    @Test
    void milestoneProgressionAndRewardLinesMatchReference() {
        assertEquals(3, SkyblockLevelRewards.getNextMilestoneLevel(0));
        assertEquals(440, SkyblockLevelRewards.getNextMilestoneLevel(400));
        assertEquals(480, SkyblockLevelRewards.getNextMilestoneLevel(440));
        assertEquals(520, SkyblockLevelRewards.getNextMilestoneLevel(500));

        List<String> lvl400 = SkyblockLevelRewards.buildRewardLinesForLevel(400, " ").stream()
                .map(Component::getString)
                .toList();
        assertEquals(List.of(
                " Gold Level Prefix",
                " +Book of Progression Upgrade",
                " Biohazard Emblem " + SkyblockIcons.BIOHAZARD,
                " +1" + SkyblockIcons.STRENGTH + " Strength",
                " +5" + SkyblockIcons.HEALTH + " Health"
        ), lvl400);

        List<String> lvl440 = SkyblockLevelRewards.buildRewardLinesForLevel(440, " ").stream()
                .map(Component::getString)
                .toList();
        assertEquals(List.of(
                " Red Level Prefix",
                " +1" + SkyblockIcons.STRENGTH + " Strength",
                " +5" + SkyblockIcons.HEALTH + " Health"
        ), lvl440);

        assertTrue(SkyblockLevelRewards.SkyblockEmblem.NONE.isUnlocked(0));
        assertFalse(SkyblockLevelRewards.SkyblockEmblem.STAR.isUnlocked(19));
        assertTrue(SkyblockLevelRewards.SkyblockEmblem.STAR.isUnlocked(20));
        assertFalse(SkyblockLevelRewards.SkyblockEmblem.BIOHAZARD.isUnlocked(399));
        assertTrue(SkyblockLevelRewards.SkyblockEmblem.BIOHAZARD.isUnlocked(400));
        assertEquals(SkyblockLevelRewards.SkyblockEmblem.NONE,
                SkyblockLevelRewards.SkyblockEmblem.fromId("unknown_emblem"));
        assertEquals(SkyblockLevelRewards.SkyblockEmblem.CROWN,
                SkyblockLevelRewards.SkyblockEmblem.fromId("CROWN"));
    }

    @Test
    void xpGainActionBarAndLevelUpChatMessagesMatchBaseGame() {
        Component combatActionBar = SkyblockLevelNotifier.buildXpGainActionBar(5, "Combat Level Up", 45);
        assertEquals("+5 SkyBlock XP (Combat Level Up) (45/100)", combatActionBar.getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.AQUA), combatActionBar.getStyle().getColor());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GRAY), combatActionBar.getSiblings().get(0).getStyle().getColor());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.AQUA), combatActionBar.getSiblings().get(1).getStyle().getColor());

        assertEquals("+10 SkyBlock XP (100/100)",
                SkyblockLevelNotifier.buildXpGainActionBar(10, null, 100).getString());
        assertEquals("+10 SkyBlock XP (5/100)",
                SkyblockLevelNotifier.buildXpGainActionBar(10, "", 105).getString());

        List<Component> lvl1 = SkyblockLevelNotifier.buildLevelUpMessages(0, 1);
        assertEquals(6, lvl1.size());
        assertEquals("\u25AC".repeat(64), lvl1.get(0).getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.DARK_AQUA), lvl1.get(0).getStyle().getColor());
        assertEquals("  SKYBLOCK LEVEL UP Level 0" + SkyblockIcons.ARROW_RIGHT + "1", lvl1.get(1).getString());
        ClickEvent.RunCommand click = assertInstanceOf(ClickEvent.RunCommand.class, lvl1.get(1).getStyle().getClickEvent());
        assertEquals("/levels", click.command());
        HoverEvent.ShowText hover = assertInstanceOf(HoverEvent.ShowText.class, lvl1.get(1).getStyle().getHoverEvent());
        assertEquals("Click to view your SkyBlock Level!", hover.value().getString());
        assertEquals("", lvl1.get(2).getString());
        assertEquals("  REWARD", lvl1.get(3).getString());
        assertEquals("    +5" + SkyblockIcons.HEALTH + " Health", lvl1.get(4).getString());
        assertEquals("\u25AC".repeat(64), lvl1.get(5).getString());

        List<String> lvl400 = SkyblockLevelNotifier.buildLevelUpMessages(399, 400).stream()
                .map(Component::getString)
                .toList();
        assertTrue(lvl400.contains("  SKYBLOCK LEVEL UP Level 399" + SkyblockIcons.ARROW_RIGHT + "400"));
        assertTrue(lvl400.contains("  REWARDS"));
        assertTrue(lvl400.contains("    Gold Level Prefix"));
        assertTrue(lvl400.contains("    +Book of Progression Upgrade"));
        assertTrue(lvl400.contains("    Biohazard Emblem " + SkyblockIcons.BIOHAZARD));
        assertTrue(lvl400.contains("    +1" + SkyblockIcons.STRENGTH + " Strength"));
        assertTrue(lvl400.contains("    +5" + SkyblockIcons.HEALTH + " Health"));

        List<String> jump0To5 = SkyblockLevelNotifier.buildLevelUpMessages(0, 5).stream()
                .map(Component::getString)
                .toList();
        assertTrue(jump0To5.contains("    Community Shop Access"));
        assertTrue(jump0To5.contains("    Wardrobe Access"));
        assertTrue(jump0To5.contains("    Garden Access"));
        assertTrue(jump0To5.contains("    +1" + SkyblockIcons.STRENGTH + " Strength"));
        assertTrue(jump0To5.contains("    +25" + SkyblockIcons.HEALTH + " Health"));
    }

    @Test
    void levelingGuiSlotIndicesMatchReferenceCapture() {
        assertEquals(4, SkyblockLevelingGui.SLOT_RANKING);
        assertEquals(16, SkyblockLevelingGui.SLOT_WAYS_TO_LEVEL_UP);
        assertEquals(19, SkyblockLevelingGui.SLOT_LEVEL_CURRENT);
        assertEquals(20, SkyblockLevelingGui.SLOT_LEVEL_NEXT);
        assertEquals(21, SkyblockLevelingGui.SLOT_LEVEL_PLUS_2);
        assertEquals(22, SkyblockLevelingGui.SLOT_LEVEL_PLUS_3);
        assertEquals(23, SkyblockLevelingGui.SLOT_LEVEL_PLUS_4);
        assertEquals(25, SkyblockLevelingGui.SLOT_XP_GUIDE);
        assertEquals(30, SkyblockLevelingGui.SLOT_NEXT_MILESTONE);
        assertEquals(34, SkyblockLevelingGui.SLOT_LEVELING_REWARDS);
        assertEquals(43, SkyblockLevelingGui.SLOT_PREFIX_EMBLEMS);
        assertEquals(48, SkyblockLevelingGui.SLOT_GO_BACK);
        assertEquals(49, SkyblockLevelingGui.SLOT_CLOSE);
        assertEquals(50, SkyblockLevelingGui.SLOT_LEVELS_IN_CHAT);

        Set<Integer> uniqueSlots = Set.of(
                SkyblockLevelingGui.SLOT_RANKING,
                SkyblockLevelingGui.SLOT_WAYS_TO_LEVEL_UP,
                SkyblockLevelingGui.SLOT_LEVEL_CURRENT,
                SkyblockLevelingGui.SLOT_LEVEL_NEXT,
                SkyblockLevelingGui.SLOT_LEVEL_PLUS_2,
                SkyblockLevelingGui.SLOT_LEVEL_PLUS_3,
                SkyblockLevelingGui.SLOT_LEVEL_PLUS_4,
                SkyblockLevelingGui.SLOT_XP_GUIDE,
                SkyblockLevelingGui.SLOT_NEXT_MILESTONE,
                SkyblockLevelingGui.SLOT_LEVELING_REWARDS,
                SkyblockLevelingGui.SLOT_PREFIX_EMBLEMS,
                SkyblockLevelingGui.SLOT_GO_BACK,
                SkyblockLevelingGui.SLOT_CLOSE,
                SkyblockLevelingGui.SLOT_LEVELS_IN_CHAT
        );
        assertEquals(14, uniqueSlots.size());
    }

    @Test
    void profileCodecRoundTripsSkyblockLevelFieldsWithBackwardCompatibleDefaults() {
        SkyblockProfile profile = SkyblockProfile.createDefault();
        assertEquals(0, profile.getBonusSkyblockXp());
        assertTrue(profile.isShowSkyblockLevelsInChat());
        assertEquals("none", profile.getSelectedEmblem());

        profile.addBonusSkyblockXp(250);
        profile.setShowSkyblockLevelsInChat(false);
        profile.setSelectedEmblem("crown");
        assertEquals(250, SkyblockLevelRewards.computeSkyblockXp(profile));
        assertEquals(2, SkyblockLevelRewards.computeSkyblockLevel(profile));

        JsonElement encoded = SkyblockProfile.CODEC.encodeStart(JsonOps.INSTANCE, profile)
                .getOrThrow();
        SkyblockProfile decoded = SkyblockProfile.CODEC.parse(JsonOps.INSTANCE, encoded)
                .getOrThrow();

        assertEquals(250, decoded.getBonusSkyblockXp());
        assertFalse(decoded.isShowSkyblockLevelsInChat());
        assertEquals("crown", decoded.getSelectedEmblem());

        // Empty JSON object deserializes legacy saves cleanly with safe defaults
        SkyblockProfile legacy = SkyblockProfile.CODEC.parse(
                JsonOps.INSTANCE,
                new com.google.gson.JsonObject()
        ).getOrThrow();
        assertEquals(0, legacy.getBonusSkyblockXp());
        assertTrue(legacy.isShowSkyblockLevelsInChat());
        assertEquals("none", legacy.getSelectedEmblem());
    }

    @Test
    void autoPickupUnlocksAtSkyblockLevelSix() {
        assertEquals(6, SkyblockLevelRewards.AUTO_PICKUP_UNLOCK_LEVEL);
        assertFalse(SkyblockLevelRewards.hasAutoPickup(0));
        assertFalse(SkyblockLevelRewards.hasAutoPickup(5));
        assertTrue(SkyblockLevelRewards.hasAutoPickup(6));
        assertFalse(SkyblockLevelRewards.hasAutoPickup((SkyblockProfile) null));

        SkyblockProfile profile = SkyblockProfile.createDefault();
        assertFalse(SkyblockLevelRewards.hasAutoPickup(profile));
        profile.addBonusSkyblockXp(500);
        assertFalse(SkyblockLevelRewards.hasAutoPickup(profile));
        profile.addBonusSkyblockXp(100);
        assertTrue(SkyblockLevelRewards.hasAutoPickup(profile));
    }
}
