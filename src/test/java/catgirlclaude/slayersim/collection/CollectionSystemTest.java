package catgirlclaude.slayersim.collection;

import catgirlclaude.slayersim.crafting.RecipeRegistry;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.NpcPriceRegistry;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.CollectionsGui;
import catgirlclaude.slayersim.ui.menu.SkyblockMenuGui;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CollectionSystemTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ItemRegistry.registerDefaults();
        CollectionRegistry.loadDefaults();
        RecipeRegistry.loadDefaults();
    }

    @Test
    void loadsAll90RegularAnd8BossCollections() {
        assertEquals(90, CollectionRegistry.allRegular().size(), "Expected 90 regular collections");
        assertEquals(8, CollectionRegistry.allBoss().size(), "Expected 8 boss collections");
        assertEquals(98, CollectionRegistry.all().size(), "Expected 98 total collections");

        assertEquals(20, CollectionRegistry.getByCategory(CollectionCategory.FARMING).size());
        assertEquals(25, CollectionRegistry.getByCategory(CollectionCategory.MINING).size());
        assertEquals(11, CollectionRegistry.getByCategory(CollectionCategory.COMBAT).size());
        assertEquals(15, CollectionRegistry.getByCategory(CollectionCategory.FORAGING).size());
        assertEquals(12, CollectionRegistry.getByCategory(CollectionCategory.FISHING).size());
        assertEquals(7, CollectionRegistry.getByCategory(CollectionCategory.RIFT).size());
        assertEquals(8, CollectionRegistry.getByCategory(CollectionCategory.BOSS).size());
    }

    @Test
    void registersSeedsFamilyAndCollectionMapping() {
        SkyblockItem seeds = ItemRegistry.get("SEEDS");
        SkyblockItem enchSeeds = ItemRegistry.get("ENCHANTED_SEEDS");
        SkyblockItem boxSeeds = ItemRegistry.get("BOX_OF_SEEDS");
        assertNotNull(seeds, "SEEDS should be registered");
        assertNotNull(enchSeeds, "ENCHANTED_SEEDS should be registered");
        assertNotNull(boxSeeds, "BOX_OF_SEEDS should be registered");
        assertEquals(Items.WHEAT_SEEDS, seeds.getVanillaItem());
        assertEquals("Seeds", seeds.getDisplayName());
        assertEquals("Enchanted Seeds", enchSeeds.getDisplayName());
        assertEquals("Box of Seeds", boxSeeds.getDisplayName());

        CollectionRegistry.ItemCollectionContribution contrib = CollectionRegistry.findByItemId("SEEDS");
        assertNotNull(contrib, "SEEDS should contribute to SEEDS collection");
        assertEquals("SEEDS", contrib.collection().id());
        assertEquals(1L, contrib.weight());

        CollectionDef seedsCol = CollectionRegistry.get("SEEDS");
        assertNotNull(seedsCol);
        assertEquals(CollectionCategory.FARMING, seedsCol.category());
        assertTrue(seedsCol.getMaxTier() >= 6);
        assertTrue(NpcPriceRegistry.getPrice("ENCHANTED_SEEDS") > 0.0);
    }

    @Test
    void computesTiersAndSkyblockXpCorrectly() {
        CollectionDef wheat = CollectionRegistry.get("WHEAT");
        assertNotNull(wheat);
        assertEquals(0, wheat.getTierForAmount(0));
        assertEquals(1, wheat.getTierForAmount(wheat.getTier(1).amountRequired()));
        assertEquals(wheat.getMaxTier(), wheat.getTierForAmount(wheat.getMaxAmountRequired()));

        int expectedXpPerRegularTier = wheat.getTier(1).skyblockXp();
        assertEquals(4, expectedXpPerRegularTier);
        assertEquals(wheat.getMaxTier() * 4, wheat.getUnlockedSkyblockXp(wheat.getMaxAmountRequired()));

        SkyblockProfile profile = SkyblockProfile.createDefault();
        assertEquals(0, SkyblockMenuGui.computeSkyblockXp(profile));
        profile.setCollectionAmount("WHEAT", wheat.getTier(1).amountRequired());
        assertEquals(4, SkyblockMenuGui.computeSkyblockXp(profile));
    }

    @Test
    void tierSlotsMatchHypixelCollectionUiLayout() {
        assertArrayEquals(new int[]{22}, CollectionsGui.computeTierSlots(1));
        assertArrayEquals(new int[]{21, 23}, CollectionsGui.computeTierSlots(2));
        assertArrayEquals(new int[]{20, 22, 24}, CollectionsGui.computeTierSlots(3));
        assertArrayEquals(new int[]{19, 21, 23, 25}, CollectionsGui.computeTierSlots(4));
        assertArrayEquals(new int[]{20, 21, 22, 23, 24}, CollectionsGui.computeTierSlots(5));
        assertArrayEquals(new int[]{19, 20, 21, 23, 24, 25}, CollectionsGui.computeTierSlots(6));
        assertArrayEquals(new int[]{19, 20, 21, 22, 23, 24, 25}, CollectionsGui.computeTierSlots(7));
        assertArrayEquals(new int[]{18, 19, 20, 21, 23, 24, 25, 26}, CollectionsGui.computeTierSlots(8));
        assertArrayEquals(new int[]{18, 19, 20, 21, 22, 23, 24, 25, 26}, CollectionsGui.computeTierSlots(9));
        // 10+ tiers (e.g. Obsidian 10, Leather 11, Nether Wart 12) fill rows 2-3 sequentially
        assertArrayEquals(new int[]{18, 19, 20, 21, 22, 23, 24, 25, 26, 27}, CollectionsGui.computeTierSlots(10));
        assertArrayEquals(new int[]{18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28}, CollectionsGui.computeTierSlots(11));
        assertArrayEquals(new int[]{18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29}, CollectionsGui.computeTierSlots(12));

        for (int n = 1; n <= 16; n++) {
            int[] slots = CollectionsGui.computeTierSlots(n);
            assertEquals(n, slots.length);
            Set<Integer> seen = new HashSet<>();
            for (int slot : slots) {
                assertTrue(slot >= 18 && slot <= 35, "Tier slot " + slot + " must be in rows 2-3 for n=" + n);
                assertTrue(seen.add(slot), "Duplicate tier slot " + slot + " for n=" + n);
            }
            assertFalse(seen.isEmpty());
        }
    }

    @Test
    void lockedCollectionsAndLockedTiersCannotBePreviewed() {
        CollectionDef cactus = CollectionRegistry.get("CACTUS");
        CollectionDef bonzo = CollectionRegistry.get("BOSS_BONZO");
        assertNotNull(cactus);
        assertNotNull(bonzo);

        SkyblockProfile profile = SkyblockProfile.createDefault();
        assertFalse(CollectionsGui.isCollectionUnlocked(profile, cactus));
        assertTrue(CollectionsGui.isCollectionUnlocked(profile, bonzo));

        CollectionsGui.CollectionEntryPreview lockedCard = CollectionsGui.buildCollectionEntryPreview(profile, cactus);
        assertFalse(lockedCard.unlocked());
        assertEquals(Items.DYE.gray(), lockedCard.iconItem());
        assertEquals("Cactus", lockedCard.title());
        assertEquals(ChatFormatting.RED, lockedCard.titleColor());
        List<String> lockedLines = plainLines(lockedCard.lore());
        assertTrue(lockedLines.contains("You haven't found this item yet!"));
        assertFalse(lockedLines.stream().anyMatch(l -> l.contains("Click to preview") || l.contains("Click to view")));

        profile.setCollectionAmount("CACTUS", 50L);
        assertTrue(CollectionsGui.isCollectionUnlocked(profile, cactus));
        CollectionsGui.CollectionEntryPreview inProgressCard = CollectionsGui.buildCollectionEntryPreview(profile, cactus);
        assertTrue(inProgressCard.unlocked());
        assertEquals(ChatFormatting.YELLOW, inProgressCard.titleColor());
        assertTrue(plainLines(inProgressCard.lore()).contains("Click to view!"));

        profile.setCollectionAmount("CACTUS", cactus.getMaxAmountRequired());
        CollectionsGui.CollectionEntryPreview maxedCard = CollectionsGui.buildCollectionEntryPreview(profile, cactus);
        assertEquals("Cactus IX", maxedCard.title());
        assertEquals(ChatFormatting.GREEN, maxedCard.titleColor());

        CollectionTier tier1 = cactus.getTier(1);
        CollectionTier tier6 = cactus.getTier(6);
        assertFalse(CollectionsGui.isTierUnlocked(50L, tier1));
        assertTrue(CollectionsGui.isTierUnlocked(100L, tier1));

        List<String> lockedTierLore = CollectionsGui.buildTierLore(cactus, tier1, 50L, false)
                .stream().map(Component::getString).toList();
        assertFalse(lockedTierLore.contains("Click to view rewards!"));

        List<String> unlockedTierLore = CollectionsGui.buildTierLore(cactus, tier1, 26_877_194L, true)
                .stream().map(Component::getString).toList();
        assertTrue(unlockedTierLore.contains("Progress: 100%"));
        assertTrue(unlockedTierLore.stream().anyMatch(l -> l.endsWith("26,877,194/100")));
        assertTrue(unlockedTierLore.contains("Click to view rewards!"));

        // Tier 6 only grants an Exp Discount + SkyBlock XP (no viewable recipe/trade/item)
        List<String> discountTierLore = CollectionsGui.buildTierLore(cactus, tier6, 26_877_194L, false)
                .stream().map(Component::getString).toList();
        assertFalse(discountTierLore.contains("Click to view rewards!"));
    }

    @Test
    void noDuplicateSkyblockXpAndExactRewardColorsAcrossAllCollections() {
        for (CollectionDef def : CollectionRegistry.allRegular()) {
            for (CollectionTier tier : def.tiers()) {
                List<Component> lore = CollectionsGui.buildTierLore(def, tier, tier.amountRequired(), true);
                long sbXpCount = lore.stream().filter(c -> c.getString().contains("SkyBlock XP")).count();
                assertEquals(1L, sbXpCount,
                        "Expected exactly 1 SkyBlock XP line in " + def.id() + " T" + tier.tier());
            }
            SkyblockProfile p = SkyblockProfile.createDefault();
            p.setCollectionAmount(def.id(), 1L);
            CollectionsGui.CollectionEntryPreview entry = CollectionsGui.buildCollectionEntryPreview(p, def);
            long entrySbXpCount = plainLines(entry.lore()).stream().filter(l -> l.contains("SkyBlock XP")).count();
            assertTrue(entrySbXpCount <= 1L,
                    "Expected at most 1 SkyBlock XP line in entry card for " + def.id());
        }

        // Cactus rewards & colors
        CollectionDef cactus = CollectionRegistry.get("CACTUS");
        assertNotNull(cactus);
        Component cactusT1Minion = CollectionManager.formatRewardLoreLine(cactus.getTier(1).rewards().getFirst());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.BLUE), findSiblingColor(cactusT1Minion, "Cactus Minion"));
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GRAY), findSiblingColor(cactusT1Minion, " Recipes"));

        Component cactusT2Helm = CollectionManager.formatRewardLoreLine(cactus.getTier(2).rewards().getFirst());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.WHITE), findSiblingColor(cactusT2Helm, "Cactus Helmet"));

        Component cactusT3Pot = CollectionManager.formatRewardLoreLine(cactus.getTier(3).rewards().getFirst());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GREEN), findSiblingColor(cactusT3Pot, "Resistance Potion"));

        Component cactusT4Ench = CollectionManager.formatRewardLoreLine(cactus.getTier(4).rewards().getFirst());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GREEN), findSiblingColor(cactusT4Ench, "Enchanted Cactus Green"));

        Component cactusT8Ench = CollectionManager.formatRewardLoreLine(cactus.getTier(8).rewards().getFirst());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.BLUE), findSiblingColor(cactusT8Ench, "Enchanted Cactus"));

        Component cactusT9Xp = CollectionManager.formatRewardLoreLine(cactus.getTier(9).rewards().getFirst());
        assertEquals("  +50,000 Farming Experience", cactusT9Xp.getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.DARK_GRAY), findSiblingColor(cactusT9Xp, "  +"));
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.DARK_AQUA), findSiblingColor(cactusT9Xp, "50,000 "));

        // Obsidian V Mining Fortune & Obsidian VI Stun Potion
        CollectionDef obsidian = CollectionRegistry.get("OBSIDIAN");
        assertNotNull(obsidian);
        assertEquals(10, obsidian.getMaxTier());
        Component obs5 = CollectionManager.formatRewardLoreLine(obsidian.getTier(5).rewards().getFirst());
        assertEquals("  +1" + SkyblockIcons.MINING_FORTUNE + " Mining Fortune", obs5.getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GOLD), obs5.getStyle().getColor());
        Component obs6 = CollectionManager.formatRewardLoreLine(obsidian.getTier(6).rewards().getFirst());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.DARK_GRAY), findSiblingColor(obs6, "Stun Potion"));

        // Redstone II Accessory Bag Slots & Nether Wart II Potion Bag
        CollectionDef redstone = CollectionRegistry.get("REDSTONE");
        Component red2Slot = CollectionManager.formatRewardLoreLine(redstone.getTier(2).rewards().get(1));
        assertEquals("  +6 Accessory Bag Slots", red2Slot.getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GREEN), findSiblingColor(red2Slot, "Accessory Bag"));
        CollectionDef wart = CollectionRegistry.get("NETHER_STALK");
        Component wart2Bag = CollectionManager.formatRewardLoreLine(wart.getTier(2).rewards().getFirst());
        assertEquals("  Potion Bag", wart2Bag.getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GREEN), wart2Bag.getStyle().getColor());

        // Leather III Horse Pet Recipe & Small Backpack
        CollectionDef leather = CollectionRegistry.get("LEATHER");
        Component horse = CollectionManager.formatRewardLoreLine(leather.getTier(3).rewards().getFirst());
        assertEquals("  [Lvl 1] Horse Recipe", horse.getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.WHITE), findSiblingColor(horse, "Horse"));
        Component smallBp = CollectionManager.formatRewardLoreLine(leather.getTier(3).rewards().get(1));
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GREEN), findSiblingColor(smallBp, "Small Backpack"));

        // Gemstone X Perfect Ruby Dwarven Forge Recipe
        CollectionDef gemstone = CollectionRegistry.get("GEMSTONE_COLLECTION");
        Component perfRuby = CollectionManager.formatRewardLoreLine(gemstone.getTier(10).rewards().get(1));
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GOLD),
                findSiblingColor(perfRuby, SkyblockIcons.HEALTH + " Perfect Ruby Gemstone"));
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GRAY),
                findSiblingColor(perfRuby, " Dwarven Forge Recipe"));

        // Boss Collections structure & colors
        assertEquals(6, CollectionRegistry.get("BOSS_BONZO").getMaxTier());
        assertEquals(6, CollectionRegistry.get("BOSS_SCARF").getMaxTier());
        assertEquals(6, CollectionRegistry.get("BOSS_THE_PROFESSOR").getMaxTier());
        assertEquals(6, CollectionRegistry.get("BOSS_THORN").getMaxTier());
        assertEquals(7, CollectionRegistry.get("BOSS_LIVID").getMaxTier());
        assertEquals(7, CollectionRegistry.get("BOSS_SADAN").getMaxTier());
        assertEquals(7, CollectionRegistry.get("BOSS_NECRON").getMaxTier());
        assertEquals(5, CollectionRegistry.get("BOSS_KUUDRA").getMaxTier());

        for (CollectionDef boss : CollectionRegistry.allBoss()) {
            for (CollectionTier tier : boss.tiers()) {
                for (CollectionReward reward : tier.rewards()) {
                    assertFalse(reward.label().startsWith(" "), "Malformed boss reward label: " + reward.label());
                    assertFalse(reward.label().startsWith("+1 "), "Broken boss essence label: " + reward.label());
                }
            }
        }

        CollectionDef bonzo = CollectionRegistry.get("BOSS_BONZO");
        Component bonzo6Head = CollectionManager.formatRewardLoreLine(bonzo.getTier(6).rewards().get(0));
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.RED), findSiblingColor(bonzo6Head, "Diamond Bonzo Head"));
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GRAY), findSiblingColor(bonzo6Head, " Recipe"));
        Component bonzo6Essence = CollectionManager.formatRewardLoreLine(bonzo.getTier(6).rewards().get(1));
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.LIGHT_PURPLE), findSiblingColor(bonzo6Essence, "Diamond Essence"));
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.DARK_GRAY), findSiblingColor(bonzo6Essence, " x1000"));

        CollectionDef kuudra = CollectionRegistry.get("BOSS_KUUDRA");
        Component kuudra2Chunk = CollectionManager.formatRewardLoreLine(kuudra.getTier(2).rewards().get(0));
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GREEN), findSiblingColor(kuudra2Chunk, "Kuudra Chunk"));
        Component kuudra2Teeth = CollectionManager.formatRewardLoreLine(kuudra.getTier(2).rewards().get(2));
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.DARK_PURPLE), findSiblingColor(kuudra2Teeth, "Kuudra Teeth"));
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.DARK_GRAY), findSiblingColor(kuudra2Teeth, " x2"));
    }

    private static List<String> plainLines(List<Component> lore) {
        return lore.stream().map(Component::getString).toList();
    }

    private static TextColor findSiblingColor(Component parent, String text) {
        for (Component sibling : parent.getSiblings()) {
            if (text.equals(sibling.getString())) {
                return sibling.getStyle().getColor();
            }
        }
        return null;
    }
}
