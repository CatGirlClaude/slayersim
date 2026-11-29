package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.Item;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemLoreBuilderTest {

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
}
