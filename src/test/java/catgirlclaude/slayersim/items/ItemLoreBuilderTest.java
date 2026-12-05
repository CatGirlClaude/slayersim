package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.items.armor.ShadowAssassinArmorItem;
import catgirlclaude.slayersim.items.utility.ArrowSwapperItem;
import catgirlclaude.slayersim.items.utility.WandOfAtonementItem;
import catgirlclaude.slayersim.items.weapons.AspectOfTheVoidItem;
import catgirlclaude.slayersim.items.weapons.AtomsplitKatanaItem;
import catgirlclaude.slayersim.items.weapons.JujuShortbowItem;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemLoreBuilderTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ItemRegistry.registerDefaults();
    }

    private record StyledSegment(Style style, String text) {
    }

    private static SkyblockItem stubSword(String id, Rarity baseRarity) {
        return new SkyblockItem() {
            @Override public String getSkyblockId() { return id; }
            @Override public String getDisplayName() { return "Test Sword"; }
            @Override public Item getVanillaItem() { return null; }
            @Override public Rarity getBaseRarity() { return baseRarity; }
            @Override public ItemCategory getCategory() { return ItemCategory.SWORD; }
            @Override public StatBlock getBaseStats() {
                return StatBlock.builder().set(Stat.DAMAGE, 100).build();
            }
        };
    }

    private static List<StyledSegment> visitSegments(Component component) {
        List<StyledSegment> segments = new ArrayList<>();
        component.visit((style, text) -> {
            if (!text.isEmpty()) {
                segments.add(new StyledSegment(style, text));
            }
            return Optional.empty();
        }, Style.EMPTY);
        return segments;
    }

    @Test
    void recombobulatedFooterObfuscatesOnlyMarkersAndNotRarityText() {
        assertRecombobulatedFooter(Rarity.EPIC, Rarity.LEGENDARY);
        assertRecombobulatedFooter(Rarity.LEGENDARY, Rarity.MYTHIC);
    }

    private static void assertRecombobulatedFooter(Rarity baseRarity, Rarity expectedEffective) {
        SkyblockItem item = stubSword("TEST_" + baseRarity.name(), baseRarity);
        ItemData data = ItemData.builder(item.getSkyblockId()).recombobulated(true).build();
        ItemDef def = new ItemDef(item, data);

        List<Component> lines = ItemLoreBuilder.buildLoreLines(def);
        Component footer = lines.getLast();

        String expectedRarityText = expectedEffective.getDisplayName() + " SWORD";
        assertEquals("a " + expectedRarityText + " a", footer.getString());

        List<StyledSegment> segments = visitSegments(footer);
        assertEquals(3, segments.size());

        TextColor expectedColor = TextColor.fromLegacyFormat(expectedEffective.getColor());

        StyledSegment leftMarker = segments.get(0);
        assertEquals("a", leftMarker.text());
        assertTrue(leftMarker.style().isObfuscated());
        assertTrue(leftMarker.style().isBold());
        assertFalse(leftMarker.style().isItalic());
        assertEquals(expectedColor, leftMarker.style().getColor());

        StyledSegment middle = segments.get(1);
        assertEquals(" " + expectedRarityText + " ", middle.text());
        assertFalse(middle.style().isObfuscated());
        assertTrue(middle.style().isBold());
        assertFalse(middle.style().isItalic());
        assertEquals(expectedColor, middle.style().getColor());

        StyledSegment rightMarker = segments.get(2);
        assertEquals("a", rightMarker.text());
        assertTrue(rightMarker.style().isObfuscated());
        assertTrue(rightMarker.style().isBold());
        assertFalse(rightMarker.style().isItalic());
        assertEquals(expectedColor, rightMarker.style().getColor());
    }

    @Test
    void nonRecombobulatedFooterHasNoObfuscation() {
        SkyblockItem item = stubSword("TEST_PLAIN", Rarity.EPIC);
        ItemData data = ItemData.builder(item.getSkyblockId()).recombobulated(false).build();
        ItemDef def = new ItemDef(item, data);

        List<Component> lines = ItemLoreBuilder.buildLoreLines(def);
        Component footer = lines.getLast();

        assertEquals("EPIC SWORD", footer.getString());
        List<StyledSegment> segments = visitSegments(footer);
        assertFalse(segments.isEmpty());
        TextColor expectedColor = TextColor.fromLegacyFormat(Rarity.EPIC.getColor());
        for (StyledSegment segment : segments) {
            assertFalse(segment.style().isObfuscated());
            assertTrue(segment.style().isBold());
            assertFalse(segment.style().isItalic());
            assertEquals(expectedColor, segment.style().getColor());
        }
    }

    @Test
    void statLoreColorsMatchModernHypixelSkyblock() {
        Map<Stat, ChatFormatting> expectedColors = Map.ofEntries(
                Map.entry(Stat.DAMAGE, ChatFormatting.RED),
                Map.entry(Stat.STRENGTH, ChatFormatting.RED),
                Map.entry(Stat.CRIT_CHANCE, ChatFormatting.BLUE),
                Map.entry(Stat.CRIT_DAMAGE, ChatFormatting.BLUE),
                Map.entry(Stat.BONUS_ATTACK_SPEED, ChatFormatting.YELLOW),
                Map.entry(Stat.FEROCITY, ChatFormatting.RED),
                Map.entry(Stat.HEALTH, ChatFormatting.RED),
                Map.entry(Stat.DEFENSE, ChatFormatting.GREEN),
                Map.entry(Stat.TRUE_DEFENSE, ChatFormatting.WHITE),
                Map.entry(Stat.SPEED, ChatFormatting.WHITE),
                Map.entry(Stat.INTELLIGENCE, ChatFormatting.AQUA),
                Map.entry(Stat.ABILITY_DAMAGE, ChatFormatting.RED),
                Map.entry(Stat.HEALTH_REGEN, ChatFormatting.RED),
                Map.entry(Stat.VITALITY, ChatFormatting.DARK_RED),
                Map.entry(Stat.MENDING, ChatFormatting.GREEN),
                Map.entry(Stat.MAGIC_FIND, ChatFormatting.AQUA),
                Map.entry(Stat.COMBAT_WISDOM, ChatFormatting.DARK_AQUA)
        );

        StatBlock.Builder allStats = StatBlock.builder();
        expectedColors.keySet().forEach(stat -> allStats.set(stat, 10.0));
        SkyblockItem allStatItem = new SkyblockItem() {
            @Override public String getSkyblockId() { return "TEST_ALL_STATS"; }
            @Override public String getDisplayName() { return "All Stat Item"; }
            @Override public Item getVanillaItem() { return null; }
            @Override public Rarity getBaseRarity() { return Rarity.LEGENDARY; }
            @Override public ItemCategory getCategory() { return ItemCategory.SWORD; }
            @Override public StatBlock getBaseStats() { return allStats.build(); }
        };

        List<Component> lines = ItemLoreBuilder.buildLoreLines(new ItemDef(allStatItem, allStatItem.createDefaultData()));
        for (Map.Entry<Stat, ChatFormatting> entry : expectedColors.entrySet()) {
            Stat stat = entry.getKey();
            Component line = lines.stream()
                    .filter(c -> c.getString().startsWith(stat.getDisplayName() + ": "))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("Missing stat line for " + stat));
            List<StyledSegment> segments = visitSegments(line);
            assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GRAY), segments.get(0).style().getColor());
            assertEquals(TextColor.fromLegacyFormat(entry.getValue()), segments.get(1).style().getColor(),
                    "Wrong color for " + stat);
        }
    }

    @Test
    void gemstonesReforgeTagReforgeableNoticeAndFraggedNameMatchLiveHypixel() {
        SkyblockItem atomsplit = ItemRegistry.get(AtomsplitKatanaItem.ID);
        assertNotNull(atomsplit);

        // Unreforged Atomsplit has "This item can be reforged!", "Gemstones: [...]", and Mana/Soulflow/Cooldown colors
        List<Component> unreforgedLore = ItemLoreBuilder.buildLoreLines(new ItemDef(atomsplit, atomsplit.createDefaultData()));
        List<String> unreforgedStrings = unreforgedLore.stream().map(Component::getString).toList();
        assertTrue(unreforgedStrings.stream().anyMatch(s -> s.startsWith("Gemstones: ")));
        assertTrue(unreforgedStrings.contains("This item can be reforged!"));
        assertTrue(unreforgedStrings.contains("Soulflow Cost: 2"));
        assertTrue(unreforgedStrings.contains("Mana Cost: 200" + SkyblockIcons.INTELLIGENCE));
        assertTrue(unreforgedStrings.contains("Cooldown: 4s"));

        Component manaLine = unreforgedLore.stream()
                .filter(c -> c.getString().startsWith("Mana Cost: "))
                .findFirst().orElseThrow();
        List<StyledSegment> manaSegments = visitSegments(manaLine);
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.DARK_GRAY), manaSegments.get(0).style().getColor());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.AQUA), manaSegments.get(1).style().getColor());

        // Reforged Atomsplit hides "This item can be reforged!" and prints blue "(+75)" without reforge name
        ItemData fabledData = atomsplit.createDefaultData().toBuilder()
                .reforge(Reforge.FABLED)
                .recombobulated(true)
                .build();
        List<Component> fabledLore = ItemLoreBuilder.buildLoreLines(new ItemDef(atomsplit, fabledData));
        List<String> fabledStrings = fabledLore.stream().map(Component::getString).toList();
        assertFalse(fabledStrings.contains("This item can be reforged!"));
        Component strengthLine = fabledLore.stream()
                .filter(c -> c.getString().startsWith("Strength: "))
                .findFirst().orElseThrow();
        assertTrue(strengthLine.getString().contains("(+75)"));
        assertFalse(strengthLine.getString().contains("Fabled"));

        // Wand of Atonement Vitality Cost uses DARK_RED
        SkyblockItem wand = ItemRegistry.get(WandOfAtonementItem.ID);
        assertNotNull(wand);
        List<Component> wandLore = ItemLoreBuilder.buildLoreLines(new ItemDef(wand, wand.createDefaultData()));
        Component vitalityLine = wandLore.stream()
                .filter(c -> c.getString().startsWith("Vitality Cost: "))
                .findFirst().orElseThrow();
        assertEquals("Vitality Cost: 25" + SkyblockIcons.VITALITY, vitalityLine.getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.DARK_RED), visitSegments(vitalityLine).get(1).style().getColor());

        // Fragged Shadow Assassin places reforge after  icon
        SkyblockItem fraggedSa = ItemRegistry.get(ShadowAssassinArmorItem.FRAGGED_SET_ID + "_HELMET");
        assertNotNull(fraggedSa);
        Component customName = ItemLoreBuilder.buildDisplayName(
                new ItemDef(fraggedSa, fraggedSa.createDefaultData().toBuilder().reforge(Reforge.ANCIENT).build())
        );
        assertEquals(SkyblockIcons.FRAGMENTED + " Ancient Shadow Assassin Helmet", customName.getString());
    }

    @Test
    void allRegisteredItemsAndArrowsHaveValidLoreTooltipStylesAndResourcePackModels() {
        Map<String, String> expectedModels = Map.ofEntries(
                Map.entry(AspectOfTheVoidItem.ID, "hypixel_skyblock:item/slayer/enderman/aspect_of_the_void"),
                Map.entry(AtomsplitKatanaItem.ID, "hypixel_skyblock:item/slayer/enderman/weapons/katanas/atomsplit_katana"),
                Map.entry(JujuShortbowItem.ID, "hypixel_skyblock:item/slayer/enderman/weapons/juju_shortbow"),
                Map.entry(WandOfAtonementItem.ID, "hypixel_skyblock:item/slayer/zombie/wands/wand_of_atonement"),
                Map.entry(ArrowSwapperItem.ID, "hypixel_skyblock:item/uncategorized/arrow_swapper"),
                Map.entry("MAGMA_URCHIN", "hypixel_skyblock:item/power_stones/magma_urchin"),
                Map.entry("LUXURIOUS_SPOOL", "hypixel_skyblock:item/power_stones/luxurious_spool"),
                Map.entry("BEATING_HEART", "hypixel_skyblock:item/power_stones/beating_heart"),
                Map.entry("SCORCHED_BOOKS", "hypixel_skyblock:item/power_stones/scorched_books"),
                Map.entry("ENDER_MONOCLE", "hypixel_skyblock:item/power_stones/ender_monocle"),
                Map.entry("FURBALL", "hypixel_skyblock:item/power_stones/furball"),
                Map.entry("HAZMAT_ENDERMAN", "hypixel_skyblock:item/power_stones/hazmat_enderman"),
                Map.entry("DARK_ORB", "hypixel_skyblock:item/power_stones/dark_orb")
        );

        assertTrue(ItemRegistry.allItems().size() >= 1000, "Expected core + collection items registered");
        for (SkyblockItem item : ItemRegistry.allItems()) {
            ItemDef def = new ItemDef(item, item.createDefaultData());
            Component displayName = ItemLoreBuilder.buildDisplayName(def);
            assertNotNull(displayName, "Missing custom name: " + item.getSkyblockId());
            List<Component> lore = ItemLoreBuilder.buildLoreLines(def);
            assertFalse(lore.isEmpty(), "Empty lore: " + item.getSkyblockId());
            assertNotNull(def.effectiveRarity().getTooltipStyleId(),
                    "Missing tooltip style: " + item.getSkyblockId());
            assertEquals("hypixel_skyblock", def.effectiveRarity().getTooltipStyleId().getNamespace());

            String expectedModel = expectedModels.get(item.getSkyblockId());
            Identifier actualModel = item.getItemModelId();
            if (expectedModel != null) {
                assertEquals(Identifier.parse(expectedModel), actualModel,
                        "Wrong ITEM_MODEL on " + item.getSkyblockId());
            }
        }

        for (ArrowType arrow : ArrowType.values()) {
            Identifier model = arrow.getItemModelId();
            assertNotNull(model, "Missing arrow model: " + arrow);
            assertEquals("hypixel_skyblock", model.getNamespace());
            assertNotNull(arrow.getRarity().getTooltipStyleId());
        }
    }

    @Test
    void dungeonQualityAndFloorOmittedFromLoreAndGemstoneSlotIconsMatchSkyblock() {
        SkyblockItem helmet = ItemRegistry.get("SKELETON_MASTER_HELMET");
        assertNotNull(helmet);
        ItemData data = ItemData.builder("SKELETON_MASTER_HELMET")
                .dungeonStatBoost(50)
                .dungeonFloor(DungeonFloor.M7)
                .build();
        List<String> lines = ItemLoreBuilder.buildLoreLines(new ItemDef(helmet, data)).stream()
                .map(Component::getString)
                .toList();
        assertFalse(lines.stream().anyMatch(l -> l.contains("Item Quality:")));
        assertFalse(lines.stream().anyMatch(l -> l.contains("Floor of Origin:")));

        assertEquals("⚔", GemstoneSlot.GemstoneSlotType.COMBAT.getSymbol());
        assertEquals("☠", GemstoneSlot.GemstoneSlotType.OFFENSIVE.getSymbol());
        assertEquals("☤", GemstoneSlot.GemstoneSlotType.DEFENSIVE.getSymbol());
        assertEquals("❂", GemstoneSlot.GemstoneSlotType.UNIVERSAL.getSymbol());
    }
}
