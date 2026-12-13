package catgirlclaude.slayersim.stats;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.items.GemstoneQuality;
import catgirlclaude.slayersim.items.GemstoneSlot;
import catgirlclaude.slayersim.items.GemstoneType;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.Reforge;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.ui.menu.EquipmentGui;
import catgirlclaude.slayersim.ui.menu.StatsBreakdownModel;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StatsBreakdownModelTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void coversAll75StatsAcross8CategoriesWithoutDuplicates() {
        List<Stat> all = StatsBreakdownModel.allBreakdownStats();
        assertEquals(75, all.size());
        Set<Stat> unique = EnumSet.copyOf(all);
        assertEquals(75, unique.size());

        assertEquals(14, StatsBreakdownModel.statsForCategory(EquipmentGui.StatsCategory.COMBAT).size());
        assertEquals(10, StatsBreakdownModel.statsForCategory(EquipmentGui.StatsCategory.MINING).size());
        assertEquals(16, StatsBreakdownModel.statsForCategory(EquipmentGui.StatsCategory.FARMING).size());
        assertEquals(6, StatsBreakdownModel.statsForCategory(EquipmentGui.StatsCategory.FORAGING).size());
        assertEquals(5, StatsBreakdownModel.statsForCategory(EquipmentGui.StatsCategory.FISHING).size());
        assertEquals(9, StatsBreakdownModel.statsForCategory(EquipmentGui.StatsCategory.MISC).size());
        assertEquals(3, StatsBreakdownModel.statsForCategory(EquipmentGui.StatsCategory.HUNTING).size());
        assertEquals(12, StatsBreakdownModel.statsForCategory(EquipmentGui.StatsCategory.WISDOM).size());
    }

    @Test
    void compositeItemStatsMatchItemDefTotalAndFlattenCleanly() {
        SkyblockItem testSword = new SkyblockItem() {
            @Override public String getSkyblockId() { return "TEST_BREAKDOWN_SWORD"; }
            @Override public String getDisplayName() { return "Test Katana"; }
            @Override public Item getVanillaItem() { return null; }
            @Override public Rarity getBaseRarity() { return Rarity.LEGENDARY; }
            @Override public ItemCategory getCategory() { return ItemCategory.SWORD; }
            @Override public StatBlock getBaseStats() {
                return StatBlock.builder()
                        .set(Stat.DAMAGE, 200.0)
                        .set(Stat.STRENGTH, 100.0)
                        .set(Stat.CRIT_DAMAGE, 50.0)
                        .build();
            }
            @Override public List<GemstoneSlot.GemstoneSlotType> getGemstoneSlotTypes() {
                return List.of(GemstoneSlot.GemstoneSlotType.JASPER, GemstoneSlot.GemstoneSlotType.COMBAT);
            }
        };

        ItemData data = ItemData.builder("TEST_BREAKDOWN_SWORD")
                .reforge(Reforge.WITHERED.getId())
                .enchant(Enchant.CRITICAL.getId(), 6)
                .potatoBooks(15)
                .artOfWar(true)
                .gemstone(0, GemstoneType.JASPER, GemstoneQuality.PERFECT)
                .build();
        ItemDef def = new ItemDef(testSword, data);
        StatBlock expected = def.computeTotalStats();

        StatPipeline.Accumulator acc = new StatPipeline.Accumulator();
        StatPipeline.contributeItemStats(null, def, List.of(), List.of(), acc);
        StatPipeline.DetailedStats detailed = StatPipeline.computeDetailed(
                StatBlock.empty(), acc.getModifiers(), 0.0);

        for (Stat stat : Stat.values()) {
            assertEquals(expected.get(stat), detailed.entry(stat).preClamp(), 1e-6,
                    "Mismatch for stat " + stat);
        }

        StatPipeline.StatEntry strEntry = detailed.entry(Stat.STRENGTH);
        List<StatsBreakdownModel.ResolvedEntry> unflattened =
                StatsBreakdownModel.resolveFlatEntries(strEntry, false);
        assertEquals(1, unflattened.size());
        assertEquals("Withered Test Katana", unflattened.getFirst().displayLabel());
        assertEquals(StatModifierCategory.HELD_ITEM, unflattened.getFirst().category());
        assertFalse(unflattened.getFirst().breakdown().isEmpty());

        List<StatsBreakdownModel.ResolvedEntry> flattened =
                StatsBreakdownModel.resolveFlatEntries(strEntry, true);
        // Base Value (100) + Withered (170) + Hot Potato Books (30) + The Art of War (5) + Perfect Jasper (16)
        assertEquals(5, flattened.size());
        double flattenedSum = flattened.stream().mapToDouble(StatsBreakdownModel.ResolvedEntry::value).sum();
        assertEquals(expected.get(Stat.STRENGTH), flattenedSum, 1e-6);
        for (StatsBreakdownModel.ResolvedEntry e : flattened) {
            assertEquals("Withered Test Katana", e.flattenedFromName());
        }
    }

    @Test
    void groupByCategoryMergesMultiItemCategoriesAndKeepsSingletons() {
        List<StatModifier> mods = List.of(
                StatModifier.flat(Stat.HEALTH, 242.0, "Farming Skill", StatModifierCategory.SKILL),
                StatModifier.flat(Stat.HEALTH, 107.0, "Fishing Skill", StatModifierCategory.SKILL),
                StatModifier.flat(Stat.HEALTH, 50.0, "Carpentry Skill", StatModifierCategory.SKILL),
                StatModifier.flat(Stat.HEALTH, 2010.0, "SkyBlock Level", StatModifierCategory.SKYBLOCK_LEVELS)
        );
        StatPipeline.DetailedStats detailed = StatPipeline.computeDetailed(StatBlock.basePlayerStats(), mods, 0.0);
        List<StatsBreakdownModel.ResolvedEntry> flat =
                StatsBreakdownModel.resolveFlatEntries(detailed.entry(Stat.HEALTH), false);
        List<StatsBreakdownModel.StageCard> grouped =
                StatsBreakdownModel.groupEntries(flat, StatsBreakdownModel.BreakdownStage.FLAT);

        assertEquals(3, grouped.size());
        assertFalse(grouped.get(0).grouped());
        assertEquals("SkyBlock Level", grouped.get(0).first().displayLabel());
        assertTrue(grouped.get(1).grouped());
        assertEquals(StatModifierCategory.SKILL, grouped.get(1).groupCategory());
        assertEquals(399.0, grouped.get(1).aggregateValue(), 1e-6);
        assertEquals(3, grouped.get(1).items().size());
        assertFalse(grouped.get(2).grouped());
        assertEquals("Base Value", grouped.get(2).first().displayLabel());
    }

    @Test
    void showAllStatsFilterHidesZeroStatsWhenDisabled() {
        StatPipeline.DetailedStats detailed = StatPipeline.computeDetailed(
                StatBlock.basePlayerStats(), List.of(), 0.0);

        List<Stat> allCombat = StatsBreakdownModel.filterVisibleStats(
                EquipmentGui.StatsCategory.COMBAT, detailed, true);
        List<Stat> activeCombat = StatsBreakdownModel.filterVisibleStats(
                EquipmentGui.StatsCategory.COMBAT, detailed, false);

        assertEquals(14, allCombat.size());
        // Base stats in combat > 0: Health (100), Crit Chance (30), Crit Damage (50), Swing Range (3), Health Regen (100), Vitality (100), Mending (100) = 7
        assertEquals(7, activeCombat.size());
        assertFalse(activeCombat.contains(Stat.STRENGTH));
        assertTrue(activeCombat.contains(Stat.HEALTH));
    }

    @Test
    void pipelineStagesAndSlotsCenterCorrectly() {
        StatPipeline.DetailedStats detailed = StatPipeline.computeDetailed(
                StatBlock.basePlayerStats(),
                List.of(
                        StatModifier.flat(Stat.DEFENSE, 100.0, "Armor", StatModifierCategory.ARMOR),
                        StatModifier.additive(Stat.DEFENSE, 2.0, "Perfect", StatModifierCategory.REFORGE),
                        StatModifier.multiplicative(Stat.SPEED, 1.05, "Renowned", StatModifierCategory.REFORGE)
                ),
                0.0
        );

        assertFalse(StatsBreakdownModel.hasPipelineOverview(detailed.entry(Stat.HEALTH)));
        assertTrue(StatsBreakdownModel.hasPipelineOverview(detailed.entry(Stat.DEFENSE)));
        assertTrue(StatsBreakdownModel.hasPipelineOverview(detailed.entry(Stat.SPEED)));
        assertTrue(StatsBreakdownModel.hasPipelineOverview(detailed.entry(Stat.TIMBER)));

        assertEquals(
                List.of(StatsBreakdownModel.BreakdownStage.FLAT, StatsBreakdownModel.BreakdownStage.ADDITIVE),
                StatsBreakdownModel.resolveStages(detailed.entry(Stat.DEFENSE))
        );
        assertEquals(
                List.of(StatsBreakdownModel.BreakdownStage.FLAT, StatsBreakdownModel.BreakdownStage.MULTIPLICATIVE, StatsBreakdownModel.BreakdownStage.CAP),
                StatsBreakdownModel.resolveStages(detailed.entry(Stat.SPEED))
        );
        assertEquals(
                List.of(StatsBreakdownModel.BreakdownStage.CAP),
                StatsBreakdownModel.resolveStages(detailed.entry(Stat.TIMBER))
        );

        StatsBreakdownModel.PipelinePlacement p1 = StatsBreakdownModel.computePipelineSlots(1);
        assertArrayEquals(new int[]{22}, p1.stageSlots());
        assertArrayEquals(new int[]{}, p1.arrowSlots());

        StatsBreakdownModel.PipelinePlacement p2 = StatsBreakdownModel.computePipelineSlots(2);
        assertArrayEquals(new int[]{21, 23}, p2.stageSlots());
        assertArrayEquals(new int[]{22}, p2.arrowSlots());

        StatsBreakdownModel.PipelinePlacement p3 = StatsBreakdownModel.computePipelineSlots(3);
        assertArrayEquals(new int[]{20, 22, 24}, p3.stageSlots());
        assertArrayEquals(new int[]{21, 23}, p3.arrowSlots());

        StatsBreakdownModel.PipelinePlacement p4 = StatsBreakdownModel.computePipelineSlots(4);
        assertArrayEquals(new int[]{19, 21, 23, 25}, p4.stageSlots());
        assertArrayEquals(new int[]{20, 22, 24}, p4.arrowSlots());
    }

    @Test
    void enforcesUpdatedStatCapsAndDynamicFishingSpeedCaps() {
        assertEquals(500.0, Stat.MAGIC_FIND.getMaxValue(), 1e-6);
        assertEquals(10000.0, Stat.MINING_SPREAD.getMaxValue(), 1e-6);
        assertEquals(10000.0, Stat.GEMSTONE_SPREAD.getMaxValue(), 1e-6);
        assertEquals(100.0, Stat.TIMBER.getMaxValue(), 1e-6);
        assertEquals(100.0, Stat.DOUBLE_HOOK_CHANCE.getMaxValue(), 1e-6);
        assertEquals(150.0, Stat.TROPHY_CHANCE.getMaxValue(), 1e-6);
        assertFalse(Stat.SEA_CREATURE_CHANCE.hasCap());

        List<StatModifier> mods = List.of(
                new StatModifier(Stat.MAGIC_FIND, 600.0, StatModifier.ModifierType.FLAT, "Test"),
                new StatModifier(Stat.SEA_CREATURE_CHANCE, 120.0, StatModifier.ModifierType.FLAT, "Test"),
                new StatModifier(Stat.FISHING_SPEED, 320.0, StatModifier.ModifierType.FLAT, "Test")
        );

        StatPipeline.DetailedStats hubDetailed =
                StatPipeline.computeDetailed(StatBlock.basePlayerStats(), mods, 0.0, 100.0);
        assertEquals(500.0, hubDetailed.stats().get(Stat.MAGIC_FIND), 1e-6);
        assertEquals(140.0, hubDetailed.stats().get(Stat.SEA_CREATURE_CHANCE), 1e-6);
        assertEquals(100.0, hubDetailed.stats().get(Stat.FISHING_SPEED), 1e-6);

        StatPipeline.DetailedStats crimsonDetailed =
                StatPipeline.computeDetailed(StatBlock.basePlayerStats(), mods, 0.0, 350.0);
        assertEquals(320.0, crimsonDetailed.stats().get(Stat.FISHING_SPEED), 1e-6);
    }

    @Test
    void formatsFortuneAndSpreadThresholdsAccurately() {
        assertEquals(List.of(), StatsBreakdownModel.formatFortuneOrSpreadLines(0.0, "drops", false));
        assertEquals(List.of("Chance for double drops: 64.5%"),
                StatsBreakdownModel.formatFortuneOrSpreadLines(64.5, "drops", false));
        assertEquals(List.of("Chance for double drops: 100%", "Chance for triple drops: 30%"),
                StatsBreakdownModel.formatFortuneOrSpreadLines(130.0, "drops", false));
        assertEquals(List.of("Chance for triple drops: 100%", "Chance for quadruple drops: 32.1%"),
                StatsBreakdownModel.formatFortuneOrSpreadLines(232.1, "drops", false));
        assertEquals(List.of("Bonus drops: +10!", "Chance for 1 more: 43%"),
                StatsBreakdownModel.formatFortuneOrSpreadLines(1043.0, "drops", false));
        assertEquals(List.of("Bonus blocks: +3!", "Chance for 1 more: 10%"),
                StatsBreakdownModel.formatFortuneOrSpreadLines(310.0, "blocks", true));
    }

    @Test
    void slayerStatsSplitPerBossInPipeline() {
        SkyblockProfile profile = SkyblockProfile.createDefault();
        profile.setSlayerXp(catgirlclaude.slayersim.slayer.SlayerType.ENDERMAN, 1_000_000L);
        StatPipeline.Accumulator acc = new StatPipeline.Accumulator();
        StatPipeline.contributeSlayerStats(profile, acc);
        assertTrue(acc.getModifiers().stream().anyMatch(m ->
                "Voidgloom Seraph".equals(m.source()) && m.category() == StatModifierCategory.SLAYER));
        assertNotNull(StatsBreakdownModel.arrowTextureForColor(ChatFormatting.DARK_AQUA));
    }
}
