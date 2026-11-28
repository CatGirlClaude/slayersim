package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.List;

/**
 * Shared item-button and navigation helpers for {@code ui/menu/} chest GUIs.
 */
public final class MenuIcons {

    private MenuIcons() {
    }

    public static ItemStack button(Item item, String title, ChatFormatting titleColor, List<Component> lore) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, plain(title, titleColor));
        if (lore != null && !lore.isEmpty()) {
            stack.set(DataComponents.LORE, new ItemLore(lore));
        }
        stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        stack.set(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT
                .withHidden(DataComponents.ATTRIBUTE_MODIFIERS, true)
                .withHidden(DataComponents.DYED_COLOR, true)
                .withHidden(DataComponents.UNBREAKABLE, true));
        return stack;
    }

    public static Component plain(String text, ChatFormatting color) {
        return Component.literal(text).setStyle(Style.EMPTY.withItalic(false).withColor(color));
    }

    public static Component bold(String text, ChatFormatting color) {
        return Component.literal(text).setStyle(Style.EMPTY.withItalic(false).withColor(color).withBold(true));
    }

    public static void addNavigationRow(ServerGui gui, int bottomRow, boolean includeBackButton) {
        if (includeBackButton) {
            gui.setSlot(bottomRow, 3, button(
                    Items.ARROW,
                    "Go Back",
                    ChatFormatting.GREEN,
                    List.of(plain("To SkyBlock Menu", ChatFormatting.GRAY))
            ), (player, slot, action) -> SkyblockMenuGui.open(player));
        }
        gui.setSlot(bottomRow, 4, button(
                Items.BARRIER,
                "Close",
                ChatFormatting.RED,
                List.of(plain("Close this menu", ChatFormatting.GRAY))
        ), (player, slot, action) -> player.closeContainer());
    }
}
