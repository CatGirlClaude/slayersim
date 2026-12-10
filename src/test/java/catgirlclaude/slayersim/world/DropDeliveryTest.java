package catgirlclaude.slayersim.world;

import catgirlclaude.slayersim.data.SkyblockProfile;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DropDeliveryTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @AfterEach
    void cleanup() {
        DropDelivery.clearAll();
    }

    @Test
    void resolveModeRequiresSkyblockLevelSixAndIgnoresSandboxDefault() {
        for (int level = 0; level <= 5; level++) {
            assertEquals(DropDelivery.DeliveryMode.GROUND_DROP, DropDelivery.resolveMode(level));
        }
        assertEquals(DropDelivery.DeliveryMode.AUTO_PICKUP, DropDelivery.resolveMode(6));
        assertEquals(DropDelivery.DeliveryMode.AUTO_PICKUP, DropDelivery.resolveMode(50));

        SkyblockProfile profile = SkyblockProfile.createDefault();
        assertTrue(profile.isSandboxMode());
        assertEquals(DropDelivery.DeliveryMode.GROUND_DROP, DropDelivery.resolveMode(profile));

        profile.addBonusSkyblockXp(599);
        assertEquals(DropDelivery.DeliveryMode.GROUND_DROP, DropDelivery.resolveMode(profile));

        profile.addBonusSkyblockXp(1);
        assertEquals(DropDelivery.DeliveryMode.AUTO_PICKUP, DropDelivery.resolveMode(profile));
    }

    @Test
    void splitStackCountsRespectsMaxStackSizeAndNonPositiveCounts() {
        assertEquals(List.of(), DropDelivery.splitStackCounts(0, 64));
        assertEquals(List.of(), DropDelivery.splitStackCounts(-5, 64));
        assertEquals(List.of(64, 64, 2), DropDelivery.splitStackCounts(130, 64));
        assertEquals(List.of(16, 16, 8), DropDelivery.splitStackCounts(40, 16));
        assertEquals(List.of(1, 1, 1), DropDelivery.splitStackCounts(3, 1));
        assertEquals(List.of(1, 1), DropDelivery.splitStackCounts(2, 0));
    }

    @Test
    void deliverWithHandlersHandlesGroundDropAutoPickupFullAndPartialFallback() {
        // GROUND_DROP: never touches inventory, drops every chunk on the ground
        AtomicInteger invCalls = new AtomicInteger();
        List<Integer> groundChunks = new ArrayList<>();
        DropDelivery.DeliveryResult groundResult = DropDelivery.deliverWithHandlers(
                DropDelivery.DeliveryMode.GROUND_DROP,
                130,
                64,
                chunk -> {
                    invCalls.incrementAndGet();
                    return chunk;
                },
                groundChunks::add
        );
        assertEquals(DropDelivery.DeliveryMode.GROUND_DROP, groundResult.mode());
        assertEquals(0, invCalls.get());
        assertEquals(0, groundResult.addedToInventory());
        assertEquals(130, groundResult.droppedOnGround());
        assertEquals(List.of(64, 64, 2), groundChunks);

        // AUTO_PICKUP with sufficient space: all added to inventory, 0 dropped
        List<Integer> autoGround = new ArrayList<>();
        DropDelivery.DeliveryResult fullFit = DropDelivery.deliverWithHandlers(
                DropDelivery.DeliveryMode.AUTO_PICKUP,
                100,
                64,
                chunk -> chunk,
                autoGround::add
        );
        assertEquals(DropDelivery.DeliveryMode.AUTO_PICKUP, fullFit.mode());
        assertEquals(100, fullFit.addedToInventory());
        assertEquals(0, fullFit.droppedOnGround());
        assertTrue(autoGround.isEmpty());

        // AUTO_PICKUP with completely full inventory: 0 inserted, all dropped on ground
        List<Integer> fullInvGround = new ArrayList<>();
        DropDelivery.DeliveryResult fullInv = DropDelivery.deliverWithHandlers(
                DropDelivery.DeliveryMode.AUTO_PICKUP,
                70,
                64,
                chunk -> 0,
                fullInvGround::add
        );
        assertEquals(0, fullInv.addedToInventory());
        assertEquals(70, fullInv.droppedOnGround());
        assertEquals(List.of(64, 6), fullInvGround);

        // AUTO_PICKUP with partial inventory space (80 slots free out of 130 total across 64-stacks)
        AtomicInteger remainingCapacity = new AtomicInteger(80);
        List<Integer> partialInvGround = new ArrayList<>();
        DropDelivery.DeliveryResult partialResult = DropDelivery.deliverWithHandlers(
                DropDelivery.DeliveryMode.AUTO_PICKUP,
                130,
                64,
                chunk -> {
                    int take = Math.min(chunk, remainingCapacity.get());
                    remainingCapacity.addAndGet(-take);
                    return take;
                },
                partialInvGround::add
        );
        assertEquals(80, partialResult.addedToInventory());
        assertEquals(50, partialResult.droppedOnGround());
        assertEquals(List.of(48, 2), partialInvGround);
    }

    @Test
    void computeBlockDropPositionMatchesVanillaPopResourceCenterAndHalfHeight() {
        BlockPos pos = new BlockPos(12, 71, -8);
        double halfHeight = EntityTypes.ITEM.getHeight() / 2.0;

        Vec3 centered = DropDelivery.computeBlockDropPosition(pos, () -> 0.0);
        assertEquals(12.5, centered.x, 1e-6);
        assertEquals(71.5 - halfHeight, centered.y, 1e-6);
        assertEquals(-7.5, centered.z, 1e-6);

        double[] offsets = {0.25, -0.25, 0.125};
        AtomicInteger idx = new AtomicInteger();
        Vec3 jittered = DropDelivery.computeBlockDropPosition(pos, () -> offsets[idx.getAndIncrement()]);
        assertEquals(12.75, jittered.x, 1e-6);
        assertEquals(71.25 - halfHeight, jittered.y, 1e-6);
        assertEquals(-7.375, jittered.z, 1e-6);
    }

    @Test
    void pendingCollectionTracksPartialPickupsMergesPlayerDropsAndCleanup() {
        UUID dropA = UUID.randomUUID();
        UUID dropB = UUID.randomUUID();
        UUID playerDropped = UUID.randomUUID();

        DropDelivery.registerPendingCollection(dropA, "WHEAT", 5);
        DropDelivery.registerPendingCollection(dropB, "WHEAT", 4);

        // Partial pickup of 2 from dropA leaves 3
        DropDelivery.PendingCollection partial = DropDelivery.consumePendingCollection(dropA, 2);
        assertEquals(new DropDelivery.PendingCollection("WHEAT", 2), partial);
        assertEquals(new DropDelivery.PendingCollection("WHEAT", 3), DropDelivery.getPendingCollection(dropA));

        // Merging remaining 3 from dropA into dropB transfers tracked credits cleanly
        DropDelivery.transferPendingCollection(dropA, dropB, 3);
        assertNull(DropDelivery.getPendingCollection(dropA));
        assertEquals(new DropDelivery.PendingCollection("WHEAT", 7), DropDelivery.getPendingCollection(dropB));

        // Merging a player-dropped stack (untracked) into dropB must NOT inflate dropB's credit
        DropDelivery.transferPendingCollection(playerDropped, dropB, 16);
        assertEquals(new DropDelivery.PendingCollection("WHEAT", 7), DropDelivery.getPendingCollection(dropB));

        // Picking up 10 items when only 7 are tracked credits only 7 and clears entry
        DropDelivery.PendingCollection capped = DropDelivery.consumePendingCollection(dropB, 10);
        assertEquals(new DropDelivery.PendingCollection("WHEAT", 7), capped);
        assertNull(DropDelivery.getPendingCollection(dropB));

        // Removal cleans up untracked/unpicked entries
        UUID dropC = UUID.randomUUID();
        DropDelivery.registerPendingCollection(dropC, "ENDER_PEARL", 12);
        DropDelivery.onEntityRemoved(dropC);
        assertNull(DropDelivery.getPendingCollection(dropC));
    }
}
