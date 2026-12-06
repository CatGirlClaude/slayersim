package catgirlclaude.slayersim.ui;

import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.ui.menu.HexEnchantLayout;
import catgirlclaude.slayersim.ui.menu.HexEnchantLayout.SortMode;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HexEnchantLayoutTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void levelSlotsMatchReferencePositionsAndNeverOverlapSideColumn() {
        assertArrayEquals(new int[]{23}, HexEnchantLayout.levelSlotsForMaxLevel(1));
        assertArrayEquals(new int[]{22, 24}, HexEnchantLayout.levelSlotsForMaxLevel(2));
        assertArrayEquals(new int[]{22, 23, 24}, HexEnchantLayout.levelSlotsForMaxLevel(3));
        assertArrayEquals(new int[]{22, 23, 24, 31}, HexEnchantLayout.levelSlotsForMaxLevel(4));
        assertArrayEquals(new int[]{22, 23, 24, 31, 32}, HexEnchantLayout.levelSlotsForMaxLevel(5));
        assertArrayEquals(new int[]{22, 23, 24, 31, 32, 33}, HexEnchantLayout.levelSlotsForMaxLevel(6));
        assertArrayEquals(new int[]{13, 14, 15, 22, 23, 24, 31}, HexEnchantLayout.levelSlotsForMaxLevel(7));
        assertArrayEquals(new int[]{13, 14, 15, 22, 23, 24, 31, 32}, HexEnchantLayout.levelSlotsForMaxLevel(8));
        assertArrayEquals(new int[]{13, 14, 15, 22, 23, 24, 31, 32, 33}, HexEnchantLayout.levelSlotsForMaxLevel(9));

        Set<Integer> allowedGrid = new HashSet<>();
        for (int slot : HexEnchantLayout.GRID_SLOTS) {
            allowedGrid.add(slot);
        }
        for (int max = 1; max <= 10; max++) {
            int[] slots = HexEnchantLayout.levelSlotsForMaxLevel(max);
            assertEquals(max, slots.length);
            Set<Integer> seen = new HashSet<>();
            for (int slot : slots) {
                assertTrue(allowedGrid.contains(slot), "Slot " + slot + " must be in GRID_SLOTS");
                assertTrue(seen.add(slot), "Duplicate slot " + slot + " for maxLevel=" + max);
                assertTrue(slot != 19 && slot != 28, "Slot must not overlap staged item or indicator");
            }
        }
    }

    @Test
    void sortModesCycleAndOrderEnchantsDeterministically() {
        assertEquals(SortMode.A_TO_Z, SortMode.MISSING_FIRST.next());
        assertEquals(SortMode.Z_TO_A, SortMode.A_TO_Z.next());
        assertEquals(SortMode.DEFAULT, SortMode.Z_TO_A.next());
        assertEquals(SortMode.MISSING_FIRST, SortMode.DEFAULT.next());
        assertEquals(SortMode.DEFAULT, SortMode.MISSING_FIRST.previous());

        ItemData data = ItemData.builder("TEST_SWORD")
                .enchant(Enchant.SHARPNESS, 7)
                .enchant(Enchant.SWARM, 5)
                .build();

        List<Enchant> missingFirst = HexEnchantLayout.filterAndSort(
                ItemCategory.SWORD, data, false, SortMode.MISSING_FIRST);
        assertEquals(Enchant.SHARPNESS, missingFirst.getLast(), "Applied enchant should move after missing enchants");
        assertTrue(missingFirst.indexOf(Enchant.SMITE) < missingFirst.indexOf(Enchant.SHARPNESS));

        List<Enchant> aToZ = HexEnchantLayout.filterAndSort(
                ItemCategory.SWORD, data, false, SortMode.A_TO_Z);
        for (int i = 1; i < aToZ.size(); i++) {
            assertTrue(aToZ.get(i - 1).getDisplayName().compareToIgnoreCase(aToZ.get(i).getDisplayName()) <= 0);
        }

        List<Enchant> zToA = HexEnchantLayout.filterAndSort(
                ItemCategory.SWORD, data, false, SortMode.Z_TO_A);
        for (int i = 1; i < zToA.size(); i++) {
            assertTrue(zToA.get(i - 1).getDisplayName().compareToIgnoreCase(zToA.get(i).getDisplayName()) >= 0);
        }

        List<Enchant> ultDefault = HexEnchantLayout.filterAndSort(
                ItemCategory.SWORD, data, true, SortMode.DEFAULT);
        assertTrue(ultDefault.stream().allMatch(Enchant::isUltimate));
        assertEquals(1, HexEnchantLayout.totalPages(ultDefault.size()));
    }

    @Test
    void paginationSplitsStandardWeaponEnchantsAcrossTwoPages() {
        ItemData empty = ItemData.builder("TEST_SWORD").build();
        List<Enchant> standard = HexEnchantLayout.filterAndSort(
                ItemCategory.SWORD, empty, false, SortMode.DEFAULT);
        assertTrue(standard.size() > HexEnchantLayout.ENCHANTS_PER_PAGE);
        assertEquals(2, HexEnchantLayout.totalPages(standard.size()));

        List<Enchant> page0 = HexEnchantLayout.slicePage(standard, 0);
        List<Enchant> page1 = HexEnchantLayout.slicePage(standard, 1);
        assertEquals(HexEnchantLayout.ENCHANTS_PER_PAGE, page0.size());
        assertEquals(standard.size() - HexEnchantLayout.ENCHANTS_PER_PAGE, page1.size());
    }

    @Test
    void conflictDetectionMatchesSkyblockRules() {
        ItemData swordData = ItemData.builder("TEST_SWORD")
                .enchant(Enchant.SHARPNESS, 7)
                .enchant(Enchant.EXECUTE, 6)
                .enchant(Enchant.FIRST_STRIKE, 5)
                .enchant(Enchant.SYPHON, 5)
                .enchant(Enchant.SWARM, 5)
                .build();

        assertEquals(List.of(), HexEnchantLayout.findActiveConflicts(Enchant.SMITE, swordData),
                "Sharpness and Smite must not conflict in modern SkyBlock");
        assertEquals(List.of(Enchant.EXECUTE), HexEnchantLayout.findActiveConflicts(Enchant.PROSECUTE, swordData));
        assertEquals(List.of(Enchant.FIRST_STRIKE), HexEnchantLayout.findActiveConflicts(Enchant.TRIPLE_STRIKE, swordData));
        assertEquals(List.of(Enchant.SYPHON), HexEnchantLayout.findActiveConflicts(Enchant.MANA_STEAL, swordData));
        assertEquals(List.of(Enchant.SWARM), HexEnchantLayout.findActiveConflicts(Enchant.SOUL_EATER, swordData));
        assertEquals(List.of(), HexEnchantLayout.findActiveConflicts(Enchant.SWARM, swordData));
    }

    @Test
    void everyEnchantProvidesDescriptionsAndIconsStayInValidRanges() {
        for (Enchant enchant : Enchant.values()) {
            List<Component> lvl1 = enchant.getDescriptionLines(1);
            List<Component> lvlMax = enchant.getDescriptionLines(enchant.getMaxLevel());
            assertFalse(lvl1.isEmpty(), "Missing level 1 description for " + enchant);
            assertFalse(lvlMax.isEmpty(), "Missing max level description for " + enchant);
            assertTrue(lvl1.stream().noneMatch(c -> c.getString().isBlank()),
                    "Blank description line in " + enchant);
        }

        for (String hash : List.of(MenuIcons.TEX_NEXT_PAGE, MenuIcons.TEX_PREV_PAGE)) {
            String decoded = new String(Base64.getDecoder().decode(MenuIcons.encodeSkinTextureBase64(hash)), StandardCharsets.UTF_8);
            assertEquals("{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/" + hash + "\"}}}", decoded);
        }

        for (char c : new char[]{
                SkyblockIcons.Pua.MOB_CUBIC,
                SkyblockIcons.Pua.MOB_SKELETAL,
                SkyblockIcons.Pua.MOB_WITHER
        }) {
            assertTrue(c >= SkyblockIcons.Pua.MOB_RANGE_START && c <= SkyblockIcons.Pua.MOB_RANGE_END);
        }
        assertTrue(Arrays.stream(HexEnchantLayout.GRID_SLOTS).noneMatch(s -> s == 17 || s == 35));
    }
}
