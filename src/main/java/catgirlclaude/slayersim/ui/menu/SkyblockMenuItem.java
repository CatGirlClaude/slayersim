package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.items.Rarity;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

/**
 * Manages the locked 9th hotbar slot (Nether Star — {@code SkyBlock Menu}).
 */
public final class SkyblockMenuItem {

    public static final int HOTBAR_SLOT = 8;
    public static final int INVENTORY_MENU_SLOT = 36 + HOTBAR_SLOT; // 44
    private static final String MENU_STAR_TAG = "slayersim_menu_star";

    private SkyblockMenuItem() {
    }

    public static void register() {
        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.PASS;
            }
            if (isMenuStar(sp.getItemInHand(hand))) {
                SkyblockMenuGui.open(sp);
                return InteractionResult.CONSUME;
            }
            return InteractionResult.PASS;
        });

        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            if (hand != InteractionHand.MAIN_HAND || !isMenuStar(player.getItemInHand(hand))) {
                return InteractionResult.PASS;
            }
            if (level.isClientSide()) {
                return InteractionResult.CONSUME;
            }
            if (player instanceof ServerPlayer sp) {
                SkyblockMenuGui.open(sp);
                return InteractionResult.CONSUME;
            }
            return InteractionResult.PASS;
        });
    }

    public static ItemStack createMenuStar() {
        ItemStack star = MenuIcons.button(
                Items.NETHER_STAR,
                MenuIcons.line(
                        MenuIcons.text("SkyBlock Menu ", ChatFormatting.GREEN),
                        MenuIcons.text("(Right Click)", ChatFormatting.GRAY)
                ),
                List.of(
                        MenuIcons.plain("View all of your SkyBlock progress,", ChatFormatting.GRAY),
                        MenuIcons.plain("including your Skills, Collections,", ChatFormatting.GRAY),
                        MenuIcons.plain("Recipes, and more!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        );
        star.set(DataComponents.TOOLTIP_STYLE, Rarity.COMMON.getTooltipStyleId());
        CustomData.update(DataComponents.CUSTOM_DATA, star, root -> root.putBoolean(MENU_STAR_TAG, true));
        return star;
    }

    public static boolean isMenuStar(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.is(Items.NETHER_STAR)) {
            return false;
        }
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return false;
        }
        CompoundTag tag = customData.copyTag();
        return tag.getBooleanOr(MENU_STAR_TAG, false);
    }

    public static boolean isMenuStarSlot(Slot slot, Container playerInventory) {
        if (slot == null) {
            return false;
        }
        if (playerInventory != null && slot.container == playerInventory && slot.getContainerSlot() == HOTBAR_SLOT) {
            return true;
        }
        return isMenuStar(slot.getItem());
    }

    public static boolean shouldOpenMenuOnClick(ContainerInput input) {
        return input == ContainerInput.PICKUP || input == ContainerInput.QUICK_MOVE;
    }

    public static void ensureInHotbar(ServerPlayer player) {
        Inventory inv = player.getInventory();
        ItemStack current = inv.getItem(HOTBAR_SLOT);
        if (isMenuStar(current)) {
            return;
        }
        // Preserve any item sitting in slot 8 by relocating it to a free slot if possible
        if (!current.isEmpty()) {
            ItemStack displaced = current.copy();
            inv.setItem(HOTBAR_SLOT, ItemStack.EMPTY);
            if (!inv.add(displaced)) {
                player.drop(displaced, false);
            }
        }
        // Remove duplicate menu stars elsewhere in inventory
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (i != HOTBAR_SLOT && isMenuStar(inv.getItem(i))) {
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
        inv.setItem(HOTBAR_SLOT, createMenuStar());
    }
}
