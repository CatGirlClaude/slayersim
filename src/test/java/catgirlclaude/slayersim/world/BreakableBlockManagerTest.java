package catgirlclaude.slayersim.world;

import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.stats.SkillType;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BreakableBlockManagerTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ItemRegistry.registerDefaults();
    }

    @AfterEach
    void restoreDefaults() {
        BreakableBlockManager.resetDefaults();
    }

    @Test
    void hubWheatIsBreakableAndRegeneratesWhileOtherBlocksStayProtected() {
        BreakableBlockRule rule = BreakableBlockManager.findRule(
                IslandId.HUB, 0.5, 77.0, -2.5, Blocks.WHEAT.defaultBlockState()
        );
        assertNotNull(rule);
        assertEquals("hub_wheat", rule.id());
        assertTrue(rule.isInstantBreak());
        assertEquals(400, rule.respawnTicks());
        assertEquals(SkillType.FARMING, rule.skillType());
        assertEquals(4.0, rule.skillXp(), 1e-6);
        assertEquals(Blocks.AIR.defaultBlockState(), rule.depletedState().get());
        assertEquals(1, rule.drops().size());
        assertEquals("WHEAT", rule.drops().getFirst().skyblockItemId());
        assertNotNull(ItemRegistry.get("WHEAT"));

        // Other blocks on Hub remain unbreakable
        assertNull(BreakableBlockManager.findRule(IslandId.HUB, 0.5, 77.0, -2.5, Blocks.SHORT_GRASS.defaultBlockState()));
        assertNull(BreakableBlockManager.findRule(IslandId.HUB, 0.5, 77.0, -2.5, Blocks.FARMLAND.defaultBlockState()));
        assertNull(BreakableBlockManager.findRule(IslandId.HUB, 0.5, 77.0, -2.5, Blocks.STONE.defaultBlockState()));

        // Wheat on other protected islands is not covered by the Hub rule
        assertNull(BreakableBlockManager.findRule(IslandId.THE_END, -502.5, 101.0, -275.5, Blocks.WHEAT.defaultBlockState()));
        assertNull(BreakableBlockManager.findRule(IslandId.CRIMSON_ISLE, -360.5, 80.0, -430.5, Blocks.WHEAT.defaultBlockState()));
    }

    @Test
    void subAreaScopedTimedBreakRuleMatchesAreaAndComputesProgressCorrectly() {
        BreakableBlockManager.register(new BreakableBlockRule(
                "hub_village_oak",
                IslandId.HUB,
                "village",
                state -> state.is(Blocks.OAK_LOG),
                40,
                Blocks.AIR::defaultBlockState,
                100,
                List.of(),
                SkillType.FORAGING,
                6.0
        ));

        // Inside Hub Village bounds
        BreakableBlockRule inside = BreakableBlockManager.findRule(
                IslandId.HUB, 0.5, 77.0, -2.5, Blocks.OAK_LOG.defaultBlockState()
        );
        assertNotNull(inside);
        assertFalse(inside.isInstantBreak());

        // Outside Hub Village bounds
        assertNull(BreakableBlockManager.findRule(
                IslandId.HUB, 200.5, 77.0, 200.5, Blocks.OAK_LOG.defaultBlockState()
        ));

        // Break time scaling and stage computation
        assertEquals(0, BreakableBlockRule.computeEffectiveBreakTicks(0, 8.0f));
        assertEquals(40, BreakableBlockRule.computeEffectiveBreakTicks(40, 1.0f));
        assertEquals(5, BreakableBlockRule.computeEffectiveBreakTicks(40, 8.0f));
        assertEquals(1, BreakableBlockRule.computeEffectiveBreakTicks(4, 10.0f));

        assertEquals(-1, BreakableBlockRule.computeBreakStage(0, 40));
        assertEquals(0, BreakableBlockRule.computeBreakStage(1, 40));
        assertEquals(5, BreakableBlockRule.computeBreakStage(20, 40));
        assertEquals(9, BreakableBlockRule.computeBreakStage(39, 40));
    }

    @Test
    void formatsSkillXpActionBarNoticeCleanly() {
        String notice = BreakableBlockManager.formatSkillXpNotice(SkillType.FARMING, 4.0, 4.0).getString();
        assertEquals("+4.0 Farming (4/50)", notice);

        double maxFarmingXp = SkillType.FARMING.getXpForLevel(SkillType.FARMING.getMaxLevel());
        String maxedAtCap = BreakableBlockManager.formatSkillXpNotice(
                SkillType.FARMING,
                4.0,
                maxFarmingXp
        ).getString();
        assertEquals("+4.0 Farming (0/0)", maxedAtCap);

        String maxedWithSmallOverflow = BreakableBlockManager.formatSkillXpNotice(
                SkillType.FARMING,
                4.0,
                maxFarmingXp + 4.0
        ).getString();
        assertEquals("+4.0 Farming (4/0)", maxedWithSmallOverflow);

        String maxedWithLargeOverflow = BreakableBlockManager.formatSkillXpNotice(
                SkillType.FARMING,
                4.0,
                maxFarmingXp + 123_456.0
        ).getString();
        assertEquals("+4.0 Farming (123,456/0)", maxedWithLargeOverflow);
    }

    @Test
    void validatesOptimisticTimedBreaksAgainstVanillaAndRuleDurations() {
        assertFalse(BreakableBlockManager.isOptimisticTimedBreakValid(-1, 1.0f, 1));
        assertFalse(BreakableBlockManager.isOptimisticTimedBreakValid(0, 0.2f, 10));
        assertTrue(BreakableBlockManager.isOptimisticTimedBreakValid(3, 0.2f, 10));
        assertTrue(BreakableBlockManager.isOptimisticTimedBreakValid(9, 0.01f, 10));
        assertFalse(BreakableBlockManager.isOptimisticTimedBreakValid(8, 0.01f, 10));
    }
}
