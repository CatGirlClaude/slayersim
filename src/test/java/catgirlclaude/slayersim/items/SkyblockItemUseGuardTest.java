package catgirlclaude.slayersim.items;

import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkyblockItemUseGuardTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        if (!Items.AIR.builtInRegistryHolder().areComponentsBound()) {
            BuiltInRegistries.DATA_COMPONENT_INITIALIZERS
                    .build(VanillaRegistries.createLookup())
                    .forEach(DataComponentInitializers.PendingComponents::apply);
        }
        ItemRegistry.registerDefaults();
    }

    private static SkyblockItem requireItem(String id) {
        SkyblockItem item = ItemRegistry.get(id);
        assertNotNull(item, "Expected registered SkyblockItem: " + id);
        return item;
    }

    @Test
    void everyEnchantedOrGlintedItemIsBlockedFromAccidentalPlacementAndUse() {
        int checked = 0;
        for (SkyblockItem item : ItemRegistry.allItems()) {
            String id = item.getSkyblockId().toUpperCase(Locale.ROOT);
            if (!id.startsWith("ENCHANTED_") && !item.hasGlint()) {
                continue;
            }
            checked++;
            ItemDef def = new ItemDef(item, item.createDefaultData());
            assertTrue(SkyblockItemUseGuard.blocksBlockMutationWithItem(def),
                    "Enchanted/glinted item should block mutating block interactions: " + id);
            assertTrue(SkyblockItemUseGuard.blocksEntityUse(def),
                    "Enchanted/glinted item should block entity interactions: " + id);

            if (item.getCategory().isArmor()) {
                boolean isBlockItem = item.getVanillaItem() instanceof BlockItem;
                assertEquals(isBlockItem, SkyblockItemUseGuard.shouldEquipArmorOnBlockClick(def),
                        "BlockItem armor should equip on block click: " + id);
                assertEquals(isBlockItem, SkyblockItemUseGuard.blocksVanillaUseOn(def),
                        "BlockItem armor should block vanilla block placement on useOn: " + id);
                assertFalse(SkyblockItemUseGuard.blocksVanillaUse(def),
                        "Enchanted armor should still allow equipping in air: " + id);
                assertTrue(SkyblockItemUseGuard.allowsVanillaEquippable(def),
                        "Enchanted armor should allow EQUIPPABLE: " + id);
            } else if (item.getCategory() == ItemCategory.BOW) {
                assertTrue(SkyblockItemUseGuard.blocksVanillaUseOn(def),
                        "Enchanted/glinted bow should block vanilla useOn: " + id);
                assertFalse(SkyblockItemUseGuard.blocksVanillaUse(def),
                        "Regular BOW should allow drawing/shooting: " + id);
                assertFalse(SkyblockItemUseGuard.allowsVanillaEquippable(def),
                        "Bow must not allow EQUIPPABLE: " + id);
            } else {
                assertTrue(SkyblockItemUseGuard.blocksVanillaUseOn(def),
                        "Enchanted/glinted item should block vanilla useOn: " + id);
                assertTrue(SkyblockItemUseGuard.blocksVanillaUse(def),
                        "Non-armor enchanted/glinted item should block vanilla use: " + id);
                assertFalse(SkyblockItemUseGuard.allowsVanillaEquippable(def),
                        "Non-armor enchanted/glinted item must not allow EQUIPPABLE: " + id);
            }
        }
        assertTrue(checked >= 150, "Expected at least 150 enchanted/glinted items checked, saw " + checked);
    }

    @Test
    void customBlockAndSkullHelmetsEquipInsteadOfPlacing() {
        List<String> helmetIds = List.of(
                "FINAL_DESTINATION_HELMET",
                "SHADOW_ASSASSIN_HELMET",
                "FARM_ARMOR_HELMET",
                "LEAFLET_HELMET",
                "SEA_LANTERN_HAT",
                "SPONGE_HELMET",
                "CREEPER_HAT",
                "SKELETON_HAT",
                "ZOMBIE_HAT",
                "ENCHANTED_JACK_O_LANTERN"
        );
        for (String id : helmetIds) {
            SkyblockItem item = requireItem(id);
            ItemStack stack = item.createItemStack();
            ItemDef def = ItemRegistry.resolve(stack);
            assertNotNull(def);

            assertTrue(SkyblockItemUseGuard.shouldEquipArmorOnBlockClick(def), id);
            assertTrue(SkyblockItemUseGuard.blocksVanillaUseOn(def), id);
            assertTrue(SkyblockItemUseGuard.blocksBlockMutationWithItem(def), id);
            assertFalse(SkyblockItemUseGuard.blocksVanillaUse(def), id);
            assertTrue(SkyblockItemUseGuard.allowsVanillaEquippable(def), id);

            Equippable eq = stack.get(DataComponents.EQUIPPABLE);
            assertNotNull(eq, "Custom helmet must have EQUIPPABLE component: " + id);
            assertEquals(EquipmentSlot.HEAD, eq.slot(), id);
            assertTrue(eq.swappable(), id);
        }
    }

    @Test
    void standardArmorPiecesEquipNormallyWithoutWashingOrBlockMutation() {
        for (String id : List.of("FINAL_DESTINATION_CHESTPLATE", "SHADOW_ASSASSIN_BOOTS")) {
            SkyblockItem item = requireItem(id);
            ItemStack stack = item.createItemStack();
            ItemDef def = ItemRegistry.resolve(stack);
            assertNotNull(def);

            assertFalse(SkyblockItemUseGuard.shouldEquipArmorOnBlockClick(def), id);
            assertFalse(SkyblockItemUseGuard.blocksVanillaUseOn(def), id);
            assertTrue(SkyblockItemUseGuard.blocksBlockMutationWithItem(def), id);
            assertFalse(SkyblockItemUseGuard.blocksVanillaUse(def), id);
            assertTrue(SkyblockItemUseGuard.allowsVanillaEquippable(def), id);

            Equippable eq = stack.get(DataComponents.EQUIPPABLE);
            assertNotNull(eq, id);
            assertTrue(eq.assetId().isPresent(), "Standard armor should preserve vanilla assetId: " + id);
        }
    }

    @Test
    void nonHelmetPlayerHeadsCannotBePlacedOrEquippedAsHelmets() {
        List<String> nonHelmetHeads = List.of(
                "RECOMBOBULATOR_3000",
                "MAGMA_URCHIN",
                "PIGGY_BANK",
                "JUDGEMENT_CORE",
                "FIG_LOG",
                "ENCHANTED_FIG_LOG",
                "MEDIUM_BACKPACK",
                "DANGER_1_PORTAL"
        );
        for (String id : nonHelmetHeads) {
            SkyblockItem item = requireItem(id);
            ItemStack stack = item.createItemStack();
            ItemDef def = ItemRegistry.resolve(stack);
            assertNotNull(def);

            assertFalse(SkyblockItemUseGuard.shouldEquipArmorOnBlockClick(def), id);
            assertTrue(SkyblockItemUseGuard.blocksVanillaUseOn(def), id);
            assertTrue(SkyblockItemUseGuard.blocksVanillaUse(def), id);
            assertTrue(SkyblockItemUseGuard.blocksEntityUse(def), id);
            assertFalse(SkyblockItemUseGuard.allowsVanillaEquippable(def), id);
            assertFalse(stack.has(DataComponents.EQUIPPABLE),
                    "Non-helmet PLAYER_HEAD must not carry EQUIPPABLE component: " + id);
        }
    }

    @Test
    void enchantedConsumablesBlocksAndCustomItemsAreBlockedAndStripped() {
        List<String> blockedIds = List.of(
                "ENCHANTED_COBBLESTONE",
                "ENCHANTED_HAY_BLOCK",
                "ENCHANTED_BREAD",
                "ENCHANTED_ENDER_PEARL",
                "ENCHANTED_EGG",
                "ENCHANTED_BONE_MEAL",
                "ENCHANTED_LAVA_BUCKET",
                "ENCHANTED_WATER_LILY",
                "ENCHANTED_SEEDS",
                "ENCHANTED_STRING",
                "ENCHANTED_REDSTONE",
                "ENCHANTED_PUMPKIN",
                "ENCHANTED_FIREWORK_ROCKET",
                "ASPECT_OF_THE_VOID",
                "FROZEN_SCYTHE",
                "GLACIAL_SCYTHE",
                "PERSONAL_COMPACTOR_4000",
                "DANGER_1_TRAVEL_SCROLL",
                "GRAND_EXP_BOTTLE",
                "TRAINING_DUMMY",
                "NEW_BOTTLE_OF_JYRRE",
                "GOLDEN_APPLE-1",
                "SIMPLE_CARROT_CANDY",
                "PET_ITEM_SADDLE",
                "AUTO_SMELTER",
                "SMALL_ENCHANTED_CHEST",
                "CARPENTRY_BENCH",
                "HARD_STONE",
                "GLACITE",
                "HALF_EATEN_CARROT",
                "STONE_BRIDGE",
                "MIRRORED_WOOD",
                "MIRRORED_STRING",
                "TREECAPITATOR_AXE"
        );
        for (String id : blockedIds) {
            SkyblockItem item = requireItem(id);
            ItemStack stack = item.createItemStack();
            assertTrue(SkyblockItemUseGuard.blocksVanillaUseOn(stack), id);
            assertTrue(SkyblockItemUseGuard.blocksBlockMutationWithItem(stack), id);
            assertTrue(SkyblockItemUseGuard.blocksVanillaUse(stack), id);
            assertTrue(SkyblockItemUseGuard.blocksEntityUse(stack), id);
            assertFalse(stack.has(DataComponents.CONSUMABLE), id);
            assertFalse(stack.has(DataComponents.FOOD), id);
            assertFalse(stack.has(DataComponents.EQUIPPABLE), id);
        }
    }

    @Test
    void plainVanillaEquivalentAndRawVanillaStacksRemainUsable() {
        List<String> allowedIds = List.of(
                "COBBLESTONE",
                "DIRT",
                "WOOD",
                "LOG",
                "CHEST",
                "WORKBENCH",
                "TORCH",
                "SEEDS",
                "WATER_BUCKET",
                "LAVA_BUCKET",
                "WOOD_HOE",
                "ROOKIE_HOE",
                "ENDER_PEARL",
                "BREAD"
        );
        for (String id : allowedIds) {
            SkyblockItem item = requireItem(id);
            ItemStack stack = item.createItemStack();
            assertFalse(SkyblockItemUseGuard.blocksVanillaUseOn(stack), id);
            assertFalse(SkyblockItemUseGuard.blocksBlockMutationWithItem(stack), id);
            if (!"ROOKIE_HOE".equals(id)) {
                assertFalse(SkyblockItemUseGuard.blocksVanillaUse(stack), id);
                assertFalse(SkyblockItemUseGuard.blocksEntityUse(stack), id);
            } else {
                // ROOKIE_HOE has custom itemModel so only tilling (useOn/mutation) is allowed
                assertTrue(SkyblockItemUseGuard.blocksVanillaUse(stack), id);
                assertTrue(SkyblockItemUseGuard.blocksEntityUse(stack), id);
            }
        }

        ItemStack rawVanilla = new ItemStack(Items.COBBLESTONE);
        assertFalse(SkyblockItemUseGuard.blocksVanillaUseOn(rawVanilla));
        assertFalse(SkyblockItemUseGuard.blocksBlockMutationWithItem(rawVanilla));
        assertFalse(SkyblockItemUseGuard.blocksVanillaUse(rawVanilla));
        assertFalse(SkyblockItemUseGuard.blocksEntityUse(rawVanilla));
    }

    @Test
    void upgradedVanillaEquivalentItemIsBlocked() {
        ItemStack recombCobble = ItemRegistry.createStack("COBBLESTONE", b -> b.recombobulated(true));
        assertTrue(SkyblockItemUseGuard.blocksVanillaUseOn(recombCobble));
        assertTrue(SkyblockItemUseGuard.blocksBlockMutationWithItem(recombCobble));
        assertTrue(SkyblockItemUseGuard.blocksVanillaUse(recombCobble));
        assertTrue(SkyblockItemUseGuard.blocksEntityUse(recombCobble));
    }

    @Test
    void fishingRodsAndRegularBowsCanCastWhileBlockingUseOn() {
        for (String id : List.of("GRAPPLING_HOOK", "CHALLENGE_ROD")) {
            SkyblockItem rod = requireItem(id);
            ItemDef def = new ItemDef(rod, rod.createDefaultData());
            assertFalse(SkyblockItemUseGuard.blocksVanillaUse(def), id);
            assertTrue(SkyblockItemUseGuard.blocksVanillaUseOn(def), id);
        }

        List<SkyblockItem> regularBows = ItemRegistry.allItems().stream()
                .filter(i -> i.getCategory() == ItemCategory.BOW)
                .toList();
        assertFalse(regularBows.isEmpty(), "Expected at least one regular BOW item");
        for (SkyblockItem bow : regularBows) {
            ItemDef def = new ItemDef(bow, bow.createDefaultData());
            assertFalse(SkyblockItemUseGuard.blocksVanillaUse(def), bow.getSkyblockId());
            assertTrue(SkyblockItemUseGuard.blocksVanillaUseOn(def), bow.getSkyblockId());
        }
    }

    @Test
    void syncItemUseComponentsMigratesLegacyRawStacksIdempotently() {
        // Legacy RECOMBOBULATOR_3000 created with default PLAYER_HEAD EQUIPPABLE
        SkyblockItem recomb = requireItem("RECOMBOBULATOR_3000");
        ItemStack legacyRecomb = new ItemStack(recomb.getVanillaItem());
        ItemData.writeTo(legacyRecomb, recomb.createDefaultData());
        assertTrue(legacyRecomb.has(DataComponents.EQUIPPABLE));
        assertTrue(ItemLoreBuilder.syncItemUseComponents(legacyRecomb));
        assertFalse(legacyRecomb.has(DataComponents.EQUIPPABLE));
        assertFalse(ItemLoreBuilder.syncItemUseComponents(legacyRecomb));

        // Legacy FINAL_DESTINATION_HELMET
        SkyblockItem fdHelm = requireItem("FINAL_DESTINATION_HELMET");
        ItemStack legacyFdHelm = new ItemStack(fdHelm.getVanillaItem());
        ItemData.writeTo(legacyFdHelm, fdHelm.createDefaultData());
        legacyFdHelm.remove(DataComponents.EQUIPPABLE);
        assertTrue(ItemLoreBuilder.syncItemUseComponents(legacyFdHelm));
        Equippable fdEq = legacyFdHelm.get(DataComponents.EQUIPPABLE);
        assertNotNull(fdEq);
        assertEquals(EquipmentSlot.HEAD, fdEq.slot());
        assertTrue(fdEq.swappable());
        assertFalse(ItemLoreBuilder.syncItemUseComponents(legacyFdHelm));

        // Legacy FARM_ARMOR_HELMET (HAY_BLOCK)
        SkyblockItem farmHelm = requireItem("FARM_ARMOR_HELMET");
        ItemStack legacyFarmHelm = new ItemStack(farmHelm.getVanillaItem());
        ItemData.writeTo(legacyFarmHelm, farmHelm.createDefaultData());
        assertFalse(legacyFarmHelm.has(DataComponents.EQUIPPABLE));
        assertTrue(ItemLoreBuilder.syncItemUseComponents(legacyFarmHelm));
        Equippable farmEq = legacyFarmHelm.get(DataComponents.EQUIPPABLE);
        assertNotNull(farmEq);
        assertEquals(EquipmentSlot.HEAD, farmEq.slot());
        assertTrue(farmEq.swappable());
        assertFalse(ItemLoreBuilder.syncItemUseComponents(legacyFarmHelm));

        // Legacy ENCHANTED_BREAD with vanilla FOOD and CONSUMABLE components
        SkyblockItem enchBread = requireItem("ENCHANTED_BREAD");
        ItemStack legacyBread = new ItemStack(enchBread.getVanillaItem());
        ItemData.writeTo(legacyBread, enchBread.createDefaultData());
        assertTrue(legacyBread.has(DataComponents.CONSUMABLE));
        assertTrue(legacyBread.has(DataComponents.FOOD));
        assertTrue(ItemLoreBuilder.syncItemUseComponents(legacyBread));
        assertFalse(legacyBread.has(DataComponents.CONSUMABLE));
        assertFalse(legacyBread.has(DataComponents.FOOD));
        assertFalse(ItemLoreBuilder.syncItemUseComponents(legacyBread));
    }
}
