package catgirlclaude.slayersim.world;

import catgirlclaude.slayersim.data.SackItemRegistry;
import catgirlclaude.slayersim.data.SackStorage;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemRegistry;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrivateIslandChestDropTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        if (!Items.PLAYER_HEAD.builtInRegistryHolder().areComponentsBound()) {
            BuiltInRegistries.DATA_COMPONENT_INITIALIZERS
                    .build(VanillaRegistries.createLookup())
                    .forEach(DataComponentInitializers.PendingComponents::apply);
        }
        ItemRegistry.registerDefaults();
    }

    @Test
    void sackItemRegistryLoadsSacksJsonAndFiltersEligibleStacks() {
        assertFalse(SackItemRegistry.getAllSackItemIds().isEmpty());

        assertTrue(SackItemRegistry.isSackEligibleId("COBBLESTONE"));
        assertTrue(SackItemRegistry.isSackEligibleId("COAL"));
        assertTrue(SackItemRegistry.isSackEligibleId("ENDER_PEARL"));
        assertTrue(SackItemRegistry.isSackEligibleId("ENCHANTED_DIAMOND"));
        assertTrue(SackItemRegistry.isSackEligibleId("INK_SACK-4"));
        assertTrue(SackItemRegistry.isSackEligibleId("INK_SACK:4"));
        assertTrue(SackItemRegistry.isSackEligibleId("NULL_SPHERE"));
        assertTrue(SackItemRegistry.isSackEligibleId("CARROT_ITEM"));
        assertTrue(SackItemRegistry.isSackEligibleId("LOG"));
        assertEquals(SackItemRegistry.DEFAULT_ITEM_CAPACITY, SackItemRegistry.getDefaultCapacity("COBBLESTONE"));

        assertFalse(SackItemRegistry.isSackEligibleId("CHEST"));
        assertFalse(SackItemRegistry.isSackEligibleId("TRAPPED_CHEST"));
        assertFalse(SackItemRegistry.isSackEligibleId("ASPECT_OF_THE_VOID"));
        assertFalse(SackItemRegistry.isSackEligibleId("FINAL_DESTINATION_CHESTPLATE"));
        assertEquals(0L, SackItemRegistry.getDefaultCapacity("CHEST"));

        assertTrue(SackItemRegistry.isSackEligibleStack(new ItemStack(Items.COBBLESTONE, 64)));
        assertTrue(SackItemRegistry.isSackEligibleStack(new ItemStack(Items.LAPIS_LAZULI, 16)));
        assertTrue(SackItemRegistry.isSackEligibleStack(ItemRegistry.createStack("ENCHANTED_DIAMOND")));

        assertFalse(SackItemRegistry.isSackEligibleStack(new ItemStack(Items.CHEST, 1)));
        assertFalse(SackItemRegistry.isSackEligibleStack(ItemRegistry.createStack("ASPECT_OF_THE_VOID")));

        ItemStack recombPearl = ItemRegistry.createStack("ENDER_PEARL");
        ItemData baseData = ItemData.readFrom(recombPearl);
        assertNotNull(baseData);
        ItemData.writeTo(recombPearl, baseData.toBuilder().recombobulated(true).build());
        assertFalse(SackItemRegistry.isSackEligibleStack(recombPearl));

        ItemStack renamedVanilla = new ItemStack(Items.COBBLESTONE, 8);
        renamedVanilla.set(DataComponents.CUSTOM_NAME, Component.literal("Special Rock"));
        assertFalse(SackItemRegistry.isSackEligibleStack(renamedVanilla));

        ItemStack enchantedVanilla = new ItemStack(Items.COBBLESTONE, 8);
        var enchLookup = VanillaRegistries.createLookup().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        enchantedVanilla.enchant(enchLookup.getOrThrow(Enchantments.UNBREAKING), 1);
        assertFalse(SackItemRegistry.isSackEligibleStack(enchantedVanilla));
    }

    @Test
    void sackStorageInsertUpToCapacityRespectsDefaultCapAndNonSackIds() {
        SackStorage sacks = SackStorage.empty();
        assertEquals(SackItemRegistry.DEFAULT_ITEM_CAPACITY, sacks.getCapacity("COBBLESTONE"));
        assertEquals(SackItemRegistry.DEFAULT_ITEM_CAPACITY, sacks.getRemainingSpace("COBBLESTONE"));

        sacks.add("COBBLESTONE", SackItemRegistry.DEFAULT_ITEM_CAPACITY - 10L);
        assertEquals(10L, sacks.getRemainingSpace("COBBLESTONE"));
        assertEquals(10L, sacks.insertUpToCapacity("COBBLESTONE", 64L));
        assertEquals(SackItemRegistry.DEFAULT_ITEM_CAPACITY, sacks.getCount("COBBLESTONE"));
        assertEquals(0L, sacks.getRemainingSpace("COBBLESTONE"));
        assertEquals(0L, sacks.insertUpToCapacity("COBBLESTONE", 64L));

        // Pre-existing over-cap balances from /sack add are preserved untouched
        sacks.add("COAL", 25_000L);
        assertEquals(0L, sacks.getRemainingSpace("COAL"));
        assertEquals(0L, sacks.insertUpToCapacity("COAL", 64L));
        assertEquals(25_000L, sacks.getCount("COAL"));

        // Non-sack items insert 0
        assertEquals(0L, sacks.insertUpToCapacity("CHEST", 1L));
        assertEquals(0L, sacks.getCount("CHEST"));
    }

    @Test
    void routeChestDropWithHandlersEnforcesStrictSackInventoryStashOrder() {
        // 1. Fits completely in Sacks
        AtomicInteger stashFullSack = new AtomicInteger();
        DropDelivery.ChestDropResult allSacks = DropDelivery.routeChestDropWithHandlers(
                64,
                true,
                amount -> amount,
                amount -> {
                    throw new AssertionError("Inventory should not be called when Sacks take everything");
                },
                stashFullSack::addAndGet
        );
        assertEquals(new DropDelivery.ChestDropResult(64, 0, 0), allSacks);
        assertEquals(0, stashFullSack.get());

        // 2. Partial Sacks -> Inventory -> Stash
        AtomicInteger stashed = new AtomicInteger();
        DropDelivery.ChestDropResult cascaded = DropDelivery.routeChestDropWithHandlers(
                64,
                true,
                amount -> 20,
                amount -> 30,
                stashed::addAndGet
        );
        assertEquals(new DropDelivery.ChestDropResult(20, 30, 14), cascaded);
        assertEquals(14, stashed.get());

        // 3. Non-sack item skips Sacks -> Inventory -> Stash
        AtomicInteger nonSackStashed = new AtomicInteger();
        DropDelivery.ChestDropResult nonSack = DropDelivery.routeChestDropWithHandlers(
                10,
                false,
                amount -> {
                    throw new AssertionError("Sacks should not be called for non-sack items");
                },
                amount -> 4,
                nonSackStashed::addAndGet
        );
        assertEquals(new DropDelivery.ChestDropResult(0, 4, 6), nonSack);
        assertEquals(6, nonSackStashed.get());
    }

    @Test
    void routePrivateIslandChestStackCascadesAcrossSacksInventoryAndStash() {
        SkyblockProfile profile = SkyblockProfile.createDefault();
        profile.getSackStorage().add("COBBLESTONE", SackItemRegistry.DEFAULT_ITEM_CAPACITY - 10L);

        // 64 cobblestone: 10 to Sacks (hitting 20,160 cap), 24 to simulated inventory, 30 to Material Stash
        AtomicInteger invSpace = new AtomicInteger(24);
        DropDelivery.ChestBreakSummary summary = new DropDelivery.ChestBreakSummary();
        DropDelivery.ChestDropResult cobbleResult = DropDelivery.routePrivateIslandChestStack(
                profile,
                new ItemStack(Items.COBBLESTONE, 64),
                stack -> {
                    int take = Math.min(stack.getCount(), invSpace.get());
                    invSpace.addAndGet(-take);
                    if (take >= stack.getCount()) {
                        return ItemStack.EMPTY;
                    }
                    ItemStack leftover = stack.copy();
                    leftover.shrink(take);
                    return leftover;
                },
                summary
        );
        assertEquals(new DropDelivery.ChestDropResult(10, 24, 30), cobbleResult);
        assertEquals(SackItemRegistry.DEFAULT_ITEM_CAPACITY, profile.getSackStorage().getCount("COBBLESTONE"));
        assertEquals(30L, profile.getStashStorage().getMaterialCount("COBBLESTONE"));
        assertEquals(0, profile.getStashStorage().itemEntryCount());

        // Broken Chest block itself: skips Sacks, goes to Stash when inventory is full (0 space left)
        DropDelivery.ChestDropResult chestResult = DropDelivery.routePrivateIslandChestStack(
                profile,
                new ItemStack(Items.CHEST, 1),
                stack -> stack.copy(),
                summary
        );
        assertEquals(new DropDelivery.ChestDropResult(0, 0, 1), chestResult);
        assertEquals(0L, profile.getSackStorage().getCount("CHEST"));
        assertEquals(1L, profile.getStashStorage().getMaterialCount("CHEST"));

        // Customized / unstackable items skip Sacks and overflow into Item Stash with components intact
        ItemStack aotv = ItemRegistry.createStack("ASPECT_OF_THE_VOID");
        DropDelivery.ChestDropResult aotvResult = DropDelivery.routePrivateIslandChestStack(
                profile,
                aotv,
                stack -> stack.copy(),
                summary
        );
        assertEquals(new DropDelivery.ChestDropResult(0, 0, 1), aotvResult);
        assertEquals(1, profile.getStashStorage().itemEntryCount());
        assertEquals("ASPECT_OF_THE_VOID", ItemRegistry.resolveItemId(profile.getStashStorage().getItem(0)));

        ItemStack recombPearl = ItemRegistry.createStack("ENDER_PEARL");
        ItemData baseData = ItemData.readFrom(recombPearl);
        assertNotNull(baseData);
        ItemData.writeTo(recombPearl, baseData.toBuilder().recombobulated(true).build());
        DropDelivery.ChestDropResult recombResult = DropDelivery.routePrivateIslandChestStack(
                profile,
                recombPearl,
                stack -> stack.copy(),
                summary
        );
        assertEquals(new DropDelivery.ChestDropResult(0, 0, 1), recombResult);
        assertEquals(2, profile.getStashStorage().itemEntryCount());
        assertTrue(ItemData.readFrom(profile.getStashStorage().getItem(1)).recombobulated());

        assertEquals(10L, summary.getAddedToSacks());
        assertEquals(24L, summary.getAddedToInventory());
        assertEquals(31L, summary.getStashedMaterials());
        assertEquals(2L, summary.getStashedItems());
        assertEquals(33L, summary.totalStashed());
        assertTrue(summary.isProfileDirty());
        assertTrue(summary.isInventoryDirty());
    }

    @Test
    void privateIslandChestMatchAndAutoPickupGating() {
        assertTrue(DropDelivery.isPrivateIslandChestBlock(IslandId.PRIVATE_ISLAND, Blocks.CHEST));
        assertTrue(DropDelivery.isPrivateIslandChestBlock(IslandId.PRIVATE_ISLAND, Blocks.TRAPPED_CHEST));
        assertTrue(DropDelivery.isPrivateIslandChestBlock(
                IslandId.PRIVATE_ISLAND, Blocks.COPPER_CHEST.weathering().unaffected()));

        assertFalse(DropDelivery.isPrivateIslandChestBlock(IslandId.HUB, Blocks.CHEST));
        assertFalse(DropDelivery.isPrivateIslandChestBlock(IslandId.THE_END, Blocks.CHEST));
        assertFalse(DropDelivery.isPrivateIslandChestBlock(IslandId.CRIMSON_ISLE, Blocks.CHEST));
        assertFalse(DropDelivery.isPrivateIslandChestBlock(null, Blocks.CHEST));

        assertFalse(DropDelivery.isPrivateIslandChestBlock(IslandId.PRIVATE_ISLAND, Blocks.BARREL));
        assertFalse(DropDelivery.isPrivateIslandChestBlock(IslandId.PRIVATE_ISLAND, Blocks.ENDER_CHEST));
        assertFalse(DropDelivery.isPrivateIslandChestBlock(IslandId.PRIVATE_ISLAND, Blocks.STONE));

        assertEquals(DropDelivery.DeliveryMode.GROUND_DROP, DropDelivery.resolveMode(5));
        assertEquals(DropDelivery.DeliveryMode.AUTO_PICKUP, DropDelivery.resolveMode(6));
    }
}
