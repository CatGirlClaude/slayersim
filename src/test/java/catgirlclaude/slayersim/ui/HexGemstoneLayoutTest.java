package catgirlclaude.slayersim.ui;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.GemstoneQuality;
import catgirlclaude.slayersim.items.GemstoneSlot;
import catgirlclaude.slayersim.items.GemstoneType;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemLoreBuilder;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.items.Upgrade;
import catgirlclaude.slayersim.items.weapons.AspectOfTheVoidItem;
import catgirlclaude.slayersim.ui.menu.HexEnchantLayout;
import catgirlclaude.slayersim.ui.menu.HexGemstoneLayout;
import catgirlclaude.slayersim.ui.menu.HexGemstoneLayout.QualitySlotState;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HexGemstoneLayoutTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ItemRegistry.registerDefaults();
    }

    @Test
    void slotAndTypePositionsMatchReferenceLayoutsAndNeverOverlapSideColumn() {
        assertArrayEquals(new int[0], HexGemstoneLayout.slotPositions(0));
        assertArrayEquals(new int[]{23}, HexGemstoneLayout.slotPositions(1));
        assertArrayEquals(new int[]{22, 24}, HexGemstoneLayout.slotPositions(2));
        assertArrayEquals(new int[]{22, 23, 24}, HexGemstoneLayout.slotPositions(3));
        assertArrayEquals(new int[]{21, 22, 24, 25}, HexGemstoneLayout.slotPositions(4));
        assertArrayEquals(new int[]{21, 22, 23, 24, 25}, HexGemstoneLayout.slotPositions(5));

        assertArrayEquals(new int[0], HexGemstoneLayout.typePositions(0));
        assertArrayEquals(new int[]{23}, HexGemstoneLayout.typePositions(1));
        assertArrayEquals(new int[]{22, 24}, HexGemstoneLayout.typePositions(2));
        assertArrayEquals(new int[]{22, 23, 24}, HexGemstoneLayout.typePositions(3));
        assertArrayEquals(new int[]{21, 22, 24, 25}, HexGemstoneLayout.typePositions(4));
        assertArrayEquals(new int[]{21, 22, 23, 24, 25}, HexGemstoneLayout.typePositions(5));
        assertArrayEquals(new int[]{22, 23, 24, 31, 32, 33}, HexGemstoneLayout.typePositions(6));

        Set<Integer> allowedGrid = new HashSet<>();
        for (int slot : HexEnchantLayout.GRID_SLOTS) {
            allowedGrid.add(slot);
        }
        for (int count = 1; count <= 6; count++) {
            int[] slots = HexGemstoneLayout.slotPositions(count);
            assertEquals(count, slots.length);
            Set<Integer> seenSlots = new HashSet<>();
            for (int slot : slots) {
                assertTrue(allowedGrid.contains(slot), "Slot " + slot + " must be in GRID_SLOTS");
                assertTrue(seenSlots.add(slot), "Duplicate slot " + slot);
                assertTrue(slot != 19 && slot != 28);
            }

            int[] types = HexGemstoneLayout.typePositions(count);
            assertEquals(count, types.length);
            Set<Integer> seenTypes = new HashSet<>();
            for (int slot : types) {
                assertTrue(allowedGrid.contains(slot), "Type slot " + slot + " must be in GRID_SLOTS");
                assertTrue(seenTypes.add(slot), "Duplicate type slot " + slot);
                assertTrue(slot != 19 && slot != 28);
            }
        }
    }

    @Test
    void acceptedTypesRespectEveryGemstoneSlotType() {
        assertEquals(List.of(GemstoneType.RUBY),
                HexGemstoneLayout.acceptedTypes(GemstoneSlot.GemstoneSlotType.RUBY));
        assertEquals(List.of(GemstoneType.SAPPHIRE),
                HexGemstoneLayout.acceptedTypes(GemstoneSlot.GemstoneSlotType.SAPPHIRE));
        assertEquals(List.of(GemstoneType.AMETHYST),
                HexGemstoneLayout.acceptedTypes(GemstoneSlot.GemstoneSlotType.AMETHYST));
        assertEquals(List.of(GemstoneType.JASPER),
                HexGemstoneLayout.acceptedTypes(GemstoneSlot.GemstoneSlotType.JASPER));
        assertEquals(List.of(GemstoneType.ONYX),
                HexGemstoneLayout.acceptedTypes(GemstoneSlot.GemstoneSlotType.ONYX));
        assertEquals(List.of(GemstoneType.OPAL),
                HexGemstoneLayout.acceptedTypes(GemstoneSlot.GemstoneSlotType.OPAL));

        assertEquals(List.of(GemstoneType.SAPPHIRE, GemstoneType.JASPER, GemstoneType.ONYX),
                HexGemstoneLayout.acceptedTypes(GemstoneSlot.GemstoneSlotType.OFFENSIVE));
        assertEquals(List.of(GemstoneType.RUBY, GemstoneType.AMETHYST, GemstoneType.OPAL),
                HexGemstoneLayout.acceptedTypes(GemstoneSlot.GemstoneSlotType.DEFENSIVE));
        assertEquals(
                List.of(GemstoneType.RUBY, GemstoneType.AMETHYST, GemstoneType.SAPPHIRE,
                        GemstoneType.JASPER, GemstoneType.ONYX, GemstoneType.OPAL),
                HexGemstoneLayout.acceptedTypes(GemstoneSlot.GemstoneSlotType.COMBAT));
        assertEquals(
                List.of(GemstoneType.RUBY, GemstoneType.AMETHYST, GemstoneType.SAPPHIRE,
                        GemstoneType.JASPER, GemstoneType.ONYX, GemstoneType.OPAL),
                HexGemstoneLayout.acceptedTypes(GemstoneSlot.GemstoneSlotType.UNIVERSAL));
    }

    @Test
    void resolveQualityStateDetectsAvailableAppliedAndBlockedStates() {
        assertEquals(QualitySlotState.AVAILABLE,
                HexGemstoneLayout.resolveQualityState(null, GemstoneType.SAPPHIRE, GemstoneQuality.FINE));

        ItemData.AppliedGemstone fineSapphire = new ItemData.AppliedGemstone(
                0, GemstoneType.SAPPHIRE, GemstoneQuality.FINE
        );
        assertEquals(QualitySlotState.APPLIED,
                HexGemstoneLayout.resolveQualityState(fineSapphire, GemstoneType.SAPPHIRE, GemstoneQuality.FINE));
        assertEquals(QualitySlotState.BLOCKED_BY_OTHER,
                HexGemstoneLayout.resolveQualityState(fineSapphire, GemstoneType.SAPPHIRE, GemstoneQuality.PERFECT));
        assertEquals(QualitySlotState.BLOCKED_BY_OTHER,
                HexGemstoneLayout.resolveQualityState(fineSapphire, GemstoneType.JASPER, GemstoneQuality.FINE));
    }

    @Test
    void removalAndBazaarCostsMatchSkyblockAndFreeHexRules() {
        SkyblockProfile profile = SkyblockProfile.createDefault();
        assertTrue(profile.isFreeHexMode());
        for (GemstoneQuality q : GemstoneQuality.values()) {
            assertEquals(0.0, HexGemstoneLayout.removalCoinCost(profile, q), 1e-6);
            assertEquals(0.0, HexGemstoneLayout.bazaarCoinCost(profile, q), 1e-6);
            assertTrue(HexGemstoneLayout.tryChargeRemoval(profile, q));
            assertTrue(HexGemstoneLayout.tryChargeBazaar(profile, q));
        }

        profile.setFreeHexMode(false);
        assertEquals(1.0, HexGemstoneLayout.removalCoinCost(profile, GemstoneQuality.ROUGH), 1e-6);
        assertEquals(100.0, HexGemstoneLayout.removalCoinCost(profile, GemstoneQuality.FLAWED), 1e-6);
        assertEquals(10_000.0, HexGemstoneLayout.removalCoinCost(profile, GemstoneQuality.FINE), 1e-6);
        assertEquals(100_000.0, HexGemstoneLayout.removalCoinCost(profile, GemstoneQuality.FLAWLESS), 1e-6);
        assertEquals(500_000.0, HexGemstoneLayout.removalCoinCost(profile, GemstoneQuality.PERFECT), 1e-6);

        assertEquals("1 Coin", HexGemstoneLayout.formatCoins(1.0));
        assertEquals("10,000 Coins", HexGemstoneLayout.formatCoins(10_000.0));
        assertEquals("500,000 Coins", HexGemstoneLayout.formatCoins(500_000.0));

        profile.setPurse(10_000.0);
        assertTrue(HexGemstoneLayout.canRemove(profile, GemstoneQuality.FINE));
        assertFalse(HexGemstoneLayout.canRemove(profile, GemstoneQuality.FLAWLESS));
        assertTrue(HexGemstoneLayout.tryChargeRemoval(profile, GemstoneQuality.FINE));
        assertEquals(0.0, profile.getPurse(), 1e-6);
        assertFalse(HexGemstoneLayout.tryChargeRemoval(profile, GemstoneQuality.ROUGH));

        profile.setPurse(2_500.0);
        assertTrue(HexGemstoneLayout.tryChargeBazaar(profile, GemstoneQuality.FLAWED));
        assertEquals(0.0, profile.getPurse(), 1e-6);
        assertFalse(HexGemstoneLayout.tryChargeBazaar(profile, GemstoneQuality.FINE));
    }

    @Test
    void everyGemstoneTypeAndQualityMapsToRegisteredItemWithModelLoreAndGlint() {
        for (GemstoneType type : GemstoneType.values()) {
            for (GemstoneQuality quality : GemstoneQuality.values()) {
                String gemId = HexGemstoneLayout.gemstoneItemId(type, quality);
                assertNotNull(gemId);
                SkyblockItem gemItem = ItemRegistry.get(gemId);
                assertNotNull(gemItem, "Missing registered gemstone item: " + gemId);
                assertNotNull(gemItem.getItemModelId(), "Missing item model: " + gemId);
                assertEquals("hypixel_skyblock", gemItem.getItemModelId().getNamespace());
                assertFalse(gemItem.getExtraLore(gemItem.createDefaultData()).isEmpty(),
                        "Missing collection lore for " + gemId);
                assertEquals(quality == GemstoneQuality.PERFECT, gemItem.hasGlint(),
                        "Unexpected glint state for " + gemId);
                assertEquals(quality.getRarity(), gemItem.getBaseRarity(),
                        "Unexpected rarity for " + gemId);
            }
        }
    }

    @Test
    void sapphireStatsAndLoreFormattingMatchGui399And400References() {
        double[] expectedEpicSapphire = {5.0, 7.0, 10.0, 14.0, 20.0};
        GemstoneQuality[] qualities = GemstoneQuality.values();
        for (int i = 0; i < qualities.length; i++) {
            assertEquals(
                    expectedEpicSapphire[i],
                    Upgrade.getGemstoneStatValue(GemstoneType.SAPPHIRE, qualities[i], Rarity.EPIC),
                    1e-6
            );
        }

        List<Component> appliedLines = HexGemstoneLayout.buildGrantsLines(
                GemstoneType.SAPPHIRE, GemstoneQuality.FINE, Rarity.EPIC, true);
        assertEquals(1, appliedLines.size());
        assertEquals("Grants +10" + SkyblockIcons.INTELLIGENCE + " Intelligence.",
                appliedLines.getFirst().getString());

        List<Component> unappliedShort = HexGemstoneLayout.buildGrantsLines(
                GemstoneType.SAPPHIRE, GemstoneQuality.FLAWED, Rarity.EPIC, false);
        assertEquals(1, unappliedShort.size());
        assertEquals("Grants +7" + SkyblockIcons.INTELLIGENCE + " Intelligence when applied.",
                unappliedShort.getFirst().getString());

        List<Component> unappliedWrapped = HexGemstoneLayout.buildGrantsLines(
                GemstoneType.SAPPHIRE, GemstoneQuality.FINE, Rarity.EPIC, false);
        assertEquals(2, unappliedWrapped.size());
        assertEquals("Grants +10" + SkyblockIcons.INTELLIGENCE + " Intelligence when",
                unappliedWrapped.get(0).getString());
        assertEquals("applied.", unappliedWrapped.get(1).getString());

        List<Component> warning = HexGemstoneLayout.buildBlockedWarningLines(
                new ItemData.AppliedGemstone(0, GemstoneType.SAPPHIRE, GemstoneQuality.FINE)
        );
        assertEquals(List.of(
                "This slot currently has a " + SkyblockIcons.INTELLIGENCE + " Fine",
                "Sapphire Gemstone applied! You must",
                "remove it before applying this",
                "Gemstone!"
        ), warning.stream().map(Component::getString).toList());

        SkyblockItem aotv = ItemRegistry.get(AspectOfTheVoidItem.ID);
        assertNotNull(aotv);
        List<Component> lore = ItemLoreBuilder.buildLoreLines(new ItemDef(aotv, aotv.createDefaultData()));
        Component gemLine = lore.stream()
                .filter(c -> c.getString().startsWith("Gemstones: "))
                .findFirst().orElseThrow();
        List<TextColor> colors = new ArrayList<>();
        gemLine.visit((style, str) -> {
            if (!str.isEmpty()) {
                colors.add(style.getColor());
            }
            return java.util.Optional.empty();
        }, net.minecraft.network.chat.Style.EMPTY);
        // "Gemstones: " (GRAY), "[" (DARK_GRAY), "" (GRAY), "]" (DARK_GRAY)
        assertEquals(List.of(
                TextColor.fromLegacyFormat(ChatFormatting.GRAY),
                TextColor.fromLegacyFormat(ChatFormatting.DARK_GRAY),
                TextColor.fromLegacyFormat(ChatFormatting.GRAY),
                TextColor.fromLegacyFormat(ChatFormatting.DARK_GRAY)
        ), colors);
    }
}
