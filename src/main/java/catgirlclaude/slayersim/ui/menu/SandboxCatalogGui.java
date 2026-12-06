package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.items.DungeonFloor;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.menu.CatalogModel.ArmorSetEntry;
import catgirlclaude.slayersim.ui.menu.CatalogModel.CatalogCategory;
import catgirlclaude.slayersim.ui.menu.CatalogModel.UpgradeFamily;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/**
 * Revamped Alpha Centauri Item Catalog with categories, multi-tier upgrade submenus,
 * armor set piece submenus (staying open on click), fragged set pairing, and Dungeon
 * Mob Armor stat-boost &amp; floor-of-origin controls.
 */
public final class SandboxCatalogGui {

    private static final int[] GRID_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private static final int[] ARMOR_PIECE_SLOTS = {19, 21, 23, 25};

    private static final int[] CATEGORY_SLOTS = {19, 21, 23, 25, 29, 31, 33};

    private SandboxCatalogGui() {
    }

    public static void open(ServerPlayer player) {
        ServerGui gui = new ServerGui(6, Component.literal("Item Catalog"));

        gui.setSlot(4, MenuIcons.button(
                Items.CHEST,
                "Item Catalog",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain("Browse registered SkyBlock items by", ChatFormatting.GRAY),
                        MenuIcons.plain("category, upgraded tiers, and armor sets.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click a category below to open!", ChatFormatting.YELLOW)
                )
        ));

        CatalogCategory[] cats = CatalogCategory.values();
        for (int i = 0; i < cats.length && i < CATEGORY_SLOTS.length; i++) {
            CatalogCategory cat = cats[i];
            int count = cat == CatalogCategory.ARMOR
                    ? CatalogModel.getArmorSets().size()
                    : CatalogModel.getItemsForCategory(cat).size();
            String unit = cat == CatalogCategory.ARMOR ? "Armor Sets" : "Entries";

            gui.setSlot(CATEGORY_SLOTS[i], iconForCategory(cat, count, unit),
                    (p, s, a) -> openCategory(p, cat, 0));
        }

