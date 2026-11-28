package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ItemDefTest {

    private static final SkyblockItem TEST_KATANA = new SkyblockItem() {
        @Override public String getSkyblockId() { return "TEST_KATANA"; }
        @Override public String getDisplayName() { return "Test Katana"; }
        @Override public Item getVanillaItem() { return Items.DIAMOND_SWORD; }
        @Override public Rarity getBaseRarity() { return Rarity.LEGENDARY; }
        @Override public ItemCategory getCategory() { return ItemCategory.SWORD; }
        @Override public StatBlock getBaseStats() {
            return StatBlock.builder()
                    .set(Stat.DAMAGE, 245)
                    .set(Stat.STRENGTH, 100)
                    .set(Stat.CRIT_DAMAGE, 30)
                    .build();
        }
        @Override public List<GemstoneSlot.GemstoneSlotType> getGemstoneSlotTypes() {
            return List.of(GemstoneSlot.GemstoneSlotType.JASPER, GemstoneSlot.GemstoneSlotType.COMBAT);
        }
    };

    @Test
    void separatesAxesAndComputesEffectiveRarityForRecombobulatedItem() {
        ItemData data = ItemData.builder("TEST_KATANA")
                .reforge(Reforge.FABLED)
                .recombobulated(true) // LEGENDARY -> MYTHIC
                .enchant(Enchant.CRITICAL, 7) // +100 CD
                .enchant(Enchant.ULTIMATE_WISE, 5) // 50% mana cost
                .potatoBooks(15) // +30 Damage, +30 Strength
                .artOfWar(true) // +5 Strength
                .gemstone(0, GemstoneType.JASPER, GemstoneQuality.PERFECT) // +16 Strength at MYTHIC
                .gemstone(1, GemstoneType.ONYX, GemstoneQuality.PERFECT)   // +14 CD at MYTHIC
                .build();

        ItemDef def = new ItemDef(TEST_KATANA, data);
        assertEquals(Rarity.MYTHIC, def.effectiveRarity());
        assertEquals(0.5, def.getManaCostMultiplier(), 1e-6);

        // Damage: 245 base + 30 HPB/FPB = 275
        // Strength: 100 base + 75 Fabled(Mythic) + 30 HPB/FPB + 5 AoW + 16 Jasper(Mythic) = 226
        // Crit Damage: 30 base + 50 Fabled(Mythic) + 100 Critical VII + 14 Onyx(Mythic) = 194
        StatBlock total = def.computeTotalStats();
        assertEquals(275.0, total.get(Stat.DAMAGE), 1e-6);
        assertEquals(226.0, total.get(Stat.STRENGTH), 1e-6);
        assertEquals(194.0, total.get(Stat.CRIT_DAMAGE), 1e-6);
    }

    @Test
    void rejectsIncompatibleGemstonesInTypedSlot() {
        ItemData data = ItemData.builder("TEST_KATANA")
                .gemstone(0, GemstoneType.RUBY, GemstoneQuality.PERFECT) // Slot 0 is JASPER only
                .build();
        ItemDef def = new ItemDef(TEST_KATANA, data);
        assertEquals(0.0, def.computeGemstoneStats().get(Stat.HEALTH), 1e-6);
    }
}
