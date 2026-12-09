package catgirlclaude.slayersim.ui;

import catgirlclaude.slayersim.ui.menu.SkyblockMenuItem;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerGuiTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void canUpdateInPlaceRequiresMatchingRowsAndTitle() {
        ServerGui base = new ServerGui(6, Component.literal("Stats Tuning"));
        ServerGui same = new ServerGui(6, Component.literal("Stats Tuning"));
        ServerGui differentTitle = new ServerGui(6, Component.literal("Settings"));
        ServerGui differentRows = new ServerGui(4, Component.literal("Stats Tuning"));

        assertTrue(base.canUpdateInPlace(same));
        assertFalse(base.canUpdateInPlace(differentTitle));
        assertFalse(base.canUpdateInPlace(differentRows));
        assertFalse(base.canUpdateInPlace(null));
    }

    @Test
    void copyContentsFromCopiesSlotsAndHandlersAndRejectsMismatchedRows() {
        ServerGui target = new ServerGui(4, Component.literal("Settings"));
        ServerGui next = new ServerGui(4, Component.literal("Settings"));
        AtomicBoolean invHandled = new AtomicBoolean(false);
        AtomicBoolean closeHandled = new AtomicBoolean(false);
        ServerGui.PlayerInventoryDisplayDecorator decorator = (player, idx, stack) -> stack;
        next.setSlot(10, ItemStack.EMPTY, (player, slot, action) -> invHandled.set(true));
        next.setPlayerInventoryClickHandler((player, idx, stack, action) -> invHandled.set(true));
        next.setPlayerInventoryDisplayDecorator(decorator);
        next.setCloseHandler(player -> closeHandled.set(true));

        target.copyContentsFrom(next);
        assertEquals(36, target.getSize());
        assertTrue(target.getSlotItem(10).isEmpty());
        assertEquals(decorator, target.getPlayerInventoryDisplayDecorator());
        assertFalse(closeHandled.get());

        ServerGui wrongSize = new ServerGui(6, Component.literal("Settings"));
        assertThrows(IllegalArgumentException.class, () -> target.copyContentsFrom(wrongSize));
    }

    @Test
    void menuStarClickRuleAllowsPickupAndQuickMoveOnly() {
        assertTrue(SkyblockMenuItem.shouldOpenMenuOnClick(ContainerInput.PICKUP));
        assertTrue(SkyblockMenuItem.shouldOpenMenuOnClick(ContainerInput.QUICK_MOVE));

        assertFalse(SkyblockMenuItem.shouldOpenMenuOnClick(ContainerInput.SWAP));
        assertFalse(SkyblockMenuItem.shouldOpenMenuOnClick(ContainerInput.THROW));
        assertFalse(SkyblockMenuItem.shouldOpenMenuOnClick(ContainerInput.QUICK_CRAFT));
        assertFalse(SkyblockMenuItem.shouldOpenMenuOnClick(ContainerInput.CLONE));
        assertFalse(SkyblockMenuItem.shouldOpenMenuOnClick(ContainerInput.PICKUP_ALL));
        assertFalse(SkyblockMenuItem.shouldOpenMenuOnClick(null));
    }

    @Test
    void isMenuStarSlotMatchesOnlyPlayerHotbarMenuSlotAndEmptySafety() {
        SimpleContainer playerInv = new SimpleContainer(36);
        SimpleContainer chestInv = new SimpleContainer(27);

        Slot hotbarMenuSlot = new Slot(playerInv, SkyblockMenuItem.HOTBAR_SLOT, 0, 0);
        Slot otherPlayerSlot = new Slot(playerInv, 0, 0, 0);
        Slot chestSameIndexSlot = new Slot(chestInv, SkyblockMenuItem.HOTBAR_SLOT, 0, 0);
        Slot chestZeroSlot = new Slot(chestInv, 0, 0, 0);

        assertFalse(SkyblockMenuItem.isMenuStarSlot(null, playerInv));
        assertTrue(SkyblockMenuItem.isMenuStarSlot(hotbarMenuSlot, playerInv));
        assertFalse(SkyblockMenuItem.isMenuStarSlot(otherPlayerSlot, playerInv));
        assertFalse(SkyblockMenuItem.isMenuStarSlot(chestSameIndexSlot, playerInv));
        assertFalse(SkyblockMenuItem.isMenuStarSlot(chestZeroSlot, playerInv));
        assertFalse(SkyblockMenuItem.isMenuStarSlot(hotbarMenuSlot, null));
        assertFalse(SkyblockMenuItem.isMenuStar(null));
        assertFalse(SkyblockMenuItem.isMenuStar(ItemStack.EMPTY));
    }
}
