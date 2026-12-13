package catgirlclaude.slayersim.world;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IslandProtectionTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void islandTagsDisableRandomTicksFarmlandDecayAndProtectedEditingByDefault() {
        for (IslandId island : IslandId.values()) {
            assertFalse(island.hasTag(IslandTag.ALLOW_RANDOM_TICKS),
                    "Random ticks should be disabled by default on " + island);
            assertFalse(island.hasTag(IslandTag.ALLOW_FARMLAND_DECAY),
                    "Farmland decay should be disabled by default on " + island);
            assertFalse(IslandProtectionManager.allowsRandomTicks(island));
            assertFalse(IslandProtectionManager.allowsFarmlandDecay(island));
        }

        assertTrue(IslandId.PRIVATE_ISLAND.hasTag(IslandTag.ALLOW_BLOCK_EDITING));
        assertTrue(IslandProtectionManager.allowsBlockEditing(IslandId.PRIVATE_ISLAND));

        assertFalse(IslandProtectionManager.allowsBlockEditing(IslandId.HUB));
        assertFalse(IslandProtectionManager.allowsBlockEditing(IslandId.THE_END));
        assertFalse(IslandProtectionManager.allowsBlockEditing(IslandId.CRIMSON_ISLE));

        assertTrue(IslandId.HUB.hasTag(IslandTag.OPTIMISTIC_BLOCK_BREAKING));
        assertTrue(IslandProtectionManager.usesOptimisticBlockBreaking(IslandId.HUB));
        assertFalse(IslandProtectionManager.shouldFreezeBlockBreakSpeed(IslandId.HUB));

        assertFalse(IslandProtectionManager.usesOptimisticBlockBreaking(IslandId.THE_END));
        assertTrue(IslandProtectionManager.shouldFreezeBlockBreakSpeed(IslandId.THE_END));
        assertFalse(IslandProtectionManager.usesOptimisticBlockBreaking(IslandId.CRIMSON_ISLE));
        assertTrue(IslandProtectionManager.shouldFreezeBlockBreakSpeed(IslandId.CRIMSON_ISLE));

        assertFalse(IslandProtectionManager.usesOptimisticBlockBreaking(IslandId.PRIVATE_ISLAND));
        assertFalse(IslandProtectionManager.shouldFreezeBlockBreakSpeed(IslandId.PRIVATE_ISLAND));

        // Non-SkyBlock / null dimensions are left untouched
        assertTrue(IslandProtectionManager.allowsRandomTicks(null));
        assertTrue(IslandProtectionManager.allowsFarmlandDecay(null));
        assertTrue(IslandProtectionManager.allowsBlockEditing(null));
        assertFalse(IslandProtectionManager.usesOptimisticBlockBreaking((IslandId) null));
        assertFalse(IslandProtectionManager.shouldFreezeBlockBreakSpeed((IslandId) null));
    }

    @Test
    void protectedIslandBlocksContainersGatesDoorsButtonsLeversAndMutations() {
        assertFalse(IslandProtectionManager.isAllowedProtectedBlockInteraction(Blocks.CHEST));
        assertFalse(IslandProtectionManager.isAllowedProtectedBlockInteraction(Blocks.ENDER_CHEST));
        assertFalse(IslandProtectionManager.isAllowedProtectedBlockInteraction(Blocks.BARREL));
        assertFalse(IslandProtectionManager.isAllowedProtectedBlockInteraction(Blocks.CRAFTING_TABLE));
        assertFalse(IslandProtectionManager.isAllowedProtectedBlockInteraction(Blocks.ANVIL));
        assertFalse(IslandProtectionManager.isAllowedProtectedBlockInteraction(Blocks.ENCHANTING_TABLE));
        assertFalse(IslandProtectionManager.isAllowedProtectedBlockInteraction(Blocks.OAK_DOOR));
        assertFalse(IslandProtectionManager.isAllowedProtectedBlockInteraction(Blocks.OAK_FENCE_GATE));
        assertFalse(IslandProtectionManager.isAllowedProtectedBlockInteraction(Blocks.STONE_BUTTON));
        assertFalse(IslandProtectionManager.isAllowedProtectedBlockInteraction(Blocks.LEVER));

        assertFalse(IslandProtectionManager.isAllowedProtectedBlockInteraction(Blocks.OAK_SIGN));
        assertFalse(IslandProtectionManager.isAllowedProtectedBlockInteraction(Blocks.BED.red()));
        assertFalse(IslandProtectionManager.isAllowedProtectedBlockInteraction(Blocks.FLOWER_POT));
        assertFalse(IslandProtectionManager.isAllowedProtectedBlockInteraction(Blocks.CANDLE));
        assertFalse(IslandProtectionManager.isAllowedProtectedBlockInteraction(Blocks.CAKE));
        assertFalse(IslandProtectionManager.isAllowedProtectedBlockInteraction(Blocks.FARMLAND));
        assertFalse(IslandProtectionManager.isAllowedProtectedBlockInteraction(Blocks.SHORT_GRASS));
        assertFalse(IslandProtectionManager.isAllowedProtectedBlockInteraction(Blocks.WHEAT));
        assertFalse(IslandProtectionManager.isAllowedProtectedBlockInteraction(Blocks.TNT));
    }

    @Test
    void worldModifyingItemsAreBlockedWhileWeaponsAndConsumablesPass() {
        assertTrue(IslandProtectionManager.isWorldModifyingUseOnItem(Items.STONE));
        assertTrue(IslandProtectionManager.isWorldModifyingUseOnItem(Items.WHEAT_SEEDS));
        assertTrue(IslandProtectionManager.isWorldModifyingUseOnItem(Items.NETHER_WART));
        assertTrue(IslandProtectionManager.isWorldModifyingUseOnItem(Items.CARROT));
        assertTrue(IslandProtectionManager.isWorldModifyingUseOnItem(Items.DIAMOND_HOE));
        assertTrue(IslandProtectionManager.isWorldModifyingUseOnItem(Items.DIAMOND_SHOVEL));
        assertTrue(IslandProtectionManager.isWorldModifyingUseOnItem(Items.DIAMOND_AXE));
        assertTrue(IslandProtectionManager.isWorldModifyingUseOnItem(Items.WATER_BUCKET));
        assertTrue(IslandProtectionManager.isWorldModifyingUseOnItem(Items.LAVA_BUCKET));
        assertTrue(IslandProtectionManager.isWorldModifyingUseOnItem(Items.PLAYER_HEAD));

        assertTrue(IslandProtectionManager.isWorldModifyingUseItem(Items.WATER_BUCKET));
        assertTrue(IslandProtectionManager.isWorldModifyingUseItem(Items.LAVA_BUCKET));
        assertTrue(IslandProtectionManager.isWorldModifyingUseItem(Items.LILY_PAD));

        assertFalse(IslandProtectionManager.isWorldModifyingUseOnItem(Items.DIAMOND_SWORD));
        assertFalse(IslandProtectionManager.isWorldModifyingUseOnItem(Items.BOW));
        assertFalse(IslandProtectionManager.isWorldModifyingUseOnItem(Items.GOLDEN_APPLE));
        assertFalse(IslandProtectionManager.isWorldModifyingUseOnItem(Items.BLAZE_ROD));

        assertFalse(IslandProtectionManager.isWorldModifyingUseItem(Items.DIAMOND_SWORD));
        assertFalse(IslandProtectionManager.isWorldModifyingUseItem(Items.BOW));
        assertFalse(IslandProtectionManager.isWorldModifyingUseItem(Items.GOLDEN_APPLE));
        assertFalse(IslandProtectionManager.isWorldModifyingUseItem(Items.BLAZE_ROD));
    }
}
