package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.items.DungeonFloor;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemLoreBuilder;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.items.armor.ShadowAssassinArmorItem;
import catgirlclaude.slayersim.items.armor.SkeletonMasterArmorItem;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.ui.menu.CatalogModel.ArmorSetEntry;
import catgirlclaude.slayersim.ui.menu.CatalogModel.CatalogCategory;
import catgirlclaude.slayersim.ui.menu.CatalogModel.UpgradeFamily;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatalogModelTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ItemRegistry.registerDefaults();
    }

    @Test
    void dungeonFloorAndItemDataRoundTripAndScaleStats() {
        assertEquals(DungeonFloor.F7, DungeonFloor.fromCode("f7"));
        assertEquals(DungeonFloor.M7, DungeonFloor.fromCode("M7"));
        assertEquals(DungeonFloor.F1, DungeonFloor.ENTRANCE.next());
        assertEquals(DungeonFloor.M7, DungeonFloor.ENTRANCE.previous());

        ItemData original = ItemData.builder("SKELETON_MASTER_HELMET")
                .dungeonStatBoost(75) // clamped to 50
                .dungeonFloor(DungeonFloor.M7)
                .build();
        assertEquals(50, original.dungeonStatBoost());

        CompoundTag tag = original.toTag();
        ItemData decoded = ItemData.fromTag(tag);
        assertNotNull(decoded);
        assertEquals(50, decoded.dungeonStatBoost());
        assertEquals(DungeonFloor.M7, decoded.dungeonFloor());

        SkyblockItem helmet = ItemRegistry.get("SKELETON_MASTER_HELMET");
        assertNotNull(helmet);

        ItemDef zeroBoost = new ItemDef(helmet, ItemData.builder("SKELETON_MASTER_HELMET").build());
        assertEquals(Rarity.EPIC, zeroBoost.effectiveRarity());
        assertEquals(105.0, zeroBoost.computeBaseStats().get(Stat.HEALTH), 1e-6);

        ItemDef maxBoost = new ItemDef(helmet, decoded);
        assertEquals(Rarity.LEGENDARY, maxBoost.effectiveRarity());
        assertEquals(157.5, maxBoost.computeBaseStats().get(Stat.HEALTH), 1e-6);
        assertEquals(82.5, maxBoost.computeBaseStats().get(Stat.DEFENSE), 1e-6);

        List<String> loreLines = ItemLoreBuilder.buildLoreLines(maxBoost).stream()
                .map(Component::getString)
                .toList();
        assertFalse(loreLines.stream().anyMatch(l -> l.contains("Item Quality:")));
        assertFalse(loreLines.stream().anyMatch(l -> l.contains("Floor of Origin:")));
    }

    @Test
    void catalogGroupsCategoriesUpgradeFamiliesFraggedAndDungeonArmor() {
        List<SkyblockItem> weapons = CatalogModel.getItemsForCategory(CatalogCategory.WEAPONS);
        assertTrue(weapons.stream().anyMatch(i -> i.getSkyblockId().equals("ATOMSPLIT_KATANA")));
        assertTrue(weapons.stream().anyMatch(i -> i.getSkyblockId().equals("JUJU_SHORTBOW")));

        List<SkyblockItem> upgrades = CatalogModel.getItemsForCategory(CatalogCategory.UPGRADES);
        assertTrue(upgrades.stream().anyMatch(i -> i.getSkyblockId().equals("MAGMA_URCHIN")));
        assertTrue(upgrades.stream().anyMatch(i -> i.getSkyblockId().equals("RECOMBOBULATOR_3000")));

        // Wheat family is collapsed to base WHEAT in COLLECTIONS category, with 3 tiers in submenu
        List<SkyblockItem> collections = CatalogModel.getItemsForCategory(CatalogCategory.COLLECTIONS);
        assertTrue(collections.stream().anyMatch(i -> i.getSkyblockId().equals("WHEAT")));
        assertFalse(collections.stream().anyMatch(i -> i.getSkyblockId().equals("ENCHANTED_WHEAT")));
        assertFalse(collections.stream().anyMatch(i -> i.getSkyblockId().equals("ENCHANTED_HAY_BLOCK")));

        UpgradeFamily wheatFamily = CatalogModel.findUpgradeFamily("WHEAT");
        assertNotNull(wheatFamily);
        assertEquals(List.of("WHEAT", "ENCHANTED_WHEAT", "ENCHANTED_HAY_BLOCK"), wheatFamily.itemIds());
        assertEquals(3, wheatFamily.resolveItems().size());

        // Armor sets: helmet representative, fragged Shadow Assassin immediately next to base Shadow Assassin
        List<ArmorSetEntry> armorSets = CatalogModel.getArmorSets();
        int baseIdx = -1;
        int fragIdx = -1;
        int skelIdx = -1;
        for (int i = 0; i < armorSets.size(); i++) {
            ArmorSetEntry entry = armorSets.get(i);
            boolean hasHelmet = entry.pieces().stream().anyMatch(p -> p.getCategory() == ItemCategory.HELMET);
            if (hasHelmet) {
                assertEquals(ItemCategory.HELMET, entry.representativePiece().getCategory());
            } else {
                assertTrue(entry.representativePiece().getCategory().isArmor());
            }
            if (ShadowAssassinArmorItem.BASE_SET_ID.equals(entry.setId())) {
                baseIdx = i;
            } else if (ShadowAssassinArmorItem.FRAGGED_SET_ID.equals(entry.setId())) {
                fragIdx = i;
            } else if (SkeletonMasterArmorItem.SET_ID.equals(entry.setId())) {
                skelIdx = i;
            }
        }
        assertTrue(baseIdx >= 0);
        assertEquals(baseIdx + 1, fragIdx, "Fragged set must appear directly next to base set");
        assertTrue(armorSets.get(fragIdx).fragged());
        assertTrue(skelIdx >= 0);
        assertTrue(armorSets.get(skelIdx).dungeonMobArmor());

        // Incomplete set fallback prefers chestplate/leggings/boots when no helmet exists
        SkyblockItem chestOnly = new SkyblockItem() {
            @Override public String getSkyblockId() { return "TEST_CHEST"; }
            @Override public String getDisplayName() { return "Test Chestplate"; }
            @Override public Item getVanillaItem() { return Items.IRON_CHESTPLATE; }
            @Override public Rarity getBaseRarity() { return Rarity.RARE; }
            @Override public ItemCategory getCategory() { return ItemCategory.CHESTPLATE; }
            @Override public StatBlock getBaseStats() { return StatBlock.empty(); }
        };
        ArmorSetEntry partial = new ArmorSetEntry("PARTIAL", "PARTIAL", "Partial Armor", false, false, List.of(chestOnly));
        assertEquals(chestOnly, partial.representativePiece());
    }

    @Test
    void shiftClickInventoryFillSkipsSkyblockMenuSlotEight() {
        boolean[] occupied = new boolean[36];
        occupied[0] = true;
        occupied[SkyblockMenuItem.HOTBAR_SLOT] = false; // even if marked empty in array, slot 8 is always skipped
        assertEquals(34, CatalogModel.countEmptyInventorySlotsExcludingMenu(occupied));

        occupied[SkyblockMenuItem.HOTBAR_SLOT] = true;
        assertEquals(34, CatalogModel.countEmptyInventorySlotsExcludingMenu(occupied));
    }

    @Test
    void cactusUpgradeFamilyStartsFromCactusAndCatalogHintsOmitUpgradedVersionsSummary() {
        SkyblockItem cactus = ItemRegistry.get("CACTUS");
        assertNotNull(cactus);
        assertEquals("Cactus", cactus.getDisplayName());
        assertEquals(Items.CACTUS, cactus.getVanillaItem());
        assertEquals(Rarity.COMMON, cactus.getBaseRarity());
        assertNull(ItemRegistry.get("INK_SACK-2"));

        UpgradeFamily cactusFamily = CatalogModel.findUpgradeFamily("CACTUS");
        assertNotNull(cactusFamily);
        assertEquals("Cactus", cactusFamily.displayName());
        assertEquals(List.of("CACTUS", "ENCHANTED_CACTUS_GREEN", "ENCHANTED_CACTUS"), cactusFamily.itemIds());
        assertEquals(cactusFamily, CatalogModel.findUpgradeFamily("ENCHANTED_CACTUS_GREEN"));
        assertEquals(cactusFamily, CatalogModel.findUpgradeFamily("ENCHANTED_CACTUS"));
        assertEquals(3, cactusFamily.resolveItems().size());

        List<SkyblockItem> collections = CatalogModel.getItemsForCategory(CatalogCategory.COLLECTIONS);
        assertTrue(collections.stream().anyMatch(i -> i.getSkyblockId().equals("CACTUS")));
        assertFalse(collections.stream().anyMatch(i -> i.getSkyblockId().equals("ENCHANTED_CACTUS_GREEN")));
        assertFalse(collections.stream().anyMatch(i -> i.getSkyblockId().equals("ENCHANTED_CACTUS")));
        assertFalse(collections.stream().anyMatch(i -> i.getSkyblockId().equals("INK_SACK-2")));

        List<String> familyHints = SandboxCatalogGui.buildCategoryPreviewHints(cactus, cactusFamily).stream()
                .map(Component::getString)
                .toList();
        assertFalse(familyHints.stream().anyMatch(line -> line.contains("Upgraded Versions")),
                "Category preview lore must not list Upgraded Versions");
        assertTrue(familyHints.stream().anyMatch(line -> line.contains("Choose upgraded version")));
    }

    @Test
    void collectionsAndMiscellaneousAreSeparatedAndPreviewStackShowsUpgradeCount() {
        assertEquals(7, CatalogCategory.values().length);

        List<SkyblockItem> collections = CatalogModel.getItemsForCategory(CatalogCategory.COLLECTIONS);
        List<SkyblockItem> misc = CatalogModel.getItemsForCategory(CatalogCategory.MISCELLANEOUS);

        // Collection items (including MISC-typed collection items) appear in COLLECTIONS only
        assertTrue(collections.stream().anyMatch(i -> i.getSkyblockId().equals("CARROT_ITEM")));
        assertTrue(collections.stream().anyMatch(i -> i.getSkyblockId().equals("WHEAT")));
        assertTrue(collections.stream().anyMatch(i -> i.getSkyblockId().equals("CACTUS")));
        assertTrue(collections.stream().anyMatch(i -> i.getSkyblockId().equals("HALF_EATEN_CARROT")));
        assertTrue(collections.stream().anyMatch(i -> i.getSkyblockId().equals("REFINED_MITHRIL")));
        assertFalse(collections.stream().anyMatch(i -> i.getSkyblockId().equals("ARROW_SWAPPER")));
        assertFalse(collections.stream().anyMatch(i -> i.getSkyblockId().equals("ANVIL")));
        assertFalse(collections.stream().anyMatch(i -> i.getSkyblockId().equals("APPLE")));
        assertFalse(collections.stream().anyMatch(i -> i.getSkyblockId().equals("AUTO_SMELTER")));

        // Miscellaneous items appear in MISCELLANEOUS only, without collection items
        assertTrue(misc.stream().anyMatch(i -> i.getSkyblockId().equals("ARROW_SWAPPER")));
        assertTrue(misc.stream().anyMatch(i -> i.getSkyblockId().equals("ANVIL")));
        assertTrue(misc.stream().anyMatch(i -> i.getSkyblockId().equals("APPLE")));
        assertTrue(misc.stream().anyMatch(i -> i.getSkyblockId().equals("AUTO_SMELTER")));
        assertFalse(misc.stream().anyMatch(i -> i.getSkyblockId().equals("CARROT_ITEM")));
        assertFalse(misc.stream().anyMatch(i -> i.getSkyblockId().equals("ENCHANTED_CARROT")));
        assertFalse(misc.stream().anyMatch(i -> i.getSkyblockId().equals("WHEAT")));
        assertFalse(misc.stream().anyMatch(i -> i.getSkyblockId().equals("HALF_EATEN_CARROT")));
        assertFalse(misc.stream().anyMatch(i -> i.getSkyblockId().equals("ENCHANTED_FERMENTED_SPIDER_EYE")));

        assertEquals(CatalogCategory.COLLECTIONS, CatalogModel.classify(ItemRegistry.get("CARROT_ITEM")));
        assertEquals(CatalogCategory.COLLECTIONS, CatalogModel.classify(ItemRegistry.get("HALF_EATEN_CARROT")));
        assertEquals(CatalogCategory.MISCELLANEOUS, CatalogModel.classify(ItemRegistry.get("ARROW_SWAPPER")));
        assertEquals(CatalogCategory.MISCELLANEOUS, CatalogModel.classify(null));

        // Carrot upgrade family collapsed & preview stack size = 3
        assertFalse(collections.stream().anyMatch(i -> i.getSkyblockId().equals("ENCHANTED_CARROT")));
        assertFalse(collections.stream().anyMatch(i -> i.getSkyblockId().equals("ENCHANTED_GOLDEN_CARROT")));
        SkyblockItem carrot = ItemRegistry.get("CARROT_ITEM");
        assertNotNull(carrot);
        UpgradeFamily carrotFamily = CatalogModel.findUpgradeFamily("CARROT_ITEM");
        assertNotNull(carrotFamily);
        assertEquals(List.of("CARROT_ITEM", "ENCHANTED_CARROT", "ENCHANTED_GOLDEN_CARROT"), carrotFamily.itemIds());
        assertEquals(3, CatalogModel.getPreviewStackCount(carrotFamily));
        assertTrue(SandboxCatalogGui.buildCategoryPreviewHints(carrot, carrotFamily).stream()
                .map(Component::getString)
                .anyMatch(line -> line.contains("Choose upgraded version")));

        // Other upgrade family sizes (2, 4, 6, 60)
        assertEquals(2, CatalogModel.getPreviewStackCount(CatalogModel.findUpgradeFamily("SAND")));
        assertEquals(4, CatalogModel.getPreviewStackCount(CatalogModel.findUpgradeFamily("SUGAR_CANE")));
        assertEquals(6, CatalogModel.getPreviewStackCount(CatalogModel.findUpgradeFamily("BROWN_MUSHROOM")));
        UpgradeFamily gemFamily = CatalogModel.findUpgradeFamily("ROUGH_RUBY_GEM");
        assertNotNull(gemFamily);
        assertEquals(60, CatalogModel.getPreviewStackCount(gemFamily));

        // Non-family item has preview stack count 1
        SkyblockItem arrowSwapper = ItemRegistry.get("ARROW_SWAPPER");
        assertNotNull(arrowSwapper);
        assertNull(CatalogModel.findUpgradeFamily("ARROW_SWAPPER"));
        assertEquals(1, CatalogModel.getPreviewStackCount(null));

        // Clamping bounds: empty/unresolved -> 1, >99 -> 99
        UpgradeFamily emptyFamily = new UpgradeFamily("empty", "Empty", List.of("NONEXISTENT_ID"));
        assertEquals(1, CatalogModel.getPreviewStackCount(emptyFamily));
        UpgradeFamily oversizedFamily = new UpgradeFamily("oversized", "Oversized", Collections.nCopies(120, "CARROT_ITEM"));
        assertEquals(99, CatalogModel.getPreviewStackCount(oversizedFamily));

        // 2-tier upgrade families are spaced 1 slot apart (21, 23); other counts remain contiguous
        assertArrayEquals(new int[]{21, 23}, SandboxCatalogGui.upgradeTierRowSlots(2));
        assertArrayEquals(new int[]{21, 22, 23}, SandboxCatalogGui.upgradeTierRowSlots(3));
        assertArrayEquals(new int[]{20, 21, 22, 23, 24}, SandboxCatalogGui.upgradeTierRowSlots(5));
    }
}
