package catgirlclaude.slayersim.ui;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemLoreBuilder;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.Reforge;
import catgirlclaude.slayersim.items.SimpleSkyblockItem;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.items.armor.FinalDestinationArmorItem;
import catgirlclaude.slayersim.items.weapons.AspectOfTheVoidItem;
import catgirlclaude.slayersim.items.weapons.AtomsplitKatanaItem;
import catgirlclaude.slayersim.items.weapons.JujuShortbowItem;
import catgirlclaude.slayersim.items.utility.WandOfAtonementItem;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.menu.CatalogModel;
import catgirlclaude.slayersim.ui.menu.CatalogModel.CatalogCategory;
import catgirlclaude.slayersim.ui.menu.HexEnchantLayout;
import catgirlclaude.slayersim.ui.menu.HexReforgeLayout;
import catgirlclaude.slayersim.ui.menu.HexUpgradeRules;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HexReforgeLayoutTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ItemRegistry.registerDefaults();
    }

    @Test
    void allBasicAndStoneReforgesLoadWithValidStats() {
        long basicCount = Arrays.stream(Reforge.values()).filter(Reforge::isBasicReforge).count();
        long stoneCount = Arrays.stream(Reforge.values()).filter(Reforge::isReforgeStone).count();
        assertEquals(36, basicCount);
        assertEquals(41, stoneCount);

        for (Reforge r : Reforge.values()) {
            assertNotNull(r.getId());
            assertNotNull(r.getDisplayName());
            for (Rarity rarity : new Rarity[]{
                    Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE,
                    Rarity.EPIC, Rarity.LEGENDARY, Rarity.MYTHIC, Rarity.DIVINE
            }) {
                assertNotNull(r.getStats(rarity), "Missing stats map for " + r + " at " + rarity);
            }
        }
    }

    @Test
    void itemRestrictionsAndHeroicSwordOnlyAreEnforced() {
        SkyblockItem aote = ItemRegistry.get("ASPECT_OF_THE_END");
        SkyblockItem aotv = ItemRegistry.get(AspectOfTheVoidItem.ID);
        SkyblockItem atomsplit = ItemRegistry.get(AtomsplitKatanaItem.ID);
        SkyblockItem juju = ItemRegistry.get(JujuShortbowItem.ID);
        SkyblockItem wand = ItemRegistry.get(WandOfAtonementItem.ID);
        SkyblockItem fdHelm = ItemRegistry.get(FinalDestinationArmorItem.SET_ID + "_HELMET");
        SkyblockItem fdChest = ItemRegistry.get(FinalDestinationArmorItem.SET_ID + "_CHESTPLATE");
        SkyblockItem blazeDagger = new SimpleSkyblockItem(
                "MAWDUST_DAGGER", "Mawdust Dagger", net.minecraft.world.item.Items.BLAZE_ROD,
                Rarity.EPIC, ItemCategory.SWORD, "SWORD", false, null, List.of(), false);
        SkyblockItem cloak = ItemRegistry.get("VANQUISHED_GHAST_CLOAK");
        SkyblockItem belt = ItemRegistry.get("VANQUISHED_BLAZE_BELT");
        SkyblockItem necklace = ItemRegistry.get("VANQUISHED_MAGMA_NECKLACE");

        assertNotNull(aote);
        assertNotNull(aotv);
        assertNotNull(atomsplit);
        assertNotNull(juju);
        assertNotNull(wand);
        assertNotNull(fdHelm);
        assertNotNull(fdChest);
        assertNotNull(cloak);
        assertNotNull(belt);
        assertNotNull(necklace);

        assertTrue(Reforge.HEROIC.isApplicableTo(aotv));
        assertFalse(Reforge.HEROIC.isApplicableTo(juju));
        assertFalse(Reforge.HEROIC.isApplicableTo(wand));
        assertFalse(wand.isReforgeable());

        assertTrue(Reforge.WARPED.isApplicableTo(aote));
        assertTrue(Reforge.WARPED.isApplicableTo(aotv));
        assertFalse(Reforge.WARPED.isApplicableTo(atomsplit));

        assertTrue(Reforge.COLDFUSED.isApplicableTo(blazeDagger));
        assertFalse(Reforge.COLDFUSED.isApplicableTo(aotv));
        assertFalse(Reforge.COLDFUSED.isApplicableTo(atomsplit));

        assertTrue(Reforge.LOVING.isApplicableTo(fdChest));
        assertFalse(Reforge.LOVING.isApplicableTo(fdHelm));

        assertTrue(Reforge.RIDICULOUS.isApplicableTo(fdHelm));
        assertFalse(Reforge.RIDICULOUS.isApplicableTo(fdChest));

        assertTrue(Reforge.BLOOD_SOAKED.isApplicableTo(cloak));
        assertFalse(Reforge.BLOOD_SOAKED.isApplicableTo(belt));

        assertTrue(Reforge.BLOODSHOT.isApplicableTo(belt));
        assertFalse(Reforge.BLOODSHOT.isApplicableTo(necklace));
    }

    @Test
    void aotvHexReforgesMatchGui393LayoutAndOrder() {
        SkyblockItem aotv = ItemRegistry.get(AspectOfTheVoidItem.ID);
        assertNotNull(aotv);

        List<Reforge> stones = HexReforgeLayout.stonesForItem(aotv);
        assertEquals(List.of(
                Reforge.WITHERED,
                Reforge.FABLED,
                Reforge.BULKY,
                Reforge.WARPED,
                Reforge.DIRTY,
                Reforge.SUSPICIOUS,
                Reforge.FANGED
        ), stones);
        assertArrayEquals(new int[]{21, 22, 23, 24, 25, 31, 33}, HexReforgeLayout.stoneSlotsForCount(7));

        Set<Integer> allowedGrid = new HashSet<>();
        for (int slot : HexEnchantLayout.GRID_SLOTS) {
            allowedGrid.add(slot);
        }
        for (int count = 1; count <= HexReforgeLayout.STONES_PER_PAGE; count++) {
            int[] slots = HexReforgeLayout.stoneSlotsForCount(count);
            assertEquals(count, slots.length);
            Set<Integer> seen = new HashSet<>();
            for (int slot : slots) {
                assertTrue(allowedGrid.contains(slot), "Slot " + slot + " must stay in GRID_SLOTS");
                assertTrue(seen.add(slot), "Duplicate slot " + slot);
            }
        }
    }

    @Test
    void armorReforgeStonesPaginateAcrossTwoPages() {
        SkyblockItem fdChest = ItemRegistry.get(FinalDestinationArmorItem.SET_ID + "_CHESTPLATE");
        assertNotNull(fdChest);

        List<Reforge> stones = HexReforgeLayout.stonesForItem(fdChest);
        assertTrue(stones.size() > HexReforgeLayout.STONES_PER_PAGE);
        assertEquals(2, HexReforgeLayout.totalPages(stones.size()));

        List<Reforge> p0 = HexReforgeLayout.slicePage(stones, 0);
        List<Reforge> p1 = HexReforgeLayout.slicePage(stones, 1);
        assertEquals(HexReforgeLayout.STONES_PER_PAGE, p0.size());
        assertEquals(stones.size() - HexReforgeLayout.STONES_PER_PAGE, p1.size());
    }

    @Test
    void reforgeStoneApplyCostsScaleStrictlyByStoneRarityNotItemRarity() {
        assertEquals(5_000.0, Reforge.getApplyCostForStoneRarity(Rarity.COMMON), 1e-6);
        assertEquals(25_000.0, Reforge.getApplyCostForStoneRarity(Rarity.UNCOMMON), 1e-6);
        assertEquals(100_000.0, Reforge.getApplyCostForStoneRarity(Rarity.RARE), 1e-6);
        assertEquals(250_000.0, Reforge.getApplyCostForStoneRarity(Rarity.EPIC), 1e-6);
        assertEquals(500_000.0, Reforge.getApplyCostForStoneRarity(Rarity.LEGENDARY), 1e-6);
        assertEquals(1_000_000.0, Reforge.getApplyCostForStoneRarity(Rarity.MYTHIC), 1e-6);
        assertEquals(2_000_000.0, Reforge.getApplyCostForStoneRarity(Rarity.DIVINE), 1e-6);

        SkyblockProfile profile = SkyblockProfile.createDefault();
        profile.setFreeHexMode(false);

        // Dragon Claw is RARE -> 100k; Wither Blood is EPIC -> 250k; Dirt Bottle is UNCOMMON -> 25k;
        // Shriveled Cornea is LEGENDARY -> 500k (regardless of target item rarity).
        assertEquals(100_000.0, HexUpgradeRules.getReforgeStoneApplyCost(profile, Reforge.FABLED), 1e-6);
        assertEquals(250_000.0, HexUpgradeRules.getReforgeStoneApplyCost(profile, Reforge.WITHERED), 1e-6);
        assertEquals(25_000.0, HexUpgradeRules.getReforgeStoneApplyCost(profile, Reforge.DIRTY), 1e-6);
        assertEquals(500_000.0, HexUpgradeRules.getReforgeStoneApplyCost(profile, Reforge.BLOODSHOT), 1e-6);
        assertEquals(500.0, HexUpgradeRules.getBasicReforgeCost(profile), 1e-6);
    }

    @Test
    void randomBasicReforgeRollsOnlyBasicReforgesAndExcludesCurrent() {
        SkyblockItem aotv = ItemRegistry.get(AspectOfTheVoidItem.ID);
        SkyblockItem juju = ItemRegistry.get(JujuShortbowItem.ID);
        SkyblockItem fdHelm = ItemRegistry.get(FinalDestinationArmorItem.SET_ID + "_HELMET");
        SkyblockItem necklace = ItemRegistry.get("VANQUISHED_MAGMA_NECKLACE");
        SkyblockItem wand = ItemRegistry.get(WandOfAtonementItem.ID);
        assertNotNull(aotv);
        assertNotNull(juju);
        assertNotNull(fdHelm);
        assertNotNull(necklace);
        assertNotNull(wand);

        assertEquals(9, HexReforgeLayout.basicReforgesForItem(aotv).size());
        assertEquals(9, HexReforgeLayout.basicReforgesForItem(juju).size());
        assertEquals(9, HexReforgeLayout.basicReforgesForItem(fdHelm).size());
        assertEquals(9, HexReforgeLayout.basicReforgesForItem(necklace).size());
        assertTrue(HexReforgeLayout.basicReforgesForItem(wand).isEmpty());
        assertNull(HexReforgeLayout.rollRandomBasicReforge(wand, null, new Random(1)));

        Random rng = new Random(42);
        Set<Reforge> seen = new HashSet<>();
        Reforge current = Reforge.HEROIC;
        for (int i = 0; i < 200; i++) {
            Reforge rolled = HexReforgeLayout.rollRandomBasicReforge(aotv, current, rng);
            assertNotNull(rolled);
            assertTrue(rolled.isBasicReforge());
            assertTrue(rolled.isApplicableTo(aotv));
            assertNotEquals(current, rolled, "Must not re-roll the currently applied basic reforge");
            seen.add(rolled);
            current = rolled;
        }
        assertEquals(9, seen.size(), "Expected all 9 basic melee reforges to be reachable");
    }

    @Test
    void everyReforgeStoneRegistersInItemRegistryAndUpgradesCatalog() {
        for (Reforge reforge : Reforge.values()) {
            if (!reforge.isReforgeStone()) {
                continue;
            }
            SkyblockItem stone = ItemRegistry.get(reforge.getStoneItemId());
            assertNotNull(stone, "Missing registered reforge stone item: " + reforge.getStoneItemId());
            assertNotNull(stone.getItemModelId(), "Missing item model for stone: " + reforge.getStoneItemId());
            assertEquals("hypixel_skyblock", stone.getItemModelId().getNamespace());
            assertEquals(reforge.getStoneRarity(), stone.getBaseRarity(), reforge.getStoneItemId());
            assertFalse(stone.getExtraLore(stone.createDefaultData()).isEmpty(),
                    "Missing lore for stone: " + reforge.getStoneItemId());
            assertEquals(CatalogCategory.UPGRADES, CatalogModel.classify(stone),
                    "Stone should classify into UPGRADES: " + reforge.getStoneItemId());
        }
    }

    @Test
    void negativeReforgeStatsFormatWithoutPlusMinusAndCataPerfectBonusesApply() {
        SkyblockItem aotv = ItemRegistry.get(AspectOfTheVoidItem.ID);
        assertNotNull(aotv);

        ItemData oddData = aotv.createDefaultData().toBuilder().reforge(Reforge.ODD).build();
        List<String> oddLore = ItemLoreBuilder.buildLoreLines(new ItemDef(aotv, oddData)).stream()
                .map(Component::getString)
                .toList();
        assertTrue(oddLore.stream().anyMatch(l -> l.contains("(-32)")), "Expected (-32) for Epic Odd");
        assertTrue(oddLore.stream().noneMatch(l -> l.contains("+-")));

        assertEquals("-32" + SkyblockIcons.INTELLIGENCE + " Intelligence",
                MenuIcons.statBonusLine(Stat.INTELLIGENCE, -32).getString());
        assertEquals("-32 " + SkyblockIcons.INTELLIGENCE + " Intelligence",
                HexReforgeLayout.formatReforgeStatLine(Stat.INTELLIGENCE, -32).getString());

        // StatPipeline: Catacombs 50 grants +50 Strength (Withered) & +50 Crit Damage (Ancient),
        // and Perfect grants +2% Defense per piece.
        SkyblockProfile profile = SkyblockProfile.createDefault();
        profile.setSlayerXp(SlayerType.ENDERMAN, SlayerType.ENDERMAN.getXpForLevel(6));
        profile.setSkillXp(SkillType.COMBAT, SkillType.COMBAT.getXpForLevel(22));
        profile.setSkillXp(SkillType.DUNGEONEERING, SkillType.DUNGEONEERING.getXpForLevel(50));

        SkyblockItem atomsplit = ItemRegistry.get(AtomsplitKatanaItem.ID);
        SkyblockItem fdHelm = ItemRegistry.get(FinalDestinationArmorItem.SET_ID + "_HELMET");
        assertNotNull(atomsplit);
        assertNotNull(fdHelm);

        ItemDef witheredAtomsplit = new ItemDef(atomsplit,
                atomsplit.createDefaultData().toBuilder().reforge(Reforge.WITHERED).build());
        ItemDef ancientHelm = new ItemDef(fdHelm,
                fdHelm.createDefaultData().toBuilder().reforge(Reforge.ANCIENT).build());
        ItemDef perfectHelm = new ItemDef(fdHelm,
                fdHelm.createDefaultData().toBuilder().reforge(Reforge.PERFECT).build());

        StatPipeline.Accumulator acc = new StatPipeline.Accumulator();
        StatPipeline.contributeItemStats(profile, witheredAtomsplit, List.of(ancientHelm), List.of(), acc);
        StatBlock stats = StatPipeline.compute(StatBlock.basePlayerStats(), acc.getModifiers());

        // Atomsplit base Strength (100) + Withered Leg (135) + Cata 50 bonus (50) + Ancient Leg Strength (25) = 310
        assertEquals(310.0, stats.get(Stat.STRENGTH), 1e-4);

        StatPipeline.Accumulator perfAcc = new StatPipeline.Accumulator();
        StatPipeline.contributeItemStats(profile, null, List.of(perfectHelm), List.of(), perfAcc);
        StatBlock perfStats = StatPipeline.compute(StatBlock.basePlayerStats(), perfAcc.getModifiers());
        // FD Helm base def (100) + Perfect Leg def (80) = 180, * 1.02 = 183.6
        assertEquals(180.0 * 1.02, perfStats.get(Stat.DEFENSE), 1e-4);
    }
}
