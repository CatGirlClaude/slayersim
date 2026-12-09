package catgirlclaude.slayersim.ui;

import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.NpcPriceRegistry;
import catgirlclaude.slayersim.items.weapons.AtomsplitKatanaItem;
import catgirlclaude.slayersim.ui.menu.BoosterCookieGui;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import catgirlclaude.slayersim.ui.menu.ShopSellSupport;
import catgirlclaude.slayersim.ui.menu.SkyblockMenuItem;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShopSellAndBoosterCookieTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ItemRegistry.registerDefaults();
    }

    @AfterEach
    void cleanup() {
        ShopSellSupport.clearAll();
        ShopSellSupport.resetClock();
    }

    @Test
    void npcPriceRegistryNormalizesDashAndColonVariantIds() {
        assertEquals(7.0, NpcPriceRegistry.getPrice("ENDER_PEARL"), 1e-6);
        assertEquals(2.5, NpcPriceRegistry.getPrice("WHEAT"), 1e-6);
        assertEquals(1.0, NpcPriceRegistry.getPrice("INK_SACK-4"), 1e-6);
        assertEquals(1.0, NpcPriceRegistry.getPrice("INK_SACK:4"), 1e-6);
        assertEquals(2.0, NpcPriceRegistry.getPrice("LOG-1"), 1e-6);
        assertEquals(0.0, NpcPriceRegistry.getPrice(null), 1e-6);
        assertEquals(0.0, NpcPriceRegistry.getPrice(""), 1e-6);
    }

    @Test
    void sellPriceResolutionCoversSkyblockVanillaFallbackAndUnsellableItems() {
        ItemStack singlePearl = ItemRegistry.createStack("ENDER_PEARL");
        assertEquals(7.0, ShopSellSupport.resolveUnitSellPrice(singlePearl), 1e-6);
        assertEquals(7.0, ShopSellSupport.resolveTotalSellPrice(singlePearl), 1e-6);
        assertTrue(ShopSellSupport.isSellable(singlePearl));

        ItemStack stackOfPearls = singlePearl.copyWithCount(16);
        assertEquals(7.0, ShopSellSupport.resolveUnitSellPrice(stackOfPearls), 1e-6);
        assertEquals(112.0, ShopSellSupport.resolveTotalSellPrice(stackOfPearls), 1e-6);

        ItemStack wheat = ItemRegistry.createStack("WHEAT");
        assertEquals(2.5, ShopSellSupport.resolveTotalSellPrice(wheat), 1e-6);
        assertEquals("2.5 Coins", ShopSellSupport.formatCoins(2.5));
        assertEquals("5 Coins", ShopSellSupport.formatCoins(5.0));
        assertEquals("1 Coin", ShopSellSupport.formatCoins(1.0));
        assertEquals("1,120 Coins", ShopSellSupport.formatCoins(1120.0));

        ItemStack vanillaPearl = new ItemStack(Items.ENDER_PEARL, 4);
        assertEquals(7.0, ShopSellSupport.resolveUnitSellPrice(vanillaPearl), 1e-6);
        assertEquals(28.0, ShopSellSupport.resolveTotalSellPrice(vanillaPearl), 1e-6);

        ItemStack atomsplit = ItemRegistry.createStack(AtomsplitKatanaItem.ID);
        assertEquals(0.0, ShopSellSupport.resolveUnitSellPrice(atomsplit), 1e-6);
        assertFalse(ShopSellSupport.isSellable(atomsplit));

        ItemStack recomb = ItemRegistry.createStack("RECOMBOBULATOR_3000");
        assertFalse(ShopSellSupport.isSellable(recomb));

        ItemStack menuStar = SkyblockMenuItem.createMenuStar();
        assertFalse(ShopSellSupport.isSellable(menuStar));
        assertEquals(0.0, ShopSellSupport.resolveTotalSellPrice(menuStar), 1e-6);
    }

    @Test
    void hoverDecorationTransformsCopyOnlyAndLeavesOriginalAndMenuStarClean() {
        ItemStack original = ItemRegistry.createStack("ENDER_PEARL").copyWithCount(10);
        ItemLore beforeLore = original.get(DataComponents.LORE);
        int beforeSize = beforeLore == null ? 0 : beforeLore.lines().size();

        ItemStack decoratedSellable = ShopSellSupport.decorateForShopHover(original);
        assertNotEquals(original, decoratedSellable);
        // Original stack must remain completely unmutated
        ItemLore afterOriginalLore = original.get(DataComponents.LORE);
        assertEquals(beforeSize, afterOriginalLore == null ? 0 : afterOriginalLore.lines().size());

        List<String> sellLore = decoratedSellable.get(DataComponents.LORE).lines().stream()
                .map(Component::getString)
                .toList();
        assertTrue(sellLore.contains("Sell Price"));
        assertTrue(sellLore.contains("70 Coins"));
        assertTrue(sellLore.contains("Click to sell!"));

        ItemStack unsellable = ItemRegistry.createStack("RECOMBOBULATOR_3000");
        ItemStack decoratedUnsellable = ShopSellSupport.decorateForShopHover(unsellable);
        List<String> unsellableLore = decoratedUnsellable.get(DataComponents.LORE).lines().stream()
                .map(Component::getString)
                .toList();
        assertTrue(unsellableLore.contains("This item cannot be sold!"));
        assertFalse(unsellableLore.contains("Click to sell!"));

        ItemStack menuStar = SkyblockMenuItem.createMenuStar();
        assertSame(menuStar, ShopSellSupport.decorateForShopHover(menuStar));
    }

    @Test
    void buybackHistorySupportsLifoCapAndOneHourExpiry() {
        UUID playerId = UUID.randomUUID();
        AtomicLong now = new AtomicLong(1_000_000L);
        ShopSellSupport.setClockForTests(now::get);

        // Empty history renders default Sell Item Hopper
        ItemStack emptySlot = ShopSellSupport.buildSellOrBuybackSlot(playerId);
        assertEquals(Items.HOPPER, emptySlot.getItem());
        assertEquals("Sell Item", emptySlot.getHoverName().getString());
        assertNull(ShopSellSupport.peekBuyback(playerId));

        // Push 12 sales; cap must remain 10 with newest at top
        for (int i = 1; i <= 12; i++) {
            ItemStack stack = ItemRegistry.createStack("ENDER_PEARL").copyWithCount(i);
            ShopSellSupport.recordSale(playerId, stack, i * 7.0);
            now.addAndGet(1_000L);
        }
        assertEquals(ShopSellSupport.MAX_BUYBACK_HISTORY, ShopSellSupport.getBuybackHistorySize(playerId));

        ShopSellSupport.SoldItemEntry latest = ShopSellSupport.peekBuyback(playerId);
        assertNotNull(latest);
        assertEquals(12, latest.itemStack().getCount());
        assertEquals(84.0, latest.totalPrice(), 1e-6);

        ItemStack buybackSlot = ShopSellSupport.buildSellOrBuybackSlot(playerId);
        assertEquals(Items.ENDER_PEARL, buybackSlot.getItem());
        assertEquals(12, buybackSlot.getCount());
        List<String> buybackLore = buybackSlot.get(DataComponents.LORE).lines().stream()
                .map(Component::getString)
                .toList();
        assertTrue(buybackLore.contains("Cost"));
        assertTrue(buybackLore.contains("84 Coins"));
        assertTrue(buybackLore.contains("Click to buyback!"));

        // Pop returns LIFO order (12 -> 11)
        ShopSellSupport.SoldItemEntry popped = ShopSellSupport.popBuyback(playerId);
        assertNotNull(popped);
        assertEquals(12, popped.itemStack().getCount());
        assertEquals(11, ShopSellSupport.peekBuyback(playerId).itemStack().getCount());

        // Advance past 1-hour TTL -> history expires cleanly
        now.addAndGet(ShopSellSupport.BUYBACK_TTL_MILLIS + 1L);
        assertNull(ShopSellSupport.peekBuyback(playerId));
        assertEquals(0, ShopSellSupport.getBuybackHistorySize(playerId));
        assertEquals(Items.HOPPER, ShopSellSupport.buildSellOrBuybackSlot(playerId).getItem());
    }

    @Test
    void buybackContainerInsertionRespectsHotbarMenuSlotAndMerging() {
        SimpleContainer inv = new SimpleContainer(36);
        for (int i = 0; i < 36; i++) {
            inv.setItem(i, new ItemStack(Items.STONE, 64));
        }
        // Only hotbar slot 8 (menu star slot) is empty -> must NOT count as usable space!
        inv.setItem(SkyblockMenuItem.HOTBAR_SLOT, ItemStack.EMPTY);

        ItemStack pearl = ItemRegistry.createStack("ENDER_PEARL");
        assertFalse(ShopSellSupport.canInsertIntoContainer(inv, pearl));

        // Partial stack of identical pearls in slot 0 with space for 6 more
        inv.setItem(0, pearl.copyWithCount(10));
        assertTrue(ShopSellSupport.canInsertIntoContainer(inv, pearl.copyWithCount(6)));
        assertFalse(ShopSellSupport.canInsertIntoContainer(inv, pearl.copyWithCount(7)));

        ShopSellSupport.insertIntoContainer(inv, pearl.copyWithCount(6));
        assertEquals(16, inv.getItem(0).getCount());
        assertTrue(inv.getItem(SkyblockMenuItem.HOTBAR_SLOT).isEmpty());
    }

    @Test
    void boosterCookieGuiSlotIndicesAndHeadTexturesMatchReference() {
        Set<Integer> slots = Set.of(
                BoosterCookieGui.SLOT_BITS,
                BoosterCookieGui.SLOT_BOOSTER_COOKIE,
                BoosterCookieGui.SLOT_FAME_RANK,
                BoosterCookieGui.SLOT_THE_HEX,
                BoosterCookieGui.SLOT_ENCHANTING_TABLE,
                BoosterCookieGui.SLOT_ANVIL,
                BoosterCookieGui.SLOT_TOGGLE_POTIONS,
                BoosterCookieGui.SLOT_AUCTION_HOUSE,
                BoosterCookieGui.SLOT_BAZAAR,
                BoosterCookieGui.SLOT_GO_BACK,
                BoosterCookieGui.SLOT_SELL_ITEM,
                BoosterCookieGui.SLOT_SKYBLOCK_GEMS
        );
        assertEquals(12, slots.size());
        assertEquals(11, BoosterCookieGui.SLOT_BITS);
        assertEquals(13, BoosterCookieGui.SLOT_BOOSTER_COOKIE);
        assertEquals(15, BoosterCookieGui.SLOT_FAME_RANK);
        assertEquals(28, BoosterCookieGui.SLOT_THE_HEX);
        assertEquals(29, BoosterCookieGui.SLOT_ENCHANTING_TABLE);
        assertEquals(30, BoosterCookieGui.SLOT_ANVIL);
        assertEquals(32, BoosterCookieGui.SLOT_TOGGLE_POTIONS);
        assertEquals(33, BoosterCookieGui.SLOT_AUCTION_HOUSE);
        assertEquals(34, BoosterCookieGui.SLOT_BAZAAR);
        assertEquals(48, BoosterCookieGui.SLOT_GO_BACK);
        assertEquals(49, BoosterCookieGui.SLOT_SELL_ITEM);
        assertEquals(50, BoosterCookieGui.SLOT_SKYBLOCK_GEMS);

        for (String hash : new String[]{MenuIcons.TEX_THE_HEX, MenuIcons.TEX_BAZAAR}) {
            String json = new String(Base64.getDecoder().decode(MenuIcons.encodeSkinTextureBase64(hash)), StandardCharsets.UTF_8);
            assertEquals("{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/" + hash + "\"}}}", json);
        }
    }
}
