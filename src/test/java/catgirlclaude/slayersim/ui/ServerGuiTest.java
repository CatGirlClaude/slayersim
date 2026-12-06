package catgirlclaude.slayersim.ui;

import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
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
        next.setSlot(10, ItemStack.EMPTY, (player, slot, action) -> invHandled.set(true));
        next.setPlayerInventoryClickHandler((player, idx, stack, action) -> invHandled.set(true));
        next.setCloseHandler(player -> closeHandled.set(true));

        target.copyContentsFrom(next);
        assertEquals(36, target.getSize());
        assertTrue(target.getSlotItem(10).isEmpty());
        assertFalse(closeHandled.get());

        ServerGui wrongSize = new ServerGui(6, Component.literal("Settings"));
        assertThrows(IllegalArgumentException.class, () -> target.copyContentsFrom(wrongSize));
    }
}
