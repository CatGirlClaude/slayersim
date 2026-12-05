package catgirlclaude.slayersim.collection;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.NpcPriceRegistry;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.ui.menu.CollectionsGui;
import catgirlclaude.slayersim.ui.menu.SkyblockMenuGui;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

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
    void tierSlotsAreUniqueCenteredAndWithinInteriorRows() {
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
}
