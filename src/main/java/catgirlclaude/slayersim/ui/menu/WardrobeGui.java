package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.EquipmentStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemLoreBuilder;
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
 * 1:1 Hypixel SkyBlock Armor Sets / Wardrobe GUI ({@code (1/3) Armor Sets})
 * matching {@code reference/guis/414_1_3_armor_sets.md} and {@code 418_3_3_armor_sets.md}:
 * 18 unlocked wardrobe slots across pages 1–2 plus locked slots 19–27 on page 3.
 */
public final class WardrobeGui {

    private static final int TOTAL_PAGES = 3;
    private static final String[] PIECE_NAMES = {"Helmet", "Chestplate", "Leggings", "Boots"};
    private static final Item[] COLUMN_PANES = {
            Items.STAINED_GLASS_PANE.red(),
            Items.STAINED_GLASS_PANE.orange(),
            Items.STAINED_GLASS_PANE.yellow(),
            Items.STAINED_GLASS_PANE.lime(),
            Items.STAINED_GLASS_PANE.green(),
            Items.STAINED_GLASS_PANE.lightBlue(),
            Items.STAINED_GLASS_PANE.blue(),
            Items.STAINED_GLASS_PANE.purple(),
            Items.STAINED_GLASS_PANE.pink()
    };

    private WardrobeGui() {
    }

