package catgirlclaude.slayersim.crafting;

import catgirlclaude.slayersim.collection.CollectionRegistry;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CraftingAndCarpentryTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ItemRegistry.registerDefaults();
        CollectionRegistry.loadDefaults();
        RecipeRegistry.loadDefaults();
    }

    @Test
    void loadsSeedsRecipesAndMatchesFlexible5x32OrShapeless() {
        assertTrue(RecipeRegistry.all().size() >= 800, "Expected 800+ bundled recipes");
        SkyblockRecipe enchSeedsRecipe = RecipeRegistry.getPrimaryByOutputItem("ENCHANTED_SEEDS");
        assertNotNull(enchSeedsRecipe, "ENCHANTED_SEEDS recipe should exist");
        assertEquals(160, enchSeedsRecipe.totalIngredients().getOrDefault("SEEDS", 0));

        SkyblockRecipe boxSeedsRecipe = RecipeRegistry.getPrimaryByOutputItem("BOX_OF_SEEDS");
        assertNotNull(boxSeedsRecipe, "BOX_OF_SEEDS recipe should exist");
        assertEquals(160, boxSeedsRecipe.totalIngredients().getOrDefault("ENCHANTED_SEEDS", 0));

        SkyblockProfile profile = SkyblockProfile.createDefault();
        profile.setSandboxMode(true);

        SkyblockItem seedsItem = ItemRegistry.get("SEEDS");
        assertNotNull(seedsItem);

        // 5 slots of 32 Seeds in cross pattern (flexible 5x32 enchanted craft)
        String[] crossIds = new String[9];
        int[] crossCounts = new int[9];
        for (int idx : new int[]{1, 3, 4, 5, 7}) {
            crossIds[idx] = "SEEDS";
            crossCounts[idx] = 32;
        }
        RecipeMatcher.MatchResult matchCross = RecipeMatcher.matchGridIds(crossIds, crossCounts, profile);
        assertNotNull(matchCross);
        assertEquals("ENCHANTED_SEEDS", matchCross.recipe().outputItemId());
        assertEquals(1, matchCross.maxCraftsFromGrid());

        // 5 slots of 64 Seeds in another arrangement -> 2x maxCraftsFromGrid
        String[] lineIds = new String[9];
        int[] lineCounts = new int[9];
        for (int idx : new int[]{0, 1, 2, 3, 4}) {
            lineIds[idx] = "SEEDS";
            lineCounts[idx] = 64;
        }
        RecipeMatcher.MatchResult matchLine = RecipeMatcher.matchGridIds(lineIds, lineCounts, profile);
        assertNotNull(matchLine);
        assertEquals("ENCHANTED_SEEDS", matchLine.recipe().outputItemId());
        assertEquals(2, matchLine.maxCraftsFromGrid());
    }

    @Test
    void enforcesCollectionRequirementsOutsideSandbox() {
        SkyblockRecipe boxSeeds = RecipeRegistry.getPrimaryByOutputItem("BOX_OF_SEEDS");
        assertNotNull(boxSeeds);

        SkyblockProfile profile = SkyblockProfile.createDefault();
        profile.setSandboxMode(false);
        assertFalse(boxSeeds.canCraftWith(profile), "Locked collection recipe should not craft outside sandbox");

        profile.setSandboxMode(true);
        assertTrue(boxSeeds.canCraftWith(profile), "Sandbox mode should unlock recipes");
    }

    @Test
    void supercraftPlansAcrossInventoryAndEnderChest() {
        SkyblockRecipe enchSeeds = RecipeRegistry.getPrimaryByOutputItem("ENCHANTED_SEEDS");
        assertNotNull(enchSeeds);

        SkyblockProfile profile = SkyblockProfile.createDefault();
        profile.setSandboxMode(true);

        // 100 in Inventory + 220 in Ender Chest = 320 total -> 2 crafts possible
        SupercraftEngine.SupercraftPlan plan = SupercraftEngine.planFromCounts(
                enchSeeds,
                profile,
                2,
                Map.of("SEEDS", 100),
                Map.of("SEEDS", 220)
        );
        assertTrue(plan.canExecute());
        assertEquals(2, plan.maxPossibleCrafts());
        assertEquals(1, plan.breakdown().size());
        SupercraftEngine.IngredientStatus st = plan.breakdown().getFirst();
        assertEquals(100, st.usedFromInventory());
        assertEquals(220, st.usedFromEnderChest());
    }

    @Test
    void quickCraftFindsEligibleRecipesAndExcludesEmpty() {
        SkyblockProfile profile = SkyblockProfile.createDefault();
        profile.setSandboxMode(true);

        List<SkyblockRecipe> empty = RecipeMatcher.findQuickCraftable(Map.of(), profile);
        assertTrue(empty.isEmpty());

        List<SkyblockRecipe> withSeeds = RecipeMatcher.findQuickCraftable(Map.of("SEEDS", 160), profile);
        assertTrue(withSeeds.stream().anyMatch(r -> "ENCHANTED_SEEDS".equals(r.outputItemId())));
    }

    @Test
    void carpentryXpRewardsHealthAndQuickCrafting() {
        SkyblockProfile profile = SkyblockProfile.createDefault();
        profile.setSandboxMode(false);
        assertFalse(CarpentryManager.isQuickCraftingUnlocked(profile));

        profile.setSkillXp(SkillType.CARPENTRY, SkillType.CARPENTRY.getXpForLevel(3));
        assertEquals(3, profile.getSkillLevel(SkillType.CARPENTRY));
        assertTrue(CarpentryManager.isQuickCraftingUnlocked(profile));

        profile.setSandboxMode(true);
        assertTrue(CarpentryManager.isQuickCraftingUnlocked(profile));

        // Carpentry awards +1 Health per level and SkyBlock XP
        assertEquals(15.0, CarpentryManager.getHealthBonusForLevel(15), 1e-6);
        assertEquals(50, CarpentryManager.computeTotalSkyblockXp(10)); // 10 levels * 5 XP

        // Vanilla-like recipe grants 0 Carpentry XP; custom collection craft grants > 0
        SkyblockRecipe enchSeeds = RecipeRegistry.getPrimaryByOutputItem("ENCHANTED_SEEDS");
        assertNotNull(enchSeeds);
        assertFalse(enchSeeds.vanillaLike());
        assertTrue(enchSeeds.computeCarpentryXp() > 0.0);

        SkyblockRecipe sticks = RecipeRegistry.getPrimaryByOutputItem("STICK");
        if (sticks != null && sticks.vanillaLike()) {
            assertEquals(0.0, sticks.computeCarpentryXp(), 1e-6);
        }

        // Verify StatPipeline respects Stat.HEALTH aggregation cleanly
        StatBlock computed = StatPipeline.compute(StatBlock.basePlayerStats(), List.of());
        assertEquals(100.0, computed.get(Stat.HEALTH), 1e-6);
        assertNull(RecipeRegistry.get("NON_EXISTENT_RECIPE_XYZ_123"));
    }

    @Test
    void tradeRegistryHasAll23Trades() {
        assertEquals(23, TradeRegistry.all().size());
    }
}
