package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.data.StashManager;
import catgirlclaude.slayersim.data.StashStorage;
import catgirlclaude.slayersim.items.InventoryHelper;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Interactive 6x9 Stash viewer ({@code /viewstash}) supporting both Material Stash and Item Stash
 * tabs, partial claiming, sack insertion, and clearing.
 */
public final class StashGui {

    public enum Tab {
        MATERIALS,
        ITEMS
    }

    private static final int PAGE_SIZE = 28; // rows 1..4, cols 1..7

    private StashGui() {
    }

    public static void open(ServerPlayer player, Tab tab, int page) {
        open(player, tab, page, false);
    }

    public static void open(ServerPlayer player, Tab tab, int page, boolean confirmClear) {
        Tab activeTab = tab == null ? Tab.MATERIALS : tab;
        SkyblockProfile profile = ProfileManager.getProfile(player);
        StashStorage stash = profile.getStashStorage();

        ServerGui gui = new ServerGui(6, Component.literal("View Stash"));
        gui.fillBorder(ServerGui.glassPaneFiller());

        // Top info header (slot 4)
        gui.setSlot(4, MenuIcons.button(
                Items.CHEST,
                "Your Stash",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.kv("Materials", String.format(Locale.ROOT, "%,d (%d types)",
                                stash.totalMaterialCount(), stash.materialTypeCount()), ChatFormatting.GREEN),
                        MenuIcons.kv("Items", String.format(Locale.ROOT, "%,d (%d stacks)",
                                stash.totalItemCount(), stash.itemEntryCount()), ChatFormatting.AQUA),
                        Component.empty(),
                        MenuIcons.plain("Items that don't fit in your inventory", ChatFormatting.GRAY),
                        MenuIcons.plain("are safely stored here.", ChatFormatting.GRAY)
                )
        ));

        int totalEntries = activeTab == Tab.MATERIALS
                ? stash.materialTypeCount()
                : stash.itemEntryCount();
        int maxPage = Math.max(0, (totalEntries - 1) / PAGE_SIZE);
        int clampedPage = Math.clamp(page, 0, maxPage);

        if (activeTab == Tab.MATERIALS) {
            renderMaterialsPage(gui, stash, profile, clampedPage);
        } else {
            renderItemsPage(gui, stash, profile, clampedPage);
        }

