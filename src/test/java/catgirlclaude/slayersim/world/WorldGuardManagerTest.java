package catgirlclaude.slayersim.world;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class WorldGuardManagerTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @AfterEach
    void resetRegions() {
        WorldGuardManager.resetDefaults();
    }

    @Test
    void defaultGlobalRegionsProtectPublicIslandsAndAllowPrivateIsland() {
        BlockPos any = new BlockPos(10, 70, 10);

        for (IslandId pub : new IslandId[]{IslandId.HUB, IslandId.THE_END, IslandId.CRIMSON_ISLE}) {
            assertEquals(RegionFlag.FlagState.DENY, WorldGuardManager.evaluateFlag(pub, any, RegionFlag.BLOCK_BREAK));
            assertEquals(RegionFlag.FlagState.DENY, WorldGuardManager.evaluateFlag(pub, any, RegionFlag.BLOCK_PLACE));
            assertEquals(RegionFlag.FlagState.DENY, WorldGuardManager.evaluateFlag(pub, any, RegionFlag.CONTAINER_ACCESS));
            assertEquals(RegionFlag.FlagState.DENY, WorldGuardManager.evaluateFlag(pub, any, RegionFlag.INTERACT_BLOCK));
            assertEquals(RegionFlag.FlagState.DENY, WorldGuardManager.evaluateFlag(pub, any, RegionFlag.INTERACT_ENTITY));
            assertEquals(RegionFlag.FlagState.DENY, WorldGuardManager.evaluateFlag(pub, any, RegionFlag.ITEM_FRAME_INTERACT));
            assertEquals(RegionFlag.FlagState.DENY, WorldGuardManager.evaluateFlag(pub, any, RegionFlag.ARMOR_STAND_INTERACT));
            assertEquals(RegionFlag.FlagState.DENY, WorldGuardManager.evaluateFlag(pub, any, RegionFlag.PVP));
        }

        assertEquals(RegionFlag.FlagState.ALLOW, WorldGuardManager.evaluateFlag(IslandId.PRIVATE_ISLAND, any, RegionFlag.BLOCK_BREAK));
        assertEquals(RegionFlag.FlagState.ALLOW, WorldGuardManager.evaluateFlag(IslandId.PRIVATE_ISLAND, any, RegionFlag.BLOCK_PLACE));
        assertEquals(RegionFlag.FlagState.ALLOW, WorldGuardManager.evaluateFlag(IslandId.PRIVATE_ISLAND, any, RegionFlag.CONTAINER_ACCESS));
        assertEquals(RegionFlag.FlagState.ALLOW, WorldGuardManager.evaluateFlag(IslandId.PRIVATE_ISLAND, any, RegionFlag.INTERACT_BLOCK));
        assertEquals(RegionFlag.FlagState.DENY, WorldGuardManager.evaluateFlag(IslandId.PRIVATE_ISLAND, any, RegionFlag.PVP));
    }

    @Test
    void higherPriorityBoxRegionOverridesGlobalDefaultWithoutAffectingOutsidePositions() {
        WorldGuardManager.registerRegion(ProtectionRegion.boxRegion(
                "hub_mine_override",
                IslandId.HUB,
                10,
                -10, 60, -10,
                10, 80, 10,
                Map.of(RegionFlag.BLOCK_BREAK, RegionFlag.FlagState.ALLOW)
        ));

        BlockPos inside = new BlockPos(0, 70, 0);
        BlockPos outside = new BlockPos(50, 70, 50);

        assertEquals(RegionFlag.FlagState.ALLOW, WorldGuardManager.evaluateFlag(IslandId.HUB, inside, RegionFlag.BLOCK_BREAK));
        assertEquals(RegionFlag.FlagState.DENY, WorldGuardManager.evaluateFlag(IslandId.HUB, inside, RegionFlag.BLOCK_PLACE));
        assertEquals(RegionFlag.FlagState.DENY, WorldGuardManager.evaluateFlag(IslandId.HUB, inside, RegionFlag.CONTAINER_ACCESS));
        assertEquals(RegionFlag.FlagState.DENY, WorldGuardManager.evaluateFlag(IslandId.HUB, outside, RegionFlag.BLOCK_BREAK));
    }

    @Test
    void classifiesContainersGatesDoorsButtonsAndLeversWhileIgnoringPlainStone() {
        assertEquals(RegionFlag.CONTAINER_ACCESS, WorldGuardManager.classifyBlockInteraction(Blocks.CHEST));
        assertEquals(RegionFlag.CONTAINER_ACCESS, WorldGuardManager.classifyBlockInteraction(Blocks.BARREL));
        assertEquals(RegionFlag.CONTAINER_ACCESS, WorldGuardManager.classifyBlockInteraction(Blocks.FURNACE));
        assertEquals(RegionFlag.CONTAINER_ACCESS, WorldGuardManager.classifyBlockInteraction(Blocks.HOPPER));

        assertEquals(RegionFlag.INTERACT_BLOCK, WorldGuardManager.classifyBlockInteraction(Blocks.OAK_FENCE_GATE));
        assertEquals(RegionFlag.INTERACT_BLOCK, WorldGuardManager.classifyBlockInteraction(Blocks.OAK_DOOR));
        assertEquals(RegionFlag.INTERACT_BLOCK, WorldGuardManager.classifyBlockInteraction(Blocks.OAK_TRAPDOOR));
        assertEquals(RegionFlag.INTERACT_BLOCK, WorldGuardManager.classifyBlockInteraction(Blocks.STONE_BUTTON));
        assertEquals(RegionFlag.INTERACT_BLOCK, WorldGuardManager.classifyBlockInteraction(Blocks.LEVER));
        assertEquals(RegionFlag.INTERACT_BLOCK, WorldGuardManager.classifyBlockInteraction(Blocks.CRAFTING_TABLE));
        assertEquals(RegionFlag.INTERACT_BLOCK, WorldGuardManager.classifyBlockInteraction(Blocks.OAK_SIGN));

        assertNull(WorldGuardManager.classifyBlockInteraction(Blocks.STONE));
        assertNull(WorldGuardManager.classifyBlockInteraction(Blocks.COAL_ORE));
    }

    @Test
    void breakableBlockManagerCoexistsWithHubWorldGuardProtection() {
        // Coal Mine / Hub Coal Ore rule resolves even while Hub global BLOCK_BREAK is DENY
        assertNotNull(BreakableBlockManager.findRule(IslandId.HUB, -10.5, 65.0, -180.5, Blocks.COAL_ORE.defaultBlockState()));
        assertEquals(RegionFlag.FlagState.DENY,
                WorldGuardManager.evaluateFlag(IslandId.HUB, new BlockPos(-10, 65, -180), RegionFlag.BLOCK_PLACE));
    }
}
