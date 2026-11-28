package catgirlclaude.slayersim.items;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemDataTest {

    @Test
    void roundTripsAllFieldsThroughCompoundTag() {
        ItemData original = ItemData.builder("ATOMSPLIT_KATANA")
                .reforge(Reforge.FABLED)
                .recombobulated(true)
                .enchant(Enchant.SHARPNESS, 7)
                .enchant(Enchant.ENDER_SLAYER, 7)
                .enchant(Enchant.SWARM, 5)
                .potatoBooks(15)
                .artOfWar(true)
                .gemstone(0, GemstoneType.JASPER, GemstoneQuality.PERFECT)
                .gemstone(1, GemstoneType.SAPPHIRE, GemstoneQuality.FLAWLESS)
                .kills(12345L)
                .attunement(Attunement.ASHEN)
                .stars(5)
                .uuid("test-uuid-123")
                .build();

        CompoundTag tag = original.toTag();
        ItemData decoded = ItemData.fromTag(tag);

        assertNotNull(decoded);
        assertEquals("ATOMSPLIT_KATANA", decoded.id());
        assertEquals("fabled", decoded.reforge());
        assertTrue(decoded.recombobulated());
        assertEquals(7, decoded.getEnchantLevel(Enchant.SHARPNESS));
        assertEquals(7, decoded.getEnchantLevel(Enchant.ENDER_SLAYER));
        assertEquals(5, decoded.getEnchantLevel(Enchant.SWARM));
        assertEquals(15, decoded.potatoBooks());
        assertTrue(decoded.artOfWar());
        assertEquals(2, decoded.gemstones().size());
        assertEquals(GemstoneType.JASPER, decoded.gemstones().get(0).type());
        assertEquals(GemstoneQuality.PERFECT, decoded.gemstones().get(0).quality());
        assertEquals(12345L, decoded.kills());
        assertEquals(Attunement.ASHEN, decoded.attunement());
        assertEquals(5, decoded.stars());
        assertEquals("test-uuid-123", decoded.uuid());
    }

    @Test
    void onlyAllowsOneUltimateEnchantAtATime() {
        ItemData data = ItemData.builder("ATOMSPLIT_KATANA")
                .enchant(Enchant.SWARM, 5)
                .enchant(Enchant.FATAL_TEMPO, 3)
                .build();

        assertEquals(0, data.getEnchantLevel(Enchant.SWARM));
        assertEquals(3, data.getEnchantLevel(Enchant.FATAL_TEMPO));
    }

    @Test
    void returnsNullForEmptyOrMissingIdTag() {
        assertNull(ItemData.fromTag(null));
        assertNull(ItemData.fromTag(new CompoundTag()));
    }
}