        MenuIcons.addNavigationRow(gui, 5, "Centauri", CentauriGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openCategory(ServerPlayer player, CatalogCategory category, int pageIndex) {
        if (category == CatalogCategory.ARMOR) {
            openArmorCategory(player, pageIndex);
            return;
        }

        List<SkyblockItem> items = CatalogModel.getItemsForCategory(category);
        int totalPages = Math.max(1, (int) Math.ceil(items.size() / (double) GRID_SLOTS.length));
        int page = Math.clamp(pageIndex, 0, totalPages - 1);

        ServerGui gui = new ServerGui(6, Component.literal("Catalog ➜ " + category.getDisplayName()));

        gui.setSlot(4, MenuIcons.button(
                Items.CHEST,
                category.getDisplayName() + " (" + (page + 1) + "/" + totalPages + ")",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain(category.getDescription(), ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Left-Click: Give 1", ChatFormatting.YELLOW),
                        MenuIcons.plain("Right-Click: Stack or Upgraded Versions", ChatFormatting.AQUA),
                        MenuIcons.plain("Shift-Left-Click: Fill empty inventory", ChatFormatting.GOLD)
                )
        ));

        int start = page * GRID_SLOTS.length;
        for (int i = 0; i < GRID_SLOTS.length; i++) {
            int idx = start + i;
            if (idx >= items.size()) {
                break;
            }
            SkyblockItem item = items.get(idx);
            UpgradeFamily family = category == CatalogCategory.COLLECTIONS
                    ? CatalogModel.findUpgradeFamily(item.getSkyblockId())
                    : null;

            ItemStack preview = buildCategoryPreviewStack(item, family);

            gui.setSlot(GRID_SLOTS[i], preview, (p, s, action) -> {
                if (family != null && action == ServerGui.ClickAction.RIGHT) {
                    openUpgradeFamily(p, family, category, page);
                    return;
                }
                CatalogModel.giveCatalogItem(p, item, 0, null, action);
            });
        }

        if (page > 0) {
            gui.setSlot(45, MenuIcons.button(Items.ARROW, "Previous Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + page, ChatFormatting.YELLOW))),
                    (p, s, a) -> openCategory(p, category, page - 1));
        }
        MenuIcons.addNavigationRow(gui, 5, "Item Catalog", SandboxCatalogGui::open);
        if (page + 1 < totalPages) {
            gui.setSlot(53, MenuIcons.button(Items.ARROW, "Next Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (page + 2), ChatFormatting.YELLOW))),
                    (p, s, a) -> openCategory(p, category, page + 1));
        }

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static void openArmorCategory(ServerPlayer player, int pageIndex) {
        List<ArmorSetEntry> sets = CatalogModel.getArmorSets();
        int totalPages = Math.max(1, (int) Math.ceil(sets.size() / (double) GRID_SLOTS.length));
        int page = Math.clamp(pageIndex, 0, totalPages - 1);

        ServerGui gui = new ServerGui(6, Component.literal("Catalog ➜ Armor"));

        gui.setSlot(4, MenuIcons.button(
                Items.DIAMOND_CHESTPLATE,
                "Armor Sets (" + (page + 1) + "/" + totalPages + ")",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain("Armor sets are represented by their Helmet", ChatFormatting.GRAY),
                        MenuIcons.plain("(or best piece). Fragged variants appear", ChatFormatting.GRAY),
                        MenuIcons.plain("directly beside their base set.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Left-Click: Give full set", ChatFormatting.YELLOW),
                        MenuIcons.plain("Right-Click: Open pieces & options submenu", ChatFormatting.AQUA)
                )
        ));

        int start = page * GRID_SLOTS.length;
        for (int i = 0; i < GRID_SLOTS.length; i++) {
            int idx = start + i;
            if (idx >= sets.size()) {
                break;
            }
            ArmorSetEntry entry = sets.get(idx);
            SkyblockItem rep = entry.representativePiece();
            ItemStack preview = rep.createItemStack();
            preview.set(DataComponents.CUSTOM_NAME, MenuIcons.text(entry.displayName(), rep.getBaseRarity().getColor()));

            List<Component> extra = new ArrayList<>();
            extra.add(Component.empty());
            extra.add(MenuIcons.plain("Pieces in set (" + entry.pieces().size() + "):", ChatFormatting.GRAY));
            for (SkyblockItem piece : entry.pieces()) {
                extra.add(MenuIcons.plain("  • " + piece.getDisplayName(), piece.getBaseRarity().getColor()));
            }
            if (entry.fragged()) {
                extra.add(MenuIcons.plain("⚚ Upgraded (Fragged) Variant", ChatFormatting.GOLD));
            }
            if (entry.dungeonMobArmor()) {
                extra.add(MenuIcons.plain("Dungeon Mob Armor (Boost & Floor customizable)", ChatFormatting.LIGHT_PURPLE));
            }
            extra.add(Component.empty());
            extra.add(MenuIcons.plain("Left-Click: Give full set", ChatFormatting.YELLOW));
            extra.add(MenuIcons.plain("Right-Click: Choose pieces & options", ChatFormatting.AQUA));
            appendPreviewLore(preview, extra);

            gui.setSlot(GRID_SLOTS[i], preview, (p, s, action) -> {
                if (action == ServerGui.ClickAction.RIGHT) {
                    openArmorSet(p, entry, page, 0, DungeonFloor.F7);
                } else {
                    CatalogModel.giveFullArmorSet(p, entry, 0, entry.dungeonMobArmor() ? DungeonFloor.F7 : null);
                }
            });
        }

        if (page > 0) {
            gui.setSlot(45, MenuIcons.button(Items.ARROW, "Previous Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + page, ChatFormatting.YELLOW))),
                    (p, s, a) -> openArmorCategory(p, page - 1));
        }
        MenuIcons.addNavigationRow(gui, 5, "Item Catalog", SandboxCatalogGui::open);
        if (page + 1 < totalPages) {
            gui.setSlot(53, MenuIcons.button(Items.ARROW, "Next Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (page + 2), ChatFormatting.YELLOW))),
                    (p, s, a) -> openArmorCategory(p, page + 1));
        }

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openUpgradeFamily(
            ServerPlayer player,
            UpgradeFamily family,
            CatalogCategory backCategory,
            int backPage
    ) {
        openUpgradeFamily(player, family, backCategory, backPage, 0);
    }

    public static void openUpgradeFamily(
            ServerPlayer player,
            UpgradeFamily family,
            CatalogCategory backCategory,
            int backPage,
            int pageIndex
    ) {
        List<SkyblockItem> tiers = family.resolveItems();
        boolean paginated = tiers.size() > 7;
        int totalPages = paginated ? Math.max(1, (int) Math.ceil(tiers.size() / (double) GRID_SLOTS.length)) : 1;
        int page = Math.clamp(pageIndex, 0, totalPages - 1);

        ServerGui gui = new ServerGui(6, Component.literal("Versions ➜ " + family.displayName()));

        String headerTitle = paginated
                ? family.displayName() + " Tiers (" + (page + 1) + "/" + totalPages + ")"
                : family.displayName() + " Tiers";
        gui.setSlot(4, MenuIcons.button(
                Items.CRAFTING_TABLE,
                headerTitle,
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.plain("Select any upgraded version below.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Left-Click: Give 1", ChatFormatting.YELLOW),
                        MenuIcons.plain("Right-Click: Give stack (x64)", ChatFormatting.AQUA),
                        MenuIcons.plain("Shift-Left-Click: Fill all empty slots", ChatFormatting.GOLD)
                )
        ));

        if (paginated) {
            int start = page * GRID_SLOTS.length;
            for (int i = 0; i < GRID_SLOTS.length; i++) {
                int idx = start + i;
                if (idx >= tiers.size()) {
                    break;
                }
                SkyblockItem tierItem = tiers.get(idx);
                gui.setSlot(GRID_SLOTS[i], buildUpgradeTierPreview(tierItem), (p, s, action) ->
                        CatalogModel.giveCatalogItem(p, tierItem, 0, null, action));
            }
            if (page > 0) {
                gui.setSlot(45, MenuIcons.button(Items.ARROW, "Previous Page", ChatFormatting.GREEN,
                        List.of(MenuIcons.plain("Page " + page, ChatFormatting.YELLOW))),
                        (p, s, a) -> openUpgradeFamily(p, family, backCategory, backPage, page - 1));
            }
            if (page + 1 < totalPages) {
                gui.setSlot(53, MenuIcons.button(Items.ARROW, "Next Page", ChatFormatting.GREEN,
                        List.of(MenuIcons.plain("Page " + (page + 2), ChatFormatting.YELLOW))),
                        (p, s, a) -> openUpgradeFamily(p, family, backCategory, backPage, page + 1));
            }
        } else {
            int[] slots = upgradeTierRowSlots(tiers.size());
            for (int i = 0; i < slots.length; i++) {
                SkyblockItem tierItem = tiers.get(i);
                gui.setSlot(slots[i], buildUpgradeTierPreview(tierItem), (p, s, action) ->
                        CatalogModel.giveCatalogItem(p, tierItem, 0, null, action));
            }
        }

        MenuIcons.addNavigationRow(gui, 5, backCategory.getDisplayName(),
                p -> openCategory(p, backCategory, backPage));
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    static int[] upgradeTierRowSlots(int tierCount) {
        int count = Math.clamp(tierCount, 0, 7);
        if (count == 2) {
            return new int[]{21, 23};
        }
        int startSlot = Math.max(19, 22 - count / 2);
        int[] slots = new int[count];
        for (int i = 0; i < count; i++) {
            slots[i] = startSlot + i;
        }
        return slots;
    }

    private static ItemStack buildUpgradeTierPreview(SkyblockItem tierItem) {
        ItemStack preview = tierItem.createItemStack();
        appendPreviewLore(preview, List.of(
                Component.empty(),
                MenuIcons.plain("Left-Click: Give 1", ChatFormatting.YELLOW),
                MenuIcons.plain("Right-Click: Give stack (x64)", ChatFormatting.AQUA),
                MenuIcons.plain("Shift-Left-Click: Fill empty inventory", ChatFormatting.GOLD)
        ));
        return preview;
    }

    public static void openArmorSet(
            ServerPlayer player,
            ArmorSetEntry entry,
            int backPage,
            int statBoost,
            DungeonFloor floor
    ) {
        int clampedBoost = Math.clamp(statBoost, 0, 50);
        DungeonFloor activeFloor = floor != null ? floor : DungeonFloor.F7;

        ServerGui gui = new ServerGui(6, Component.literal("Armor ➜ " + entry.displayName()));

        List<Component> fullSetLore = new ArrayList<>();
        fullSetLore.add(MenuIcons.plain("Gives all " + entry.pieces().size() + " pieces without closing.", ChatFormatting.GRAY));
        if (entry.dungeonMobArmor()) {
            fullSetLore.add(MenuIcons.kv("Stat Boost", clampedBoost + "% / 50%", ChatFormatting.GOLD));
            fullSetLore.add(MenuIcons.kv("Floor of Origin", activeFloor.getDisplayName(), ChatFormatting.AQUA));
        }
        fullSetLore.add(Component.empty());
        fullSetLore.add(MenuIcons.plain("Click to give full set!", ChatFormatting.YELLOW));

        gui.setSlot(13, MenuIcons.button(
                Items.NETHER_STAR,
                "Give Full Set",
                ChatFormatting.GOLD,
                fullSetLore
        ), (p, s, a) -> CatalogModel.giveFullArmorSet(
                p, entry, clampedBoost, entry.dungeonMobArmor() ? activeFloor : null));

        List<SkyblockItem> pieces = entry.pieces();
        for (int i = 0; i < pieces.size() && i < ARMOR_PIECE_SLOTS.length; i++) {
            SkyblockItem piece = pieces.get(i);
            ItemData data = CatalogModel.buildPieceData(
                    piece, clampedBoost, entry.dungeonMobArmor() ? activeFloor : null);
            ItemStack preview = piece.createItemStack(data);
            appendPreviewLore(preview, List.of(
                    Component.empty(),
                    MenuIcons.plain("Click to give piece (stays open)!", ChatFormatting.YELLOW),
                    MenuIcons.plain("Shift-Left-Click: Fill empty slots", ChatFormatting.GOLD)
            ));
            gui.setSlot(ARMOR_PIECE_SLOTS[i], preview, (p, s, action) -> {
                ServerGui.ClickAction spawnAction = action == ServerGui.ClickAction.SHIFT_LEFT
                        ? ServerGui.ClickAction.SHIFT_LEFT
                        : ServerGui.ClickAction.LEFT;
                CatalogModel.giveCatalogItem(
                        p, piece, clampedBoost, entry.dungeonMobArmor() ? activeFloor : null, spawnAction);
            });
        }

        if (entry.dungeonMobArmor()) {
            // Row 3: Dungeon Stat Boost (0% - 50%) and Floor of Origin
            gui.setSlot(28, MenuIcons.button(
                    Items.STAINED_GLASS.red(),
                    "-10% Stat Boost",
                    ChatFormatting.RED,
                    List.of(MenuIcons.plain("Current: " + clampedBoost + "%", ChatFormatting.GRAY))
            ), (p, s, a) -> openArmorSet(p, entry, backPage, clampedBoost - 10, activeFloor));

            gui.setSlot(29, MenuIcons.button(
                    Items.STAINED_GLASS.orange(),
                    "-1% Stat Boost",
                    ChatFormatting.GOLD,
                    List.of(MenuIcons.plain("Current: " + clampedBoost + "%", ChatFormatting.GRAY))
            ), (p, s, a) -> openArmorSet(p, entry, backPage, clampedBoost - 1, activeFloor));

            gui.setSlot(30, MenuIcons.button(
                    Items.ANVIL,
                    "Stat Boost: " + clampedBoost + "% / 50%",
                    clampedBoost >= 50 ? ChatFormatting.GOLD : ChatFormatting.GREEN,
                    List.of(
                            MenuIcons.plain("Scales base item stats by +" + clampedBoost + "%.", ChatFormatting.GRAY),
                            MenuIcons.plain("50% boost upgrades rarity by +1 tier!", ChatFormatting.LIGHT_PURPLE),
                            Component.empty(),
                            MenuIcons.plain("Right-Click: Toggle 0% / 50% max", ChatFormatting.YELLOW)
                    )
            ), (p, s, action) -> {
                if (action == ServerGui.ClickAction.RIGHT) {
                    int toggled = clampedBoost >= 50 ? 0 : 50;
                    openArmorSet(p, entry, backPage, toggled, activeFloor);
                }
            });

            gui.setSlot(31, MenuIcons.button(
                    Items.STAINED_GLASS.lime(),
                    "+1% Stat Boost",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Current: " + clampedBoost + "%", ChatFormatting.GRAY))
            ), (p, s, a) -> openArmorSet(p, entry, backPage, clampedBoost + 1, activeFloor));

            gui.setSlot(32, MenuIcons.button(
                    Items.EMERALD_BLOCK,
                    "+10% Stat Boost",
                    ChatFormatting.AQUA,
                    List.of(MenuIcons.plain("Current: " + clampedBoost + "%", ChatFormatting.GRAY))
            ), (p, s, a) -> openArmorSet(p, entry, backPage, clampedBoost + 10, activeFloor));

            List<Component> floorLore = new ArrayList<>();
            floorLore.add(MenuIcons.kv("Selected", activeFloor.getDisplayName() + " (" + activeFloor.getCode() + ")",
                    activeFloor.isMasterMode() ? ChatFormatting.RED : ChatFormatting.AQUA));
            floorLore.add(Component.empty());
            StringBuilder row = new StringBuilder();
            for (DungeonFloor df : DungeonFloor.values()) {
                if (!row.isEmpty()) {
                    row.append(" ");
                }
                row.append(df == activeFloor ? "[" + df.getCode() + "]" : df.getCode());
                if (df == DungeonFloor.F7 || df == DungeonFloor.M7) {
                    floorLore.add(MenuIcons.plain(row.toString(), df.isMasterMode() ? ChatFormatting.RED : ChatFormatting.GRAY));
                    row.setLength(0);
                }
            }
            if (!row.isEmpty()) {
                floorLore.add(MenuIcons.plain(row.toString(), ChatFormatting.GRAY));
            }
            floorLore.add(Component.empty());
            floorLore.add(MenuIcons.plain("Left-Click: Next floor", ChatFormatting.YELLOW));
            floorLore.add(MenuIcons.plain("Right-Click: Previous floor", ChatFormatting.AQUA));

            gui.setSlot(34, MenuIcons.button(
                    Items.MAP,
                    "Floor of Origin: " + activeFloor.getCode(),
                    activeFloor.isMasterMode() ? ChatFormatting.RED : ChatFormatting.AQUA,
                    floorLore
            ), (p, s, action) -> {
                DungeonFloor next = action == ServerGui.ClickAction.RIGHT
                        ? activeFloor.previous()
                        : activeFloor.next();
                openArmorSet(p, entry, backPage, clampedBoost, next);
            });
        }

        MenuIcons.addNavigationRow(gui, 5, "Armor Sets", p -> openArmorCategory(p, backPage));
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static ItemStack iconForCategory(CatalogCategory cat, int count, String unit) {
        List<Component> lore = List.of(
                MenuIcons.plain(cat.getDescription(), ChatFormatting.GRAY),
                Component.empty(),
                MenuIcons.kv(unit, Integer.toString(count), ChatFormatting.AQUA),
                Component.empty(),
                MenuIcons.plain("Click to browse!", ChatFormatting.YELLOW)
        );
        if (cat == CatalogCategory.ACCESSORIES) {
            return MenuIcons.texturedHead(MenuIcons.TEX_BAGS, cat.getDisplayName(), ChatFormatting.GREEN, lore);
        }
        Item icon = switch (cat) {
            case WEAPONS -> Items.DIAMOND_SWORD;
            case ARMOR -> Items.DIAMOND_CHESTPLATE;
            case COLLECTIONS -> Items.PAINTING;
            case MISCELLANEOUS -> Items.SHULKER_BOX;
            case UPGRADES -> Items.ENCHANTED_BOOK;
            case EQUIPMENT -> Items.LEATHER_CHESTPLATE;
            default -> Items.CHEST;
        };
        return MenuIcons.button(icon, cat.getDisplayName(), ChatFormatting.LIGHT_PURPLE, lore);
    }

    static ItemStack buildCategoryPreviewStack(SkyblockItem item, UpgradeFamily family) {
        ItemStack preview = item.createItemStack();
        int previewCount = CatalogModel.getPreviewStackCount(family);
        if (previewCount > preview.getMaxStackSize()) {
            preview.set(DataComponents.MAX_STACK_SIZE, 99);
        }
        preview.setCount(previewCount);
        appendPreviewLore(preview, buildCategoryPreviewHints(item, family));
        return preview;
    }

    static List<Component> buildCategoryPreviewHints(SkyblockItem item, UpgradeFamily family) {
        if (family != null) {
            return List.of(
                    Component.empty(),
                    MenuIcons.plain("Left-Click: Give 1", ChatFormatting.YELLOW),
                    MenuIcons.plain("Right-Click: Choose upgraded version", ChatFormatting.LIGHT_PURPLE),
                    MenuIcons.plain("Shift-Left-Click: Fill empty slots", ChatFormatting.GOLD)
            );
        }
        List<Component> hints = new ArrayList<>();
        hints.add(Component.empty());
        hints.add(MenuIcons.plain("Left-Click: Give 1", ChatFormatting.YELLOW));
        if (item != null && item.isStackable()) {
            hints.add(MenuIcons.plain("Right-Click: Give stack (x64)", ChatFormatting.AQUA));
        }
        hints.add(MenuIcons.plain("Shift-Left-Click: Fill empty slots", ChatFormatting.GOLD));
        return hints;
    }

    private static void appendPreviewLore(ItemStack stack, List<Component> extra) {
        ItemLore existing = stack.get(DataComponents.LORE);
        List<Component> combined = new ArrayList<>();
        if (existing != null) {
            combined.addAll(existing.lines());
        }
        combined.addAll(extra);
        stack.set(DataComponents.LORE, new ItemLore(combined));
    }
}
