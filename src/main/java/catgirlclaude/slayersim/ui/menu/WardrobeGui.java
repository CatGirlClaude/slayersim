package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.EquipmentStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;

import java.util.List;
import java.util.Locale;

/**
 * Authentic 2-page, 18-slot Hypixel SkyBlock Wardrobe GUI (9 armor sets per page).
 */
public final class WardrobeGui {

    private static final String[] PIECE_NAMES = {"Helmet", "Chestplate", "Leggings", "Boots"};
    private static final Item[] COLUMN_PANES = {
            Items.RED_STAINED_GLASS_PANE,
            Items.ORANGE_STAINED_GLASS_PANE,
            Items.YELLOW_STAINED_GLASS_PANE,
            Items.LIME_STAINED_GLASS_PANE,
            Items.GREEN_STAINED_GLASS_PANE,
            Items.LIGHT_BLUE_STAINED_GLASS_PANE,
            Items.BLUE_STAINED_GLASS_PANE,
            Items.PURPLE_STAINED_GLASS_PANE,
            Items.PINK_STAINED_GLASS_PANE
    };

    private WardrobeGui() {
    }

    public static void open(ServerPlayer player, int pageIndex) {
        int page = Math.clamp(pageIndex, 0, 1);
        SkyblockProfile profile = ProfileManager.getProfile(player);
        EquipmentStorage storage = profile.getEquipmentStorage();
        int equippedSlot = storage.getEquippedWardrobeSlot();

        ServerGui gui = new ServerGui(6, Component.literal("Wardrobe (" + (page + 1) + "/2)"));
        int startSlot = page * 9;

        for (int col = 0; col < 9; col++) {
            int wardrobeSlot = startSlot + col;
            boolean isEquipped = wardrobeSlot == equippedSlot;

            // Rows 0..3: Helmet, Chestplate, Leggings, Boots
            for (int pieceIdx = 0; pieceIdx < EquipmentStorage.ARMOR_PIECES; pieceIdx++) {
                ItemStack stored = storage.getWardrobePiece(wardrobeSlot, pieceIdx);
                if (stored.isEmpty()) {
                    String lowerPiece = PIECE_NAMES[pieceIdx].toLowerCase(Locale.ROOT);
                    gui.setSlot(pieceIdx, col, MenuIcons.button(
                            COLUMN_PANES[col],
                            "Slot " + (wardrobeSlot + 1) + " " + PIECE_NAMES[pieceIdx],
                            ChatFormatting.GRAY,
                            List.of(
                                    MenuIcons.plain("Place a " + lowerPiece + " here to add it", ChatFormatting.GRAY),
                                    MenuIcons.plain("to the armor set.", ChatFormatting.GRAY),
                                    Component.empty(),
                                    MenuIcons.plain("Click a " + lowerPiece + " in your inventory!", ChatFormatting.YELLOW)
                            )
                    ));
                } else {
                    final int targetPiece = pieceIdx;
                    gui.setSlot(pieceIdx, col, stored.copy(), (p, s, a) -> {
                        if (storage.getEquippedWardrobeSlot() == wardrobeSlot) {
                            p.sendSystemMessage(MenuIcons.plain("Unequip this Wardrobe slot first before modifying pieces.", ChatFormatting.RED));
                            return;
                        }
                        ItemStack taken = storage.getWardrobePiece(wardrobeSlot, targetPiece).copy();
                        storage.setWardrobePiece(wardrobeSlot, targetPiece, ItemStack.EMPTY);
                        profile.markDirty();
                        if (!p.getInventory().add(taken)) {
                            p.drop(taken, false);
                        }
                        open(p, page);
                    });
                }
            }

            // Row 4: Equipped / Ready / Empty indicator dye
            boolean empty = storage.isWardrobeSlotEmpty(wardrobeSlot);
            Item dye;
            Component title;
            List<Component> lore;
            if (isEquipped) {
                dye = Items.LIME_DYE;
                title = MenuIcons.line(
                        MenuIcons.text("Slot " + (wardrobeSlot + 1) + ": ", ChatFormatting.GRAY),
                        MenuIcons.text("Equipped", ChatFormatting.GREEN)
                );
                lore = List.of(
                        MenuIcons.plain("This armor set is currently", ChatFormatting.GRAY),
                        MenuIcons.plain("equipped.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to unequip!", ChatFormatting.YELLOW)
                );
            } else if (!empty) {
                dye = Items.PINK_DYE;
                title = MenuIcons.line(
                        MenuIcons.text("Slot " + (wardrobeSlot + 1) + ": ", ChatFormatting.GRAY),
                        MenuIcons.text("Ready", ChatFormatting.LIGHT_PURPLE)
                );
                lore = List.of(
                        MenuIcons.plain("Equip this armor set onto your", ChatFormatting.GRAY),
                        MenuIcons.plain("character.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to equip!", ChatFormatting.YELLOW)
                );
            } else {
                dye = Items.GRAY_DYE;
                title = MenuIcons.line(
                        MenuIcons.text("Slot " + (wardrobeSlot + 1) + ": ", ChatFormatting.GRAY),
                        MenuIcons.text("Empty", ChatFormatting.DARK_GRAY)
                );
                lore = List.of(
                        MenuIcons.plain("This wardrobe slot contains no", ChatFormatting.GRAY),
                        MenuIcons.plain("armor.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click while wearing armor to", ChatFormatting.YELLOW),
                        MenuIcons.plain("store your equipped set here!", ChatFormatting.YELLOW)
                );
            }

            gui.setSlot(4, col, MenuIcons.button(
                    dye,
                    title,
                    lore,
                    isEquipped
            ), (p, s, a) -> {
                storage.equipOrSwapWardrobeSlot(p, wardrobeSlot);
                profile.markDirty();
                open(p, page);
            });
        }

        // Row 5: Page switch + Navigation
        if (page == 0) {
            gui.setSlot(5, 8, MenuIcons.button(
                    Items.ARROW,
                    "Next Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page 2", ChatFormatting.YELLOW))
            ), (p, s, a) -> open(p, 1));
        } else {
            gui.setSlot(5, 0, MenuIcons.button(
                    Items.ARROW,
                    "Previous Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page 1", ChatFormatting.YELLOW))
            ), (p, s, a) -> open(p, 0));
        }

        gui.setPlayerInventoryClickHandler((p, invIndex, clickedStack, action) -> {
            int armorIdx = resolveArmorIndex(clickedStack);
            if (armorIdx < 0) {
                return;
            }
            for (int col = 0; col < 9; col++) {
                int slot = startSlot + col;
                if (slot == storage.getEquippedWardrobeSlot()) {
                    continue;
                }
                if (storage.getWardrobePiece(slot, armorIdx).isEmpty()) {
                    storage.setWardrobePiece(slot, armorIdx, clickedStack.copy());
                    p.getInventory().setItem(invIndex, ItemStack.EMPTY);
                    profile.markDirty();
                    open(p, page);
                    return;
                }
            }
            p.sendSystemMessage(MenuIcons.plain("No empty " + PIECE_NAMES[armorIdx] + " slot on this Wardrobe page.", ChatFormatting.RED));
        });

        MenuIcons.addNavigationRow(gui, 5, true);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static int resolveArmorIndex(ItemStack stack) {
        ItemDef def = ItemRegistry.resolve(stack);
        if (def != null) {
            EquipmentSlot eqSlot = def.item().getCategory().toVanillaArmorSlot();
            if (eqSlot != null) {
                return EquipmentStorage.armorIndexForSlot(eqSlot);
            }
        }
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable != null && equippable.slot().isArmor()) {
            return EquipmentStorage.armorIndexForSlot(equippable.slot());
        }
        return -1;
    }
}
