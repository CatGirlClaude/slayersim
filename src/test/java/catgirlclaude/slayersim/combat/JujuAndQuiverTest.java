package catgirlclaude.slayersim.combat;

import catgirlclaude.slayersim.data.QuiverStorage;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ArrowType;
import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.items.GemstoneSlot;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemLoreBuilder;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.Reforge;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.items.utility.ArrowSwapperItem;
import catgirlclaude.slayersim.items.weapons.JujuShortbowItem;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.ui.menu.JaxShopGui;
import catgirlclaude.slayersim.ui.menu.QuiverGui;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JujuAndQuiverTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void jujuShortbowStatsGemstonesAndHexUpgradesAreValid() {
        ItemRegistry.registerDefaults();
        SkyblockItem item = ItemRegistry.get(JujuShortbowItem.ID);
        JujuShortbowItem juju = assertInstanceOf(JujuShortbowItem.class, item);

        assertEquals(Rarity.EPIC, juju.getBaseRarity());
        assertEquals(ItemCategory.SHORTBOW, juju.getCategory());
        assertTrue(juju.isShortbow());
        assertEquals(310.0, juju.getBaseStats().get(Stat.DAMAGE), 1e-6);
        assertEquals(40.0, juju.getBaseStats().get(Stat.STRENGTH), 1e-6);
        assertEquals(10.0, juju.getBaseStats().get(Stat.CRIT_CHANCE), 1e-6);
        assertEquals(110.0, juju.getBaseStats().get(Stat.CRIT_DAMAGE), 1e-6);
        assertEquals(List.of(GemstoneSlot.GemstoneSlotType.COMBAT), juju.getGemstoneSlotTypes());

        // Bow reforges and enchantments apply cleanly to SHORTBOW
        for (Reforge r : List.of(Reforge.SPIRITUAL, Reforge.PRECISE, Reforge.RAPID, Reforge.HASTY, Reforge.UNREAL)) {
            assertTrue(r.isApplicableTo(ItemCategory.SHORTBOW), "Expected bow reforge: " + r);
        }
        for (Enchant e : List.of(Enchant.POWER, Enchant.OVERLOAD, Enchant.INFINITE_QUIVER,
                Enchant.SNIPE, Enchant.CUBISM, Enchant.PIERCING, Enchant.DUPLEX, Enchant.SOUL_EATER)) {
            assertTrue(e.isApplicableTo(ItemCategory.SHORTBOW), "Expected bow enchant: " + e);
        }
        assertFalse(Enchant.OVERLOAD.isUltimate());
        assertTrue(Enchant.DUPLEX.isUltimate());
    }

    @Test
    void shortbowCooldownAndBowEnchantFormulasScaleCorrectly() {
        assertEquals(10, ShortbowManager.computeShortbowCooldownTicks(10, 0.0));
        assertEquals(5, ShortbowManager.computeShortbowCooldownTicks(10, 100.0));
        assertEquals(4, ShortbowManager.computeShortbowCooldownTicks(6, 100.0));

        assertEquals(65.0, Enchant.POWER.getPowerBonusPercent(7), 1e-6);
        assertEquals(1.5, Enchant.OVERLOAD.getOverloadMegaCritMultiplier(5), 1e-6);
        assertEquals(5.0, Enchant.OVERLOAD.getFlatStats(5).get(Stat.CRIT_CHANCE), 1e-6);
        assertEquals(0.30, Enchant.INFINITE_QUIVER.getInfiniteQuiverSaveChance(10), 1e-6);
        assertEquals(12.0, Enchant.SNIPE.getSnipeBonusPercent(4, 30.0), 1e-6);
        assertEquals(60.0, Enchant.CUBISM.getCubismBonusPercent(6), 1e-6);
        assertEquals(0.20, Enchant.DUPLEX.getDuplexArrowMultiplier(5), 1e-6);
    }

    @Test
    void quiverStorageAndJaxShopPurchaseRespectCapacityPurseAndInfiniteQuiver() {
        SkyblockProfile profile = SkyblockProfile.createDefault();
        QuiverStorage quiver = profile.getQuiverStorage();
        assertNull(quiver.resolveActiveArrow());

        // Insufficient coins cannot buy arrows
        assertEquals(0, JaxShopGui.buyArrows(profile, ArrowType.FLINT, 64));

        // Buying Flint Arrows deducts 320 coins per 64 and auto-selects active arrow
        profile.setPurse(1_000.0);
        int bought = JaxShopGui.buyArrows(profile, ArrowType.FLINT, 64);
        assertEquals(64, bought);
        assertEquals(680.0, profile.getPurse(), 1e-6);
        assertEquals(ArrowType.FLINT, quiver.resolveActiveArrow());

        // Infinite Quiver saves arrow when rng < saveChance, consumes when rng >= saveChance
        assertEquals(ArrowType.FLINT, quiver.consumeOneArrow(0.30, () -> 0.10));
        assertEquals(64, quiver.getCount(ArrowType.FLINT));
        assertEquals(ArrowType.FLINT, quiver.consumeOneArrow(0.30, () -> 0.50));
        assertEquals(63, quiver.getCount(ArrowType.FLINT));

        // Capacity clamp at MAX_CAPACITY (2,880)
        profile.setPurse(10_000_000.0);
        int fill = JaxShopGui.buyArrows(profile, ArrowType.MAGMA, 5_000);
        assertEquals(QuiverStorage.MAX_CAPACITY - 63, fill);
        assertEquals(QuiverStorage.MAX_CAPACITY, quiver.getTotalArrows());
        assertEquals(0, quiver.getRemainingCapacity());
    }

    @Test
    void jaxShopMaterialCostsAndMentionedItemsWorkCorrectly() {
        ItemRegistry.registerDefaults();
        for (String id : List.of(
                ArrowSwapperItem.ID,
                "ENCHANTED_IRON", "ENCHANTED_GOLD", "ENCHANTED_REDSTONE", "ENCHANTED_EMERALD",
                "ENCHANTED_SLIME_BALL", "ENCHANTED_ICE", "ENCHANTED_SAND", "ENCHANTED_GUNPOWDER",
                "ENCHANTED_STRING", "ENCHANTED_CACTUS_GREEN", "WHEAT", "ENCHANTED_WHEAT", "ENCHANTED_HAY_BLOCK",
                "HOT_POTATO_BOOK", "FUMING_POTATO_BOOK", "THE_ART_OF_WAR", "RECOMBOBULATOR_3000",
                "MAGMA_URCHIN", "LUXURIOUS_SPOOL", "BEATING_HEART", "SCORCHED_BOOKS",
                "ENDER_MONOCLE", "FURBALL", "HAZMAT_ENDERMAN", "DARK_ORB"
        )) {
            SkyblockItem item = ItemRegistry.get(id);
            assertInstanceOf(SkyblockItem.class, item, "Missing registered item: " + id);
            assertFalse(ItemLoreBuilder.buildLoreLines(new ItemDef(item, item.createDefaultData())).isEmpty(),
                    "Empty lore for: " + id);
            if (item.getCategory() == ItemCategory.POWER_STONE) {
                assertEquals(Items.PLAYER_HEAD, item.getVanillaItem(), "Power stone must use player head: " + id);
                assertFalse(item.getSkullTextureHash() == null || item.getSkullTextureHash().isBlank(),
                        "Missing skull texture hash on power stone: " + id);
            }
        }

        SkyblockProfile profile = SkyblockProfile.createDefault();
        int[] available = {10};
        // Nansorb costs 8x Enchanted Cactus Green per 64
        assertEquals(0, JaxShopGui.buyArrowsWithMaterials(profile, ArrowType.NANSORB, 64, 7, used -> available[0] -= used));
        assertEquals(10, available[0]);

        int bought = JaxShopGui.buyArrowsWithMaterials(profile, ArrowType.NANSORB, 64, available[0], used -> available[0] -= used);
        assertEquals(64, bought);
        assertEquals(2, available[0]);
        assertEquals(ArrowType.NANSORB, profile.getQuiverStorage().resolveActiveArrow());

        // Add another arrow type and test cycling forward/backward
        int[] slime = {4};
        assertEquals(128, JaxShopGui.buyArrowsWithMaterials(profile, ArrowType.BOUNCY, 128, slime[0], used -> slime[0] -= used));
        assertEquals(0, slime[0]);
        assertEquals(ArrowType.NANSORB, profile.getQuiverStorage().resolveActiveArrow());
        assertEquals(ArrowType.BOUNCY, QuiverGui.cyclePreviousOwnedArrow(profile.getQuiverStorage()));
        assertEquals(ArrowType.NANSORB, QuiverGui.cycleNextOwnedArrow(profile.getQuiverStorage()));
    }
}
