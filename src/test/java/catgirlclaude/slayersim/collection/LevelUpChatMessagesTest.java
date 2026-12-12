package catgirlclaude.slayersim.collection;

import catgirlclaude.slayersim.crafting.RecipeRegistry;
import catgirlclaude.slayersim.crafting.SkyblockRecipe;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.stats.SkillLevelUpNotifier;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.ui.SkyblockIcons;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LevelUpChatMessagesTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ItemRegistry.registerDefaults();
        CollectionRegistry.loadDefaults();
        RecipeRegistry.loadDefaults();
    }

    @Test
    void collectionUnlockedMessageHasExactTextColorsAndClickEvent() {
        CollectionDef sand = CollectionRegistry.get("SAND");
        assertNotNull(sand);

        Component unlocked = CollectionManager.buildUnlockedMessage(sand);
        assertEquals("COLLECTION UNLOCKED Sand", unlocked.getString());
        assertFalse(unlocked.getString().startsWith(" "), "COLLECTION UNLOCKED should not have leading spaces");

        Component prefix = unlocked.getSiblings().getFirst();
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GOLD), prefix.getStyle().getColor());
        assertTrue(prefix.getStyle().isBold());

        ClickEvent.RunCommand click = assertInstanceOf(ClickEvent.RunCommand.class, unlocked.getStyle().getClickEvent());
        assertEquals("/collection SAND", click.command());

        HoverEvent.ShowText hover = assertInstanceOf(HoverEvent.ShowText.class, unlocked.getStyle().getHoverEvent());
        assertEquals("Click to view collection!", hover.value().getString());
    }

    @Test
    void collectionLevelUpOmitsZeroArrowOnTierOneAndIncludesHardGlassRecipeClickEvent() {
        CollectionDef sand = CollectionRegistry.get("SAND");
        assertNotNull(sand);

        List<Component> tier1 = CollectionManager.buildLevelUpMessages(sand, 0, 1);
        assertEquals(7, tier1.size());
        assertEquals("\u25AC".repeat(64), tier1.getFirst().getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.YELLOW), tier1.getFirst().getStyle().getColor());
        assertEquals("  COLLECTION LEVEL UP Sand I", tier1.get(1).getString());
        assertFalse(tier1.get(1).getString().contains("0" + SkyblockIcons.ARROW_RIGHT));
        ClickEvent.RunCommand headerClick = assertInstanceOf(ClickEvent.RunCommand.class, tier1.get(1).getStyle().getClickEvent());
        assertEquals("/collection SAND", headerClick.command());
        assertEquals("", tier1.get(2).getString());
        assertEquals("  REWARDS", tier1.get(3).getString());
        assertTrue(tier1.get(3).getStyle().isBold());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GREEN), tier1.get(3).getStyle().getColor());

        List<Component> tier7 = CollectionManager.buildLevelUpMessages(sand, 6, 7);
        assertEquals("  COLLECTION LEVEL UP Sand VI" + SkyblockIcons.ARROW_RIGHT + "VII", tier7.get(1).getString());
        Component hardGlassLine = tier7.get(4);
        assertEquals("    Hard Glass Recipe", hardGlassLine.getString());

        ClickEvent.RunCommand recipeClick = assertInstanceOf(ClickEvent.RunCommand.class, hardGlassLine.getStyle().getClickEvent());
        assertEquals("/viewrecipe HARD_GLASS", recipeClick.command());
        HoverEvent.ShowText recipeHover = assertInstanceOf(HoverEvent.ShowText.class, hardGlassLine.getStyle().getHoverEvent());
        assertEquals("Click to view recipe!", recipeHover.value().getString());

        // Verify WHITE "Hard Glass" + GRAY " Recipe"
        Component namePart = findSiblingByText(hardGlassLine, "Hard Glass");
        Component suffixPart = findSiblingByText(hardGlassLine, " Recipe");
        assertNotNull(namePart);
        assertNotNull(suffixPart);
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.WHITE), namePart.getStyle().getColor());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GRAY), suffixPart.getStyle().getColor());
    }

    @Test
    void allCollectionRecipeRewardsWithRecipeIdAndFallbackProduceViewRecipeClickEvent() {
        int checked = 0;
        for (CollectionDef def : CollectionRegistry.all()) {
            for (CollectionTier tier : def.tiers()) {
                for (CollectionReward reward : tier.rewards()) {
                    if (reward.recipeId() != null && !reward.recipeId().isBlank()) {
                        SkyblockRecipe resolved = CollectionManager.resolveRewardRecipe(reward);
                        assertNotNull(resolved, "Failed to resolve recipe for " + def.id() + " T" + tier.tier() + ": " + reward.recipeId());
                        Component line = CollectionManager.formatRewardChatLine(reward);
                        ClickEvent.RunCommand click = assertInstanceOf(ClickEvent.RunCommand.class, line.getStyle().getClickEvent(),
                                "Missing RunCommand ClickEvent for " + def.id() + " T" + tier.tier() + ": " + reward.label());
                        assertTrue(click.command().startsWith("/viewrecipe "), "Expected /viewrecipe command, got: " + click.command());
                        checked++;
                    }
                }
            }
        }
        assertTrue(checked >= 700, "Expected 700+ recipe rewards checked, got " + checked);

        // Fallback resolution by label when recipeId is null (e.g., Leather Tier 3 Small Backpack Recipe)
        CollectionDef leather = CollectionRegistry.get("LEATHER");
        assertNotNull(leather);
        CollectionReward smallBackpack = leather.getTier(3).rewards().stream()
                .filter(r -> r.label().equals("Small Backpack Recipe"))
                .findFirst()
                .orElseThrow();
        Component backpackLine = CollectionManager.formatRewardChatLine(smallBackpack);
        ClickEvent.RunCommand backpackClick = assertInstanceOf(ClickEvent.RunCommand.class, backpackLine.getStyle().getClickEvent());
        assertTrue(backpackClick.command().startsWith("/viewrecipe "));
    }

    @Test
    void collectionRewardLineFormattingCoversTradeDiscountSkillXpAndSingularReward() {
        CollectionDef sand = CollectionRegistry.get("SAND");
        assertNotNull(sand);

        List<Component> tier2 = CollectionManager.buildLevelUpMessages(sand, 1, 2);
        assertEquals("    +250 Mining Experience", tier2.get(4).getString());
        assertEquals("    +4 SkyBlock XP", tier2.get(5).getString());

        List<Component> tier3 = CollectionManager.buildLevelUpMessages(sand, 2, 3);
        Component tradeLine = tier3.get(4);
        assertEquals("    Soul Sand Trade", tradeLine.getString());
        ClickEvent.RunCommand tradeClick = assertInstanceOf(ClickEvent.RunCommand.class, tradeLine.getStyle().getClickEvent());
        assertEquals("/trades", tradeClick.command());
        Component tradeSuffix = findSiblingByText(tradeLine, " Trade");
        assertNotNull(tradeSuffix);
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GRAY), tradeSuffix.getStyle().getColor());

        CollectionDef cactus = CollectionRegistry.get("CACTUS");
        assertNotNull(cactus);
        List<Component> cactusTier6 = CollectionManager.buildLevelUpMessages(cactus, 5, 6);
        Component discountLine = cactusTier6.get(4);
        assertEquals("    Piercing Exp Discount (-25%)", discountLine.getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.BLUE), findSiblingByText(discountLine, "Piercing").getStyle().getColor());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GRAY), findSiblingByText(discountLine, " Exp Discount ").getStyle().getColor());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GREEN), findSiblingByText(discountLine, "(-25%)").getStyle().getColor());

        CollectionDef singleRewardDef = new CollectionDef(
                "TEST_SINGLE",
                CollectionCategory.MINING,
                "Test Single",
                net.minecraft.world.item.Items.STONE,
                null,
                null,
                java.util.Map.of(),
                List.of(),
                List.of(new CollectionTier(1, 50L, 4, List.of(
                        new CollectionReward("Hard Glass Recipe", CollectionReward.RewardType.RECIPE, "HARD_GLASS", null, 0.0)
                )))
        );
        List<Component> singleMsgs = CollectionManager.buildLevelUpMessages(singleRewardDef, 0, 1);
        assertEquals("  REWARD", singleMsgs.get(3).getString());
    }

    @Test
    void combatSkillLevelUpMessagesAndCoinRewardsMatchHypixelSkyblock() {
        List<Component> lvl1 = SkillLevelUpNotifier.buildLevelUpMessages(SkillType.COMBAT, 0, 1);
        assertEquals("\u25AC".repeat(64), lvl1.getFirst().getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.DARK_AQUA), lvl1.getFirst().getStyle().getColor());
        assertEquals("  SKILL LEVEL UP Combat I", lvl1.get(1).getString());
        ClickEvent.RunCommand headerClick = assertInstanceOf(ClickEvent.RunCommand.class, lvl1.get(1).getStyle().getClickEvent());
        assertEquals("/skills", headerClick.command());
        assertEquals("", lvl1.get(2).getString());
        assertEquals("  REWARDS", lvl1.get(3).getString());
        assertTrue(lvl1.get(3).getStyle().isBold());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GREEN), lvl1.get(3).getStyle().getColor());

        List<String> plains = lvl1.stream().map(Component::getString).toList();
        assertTrue(plains.contains("    +Access to Spider's Den"));
        assertTrue(plains.contains("    Warrior I"));
        assertTrue(plains.contains("      Deal 4% more damage to mobs."));
        assertTrue(plains.contains("    +0.5%" + SkyblockIcons.CRIT_CHANCE + " Crit Chance"));
        assertTrue(plains.contains("    +0.1" + SkyblockIcons.MAGIC_FIND + " Magic Find"));
        assertTrue(plains.contains("    +100 Coins"));
        assertTrue(plains.contains("    +5 SkyBlock XP"));

        // Verify white text on "Deal " and blue text on "0.5%"
        Component dealLine = lvl1.stream().filter(c -> c.getString().contains("more damage to mobs.")).findFirst().orElseThrow();
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.WHITE), findSiblingByText(dealLine, "      Deal ").getStyle().getColor());
        Component ccLine = lvl1.stream().filter(c -> c.getString().contains("Crit Chance")).findFirst().orElseThrow();
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.BLUE), findSiblingByText(ccLine, "0.5%").getStyle().getColor());

        List<Component> lvl2 = SkillLevelUpNotifier.buildLevelUpMessages(SkillType.COMBAT, 1, 2);
        List<String> plains2 = lvl2.stream().map(Component::getString).toList();
        assertTrue(plains2.contains("  SKILL LEVEL UP Combat I" + SkyblockIcons.ARROW_RIGHT + "II"));
        assertTrue(plains2.contains("      Deal 4" + SkyblockIcons.ARROW_RIGHT + "8% more damage to mobs."));
        assertTrue(plains2.contains("    +250 Coins"));

        // Multi-level jump 0 -> 3 sums Crit Chance, Magic Find, Coins (100+250+500=850), SkyBlock XP (5*3=15)
        List<Component> multi = SkillLevelUpNotifier.buildLevelUpMessages(SkillType.COMBAT, 0, 3);
        List<String> multiPlains = multi.stream().map(Component::getString).toList();
        assertTrue(multiPlains.contains("    +1.5%" + SkyblockIcons.CRIT_CHANCE + " Crit Chance"));
        assertTrue(multiPlains.contains("    +0.3" + SkyblockIcons.MAGIC_FIND + " Magic Find"));
        assertTrue(multiPlains.contains("    +850 Coins"));
        assertTrue(multiPlains.contains("    +15 SkyBlock XP"));

        // Spot check exact Coin table values from reference/guis/044_combat_skill.md & 055_combat_skill.md
        assertEquals(65_000.0, SkillLevelUpNotifier.getCoinsRewardForLevel(SkillType.COMBAT, 18), 1e-6);
        assertEquals(80_000.0, SkillLevelUpNotifier.getCoinsRewardForLevel(SkillType.COMBAT, 19), 1e-6);
        assertEquals(550_000.0, SkillLevelUpNotifier.getCoinsRewardForLevel(SkillType.COMBAT, 37), 1e-6);
        assertEquals(1_000_000.0, SkillLevelUpNotifier.getCoinsRewardForLevel(SkillType.COMBAT, 45), 1e-6);
        assertEquals(1_000_000.0, SkillLevelUpNotifier.getCoinsRewardForLevel(SkillType.COMBAT, 60), 1e-6);

        // Verify Combat Magic Find brackets (0.1/0.2/0.3/0.4/0.5 per level, total 20.0 at Combat 60)
        assertEquals(0.1, SkillLevelUpNotifier.getCombatMagicFindForLevel(10), 1e-6);
        assertEquals(0.2, SkillLevelUpNotifier.getCombatMagicFindForLevel(20), 1e-6);
        assertEquals(0.3, SkillLevelUpNotifier.getCombatMagicFindForLevel(25), 1e-6);
        assertEquals(0.4, SkillLevelUpNotifier.getCombatMagicFindForLevel(35), 1e-6);
        assertEquals(0.5, SkillLevelUpNotifier.getCombatMagicFindForLevel(45), 1e-6);
        assertEquals(20.0, SkillLevelUpNotifier.sumCombatMagicFind(0, 60), 1e-6);
    }

    @Test
    void allOtherSkillLevelUpMessagesMatchHypixelSkyblock() {
        List<String> mining = plainLines(SkillLevelUpNotifier.buildLevelUpMessages(SkillType.MINING, 36, 37));
        assertTrue(mining.contains("  SKILL LEVEL UP Mining XXXVI" + SkyblockIcons.ARROW_RIGHT + "XXXVII"));
        assertTrue(mining.contains("    Spelunker XXXVII"));
        assertTrue(mining.contains("      Grants +144" + SkyblockIcons.ARROW_RIGHT + "148 " + SkyblockIcons.MINING_FORTUNE + " Mining Fortune, which increases your chance for multiple ore drops."));
        assertTrue(mining.contains("    +2" + SkyblockIcons.DEFENSE + " Defense"));
        assertTrue(mining.contains("    +550,000 Coins"));
        assertTrue(mining.contains("    +20 SkyBlock XP"));

        List<String> farming = plainLines(SkillLevelUpNotifier.buildLevelUpMessages(SkillType.FARMING, 0, 1));
        assertTrue(farming.contains("    Farmhand I"));
        assertTrue(farming.contains("      Grants +4 " + SkyblockIcons.FARMING_FORTUNE + " Farming Fortune, which increases your chance for multiple crops."));
        assertTrue(farming.contains("    +2" + SkyblockIcons.HEALTH + " Health"));

        List<String> foraging = plainLines(SkillLevelUpNotifier.buildLevelUpMessages(SkillType.FORAGING, 26, 27));
        assertTrue(foraging.contains("    Logger XXVII"));
        assertTrue(foraging.contains("      Grants +104" + SkyblockIcons.ARROW_RIGHT + "108 " + SkyblockIcons.FORAGING_FORTUNE + " Foraging Fortune, which increases your chance for multiple logs."));
        assertTrue(foraging.contains("    +2" + SkyblockIcons.STRENGTH + " Strength"));
        assertTrue(foraging.contains("    +275,000 Coins"));

        List<String> fishing = plainLines(SkillLevelUpNotifier.buildLevelUpMessages(SkillType.FISHING, 24, 25));
        assertTrue(fishing.contains("    Treasure Hunter XXV"));
        assertTrue(fishing.contains("      Grants +2.4" + SkyblockIcons.ARROW_RIGHT + "2.5 " + SkyblockIcons.TREASURE_CHANCE + " Treasure Chance."));
        assertTrue(fishing.contains("    +4" + SkyblockIcons.HEALTH + " Health"));

        List<String> enchanting = plainLines(SkillLevelUpNotifier.buildLevelUpMessages(SkillType.ENCHANTING, 36, 37));
        assertTrue(enchanting.contains("    Conjurer XXXVII"));
        assertTrue(enchanting.contains("      Earn 180" + SkyblockIcons.ARROW_RIGHT + "+185% XP Orbs from all sources."));
        assertTrue(enchanting.contains("    +0.5%" + SkyblockIcons.ABILITY_DAMAGE + " Ability Damage"));
        assertTrue(enchanting.contains("    +2" + SkyblockIcons.INTELLIGENCE + " Intelligence"));

        List<String> alchemy = plainLines(SkillLevelUpNotifier.buildLevelUpMessages(SkillType.ALCHEMY, 26, 27));
        assertTrue(alchemy.contains("    Brewer XXVII"));
        assertTrue(alchemy.contains("      Potions that you brew have a 26" + SkyblockIcons.ARROW_RIGHT + "27% longer duration."));
        assertTrue(alchemy.contains("    +2" + SkyblockIcons.INTELLIGENCE + " Intelligence"));

        List<String> carpentry = plainLines(SkillLevelUpNotifier.buildLevelUpMessages(SkillType.CARPENTRY, 2, 3));
        assertTrue(carpentry.contains("    +1" + SkyblockIcons.HEALTH + " Health"));
        assertTrue(carpentry.contains("    Quick Crafting"));
        assertTrue(carpentry.contains("    Furniture Recipe (COMING SOON)"));
        assertTrue(carpentry.contains("    +500 Coins"));

        List<String> taming = plainLines(SkillLevelUpNotifier.buildLevelUpMessages(SkillType.TAMING, 35, 36));
        assertTrue(taming.contains("    Zoologist XXXVI"));
        assertTrue(taming.contains("      Gain 35" + SkyblockIcons.ARROW_RIGHT + "36% extra pet exp."));
        assertTrue(taming.contains("    +Gain 7" + SkyblockIcons.ARROW_RIGHT + "7.2% Exp Share rate."));
        assertTrue(taming.contains("    +1" + SkyblockIcons.PET_GROWTH + " Pet Growth"));

        List<String> hunting = plainLines(SkillLevelUpNotifier.buildLevelUpMessages(SkillType.HUNTING, 24, 25));
        assertTrue(hunting.contains("    Charming XXV"));
        assertTrue(hunting.contains("      Grants +0.96" + SkyblockIcons.ARROW_RIGHT + "1 " + SkyblockIcons.HEART_EXCLAMATION + " Charm Chance."));
        assertTrue(hunting.contains("    +1" + SkyblockIcons.HUNTING_FORTUNE + " Hunting Fortune"));

        List<String> runecrafting = plainLines(SkillLevelUpNotifier.buildLevelUpMessages(SkillType.RUNECRAFTING, 4, 5));
        assertTrue(runecrafting.contains("  REWARD"));
        assertTrue(runecrafting.contains("    Access to Level 5 Runes"));

        List<String> social5 = plainLines(SkillLevelUpNotifier.buildLevelUpMessages(SkillType.SOCIAL, 4, 5));
        assertTrue(social5.contains("  REWARDS"));
        assertTrue(social5.contains("    Ability to purchase Island NPCs from Amelia"));
        assertTrue(social5.contains("    +1,000 Coins"));

        List<String> social11 = plainLines(SkillLevelUpNotifier.buildLevelUpMessages(SkillType.SOCIAL, 10, 11));
        assertTrue(social11.contains("  REWARD"));
        assertTrue(social11.contains("    +10,000 Coins"));

        List<String> dungeoneering = plainLines(SkillLevelUpNotifier.buildLevelUpMessages(SkillType.DUNGEONEERING, 0, 1));
        assertTrue(dungeoneering.contains("  REWARDS"));
        assertTrue(dungeoneering.contains("    +2" + SkyblockIcons.HEALTH + " Health"));
        assertTrue(dungeoneering.contains("    Increases the base stats of your dungeon items and healing in dungeons by 10"
                + SkyblockIcons.ARROW_RIGHT + "15% while in The Catacombs."));
        assertTrue(dungeoneering.contains("    +20 SkyBlock XP"));
    }

    private static List<String> plainLines(List<Component> components) {
        return components.stream().map(Component::getString).toList();
    }

    private static Component findSiblingByText(Component parent, String text) {
        for (Component sibling : parent.getSiblings()) {
            if (text.equals(sibling.getString())) {
                return sibling;
            }
        }
        return null;
    }
}
