package catgirlclaude.slayersim.world;

import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.stats.SkillType;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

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
    void hubCropsAreBreakableAndRegenerateAfterOneMinuteWhileOtherBlocksStayProtected() {
        BreakableBlockRule wheatRule = BreakableBlockManager.findRule(
                IslandId.HUB, 0.5, 77.0, -2.5, Blocks.WHEAT.defaultBlockState()
        );
        assertNotNull(wheatRule);
        assertEquals("hub_wheat", wheatRule.id());
        assertTrue(wheatRule.isInstantBreak());
        assertEquals(1200, wheatRule.respawnTicks());
        assertEquals(SkillType.FARMING, wheatRule.skillType());
        assertEquals(4.0, wheatRule.skillXp(), 1e-6);
        assertEquals(Blocks.AIR.defaultBlockState(), wheatRule.depletedState().get());
        assertEquals(2, wheatRule.drops().size());
        BreakableBlockRule.BlockDrop wheatDrop = wheatRule.drops().get(0);
        assertEquals("WHEAT", wheatDrop.skyblockItemId());
        assertEquals(1, wheatDrop.minCount());
        assertEquals(1, wheatDrop.maxCount());
        assertEquals(1.0, wheatDrop.chance(), 1e-6);
        assertNotNull(ItemRegistry.get("WHEAT"));

        BreakableBlockRule.BlockDrop seedsDrop = wheatRule.drops().get(1);
        assertEquals("SEEDS", seedsDrop.skyblockItemId());
        assertEquals(1, seedsDrop.minCount());
        assertEquals(2, seedsDrop.maxCount());
        assertEquals(1.0, seedsDrop.chance(), 1e-6);
        assertNotNull(ItemRegistry.get("SEEDS"));

        BreakableBlockRule carrotRule = BreakableBlockManager.findRule(
                IslandId.HUB, 80.5, 72.0, -50.5, Blocks.CARROTS.defaultBlockState()
        );
        assertNotNull(carrotRule);
        assertEquals("hub_carrots", carrotRule.id());
        assertTrue(carrotRule.isInstantBreak());
        assertEquals(1200, carrotRule.respawnTicks());
        assertEquals(Blocks.AIR.defaultBlockState(), carrotRule.depletedState().get());
        assertEquals(SkillType.FARMING, carrotRule.skillType());
        assertEquals(4.0, carrotRule.skillXp(), 1e-6);
        assertEquals(1, carrotRule.drops().size());
        assertEquals("CARROT_ITEM", carrotRule.drops().getFirst().skyblockItemId());
        assertEquals(3, carrotRule.drops().getFirst().minCount());
        assertEquals(3, carrotRule.drops().getFirst().maxCount());
        assertNotNull(ItemRegistry.get("CARROT_ITEM"));

        BreakableBlockRule wartRule = BreakableBlockManager.findRule(
                IslandId.HUB, 40.5, 72.0, 20.5, Blocks.NETHER_WART.defaultBlockState()
        );
        assertNotNull(wartRule);
        assertEquals("hub_nether_wart", wartRule.id());
        assertTrue(wartRule.isInstantBreak());
        assertEquals(1200, wartRule.respawnTicks());
        assertEquals(Blocks.AIR.defaultBlockState(), wartRule.depletedState().get());
        assertEquals(SkillType.FARMING, wartRule.skillType());
        assertEquals(4.0, wartRule.skillXp(), 1e-6);
        assertEquals(1, wartRule.drops().size());
        assertEquals("NETHER_STALK", wartRule.drops().getFirst().skyblockItemId());
        assertEquals(2, wartRule.drops().getFirst().minCount());
        assertEquals(4, wartRule.drops().getFirst().maxCount());
        assertNotNull(ItemRegistry.get("NETHER_STALK"));

        // Other blocks on Hub Village remain unbreakable
        assertNull(BreakableBlockManager.findRule(IslandId.HUB, 0.5, 77.0, -2.5, Blocks.SHORT_GRASS.defaultBlockState()));
        assertNull(BreakableBlockManager.findRule(IslandId.HUB, 0.5, 77.0, -2.5, Blocks.FARMLAND.defaultBlockState()));
        assertNull(BreakableBlockManager.findRule(IslandId.HUB, 0.5, 77.0, -2.5, Blocks.STONE.defaultBlockState()));

        // Crops on other protected islands are not covered by Hub rules
        assertNull(BreakableBlockManager.findRule(IslandId.THE_END, -502.5, 101.0, -275.5, Blocks.WHEAT.defaultBlockState()));
        assertNull(BreakableBlockManager.findRule(IslandId.CRIMSON_ISLE, -360.5, 80.0, -430.5, Blocks.CARROTS.defaultBlockState()));
        assertNull(BreakableBlockManager.findRule(IslandId.CRIMSON_ISLE, -360.5, 80.0, -430.5, Blocks.NETHER_WART.defaultBlockState()));
    }

    @Test
    void coalMineStoneTransitionsThroughCobblestoneAndBedrockAndRegeneratesToStone() {
        BlockPos minePos = new BlockPos(-10, 70, -160);
        BlockPos villagePos = new BlockPos(0, 77, -2);
        Map<BlockPos, BlockState> world = new HashMap<>();
        world.put(minePos, Blocks.STONE.defaultBlockState());

        // Stone in Hub Village is protected; natural cobblestone in Coal Mine is also protected
        assertNull(BreakableBlockManager.resolveBreakTarget(IslandId.HUB, villagePos, Blocks.STONE.defaultBlockState()));
        assertNull(BreakableBlockManager.resolveBreakTarget(IslandId.HUB, minePos, Blocks.COBBLESTONE.defaultBlockState()));

        // First break: STONE -> COBBLESTONE
        BreakableBlockManager.ResolvedBreakTarget stage0 =
                BreakableBlockManager.resolveBreakTarget(IslandId.HUB, minePos, world.get(minePos));
        assertNotNull(stage0);
        assertEquals("hub_coal_mine_stone", stage0.sourceRuleId());
        assertEquals(0, stage0.stageIndex());
        assertEquals(SkillType.MINING, stage0.stage().skillType());
        assertEquals(1.0, stage0.stage().skillXp(), 1e-6);
        assertEquals("COBBLESTONE", stage0.stage().drops().getFirst().skyblockItemId());
        assertNotNull(ItemRegistry.get("COBBLESTONE"));

        BreakableBlockManager.BreakTransitionResult firstBreak = BreakableBlockManager.applyBreakTransition(
                IslandId.HUB, minePos, world.get(minePos), stage0, 100L
        );
        world.put(minePos, firstBreak.nextWorldState());
        assertEquals(Blocks.COBBLESTONE.defaultBlockState(), world.get(minePos));
        assertEquals(300L, firstBreak.activeState().replenishAtTick());

        // If left as cobblestone until tick 300, it regenerates directly back to STONE
        tickWorld(world, 299L);
        assertEquals(Blocks.COBBLESTONE.defaultBlockState(), world.get(minePos));
        tickWorld(world, 300L);
        assertEquals(Blocks.STONE.defaultBlockState(), world.get(minePos));
        assertNull(BreakableBlockManager.getActiveReplenishState(IslandId.HUB, minePos));

        // Break again to enter COBBLESTONE, then break COBBLESTONE -> BEDROCK before timer expires
        BreakableBlockManager.ResolvedBreakTarget reStage0 =
                BreakableBlockManager.resolveBreakTarget(IslandId.HUB, minePos, world.get(minePos));
        assertNotNull(reStage0);
        BreakableBlockManager.BreakTransitionResult breakToCobble = BreakableBlockManager.applyBreakTransition(
                IslandId.HUB, minePos, world.get(minePos), reStage0, 300L
        );
        world.put(minePos, breakToCobble.nextWorldState());
        assertEquals(Blocks.COBBLESTONE.defaultBlockState(), world.get(minePos));

        BreakableBlockManager.ResolvedBreakTarget stage1 =
                BreakableBlockManager.resolveBreakTarget(IslandId.HUB, minePos, world.get(minePos));
        assertNotNull(stage1);
        assertTrue(stage1.fromActiveState());
        assertEquals(1, stage1.stageIndex());
        BreakableBlockManager.BreakTransitionResult breakToBedrock = BreakableBlockManager.applyBreakTransition(
                IslandId.HUB, minePos, world.get(minePos), stage1, 350L
        );
        world.put(minePos, breakToBedrock.nextWorldState());
        assertEquals(Blocks.BEDROCK.defaultBlockState(), world.get(minePos));
        assertEquals(550L, breakToBedrock.activeState().replenishAtTick());

        // Terminal BEDROCK stage rejects further breaking
        assertNull(BreakableBlockManager.resolveBreakTarget(IslandId.HUB, minePos, world.get(minePos)));

        // Still bedrock at tick 549; directly restores to STONE at tick 550
        tickWorld(world, 549L);
        assertEquals(Blocks.BEDROCK.defaultBlockState(), world.get(minePos));
        tickWorld(world, 550L);
        assertEquals(Blocks.STONE.defaultBlockState(), world.get(minePos));
        assertNull(BreakableBlockManager.getActiveReplenishState(IslandId.HUB, minePos));
    }

    @Test
    void coalMineCoalOreSkipsCobblestoneStageAndRegeneratesFromBedrock() {
        BlockPos coalPos = new BlockPos(-12, 68, -165);
        Map<BlockPos, BlockState> world = new HashMap<>();
        world.put(coalPos, Blocks.COAL_ORE.defaultBlockState());

        BreakableBlockManager.ResolvedBreakTarget target =
                BreakableBlockManager.resolveBreakTarget(IslandId.HUB, coalPos, world.get(coalPos));
        assertNotNull(target);
        assertEquals("hub_coal_mine_coal_ore", target.sourceRuleId());
        assertEquals(SkillType.MINING, target.stage().skillType());
        assertEquals(5.0, target.stage().skillXp(), 1e-6);
        assertEquals("COAL", target.stage().drops().getFirst().skyblockItemId());
        assertNotNull(ItemRegistry.get("COAL"));

        BreakableBlockManager.BreakTransitionResult result = BreakableBlockManager.applyBreakTransition(
                IslandId.HUB, coalPos, world.get(coalPos), target, 50L
        );
        world.put(coalPos, result.nextWorldState());
        assertEquals(Blocks.BEDROCK.defaultBlockState(), world.get(coalPos));
        assertNull(BreakableBlockManager.resolveBreakTarget(IslandId.HUB, coalPos, world.get(coalPos)));

        tickWorld(world, 249L);
        assertEquals(Blocks.BEDROCK.defaultBlockState(), world.get(coalPos));
        tickWorld(world, 250L);
        assertEquals(Blocks.COAL_ORE.defaultBlockState(), world.get(coalPos));
    }

    @Test
    void cropBlockStateWithAgeIsPreservedWhenRestoredAfterOneMinute() {
        BlockPos wheatPos = new BlockPos(50, 72, -120);
        BlockPos wartPos = new BlockPos(45, 73, -90);
        BlockState matureWheat = Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7);
        BlockState matureWart = Blocks.NETHER_WART.defaultBlockState().setValue(NetherWartBlock.AGE, 3);

        Map<BlockPos, BlockState> world = new HashMap<>();
        world.put(wheatPos, matureWheat);
        world.put(wartPos, matureWart);

        BreakableBlockManager.ResolvedBreakTarget wheatTarget =
                BreakableBlockManager.resolveBreakTarget(IslandId.HUB, wheatPos, matureWheat);
        BreakableBlockManager.ResolvedBreakTarget wartTarget =
                BreakableBlockManager.resolveBreakTarget(IslandId.HUB, wartPos, matureWart);
        assertNotNull(wheatTarget);
        assertNotNull(wartTarget);

        world.put(wheatPos, BreakableBlockManager.applyBreakTransition(IslandId.HUB, wheatPos, matureWheat, wheatTarget, 10L).nextWorldState());
        world.put(wartPos, BreakableBlockManager.applyBreakTransition(IslandId.HUB, wartPos, matureWart, wartTarget, 10L).nextWorldState());
        assertEquals(Blocks.AIR.defaultBlockState(), world.get(wheatPos));
        assertEquals(Blocks.AIR.defaultBlockState(), world.get(wartPos));

        tickWorld(world, 1209L);
        assertEquals(Blocks.AIR.defaultBlockState(), world.get(wheatPos));
        assertEquals(Blocks.AIR.defaultBlockState(), world.get(wartPos));

        tickWorld(world, 1210L);
        assertEquals(matureWheat, world.get(wheatPos));
        assertEquals(matureWart, world.get(wartPos));
    }

    @Test
    void previousStageReplenishTargetStepsBackStageByStage() {
        BlockPos pos = new BlockPos(10, 70, 10);
        BlockReplenishMetadata steppedMeta = BlockReplenishMetadata.builder()
                .addStage(10, Blocks.COBBLESTONE::defaultBlockState, 40, BlockReplenishMetadata.ReplenishTarget.PREVIOUS_STAGE, List.of(), SkillType.MINING, 1.0)
                .addStage(10, Blocks.BEDROCK::defaultBlockState, 60, BlockReplenishMetadata.ReplenishTarget.PREVIOUS_STAGE, List.of(), SkillType.MINING, 1.0)
                .build();
        BreakableBlockManager.setBlockMetadata(IslandId.THE_END, pos, steppedMeta);

        Map<BlockPos, BlockState> world = new HashMap<>();
        world.put(pos, Blocks.STONE.defaultBlockState());

        // Break twice: STONE -> COBBLESTONE -> BEDROCK
        BreakableBlockManager.ResolvedBreakTarget t0 = BreakableBlockManager.resolveBreakTarget(IslandId.THE_END, pos, world.get(pos));
        assertNotNull(t0);
        world.put(pos, BreakableBlockManager.applyBreakTransition(IslandId.THE_END, pos, world.get(pos), t0, 0L).nextWorldState());
        assertEquals(Blocks.COBBLESTONE.defaultBlockState(), world.get(pos));

        BreakableBlockManager.ResolvedBreakTarget t1 = BreakableBlockManager.resolveBreakTarget(IslandId.THE_END, pos, world.get(pos));
        assertNotNull(t1);
        world.put(pos, BreakableBlockManager.applyBreakTransition(IslandId.THE_END, pos, world.get(pos), t1, 10L).nextWorldState());
        assertEquals(Blocks.BEDROCK.defaultBlockState(), world.get(pos));

        // After 60 ticks (at tick 70), steps back from BEDROCK -> COBBLESTONE and schedules 40 ticks -> STONE
        tickWorldForIsland(IslandId.THE_END, world, 70L);
        assertEquals(Blocks.COBBLESTONE.defaultBlockState(), world.get(pos));
        BreakableBlockManager.ActiveReplenishState steppedState = BreakableBlockManager.getActiveReplenishState(IslandId.THE_END, pos);
        assertNotNull(steppedState);
        assertEquals(1, steppedState.currentStage());
        assertEquals(110L, steppedState.replenishAtTick());

        // Player can break COBBLESTONE again, or let it finish stepping back to STONE at tick 110
        assertNotNull(BreakableBlockManager.resolveBreakTarget(IslandId.THE_END, pos, world.get(pos)));
        tickWorldForIsland(IslandId.THE_END, world, 110L);
        assertEquals(Blocks.STONE.defaultBlockState(), world.get(pos));
        assertNull(BreakableBlockManager.getActiveReplenishState(IslandId.THE_END, pos));
    }

    @Test
    void ruleMetadataAndPerBlockOverridesAreCustomizable() {
        BreakableBlockRule stoneRule = BreakableBlockManager.getRule("hub_coal_mine_stone");
        assertNotNull(stoneRule);
        BlockReplenishMetadata customized = stoneRule.metadata()
                .withStageReplenishTicks(0, 250)
                .withStageInterimState(1, Blocks.BLACKSTONE::defaultBlockState);
        assertTrue(BreakableBlockManager.updateRuleMetadata("hub_coal_mine_stone", customized));

        BreakableBlockRule updated = BreakableBlockManager.getRule("hub_coal_mine_stone");
        assertNotNull(updated);
        assertEquals(250, updated.metadata().stage(0).replenishTicks());
        assertEquals(Blocks.BLACKSTONE.defaultBlockState(), updated.metadata().stage(1).interimState().get());

        // Per-block override affects only the tagged coordinate
        BlockPos taggedPos = new BlockPos(5, 77, 5);
        BlockPos neighborPos = new BlockPos(6, 77, 5);
        BreakableBlockManager.setBlockMetadata(
                IslandId.HUB,
                taggedPos,
                BlockReplenishMetadata.singleStage(0, Blocks.GLASS::defaultBlockState, 80, List.of(), null, 0.0)
        );

        BreakableBlockManager.ResolvedBreakTarget taggedTarget =
                BreakableBlockManager.resolveBreakTarget(IslandId.HUB, taggedPos, Blocks.OAK_LOG.defaultBlockState());
        assertNotNull(taggedTarget);
        assertEquals("block_override", taggedTarget.sourceRuleId());
        assertEquals(Blocks.GLASS.defaultBlockState(), taggedTarget.stage().interimState().get());
        assertEquals(80, taggedTarget.stage().replenishTicks());
        assertNull(BreakableBlockManager.resolveBreakTarget(IslandId.HUB, neighborPos, Blocks.OAK_LOG.defaultBlockState()));

        assertTrue(BreakableBlockManager.removeBlockMetadata(IslandId.HUB, taggedPos));
        assertNull(BreakableBlockManager.resolveBreakTarget(IslandId.HUB, taggedPos, Blocks.OAK_LOG.defaultBlockState()));
    }

    @Test
    void terminalInterimBlockLocksEvenIfMatchingAnotherRule() {
        // Tag a block inside Coal Mine whose single-stage interim block is STONE;
        // while awaiting replenish, hub_coal_mine_stone must NOT allow breaking it.
        BlockPos pos = new BlockPos(-15, 70, -160);
        BreakableBlockManager.setBlockMetadata(
                IslandId.HUB,
                pos,
                BlockReplenishMetadata.singleStage(0, Blocks.STONE::defaultBlockState, 100, List.of(), null, 0.0)
        );
        BreakableBlockManager.ResolvedBreakTarget target =
                BreakableBlockManager.resolveBreakTarget(IslandId.HUB, pos, Blocks.GOLD_BLOCK.defaultBlockState());
        assertNotNull(target);
        BreakableBlockManager.BreakTransitionResult result = BreakableBlockManager.applyBreakTransition(
                IslandId.HUB, pos, Blocks.GOLD_BLOCK.defaultBlockState(), target, 10L
        );
        assertEquals(Blocks.STONE.defaultBlockState(), result.nextWorldState());
        assertNull(BreakableBlockManager.resolveBreakTarget(IslandId.HUB, pos, Blocks.STONE.defaultBlockState()));
    }

    @Test
    void unloadedChunkRetainsDueReplenishmentUntilLoaded() {
        BlockPos pos = new BlockPos(20, 72, -100);
        Map<BlockPos, BlockState> world = new HashMap<>();
        world.put(pos, Blocks.WHEAT.defaultBlockState());

        BreakableBlockManager.ResolvedBreakTarget target =
                BreakableBlockManager.resolveBreakTarget(IslandId.HUB, pos, world.get(pos));
        assertNotNull(target);
        world.put(pos, BreakableBlockManager.applyBreakTransition(IslandId.HUB, pos, world.get(pos), target, 0L).nextWorldState());
        assertEquals(Blocks.AIR.defaultBlockState(), world.get(pos));

        AtomicBoolean loaded = new AtomicBoolean(false);
        BreakableBlockManager.processReplenishments(
                2000L,
                (island, p) -> world.get(p),
                (island, p, s) -> world.put(p, s),
                (island, p) -> loaded.get()
        );
        assertEquals(Blocks.AIR.defaultBlockState(), world.get(pos));
        assertNotNull(BreakableBlockManager.getActiveReplenishState(IslandId.HUB, pos));

        loaded.set(true);
        BreakableBlockManager.processReplenishments(
                2001L,
                (island, p) -> world.get(p),
                (island, p, s) -> world.put(p, s),
                (island, p) -> loaded.get()
        );
        assertEquals(Blocks.WHEAT.defaultBlockState(), world.get(pos));
        assertNull(BreakableBlockManager.getActiveReplenishState(IslandId.HUB, pos));
    }

    @Test
    void staleActiveStateIsDiscardedWithoutOverwritingExternalEdits() {
        BlockPos pos = new BlockPos(-10, 70, -160);
        Map<BlockPos, BlockState> world = new HashMap<>();
        world.put(pos, Blocks.STONE.defaultBlockState());

        BreakableBlockManager.ResolvedBreakTarget target =
                BreakableBlockManager.resolveBreakTarget(IslandId.HUB, pos, world.get(pos));
        assertNotNull(target);
        BreakableBlockManager.applyBreakTransition(IslandId.HUB, pos, world.get(pos), target, 0L);

        // External edit replaces the expected COBBLESTONE with DIAMOND_BLOCK
        world.put(pos, Blocks.DIAMOND_BLOCK.defaultBlockState());
        tickWorld(world, 200L);
        assertEquals(Blocks.DIAMOND_BLOCK.defaultBlockState(), world.get(pos));
        assertNull(BreakableBlockManager.getActiveReplenishState(IslandId.HUB, pos));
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

    @Test
    void continuousHoldSeedsAndValidatesOptimisticStoneToCobblestoneContinuation() {
        java.util.UUID playerId = java.util.UUID.randomUUID();
        BlockPos minePos = new BlockPos(-10, 70, -160);

        BreakableBlockManager.ResolvedBreakTarget stage0 = BreakableBlockManager.resolveBreakTarget(
                IslandId.HUB, minePos, Blocks.STONE.defaultBlockState()
        );
        assertNotNull(stage0);

        // Break Stone at tick 100 -> transitions to Cobblestone
        BreakableBlockManager.BreakTransitionResult firstBreak = BreakableBlockManager.applyBreakTransition(
                IslandId.HUB, minePos, Blocks.STONE.defaultBlockState(), stage0, 100L
        );
        assertEquals(Blocks.COBBLESTONE.defaultBlockState(), firstBreak.nextWorldState());

        assertTrue(BreakableBlockManager.seedOptimisticContinuation(
                playerId,
                IslandId.HUB.getDimensionKey(),
                IslandId.HUB,
                minePos,
                firstBreak.nextWorldState(),
                0,
                100L,
                false
        ));

        // Client holds DESTROY across the 5-tick destroyDelay without sending START_DESTROY_BLOCK.
        // At tick 112 (elapsed = 7 ticks after startTick 105), STOP_DESTROY_BLOCK arrives for Cobblestone.
        assertTrue(BreakableBlockManager.validateOptimisticContinuation(
                playerId,
                IslandId.HUB.getDimensionKey(),
                minePos,
                0,
                1,
                112L,
                0.15f,
                40
        ));

        // Terminal BEDROCK does not seed a continuation
        BreakableBlockManager.ResolvedBreakTarget stage1 = BreakableBlockManager.resolveBreakTarget(
                IslandId.HUB, minePos, firstBreak.nextWorldState()
        );
        assertNotNull(stage1);
        BreakableBlockManager.BreakTransitionResult secondBreak = BreakableBlockManager.applyBreakTransition(
                IslandId.HUB, minePos, firstBreak.nextWorldState(), stage1, 112L
        );
        assertEquals(Blocks.BEDROCK.defaultBlockState(), secondBreak.nextWorldState());
        assertFalse(BreakableBlockManager.seedOptimisticContinuation(
                playerId,
                IslandId.HUB.getDimensionKey(),
                IslandId.HUB,
                minePos,
                secondBreak.nextWorldState(),
                0,
                112L,
                true
        ));
    }

    private static void tickWorld(Map<BlockPos, BlockState> world, long tick) {
        tickWorldForIsland(IslandId.HUB, world, tick);
    }

    private static void tickWorldForIsland(IslandId expectedIsland, Map<BlockPos, BlockState> world, long tick) {
        BreakableBlockManager.processReplenishments(
                tick,
                (island, pos) -> island == expectedIsland ? world.get(pos) : null,
                (island, pos, state) -> {
                    if (island == expectedIsland) {
                        world.put(pos, state);
                    }
                },
                (island, pos) -> island == expectedIsland
        );
    }
}