    public static void open(ServerPlayer player, int pageIndex) {
        int page = Math.clamp(pageIndex, 0, TOTAL_PAGES - 1);
        SkyblockProfile profile = ProfileManager.getProfile(player);
        EquipmentStorage storage = profile.getEquipmentStorage();
        int equippedSlot = storage.getEquippedWardrobeSlot();

        ServerGui gui = new ServerGui(6, Component.literal("(" + (page + 1) + "/" + TOTAL_PAGES + ") Armor Sets"));
        int startSlot = page * 9;

        for (int col = 0; col < 9; col++) {
            int wardrobeSlot = startSlot + col;
            int slotNum = wardrobeSlot + 1;
            if (wardrobeSlot >= EquipmentStorage.WARDROBE_SLOTS) {
                // Locked page 3 slots matching 418_3_3_armor_sets.md
                List<Component> lockedLore = List.of(
                        MenuIcons.plain("Unlock more slots from:", ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text("▶ ", ChatFormatting.DARK_GRAY),
                                MenuIcons.text("Account Upgrades ", ChatFormatting.GREEN),
                                MenuIcons.text("- ", ChatFormatting.DARK_GRAY),
                                MenuIcons.text("8 Slots", ChatFormatting.GOLD)
                        ),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Unlock more slots from ", ChatFormatting.RED),
                                MenuIcons.text("Elizabeth ", ChatFormatting.LIGHT_PURPLE),
                                MenuIcons.text("at", ChatFormatting.RED)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("the ", ChatFormatting.RED),
                                MenuIcons.text("Community Center", ChatFormatting.AQUA)
                        )
                );
                for (int pieceIdx = 0; pieceIdx < EquipmentStorage.ARMOR_PIECES; pieceIdx++) {
                    gui.setSlot(pieceIdx, col, MenuIcons.button(
                            Items.STAINED_GLASS_PANE.black(),
                            "Slot " + slotNum + " Locked",
                            ChatFormatting.RED,
                            lockedLore
                    ));
                }
                gui.setSlot(4, col, MenuIcons.button(
                        Items.DYE.red(),
                        MenuIcons.line(
                                MenuIcons.text("Slot " + slotNum + ":", ChatFormatting.WHITE),
                                MenuIcons.text(" Locked", ChatFormatting.RED)
                        ),
                        lockedLore,
                        false
                ));
                continue;
            }

            boolean isEquipped = wardrobeSlot == equippedSlot;

            // Rows 0..3: Helmet, Chestplate, Leggings, Boots
            for (int pieceIdx = 0; pieceIdx < EquipmentStorage.ARMOR_PIECES; pieceIdx++) {
                ItemStack stored = storage.getWardrobePiece(wardrobeSlot, pieceIdx);
                if (stored.isEmpty()) {
                    List<Component> emptyPaneLore = switch (pieceIdx) {
                        case 0 -> List.of(
                                MenuIcons.plain("Place a helmet here to add it to this", ChatFormatting.GRAY),
                                MenuIcons.plain("set.", ChatFormatting.GRAY)
                        );
                        case 1 -> List.of(
                                MenuIcons.plain("Place a chestplate here to add it to", ChatFormatting.GRAY),
                                MenuIcons.plain("this set.", ChatFormatting.GRAY)
                        );
                        case 2 -> List.of(
                                MenuIcons.plain("Place a pair of leggings here to add", ChatFormatting.GRAY),
                                MenuIcons.plain("it to this set.", ChatFormatting.GRAY)
                        );
                        default -> List.of(
                                MenuIcons.plain("Place a pair of boots here to add it", ChatFormatting.GRAY),
                                MenuIcons.plain("to this set.", ChatFormatting.GRAY)
                        );
                    };
                    gui.setSlot(pieceIdx, col, MenuIcons.button(
                            COLUMN_PANES[col],
                            "Slot " + slotNum + " " + PIECE_NAMES[pieceIdx],
                            ChatFormatting.GREEN,
                            emptyPaneLore
                    ));
                } else {
                    if (ItemLoreBuilder.syncRequirementLore(stored, profile)) {
                        profile.markDirty();
                    }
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

            // Row 4: Equipped (lime_dye), Ready (gray_dye), Empty (gray_dye) matching 414_1_3_armor_sets.md
            boolean empty = storage.isWardrobeSlotEmpty(wardrobeSlot);
            Item dye;
            Component title;
            List<Component> lore;
            if (isEquipped) {
                dye = Items.DYE.lime();
                title = MenuIcons.line(
                        MenuIcons.text("Slot " + slotNum + ":", ChatFormatting.WHITE),
                        MenuIcons.text(" Equipped", ChatFormatting.GREEN)
                );
                lore = List.of(
                        MenuIcons.plain("This slot contains your current set.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to unequip!", ChatFormatting.YELLOW)
                );
            } else if (!empty) {
                dye = Items.DYE.gray();
                title = MenuIcons.line(
                        MenuIcons.text("Slot " + slotNum + ":", ChatFormatting.WHITE),
                        MenuIcons.text(" Ready", ChatFormatting.GREEN)
                );
                lore = List.of(
                        MenuIcons.plain("This slot is ready to be equipped.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to equip!", ChatFormatting.YELLOW)
                );
            } else {
                dye = Items.DYE.gray();
                title = MenuIcons.line(
                        MenuIcons.text("Slot " + slotNum + ":", ChatFormatting.WHITE),
                        MenuIcons.text(" Empty", ChatFormatting.DARK_GRAY)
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
                    false
            ), (p, s, a) -> {
                storage.equipOrSwapWardrobeSlot(p, wardrobeSlot);
                profile.markDirty();
                open(p, page);
            });
        }

        // Row 5: Page switch + Navigation
        if (page > 0) {
            gui.setSlot(5, 0, MenuIcons.button(
                    Items.ARROW,
                    "Previous Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + page, ChatFormatting.YELLOW))
            ), (p, s, a) -> open(p, page - 1));
        }
        if (page + 1 < TOTAL_PAGES) {
            gui.setSlot(5, 8, MenuIcons.button(
                    Items.ARROW,
                    "Next Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (page + 2), ChatFormatting.YELLOW))
            ), (p, s, a) -> open(p, page + 1));
        }

        gui.setPlayerInventoryClickHandler((p, invIndex, clickedStack, action) -> {
            int armorIdx = resolveArmorIndex(clickedStack);
            if (armorIdx < 0) {
                return;
            }
            for (int col = 0; col < 9; col++) {
                int slot = startSlot + col;
                if (slot >= EquipmentStorage.WARDROBE_SLOTS || slot == storage.getEquippedWardrobeSlot()) {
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
            p.sendSystemMessage(MenuIcons.plain("No empty " + PIECE_NAMES[armorIdx] + " slot on this page.", ChatFormatting.RED));
        });

        MenuIcons.addNavigationRow(gui, 5, "Loadouts", LoadoutGui::open);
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
