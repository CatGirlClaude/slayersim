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
import catgirlclaude.slayersim.ui.menu.CatalogModel.CatalogViewState;
import catgirlclaude.slayersim.ui.menu.CatalogModel.SortMode;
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
import java.util.Set;
import java.util.stream.Collectors;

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
        // Removed M1-M4 alias cleanly to F4-F7
        assertEquals(DungeonFloor.F4, DungeonFloor.fromCode("M1"));
        assertEquals(DungeonFloor.F5, DungeonFloor.fromCode("M2"));
        assertEquals(DungeonFloor.F6, DungeonFloor.fromCode("M3"));
        assertEquals(DungeonFloor.F7, DungeonFloor.fromCode("M4"));
        assertEquals(DungeonFloor.F1, DungeonFloor.ENTRANCE.next());
        assertEquals(DungeonFloor.M7, DungeonFloor.ENTRANCE.previous());

        for (DungeonFloor df : DungeonFloor.values()) {
            assertFalse(df.getCode().matches("M[1-4]"), "M1-M4 must not exist in DungeonFloor");
        }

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
        assertTrue(helmet instanceof SkeletonMasterArmorItem);
        SkeletonMasterArmorItem sm = (SkeletonMasterArmorItem) helmet;
        assertFalse(sm.getObtainableDungeonFloors().contains(DungeonFloor.ENTRANCE));
        assertFalse(sm.getObtainableDungeonFloors().contains(DungeonFloor.F1));
        assertTrue(sm.getObtainableDungeonFloors().contains(DungeonFloor.F2));
        assertTrue(sm.getObtainableDungeonFloors().contains(DungeonFloor.M7));

        ItemDef zeroBoost = new ItemDef(helmet, ItemData.builder("SKELETON_MASTER_HELMET")
                .dungeonFloor(DungeonFloor.F2).build());
        assertEquals(Rarity.EPIC, zeroBoost.effectiveRarity());
        assertEquals(105.0, zeroBoost.computeBaseStats().get(Stat.HEALTH), 1e-6);

        ItemDef m7MaxBoost = new ItemDef(helmet, decoded);
        assertEquals(Rarity.LEGENDARY, m7MaxBoost.effectiveRarity());
        assertTrue(m7MaxBoost.computeBaseStats().get(Stat.HEALTH) > zeroBoost.computeBaseStats().get(Stat.HEALTH));

        List<String> loreLines = ItemLoreBuilder.buildLoreLines(m7MaxBoost).stream()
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

    @Test
    void dyedLeatherArmorsHaveAccurateColorsAndAllArmorSetsHaveCleanNamesAndGrouping() {
        SkyblockItem abyssalChest = ItemRegistry.get("ABYSSAL_CHESTPLATE");
        assertNotNull(abyssalChest);
        assertEquals(0x0E666D, abyssalChest.getLeatherColor());

        assertEquals(0xF7DA33, ItemRegistry.get("BLAZE_CHESTPLATE").getLeatherColor());
        assertEquals(0x00FF00, ItemRegistry.get("CACTUS_HELMET").getLeatherColor());
        assertEquals(0x331900, ItemRegistry.get("CANOPY_BOOTS").getLeatherColor());
        assertNull(ItemRegistry.get("LEATHER_HELMET").getLeatherColor());
        assertNull(ItemRegistry.get("FARM_SUIT_BOOTS").getLeatherColor());

        List<ArmorSetEntry> sets = CatalogModel.getArmorSets();
        Set<String> setIds = sets.stream().map(ArmorSetEntry::setId).collect(Collectors.toSet());
        assertTrue(setIds.contains("BLAZE"));
        assertTrue(setIds.contains("FROZEN_BLAZE"));
        assertTrue(setIds.contains("CANOPY"));
        assertTrue(setIds.contains("SHIMMERING_LIGHT"));
        assertTrue(setIds.contains("ZOMBIE"));
        assertTrue(setIds.contains("PERFECT_1"));
        assertTrue(setIds.contains("SALMON"));
        assertTrue(setIds.contains("SALMON_HAT"));

        for (ArmorSetEntry entry : sets) {
            assertFalse(entry.displayName().matches("^[A-Z0-9_]+$"),
                    "Armor entry must not use raw ID as displayName: " + entry.setId() + " -> " + entry.displayName());
            if ("ZOMBIE".equals(entry.setId())) {
                // Zombie Armor has no helmet -> prioritizes Chestplate
                assertEquals(ItemCategory.CHESTPLATE, entry.representativePiece().getCategory());
                assertEquals("Zombie Armor", entry.displayName());
            }
            if ("BLAZE".equals(entry.setId())) {
                assertEquals(4, entry.pieces().size());
                assertEquals("Blaze Armor", entry.displayName());
            }
            if ("FROZEN_BLAZE".equals(entry.setId())) {
                assertEquals(4, entry.pieces().size());
                assertEquals("Frozen Blaze Armor", entry.displayName());
            }
        }
    }

    @Test
    void armorSetDisplayRarityUsesHighestPieceAndPreviewCombinesStatsAndExcludesNoise() {
        // Mixed rarity set: Helmet UNCOMMON, Chestplate MYTHIC, Boots RARE -> displayRarity() = MYTHIC
        SkyblockItem helm = stubArmor("MIX_HELM", "Mix Helmet", ItemCategory.HELMET, Rarity.UNCOMMON);
        SkyblockItem chest = stubArmor("MIX_CHEST", "Mix Chestplate", ItemCategory.CHESTPLATE, Rarity.MYTHIC);
        SkyblockItem boots = stubArmor("MIX_BOOTS", "Mix Boots", ItemCategory.BOOTS, Rarity.RARE);
        ArmorSetEntry mixed = new ArmorSetEntry("MIX", "MIX", "Mix Armor", false, false, List.of(helm, chest, boots));
        assertEquals(Rarity.MYTHIC, mixed.displayRarity());
        assertEquals(helm, mixed.representativePiece());
        List<String> mixedLore = loreStrings(mixed);
        assertTrue(mixedLore.contains("MYTHIC ARMOR SET"));

        // Final Destination combined stats = 600 Health, 400 Defense, 400 Intelligence; no Piece Bonus; keeps Req
        ArmorSetEntry fd = CatalogModel.getArmorSets().stream()
                .filter(e -> "FINAL_DESTINATION".equals(e.setId()))
                .findFirst().orElseThrow();
        List<String> fdLore = loreStrings(fd);
        assertTrue(fdLore.contains("Health: +600"));
        assertTrue(fdLore.contains("Defense: +400"));
        assertTrue(fdLore.contains("Intelligence: +400"));
        assertTrue(fdLore.stream().anyMatch(l -> l.startsWith("Full Set Bonus: Vivacious Darkness")));
        assertFalse(fdLore.stream().anyMatch(l -> l.contains("Piece Bonus:")));
        assertFalse(fdLore.stream().anyMatch(l -> l.contains("This item can be reforged")));
        assertTrue(fdLore.stream().anyMatch(l -> l.contains("Requires Enderman Slayer 3")));

        // Shadow Assassin: no Piece Bonus: Pursuit
        ArmorSetEntry sa = CatalogModel.getArmorSets().stream()
                .filter(e -> ShadowAssassinArmorItem.BASE_SET_ID.equals(e.setId()))
                .findFirst().orElseThrow();
        List<String> saLore = loreStrings(sa);
        assertTrue(saLore.contains("Health: +735"));
        assertTrue(saLore.stream().anyMatch(l -> l.startsWith("Full Set Bonus: Shadow Assassin")));
        assertFalse(saLore.stream().anyMatch(l -> l.contains("Piece Bonus:")));

        // Skeleton Master: stat range (1% F2 to 50% M7), no per-piece 5% arrow line, keeps Full Set Bonus + req
        ArmorSetEntry skel = CatalogModel.getArmorSets().stream()
                .filter(e -> SkeletonMasterArmorItem.SET_ID.equals(e.setId()))
                .findFirst().orElseThrow();
        List<String> skelLore = loreStrings(skel);
        assertTrue(skelLore.stream().anyMatch(l -> l.startsWith("Health: +") && l.contains("-")));
        assertTrue(skelLore.stream().anyMatch(l -> l.startsWith("Crit Damage: +") && l.contains("-")));
        assertTrue(skelLore.stream().anyMatch(l -> l.startsWith("Full Set Bonus: Skeleton Master")));
        assertFalse(skelLore.stream().anyMatch(l -> l.contains("arrows by 5%")));
        assertTrue(skelLore.stream().anyMatch(l -> l.contains("Requires Catacombs Skill 12")));

        // Farmhand (FARM_SUIT): removes TIP!, keeps requirement, combines stats
        ArmorSetEntry farmSuit = CatalogModel.getArmorSets().stream()
                .filter(e -> "FARM_SUIT".equals(e.setId()))
                .findFirst().orElseThrow();
        List<String> farmSuitLore = loreStrings(farmSuit);
        assertFalse(farmSuitLore.stream().anyMatch(l -> l.contains("TIP!")));
        assertFalse(farmSuitLore.stream().anyMatch(l -> l.contains("This item can be reforged")));
        assertTrue(farmSuitLore.stream().anyMatch(l -> l.contains("Requires Farming Skill 3")));
        assertTrue(farmSuitLore.contains("Defense: +40"));
        assertTrue(farmSuitLore.contains("Farming Fortune: +20"));

        // Perfect Tier I: removes "Right-click to view recipes!"
        ArmorSetEntry perfect = CatalogModel.getArmorSets().stream()
                .filter(e -> "PERFECT_1".equals(e.setId()))
                .findFirst().orElseThrow();
        List<String> perfectLore = loreStrings(perfect);
        assertFalse(perfectLore.stream().anyMatch(l -> l.contains("Right-click to view recipes")));
    }

    @Test
    void sortRarityFilterSearchAndFloorSelectorBehaveCorrectly() {
        List<ArmorSetEntry> allSets = CatalogModel.getArmorSets();

        List<ArmorSetEntry> az = CatalogModel.filterAndSortArmorSets(
                allSets, new CatalogViewState(0, SortMode.A_TO_Z, null, ""));
        List<ArmorSetEntry> za = CatalogModel.filterAndSortArmorSets(
                allSets, new CatalogViewState(0, SortMode.Z_TO_A, null, ""));
        assertEquals(allSets.size(), az.size());
        assertEquals(allSets.size(), za.size());
        assertTrue(az.getFirst().displayName().compareToIgnoreCase(za.getFirst().displayName()) < 0);

        List<ArmorSetEntry> byRarity = CatalogModel.filterAndSortArmorSets(
                allSets, new CatalogViewState(0, SortMode.RARITY, null, ""));
        for (int i = 1; i < byRarity.size(); i++) {
            assertTrue(byRarity.get(i - 1).displayRarity().ordinal() >= byRarity.get(i).displayRarity().ordinal());
        }

        List<ArmorSetEntry> onlyLegendary = CatalogModel.filterAndSortArmorSets(
                allSets, new CatalogViewState(0, SortMode.A_TO_Z, Rarity.LEGENDARY, ""));
        assertFalse(onlyLegendary.isEmpty());
        assertTrue(onlyLegendary.stream().allMatch(e -> e.displayRarity() == Rarity.LEGENDARY));

        List<ArmorSetEntry> searchFd = CatalogModel.filterAndSortArmorSets(
                allSets, new CatalogViewState(0, SortMode.A_TO_Z, null, "final dest"));
        assertEquals(1, searchFd.size());
        assertEquals("FINAL_DESTINATION", searchFd.getFirst().setId());

        // Floor selector lore: no brackets, no Entrance/F1/M1-M4 for Skeleton Master
        ArmorSetEntry skel = allSets.stream()
                .filter(e -> SkeletonMasterArmorItem.SET_ID.equals(e.setId()))
                .findFirst().orElseThrow();
        List<String> floorLore = SandboxCatalogGui.buildFloorSelectorLore(skel.obtainableFloors(), DungeonFloor.F4)
                .stream().map(Component::getString).toList();
        String combinedFloors = String.join(" | ", floorLore);
        assertFalse(combinedFloors.contains("["));
        assertFalse(combinedFloors.contains("]"));
        assertFalse(combinedFloors.contains("M1"));
        assertFalse(combinedFloors.contains("M2"));
        assertFalse(combinedFloors.contains("M3"));
        assertFalse(combinedFloors.contains("M4"));
        assertFalse(combinedFloors.contains("F1"));
        assertTrue(combinedFloors.contains("F2"));
        assertTrue(combinedFloors.contains("M7"));

        assertEquals(25, SandboxCatalogGui.parseStatBoostInput("25%"));
        assertEquals(50, SandboxCatalogGui.parseStatBoostInput("99"));
        assertEquals(1, SandboxCatalogGui.parseStatBoostInput("0"));
        assertNull(SandboxCatalogGui.parseStatBoostInput("abc"));
    }

    private static List<String> loreStrings(ArmorSetEntry entry) {
        return CatalogModel.buildArmorSetPreviewLore(entry).stream().map(Component::getString).toList();
    }

    private static SkyblockItem stubArmor(String id, String name, ItemCategory cat, Rarity rarity) {
        return new SkyblockItem() {
            @Override public String getSkyblockId() { return id; }
            @Override public String getDisplayName() { return name; }
            @Override public Item getVanillaItem() { return Items.IRON_HELMET; }
            @Override public Rarity getBaseRarity() { return rarity; }
            @Override public ItemCategory getCategory() { return cat; }
            @Override public StatBlock getBaseStats() { return StatBlock.empty(); }
        };
    }
}