        // Prev / Next pagination
        if (clampedPage > 0) {
            gui.setSlot(45, MenuIcons.texturedHead(
                    MenuIcons.TEX_PREV_PAGE,
                    "Previous Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + clampedPage + " / " + (maxPage + 1), ChatFormatting.YELLOW))
            ), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                open(p, activeTab, clampedPage - 1, false);
            });
        }
        if (clampedPage < maxPage) {
            gui.setSlot(53, MenuIcons.texturedHead(
                    MenuIcons.TEX_NEXT_PAGE,
                    "Next Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (clampedPage + 2) + " / " + (maxPage + 1), ChatFormatting.YELLOW))
            ), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                open(p, activeTab, clampedPage + 1, false);
            });
        }

        // Bottom toolbar:
        // Slot 46: Switch Tab (Materials <-> Items)
        gui.setSlot(46, MenuIcons.button(
                activeTab == Tab.MATERIALS ? Items.DIAMOND_SWORD : Items.EMERALD,
                activeTab == Tab.MATERIALS ? "Switch to Item Stash" : "Switch to Material Stash",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.kv("Currently Viewing", activeTab == Tab.MATERIALS ? "Materials" : "Items", ChatFormatting.YELLOW),
                        MenuIcons.kv("Materials", String.format(Locale.ROOT, "%,d", stash.totalMaterialCount()), ChatFormatting.GREEN),
                        MenuIcons.kv("Items", String.format(Locale.ROOT, "%,d", stash.totalItemCount()), ChatFormatting.AQUA),
                        Component.empty(),
                        MenuIcons.plain("Click to switch!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            open(p, activeTab == Tab.MATERIALS ? Tab.ITEMS : Tab.MATERIALS, 0, false);
        });

        // Slot 47: Insert Materials into Sacks
        gui.setSlot(47, MenuIcons.texturedHead(
                MenuIcons.TEX_SACK_OF_SACKS,
                "Insert into Sacks",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Moves all stored materials into", ChatFormatting.GRAY),
                        MenuIcons.plain("your Sack storage.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Stored Materials", String.format(Locale.ROOT, "%,d", stash.totalMaterialCount()), ChatFormatting.YELLOW),
                        Component.empty(),
                        MenuIcons.plain("Click to move!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            StashManager.insertMaterialStashIntoSacks(p);
            open(p, activeTab, clampedPage, false);
        });

        // Slot 48: Pickup All Stash
        gui.setSlot(48, MenuIcons.button(
                Items.HOPPER,
                "Pickup All",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Claims as many stashed items", ChatFormatting.GRAY),
                        MenuIcons.plain("as fit in your inventory.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Total Stored", String.format(Locale.ROOT, "%,d", stash.totalCount()), ChatFormatting.YELLOW),
                        Component.empty(),
                        MenuIcons.plain("Click to claim! (/pickupstash)", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            StashManager.pickupStash(p, StashManager.PickupFilter.ALL);
            open(p, activeTab, clampedPage, false);
        });

        // Slot 49: Close
        gui.setSlot(49, MenuIcons.closeButton(), (p, s, a) -> p.closeContainer());

        // Slot 51: Clear Stash (two-step confirmation in-place)
        gui.setSlot(51, MenuIcons.button(
                confirmClear ? Items.TNT : Items.CAULDRON,
                confirmClear ? "Confirm Clear Stash" : "Clear Stash",
                ChatFormatting.RED,
                confirmClear
                        ? List.of(
                                MenuIcons.plain("WARNING: Deletes EVERY item and", ChatFormatting.RED),
                                MenuIcons.plain("material in your stash!", ChatFormatting.RED),
                                Component.empty(),
                                MenuIcons.plain("Click again to confirm!", ChatFormatting.DARK_RED)
                        )
                        : List.of(
                                MenuIcons.plain("Permanently deletes all items and", ChatFormatting.GRAY),
                                MenuIcons.plain("materials currently in your stash.", ChatFormatting.GRAY),
                                Component.empty(),
                                MenuIcons.plain("Click to clear! (/clearstash)", ChatFormatting.RED)
                        )
        ), (p, s, a) -> {
            if (!confirmClear) {
                MenuIcons.playClickSound(p);
                open(p, activeTab, clampedPage, true);
            } else {
                StashManager.clearStash(p);
                open(p, activeTab, 0, false);
            }
        });

        gui.open(player);
    }

    private static void renderMaterialsPage(ServerGui gui, StashStorage stash, SkyblockProfile profile, int page) {
        List<Map.Entry<String, Long>> entries = new ArrayList<>(stash.getMaterialCounts().entrySet());
        if (entries.isEmpty()) {
            gui.setSlot(22, MenuIcons.button(
                    Items.BARRIER,
                    "Material Stash Empty",
                    ChatFormatting.GRAY,
                    List.of(MenuIcons.plain("No stackable materials stored.", ChatFormatting.DARK_GRAY))
            ));
            return;
        }
        int start = page * PAGE_SIZE;
        int end = Math.min(entries.size(), start + PAGE_SIZE);
        for (int i = start; i < end; i++) {
            Map.Entry<String, Long> entry = entries.get(i);
            String itemId = entry.getKey();
            long count = entry.getValue();
            ItemStack preview = ItemRegistry.createStack(itemId);
            if (preview.isEmpty()) {
                preview = new ItemStack(Items.PAPER);
                preview.set(DataComponents.CUSTOM_NAME, MenuIcons.plain(itemId, ChatFormatting.WHITE));
            }
            List<Component> lore = copyLore(preview);
            lore.add(Component.empty());
            lore.add(MenuIcons.kv("Stored", String.format(Locale.ROOT, "%,d", count), ChatFormatting.GREEN));
            lore.add(MenuIcons.plain("Click to claim 1 stack", ChatFormatting.YELLOW));
            lore.add(MenuIcons.plain("Shift-click to fill inventory", ChatFormatting.YELLOW));
            preview.set(DataComponents.LORE, new ItemLore(lore));

            int gridIdx = i - start;
            int row = 1 + (gridIdx / 7);
            int col = 1 + (gridIdx % 7);
            gui.setSlot(row, col, preview, (p, s, action) -> {
                claimMaterial(p, profile, itemId, action == ServerGui.ClickAction.SHIFT_LEFT || action == ServerGui.ClickAction.SHIFT_RIGHT);
                open(p, Tab.MATERIALS, page, false);
            });
        }
    }

    private static void renderItemsPage(ServerGui gui, StashStorage stash, SkyblockProfile profile, int page) {
        List<ItemStack> items = stash.getItems();
        if (items.isEmpty()) {
            gui.setSlot(22, MenuIcons.button(
                    Items.BARRIER,
                    "Item Stash Empty",
                    ChatFormatting.GRAY,
                    List.of(MenuIcons.plain("No items stored.", ChatFormatting.DARK_GRAY))
            ));
            return;
        }
        int start = page * PAGE_SIZE;
        int end = Math.min(items.size(), start + PAGE_SIZE);
        for (int i = start; i < end; i++) {
            int stashIndex = i;
            ItemStack stored = items.get(i);
            ItemStack preview = stored.copy();
            List<Component> lore = copyLore(preview);
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Click to claim!", ChatFormatting.YELLOW));
            preview.set(DataComponents.LORE, new ItemLore(lore));

            int gridIdx = i - start;
            int row = 1 + (gridIdx / 7);
            int col = 1 + (gridIdx % 7);
            gui.setSlot(row, col, preview, (p, s, action) -> {
                claimItem(p, profile, stashIndex);
                open(p, Tab.ITEMS, page, false);
            });
        }
    }

    private static void claimMaterial(ServerPlayer player, SkyblockProfile profile, String itemId, boolean fillAll) {
        StashStorage stash = profile.getStashStorage();
        long available = stash.getMaterialCount(itemId);
        if (available <= 0L) {
            return;
        }
        long claimed = 0L;
        do {
            ItemStack template = ItemRegistry.createStack(itemId);
            if (template.isEmpty()) {
                break;
            }
            int chunk = (int) Math.min(available - claimed, Math.max(1, template.getMaxStackSize()));
            if (chunk <= 0) {
                break;
            }
            template.setCount(chunk);
            ItemStack leftover = InventoryHelper.insertPartial(player.getInventory(), template);
            int inserted = chunk - leftover.getCount();
            if (inserted <= 0) {
                break;
            }
            stash.takeMaterial(itemId, inserted);
            claimed += inserted;
            if (!leftover.isEmpty()) {
                break;
            }
        } while (fillAll && claimed < available);

        if (claimed > 0L) {
            profile.markDirty();
            player.inventoryMenu.sendAllDataToRemote();
            MenuIcons.playClickSound(player);
        } else {
            InventoryHelper.notifyInventoryFull(player);
        }
    }

    private static void claimItem(ServerPlayer player, SkyblockProfile profile, int stashIndex) {
        StashStorage stash = profile.getStashStorage();
        ItemStack stored = stash.getItem(stashIndex);
        if (stored.isEmpty()) {
            return;
        }
        int before = stored.getCount();
        ItemStack leftover = InventoryHelper.insertPartial(player.getInventory(), stored.copy());
        int inserted = before - leftover.getCount();
        if (inserted <= 0) {
            InventoryHelper.notifyInventoryFull(player);
            return;
        }
        if (leftover.isEmpty()) {
            stash.removeItem(stashIndex);
        } else {
            stash.replaceItem(stashIndex, leftover);
        }
        profile.markDirty();
        player.inventoryMenu.sendAllDataToRemote();
        MenuIcons.playClickSound(player);
    }

    private static List<Component> copyLore(ItemStack stack) {
        ItemLore lore = stack.get(DataComponents.LORE);
        return lore != null ? new ArrayList<>(lore.lines()) : new ArrayList<>();
    }
}
