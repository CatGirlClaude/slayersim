package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.items.DungeonFloor;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.pets.PetRegistry;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.ServerSignInput;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.CatalogModel.ArmorSetEntry;
import catgirlclaude.slayersim.ui.menu.CatalogModel.CatalogCategory;
import catgirlclaude.slayersim.ui.menu.CatalogModel.CatalogViewState;
import catgirlclaude.slayersim.ui.menu.CatalogModel.SortMode;
import catgirlclaude.slayersim.ui.menu.CatalogModel.UpgradeFamily;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Alpha Centauri Item Catalog with categories, multi-tier upgrade submenus,
 * armor set previews &amp; piece submenus, Sort/Rarity Filter/Sign Search,
 * and Dungeon Mob Armor Stat Boost &amp; Floor of Origin controls.
 */
public final class SandboxCatalogGui {

    private static final int[] GRID_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private static final int[] CATEGORY_SLOTS = {19, 21, 23, 25, 28, 30, 32, 34};

    private SandboxCatalogGui() {
    }

    public static void open(ServerPlayer player) {
        ServerGui gui = new ServerGui(6, Component.literal("Item Catalog"));

        gui.setSlot(4, MenuIcons.button(
                Items.CHEST,
                "Item Catalog",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain("Browse SkyBlock items by category.", ChatFormatting.GRAY)
                )
        ));

        CatalogCategory[] cats = CatalogCategory.values();
        for (int i = 0; i < cats.length && i < CATEGORY_SLOTS.length; i++) {
            CatalogCategory cat = cats[i];
            int count;
            String unit;
            if (cat == CatalogCategory.ARMOR) {
                count = CatalogModel.getArmorSets().size();
                unit = "Armor Sets";
            } else if (cat == CatalogCategory.PETS) {
                count = PetRegistry.all().size() + CatalogModel.getItemsForCategory(CatalogCategory.PETS).size();
                unit = "Pets & Items";
            } else {
                count = CatalogModel.getItemsForCategory(cat).size();
                unit = "Entries";
            }

            gui.setSlot(CATEGORY_SLOTS[i], iconForCategory(cat, count, unit), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                openCategory(p, cat, CatalogViewState.DEFAULT);
            });
        }

        MenuIcons.addNavigationRow(gui, 5, "Centauri", CentauriGui::open);
        gui.setSlot(50, MenuIcons.button(
                Items.OAK_SIGN,
                "Search All Items",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Find any item across all categories.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to search!", ChatFormatting.YELLOW)
                )
        ), (p, s, action) -> {
            MenuIcons.playClickSound(p);
            ServerSignInput.open(p, "", "^^^^^^^^^^^^^^^", "Enter search", "query above", query -> {
                MenuIcons.playClickSound(p);
                if (query == null || query.isBlank()) {
                    open(p);
                } else {
                    openGlobalSearch(p, CatalogViewState.DEFAULT.withSearchQuery(query));
                }
            });
        });
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openGlobalSearch(ServerPlayer player, CatalogViewState viewState) {
        CatalogViewState active = viewState == null ? CatalogViewState.DEFAULT : viewState;
        List<SkyblockItem> items = CatalogModel.searchAllItems(active);
        int totalPages = Math.max(1, (int) Math.ceil(items.size() / (double) GRID_SLOTS.length));
        int page = Math.clamp(active.page(), 0, totalPages - 1);
        CatalogViewState normalized = active.withPage(page);

        ServerGui gui = new ServerGui(6, Component.literal("Catalog - Search"));

        String queryDisplay = normalized.searchQuery().isEmpty()
                ? "All Items"
                : "\"" + normalized.searchQuery() + "\"";
        gui.setSlot(4, MenuIcons.button(
                Items.OAK_SIGN,
                "Search Results (" + (page + 1) + "/" + totalPages + ")",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.kv("Query", queryDisplay, ChatFormatting.AQUA),
                        MenuIcons.kv("Matches", Integer.toString(items.size()), ChatFormatting.GREEN)
                )
        ));

        if (items.isEmpty()) {
            gui.setSlot(22, noResultsIcon());
        } else {
            int start = page * GRID_SLOTS.length;
            for (int i = 0; i < GRID_SLOTS.length; i++) {
                int idx = start + i;
                if (idx >= items.size()) {
                    break;
                }
                SkyblockItem item = items.get(idx);
                ItemStack preview = CatalogModel.buildItemPreview(item, null);
                gui.setSlot(GRID_SLOTS[i], preview, (p, s, action) ->
                        CatalogModel.giveCatalogItem(p, item, 0, null, action));
            }
        }

        if (page > 0) {
            gui.setSlot(45, MenuIcons.button(Items.ARROW, "Previous Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + page, ChatFormatting.YELLOW))), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                openGlobalSearch(p, normalized.withPage(page - 1));
            });
        }
        MenuIcons.addNavigationRow(gui, 5, "Item Catalog", SandboxCatalogGui::open);
        addFilterSortSearchBar(gui, normalized, nextState -> openGlobalSearch(player, nextState));
        if (page + 1 < totalPages) {
            gui.setSlot(53, MenuIcons.button(Items.ARROW, "Next Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (page + 2), ChatFormatting.YELLOW))), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                openGlobalSearch(p, normalized.withPage(page + 1));
            });
        }

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openCategory(ServerPlayer player, CatalogCategory category, int pageIndex) {
        openCategory(player, category, CatalogViewState.DEFAULT.withPage(pageIndex));
    }

    public static void openCategory(ServerPlayer player, CatalogCategory category, CatalogViewState viewState) {
        CatalogViewState active = viewState == null ? CatalogViewState.DEFAULT : viewState;
        if (category == CatalogCategory.ARMOR) {
            openArmorCategory(player, active);
            return;
        }
        if (category == CatalogCategory.PETS) {
            CentauriPetsGui.open(player);
            return;
        }

        List<SkyblockItem> items = CatalogModel.filterAndSortItems(CatalogModel.getItemsForCategory(category), active);
        int totalPages = Math.max(1, (int) Math.ceil(items.size() / (double) GRID_SLOTS.length));
        int page = Math.clamp(active.page(), 0, totalPages - 1);
        CatalogViewState normalized = active.withPage(page);

        ServerGui gui = new ServerGui(6, Component.literal("Catalog - " + category.getDisplayName()));

        gui.setSlot(4, categoryHeaderIcon(category, page, totalPages, items.size(), normalized));

        if (items.isEmpty()) {
            gui.setSlot(22, noResultsIcon());
        } else {
            int start = page * GRID_SLOTS.length;
            for (int i = 0; i < GRID_SLOTS.length; i++) {
                int idx = start + i;
                if (idx >= items.size()) {
                    break;
                }
                SkyblockItem item = items.get(idx);
                UpgradeFamily family = CatalogModel.findUpgradeFamily(item.getSkyblockId());

                ItemStack preview = buildCategoryPreviewStack(item, family);

                gui.setSlot(GRID_SLOTS[i], preview, (p, s, action) -> {
                    if (family != null && action == ServerGui.ClickAction.RIGHT) {
                        MenuIcons.playClickSound(p);
                        openUpgradeFamily(p, family, category, normalized, CatalogViewState.DEFAULT);
                        return;
                    }
                    CatalogModel.giveCatalogItem(p, item, 0, null, action);
                });
            }
        }

        if (page > 0) {
            gui.setSlot(45, MenuIcons.button(Items.ARROW, "Previous Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + page, ChatFormatting.YELLOW))), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                openCategory(p, category, normalized.withPage(page - 1));
            });
        }
        MenuIcons.addNavigationRow(gui, 5, "Item Catalog", SandboxCatalogGui::open);
        addFilterSortSearchBar(gui, normalized, nextState -> openCategory(player, category, nextState));
        if (page + 1 < totalPages) {
            gui.setSlot(53, MenuIcons.button(Items.ARROW, "Next Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (page + 2), ChatFormatting.YELLOW))), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                openCategory(p, category, normalized.withPage(page + 1));
            });
        }

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static void openArmorCategory(ServerPlayer player, CatalogViewState viewState) {
        CatalogViewState active = viewState == null ? CatalogViewState.DEFAULT : viewState;
        List<ArmorSetEntry> sets = CatalogModel.filterAndSortArmorSets(CatalogModel.getArmorSets(), active);
        int totalPages = Math.max(1, (int) Math.ceil(sets.size() / (double) GRID_SLOTS.length));
        int page = Math.clamp(active.page(), 0, totalPages - 1);
        CatalogViewState normalized = active.withPage(page);

        ServerGui gui = new ServerGui(6, Component.literal("Catalog - Armor"));

        gui.setSlot(4, MenuIcons.button(
                Items.DIAMOND_CHESTPLATE,
                "Armor Sets (" + (page + 1) + "/" + totalPages + ")",
                ChatFormatting.LIGHT_PURPLE,
                List.of(MenuIcons.plain("Armor sets and standalone pieces.", ChatFormatting.GRAY))
        ));

        if (sets.isEmpty()) {
            gui.setSlot(22, noResultsIcon());
        } else {
            int start = page * GRID_SLOTS.length;
            for (int i = 0; i < GRID_SLOTS.length; i++) {
                int idx = start + i;
                if (idx >= sets.size()) {
                    break;
                }
                ArmorSetEntry entry = sets.get(idx);
                ItemStack preview = CatalogModel.buildArmorSetPreview(entry);

                gui.setSlot(GRID_SLOTS[i], preview, (p, s, action) -> {
                    DungeonFloor defaultFloor = entry.obtainableFloors().isEmpty()
                            ? null
                            : entry.obtainableFloors().getLast();
                    int defaultBoost = entry.dungeonMobArmor() ? 50 : 0;
                    if (action == ServerGui.ClickAction.RIGHT
                            && (entry.pieces().size() > 1 || entry.dungeonMobArmor())) {
                        MenuIcons.playClickSound(p);
                        openArmorSet(p, entry, normalized, defaultBoost, defaultFloor);
                    } else {
                        CatalogModel.giveFullArmorSet(p, entry, defaultBoost, defaultFloor);
                    }
                });
            }
        }

        if (page > 0) {
            gui.setSlot(45, MenuIcons.button(Items.ARROW, "Previous Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + page, ChatFormatting.YELLOW))), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                openArmorCategory(p, normalized.withPage(page - 1));
            });
        }
        MenuIcons.addNavigationRow(gui, 5, "Item Catalog", SandboxCatalogGui::open);
        addFilterSortSearchBar(gui, normalized, nextState -> openArmorCategory(player, nextState));
        if (page + 1 < totalPages) {
            gui.setSlot(53, MenuIcons.button(Items.ARROW, "Next Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (page + 2), ChatFormatting.YELLOW))), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                openArmorCategory(p, normalized.withPage(page + 1));
            });
        }

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openPetItems(ServerPlayer player, CatalogViewState viewState) {
        CatalogViewState active = viewState == null ? CatalogViewState.DEFAULT : viewState;
        List<SkyblockItem> items = CatalogModel.filterAndSortItems(
                CatalogModel.getItemsForCategory(CatalogCategory.PETS), active);
        int totalPages = Math.max(1, (int) Math.ceil(items.size() / (double) GRID_SLOTS.length));
        int page = Math.clamp(active.page(), 0, totalPages - 1);
        CatalogViewState normalized = active.withPage(page);

        ServerGui gui = new ServerGui(6, Component.literal("Catalog - Pet Items"));

        gui.setSlot(4, MenuIcons.button(
                Items.NAME_TAG,
                "Pet Items & Kat (" + (page + 1) + "/" + totalPages + ")",
                ChatFormatting.LIGHT_PURPLE,
                List.of(MenuIcons.plain("Pet Items, Kat Flowers, and Kat Bouquets.", ChatFormatting.GRAY))
        ));

        if (items.isEmpty()) {
            gui.setSlot(22, noResultsIcon());
        } else {
            int start = page * GRID_SLOTS.length;
            for (int i = 0; i < GRID_SLOTS.length; i++) {
                int idx = start + i;
                if (idx >= items.size()) {
                    break;
                }
                SkyblockItem item = items.get(idx);
                UpgradeFamily family = CatalogModel.findUpgradeFamily(item.getSkyblockId());
                ItemStack preview = buildCategoryPreviewStack(item, family);
                gui.setSlot(GRID_SLOTS[i], preview, (p, s, action) -> {
                    if (family != null && action == ServerGui.ClickAction.RIGHT) {
                        MenuIcons.playClickSound(p);
                        openUpgradeFamily(p, family, CatalogCategory.PETS, normalized, CatalogViewState.DEFAULT);
                        return;
                    }
                    CatalogModel.giveCatalogItem(p, item, 0, null, action);
                });
            }
        }

        if (page > 0) {
            gui.setSlot(45, MenuIcons.button(Items.ARROW, "Previous Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + page, ChatFormatting.YELLOW))), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                openPetItems(p, normalized.withPage(page - 1));
            });
        }
        MenuIcons.addNavigationRow(gui, 5, "Catalog - Pets", CentauriPetsGui::open);
        addFilterSortSearchBar(gui, normalized, nextState -> openPetItems(player, nextState));
        if (page + 1 < totalPages) {
            gui.setSlot(53, MenuIcons.button(Items.ARROW, "Next Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (page + 2), ChatFormatting.YELLOW))), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                openPetItems(p, normalized.withPage(page + 1));
            });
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
        openUpgradeFamily(player, family, backCategory, CatalogViewState.DEFAULT.withPage(backPage), 0);
    }

    public static void openUpgradeFamily(
            ServerPlayer player,
            UpgradeFamily family,
            CatalogCategory backCategory,
            CatalogViewState returnState,
            int pageIndex
    ) {
        openUpgradeFamily(player, family, backCategory, returnState,
                CatalogViewState.DEFAULT.withPage(pageIndex));
    }

    public static void openUpgradeFamily(
            ServerPlayer player,
            UpgradeFamily family,
            CatalogCategory backCategory,
            CatalogViewState returnState,
            CatalogViewState familyViewState
    ) {
        List<SkyblockItem> allTiers = family.resolveItems();
        boolean paginated = allTiers.size() > 7;
        CatalogViewState activeFamilyState = familyViewState == null ? CatalogViewState.DEFAULT : familyViewState;
        List<SkyblockItem> tiers = paginated
                ? CatalogModel.filterAndSortUpgradeTiers(allTiers, activeFamilyState)
                : allTiers;
        int totalPages = paginated ? Math.max(1, (int) Math.ceil(tiers.size() / (double) GRID_SLOTS.length)) : 1;
        int page = Math.clamp(activeFamilyState.page(), 0, totalPages - 1);
        CatalogViewState normalizedFamily = activeFamilyState.withPage(page);

        ServerGui gui = new ServerGui(6, Component.literal("Versions - " + family.displayName()));

        String headerTitle = paginated
                ? family.displayName() + " Tiers (" + (page + 1) + "/" + totalPages + ")"
                : family.displayName() + " Tiers";
        gui.setSlot(4, MenuIcons.button(
                Items.CRAFTING_TABLE,
                headerTitle,
                ChatFormatting.AQUA,
                List.of(MenuIcons.plain("Select an upgraded tier below.", ChatFormatting.GRAY))
        ));

        if (paginated) {
            if (tiers.isEmpty()) {
                gui.setSlot(22, noResultsIcon());
            } else {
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
            }
            if (page > 0) {
                gui.setSlot(45, MenuIcons.button(Items.ARROW, "Previous Page", ChatFormatting.GREEN,
                        List.of(MenuIcons.plain("Page " + page, ChatFormatting.YELLOW))), (p, s, a) -> {
                    MenuIcons.playClickSound(p);
                    openUpgradeFamily(p, family, backCategory, returnState, normalizedFamily.withPage(page - 1));
                });
            }
            addFilterSortSearchBar(gui, normalizedFamily,
                    nextState -> openUpgradeFamily(player, family, backCategory, returnState, nextState));
            if (page + 1 < totalPages) {
                gui.setSlot(53, MenuIcons.button(Items.ARROW, "Next Page", ChatFormatting.GREEN,
                        List.of(MenuIcons.plain("Page " + (page + 2), ChatFormatting.YELLOW))), (p, s, a) -> {
                    MenuIcons.playClickSound(p);
                    openUpgradeFamily(p, family, backCategory, returnState, normalizedFamily.withPage(page + 1));
                });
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
                p -> openCategory(p, backCategory, returnState));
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

    static int[] armorPieceSlots(int pieceCount) {
        return switch (Math.clamp(pieceCount, 1, 4)) {
            case 1 -> new int[]{22};
            case 2 -> new int[]{21, 23};
            case 3 -> new int[]{20, 22, 24};
            default -> new int[]{19, 21, 23, 25};
        };
    }

    private static ItemStack buildUpgradeTierPreview(SkyblockItem tierItem) {
        return CatalogModel.buildItemPreview(tierItem, null);
    }

    public static void openArmorSet(
            ServerPlayer player,
            ArmorSetEntry entry,
            int backPage,
            int statBoost,
            DungeonFloor floor
    ) {
        openArmorSet(player, entry, CatalogViewState.DEFAULT.withPage(backPage), statBoost, floor);
    }

    public static void openArmorSet(
            ServerPlayer player,
            ArmorSetEntry entry,
            CatalogViewState returnState,
            int statBoost,
            DungeonFloor floor
    ) {
        boolean isDungeon = entry.dungeonMobArmor();
        int clampedBoost = isDungeon ? Math.clamp(statBoost, 1, 50) : 0;
        List<DungeonFloor> allowedFloors = entry.obtainableFloors();
        DungeonFloor activeFloor = resolveActiveFloor(floor, allowedFloors);

        ServerGui gui = new ServerGui(6, Component.literal("Armor - " + entry.displayName()));

        List<SkyblockItem> pieces = entry.pieces();
        if (pieces.size() > 1) {
            List<Component> fullSetLore = new ArrayList<>();
            fullSetLore.add(MenuIcons.plain("Grants all " + pieces.size() + " pieces.", ChatFormatting.GRAY));
            if (isDungeon && activeFloor != null) {
                fullSetLore.add(MenuIcons.kv("Stat Boost", clampedBoost + "%", ChatFormatting.GOLD));
                fullSetLore.add(MenuIcons.kv("Floor", activeFloor.getCode(),
                        activeFloor.isMasterMode() ? ChatFormatting.RED : ChatFormatting.GREEN));
            }
            gui.setSlot(13, MenuIcons.button(
                    Items.NETHER_STAR,
                    "Give Full Set",
                    ChatFormatting.GOLD,
                    fullSetLore
            ), (p, s, a) -> CatalogModel.giveFullArmorSet(p, entry, clampedBoost, activeFloor));
        }

        int[] pieceSlots = armorPieceSlots(pieces.size());
        for (int i = 0; i < pieces.size() && i < pieceSlots.length; i++) {
            SkyblockItem piece = pieces.get(i);
            ItemData data = CatalogModel.buildPieceData(piece, clampedBoost, activeFloor);
            ItemStack preview = piece.createItemStack(data);
            appendPreviewLore(preview, List.of(
                    Component.empty(),
                    MenuIcons.plain("Click to give", ChatFormatting.YELLOW),
                    MenuIcons.plain("Shift-Click to fill inventory", ChatFormatting.GOLD)
            ));
            gui.setSlot(pieceSlots[i], preview, (p, s, action) -> {
                ServerGui.ClickAction spawnAction = action == ServerGui.ClickAction.SHIFT_LEFT
                        ? ServerGui.ClickAction.SHIFT_LEFT
                        : ServerGui.ClickAction.LEFT;
                CatalogModel.giveCatalogItem(p, piece, clampedBoost, activeFloor, spawnAction);
            });
        }

        if (isDungeon) {
            gui.setSlot(28, MenuIcons.button(
                    Items.STAINED_GLASS.red(),
                    "-10% Stat Boost",
                    ChatFormatting.RED,
                    List.of(MenuIcons.kv("Current", clampedBoost + "%", ChatFormatting.GRAY))
            ), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                openArmorSet(p, entry, returnState, clampedBoost - 10, activeFloor);
            });

            gui.setSlot(29, MenuIcons.button(
                    Items.STAINED_GLASS.orange(),
                    "-1% Stat Boost",
                    ChatFormatting.GOLD,
                    List.of(MenuIcons.kv("Current", clampedBoost + "%", ChatFormatting.GRAY))
            ), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                openArmorSet(p, entry, returnState, clampedBoost - 1, activeFloor);
            });

            gui.setSlot(30, MenuIcons.button(
                    Items.ANVIL,
                    "Stat Boost: " + clampedBoost + "%",
                    clampedBoost >= 50 ? ChatFormatting.GOLD : ChatFormatting.GREEN,
                    List.of(
                            MenuIcons.plain("50% upgrades rarity by +1.", ChatFormatting.LIGHT_PURPLE),
                            Component.empty(),
                            MenuIcons.plain("Left-Click: Enter exact value", ChatFormatting.YELLOW),
                            MenuIcons.plain("Right-Click: Toggle 1% / 50%", ChatFormatting.AQUA)
                    )
            ), (p, s, action) -> {
                if (action == ServerGui.ClickAction.RIGHT) {
                    MenuIcons.playClickSound(p);
                    int toggled = clampedBoost >= 50 ? 1 : 50;
                    openArmorSet(p, entry, returnState, toggled, activeFloor);
                } else {
                    MenuIcons.playClickSound(p);
                    ServerSignInput.open(p, "", "^^^^^^^^^^^^^^^", "Enter Stat Boost", "(1 - 50)", raw -> {
                        Integer parsed = parseStatBoostInput(raw);
                        if (parsed != null) {
                            MenuIcons.playClickSound(p);
                            openArmorSet(p, entry, returnState, parsed, activeFloor);
                        } else {
                            if (raw != null && !raw.isBlank()) {
                                MenuIcons.playErrorSound(p);
                                p.sendSystemMessage(MenuIcons.plain("Enter a number between 1 and 50.", ChatFormatting.RED));
                            }
                            openArmorSet(p, entry, returnState, clampedBoost, activeFloor);
                        }
                    });
                }
            });

            gui.setSlot(31, MenuIcons.button(
                    Items.STAINED_GLASS.lime(),
                    "+1% Stat Boost",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.kv("Current", clampedBoost + "%", ChatFormatting.GRAY))
            ), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                openArmorSet(p, entry, returnState, clampedBoost + 1, activeFloor);
            });

            gui.setSlot(32, MenuIcons.button(
                    Items.EMERALD_BLOCK,
                    "+10% Stat Boost",
                    ChatFormatting.AQUA,
                    List.of(MenuIcons.kv("Current", clampedBoost + "%", ChatFormatting.GRAY))
            ), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                openArmorSet(p, entry, returnState, clampedBoost + 10, activeFloor);
            });

            if (activeFloor != null) {
                List<Component> floorLore = buildFloorSelectorLore(allowedFloors, activeFloor);
                gui.setSlot(34, MenuIcons.button(
                        Items.MAP,
                        "Floor: " + activeFloor.getCode(),
                        activeFloor.isMasterMode() ? ChatFormatting.RED : ChatFormatting.GREEN,
                        floorLore
                ), (p, s, action) -> {
                    MenuIcons.playClickSound(p);
                    DungeonFloor next = action == ServerGui.ClickAction.RIGHT
                            ? activeFloor.previousIn(allowedFloors)
                            : activeFloor.nextIn(allowedFloors);
                    openArmorSet(p, entry, returnState, clampedBoost, next);
                });
            }
        }

        MenuIcons.addNavigationRow(gui, 5, "Armor Sets", p -> openArmorCategory(p, returnState));
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    static List<Component> buildFloorSelectorLore(List<DungeonFloor> allowedFloors, DungeonFloor activeFloor) {
        List<Component> lore = new ArrayList<>();
        lore.add(MenuIcons.kv("Selected", activeFloor.getDisplayName() + " (" + activeFloor.getCode() + ")",
                activeFloor.isMasterMode() ? ChatFormatting.RED : ChatFormatting.GREEN));
        lore.add(Component.empty());

        List<DungeonFloor> normal = new ArrayList<>();
        List<DungeonFloor> master = new ArrayList<>();
        for (DungeonFloor df : allowedFloors) {
            if (df.isMasterMode()) {
                master.add(df);
            } else {
                normal.add(df);
            }
        }
        if (!normal.isEmpty()) {
            lore.add(formatFloorRow(normal, activeFloor, ChatFormatting.GREEN));
        }
        if (!master.isEmpty()) {
            lore.add(formatFloorRow(master, activeFloor, ChatFormatting.RED));
        }

        lore.add(Component.empty());
        lore.add(MenuIcons.plain("Left-Click: Next", ChatFormatting.YELLOW));
        lore.add(MenuIcons.plain("Right-Click: Previous", ChatFormatting.AQUA));
        return lore;
    }

    private static Component formatFloorRow(
            List<DungeonFloor> floors,
            DungeonFloor activeFloor,
            ChatFormatting selectedColor
    ) {
        MutableComponent line = Component.empty();
        for (int i = 0; i < floors.size(); i++) {
            if (i > 0) {
                line.append(MenuIcons.text(" ", ChatFormatting.GRAY));
            }
            DungeonFloor df = floors.get(i);
            ChatFormatting color = df == activeFloor ? selectedColor : ChatFormatting.GRAY;
            line.append(MenuIcons.text(df.getCode(), color));
        }
        return line;
    }

    private static DungeonFloor resolveActiveFloor(DungeonFloor requested, List<DungeonFloor> allowed) {
        if (allowed == null || allowed.isEmpty()) {
            return null;
        }
        if (requested != null && allowed.contains(requested)) {
            return requested;
        }
        return allowed.getLast();
    }

    static Integer parseStatBoostInput(String raw) {
        if (raw == null) {
            return null;
        }
        String cleaned = raw.trim().replace("%", "").trim();
        if (cleaned.isEmpty()) {
            return null;
        }
        try {
            return Math.clamp(Integer.parseInt(cleaned), 1, 50);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static void addFilterSortSearchBar(
            ServerGui gui,
            CatalogViewState state,
            Consumer<CatalogViewState> onChange
    ) {
        // Slot 50: Search (Sign GUI)
        List<Component> searchLore = new ArrayList<>();
        if (!state.searchQuery().isEmpty()) {
            searchLore.add(MenuIcons.kv("Filtered", "\"" + state.searchQuery() + "\"", ChatFormatting.AQUA));
            searchLore.add(Component.empty());
            searchLore.add(MenuIcons.plain("Left-Click: Edit search", ChatFormatting.YELLOW));
            searchLore.add(MenuIcons.plain("Right-Click: Clear search", ChatFormatting.RED));
        } else {
            searchLore.add(MenuIcons.plain("Find items by name.", ChatFormatting.GRAY));
            searchLore.add(Component.empty());
            searchLore.add(MenuIcons.plain("Click to search!", ChatFormatting.YELLOW));
        }
        gui.setSlot(50, MenuIcons.button(Items.OAK_SIGN, "Search", ChatFormatting.GREEN, searchLore),
                (p, s, action) -> {
                    MenuIcons.playClickSound(p);
                    if (action == ServerGui.ClickAction.RIGHT && !state.searchQuery().isEmpty()) {
                        onChange.accept(state.withSearchQuery(""));
                        return;
                    }
                    ServerSignInput.open(p, "", "^^^^^^^^^^^^^^^", "Enter search", "query above", query -> {
                        MenuIcons.playClickSound(p);
                        onChange.accept(state.withSearchQuery(query));
                    });
                });

        // Slot 51: Rarity Filter
        List<Component> filterLore = new ArrayList<>();
        filterLore.add(Component.empty());
        filterLore.add(filterOptionLine("No Filter", state.rarityFilter() == null, ChatFormatting.AQUA));
        for (Rarity rarity : Rarity.values()) {
            filterLore.add(filterOptionLine(rarity.getDisplayName(), state.rarityFilter() == rarity, rarity.getColor()));
        }
        filterLore.add(Component.empty());
        filterLore.add(MenuIcons.plain("Left-Click: Next", ChatFormatting.YELLOW));
        filterLore.add(MenuIcons.plain("Right-Click: Previous", ChatFormatting.AQUA));
        if (state.rarityFilter() != null) {
            filterLore.add(MenuIcons.plain("Shift-Click: Reset", ChatFormatting.RED));
        }
        gui.setSlot(51, MenuIcons.button(Items.ENDER_EYE, "Rarity Filter", ChatFormatting.GREEN, filterLore),
                (p, s, action) -> {
                    MenuIcons.playClickSound(p);
                    if (action == ServerGui.ClickAction.SHIFT_LEFT || action == ServerGui.ClickAction.SHIFT_RIGHT) {
                        onChange.accept(state.withRarityFilter(null));
                        return;
                    }
                    Rarity next = action == ServerGui.ClickAction.RIGHT
                            ? previousRarityFilter(state.rarityFilter())
                            : nextRarityFilter(state.rarityFilter());
                    onChange.accept(state.withRarityFilter(next));
                });

        // Slot 52: Sort
        List<Component> sortLore = new ArrayList<>();
        sortLore.add(Component.empty());
        for (SortMode mode : SortMode.values()) {
            boolean selected = state.sort() == mode;
            sortLore.add(selected
                    ? MenuIcons.plain(SkyblockIcons.PLAY_TRIANGLE + " " + mode.getLabel(), ChatFormatting.AQUA)
                    : MenuIcons.plain("  " + mode.getLabel(), ChatFormatting.GRAY));
        }
        sortLore.add(Component.empty());
        sortLore.add(MenuIcons.plain("Left-Click: Next", ChatFormatting.YELLOW));
        sortLore.add(MenuIcons.plain("Right-Click: Previous", ChatFormatting.AQUA));
        gui.setSlot(52, MenuIcons.button(Items.HOPPER, "Sort", ChatFormatting.GREEN, sortLore),
                (p, s, action) -> {
                    MenuIcons.playClickSound(p);
                    SortMode next = action == ServerGui.ClickAction.RIGHT
                            ? state.sort().previous()
                            : state.sort().next();
                    onChange.accept(state.withSort(next));
                });
    }

    private static Component filterOptionLine(String label, boolean selected, ChatFormatting selectedColor) {
        return selected
                ? MenuIcons.plain(SkyblockIcons.PLAY_TRIANGLE + " " + label, selectedColor)
                : MenuIcons.plain("  " + label, ChatFormatting.GRAY);
    }

    private static Rarity nextRarityFilter(Rarity current) {
        Rarity[] all = Rarity.values();
        if (current == null) {
            return all[0];
        }
        int nextIdx = current.ordinal() + 1;
        return nextIdx >= all.length ? null : all[nextIdx];
    }

    private static Rarity previousRarityFilter(Rarity current) {
        Rarity[] all = Rarity.values();
        if (current == null) {
            return all[all.length - 1];
        }
        int prevIdx = current.ordinal() - 1;
        return prevIdx < 0 ? null : all[prevIdx];
    }

    private static ItemStack noResultsIcon() {
        return MenuIcons.button(
                Items.BARRIER,
                "No Results",
                ChatFormatting.RED,
                List.of(MenuIcons.plain("No items match your filter or search.", ChatFormatting.GRAY))
        );
    }

    private static ItemStack categoryHeaderIcon(
            CatalogCategory category,
            int page,
            int totalPages,
            int matchCount,
            CatalogViewState state
    ) {
        String title = category.getDisplayName() + " (" + (page + 1) + "/" + totalPages + ")";
        List<Component> lore = new ArrayList<>();
        lore.add(MenuIcons.plain(category.getDescription(), ChatFormatting.GRAY));
        if (!state.searchQuery().isEmpty() || state.rarityFilter() != null) {
            lore.add(MenuIcons.kv("Matches", Integer.toString(matchCount), ChatFormatting.AQUA));
        }
        return categoryIconItem(category, title, ChatFormatting.LIGHT_PURPLE, lore);
    }

    private static ItemStack iconForCategory(CatalogCategory cat, int count, String unit) {
        List<Component> lore = List.of(
                MenuIcons.plain(cat.getDescription(), ChatFormatting.GRAY),
                Component.empty(),
                MenuIcons.kv(unit, Integer.toString(count), ChatFormatting.AQUA),
                Component.empty(),
                MenuIcons.plain("Click to browse!", ChatFormatting.YELLOW)
        );
        return categoryIconItem(cat, cat.getDisplayName(), ChatFormatting.LIGHT_PURPLE, lore);
    }

    private static ItemStack categoryIconItem(
            CatalogCategory cat,
            String title,
            ChatFormatting titleColor,
            List<Component> lore
    ) {
        if (cat == CatalogCategory.ACCESSORIES) {
            return MenuIcons.texturedHead(MenuIcons.TEX_BAGS, title, titleColor, lore);
        }
        Item icon = switch (cat) {
            case WEAPONS -> Items.DIAMOND_SWORD;
            case ARMOR -> Items.DIAMOND_CHESTPLATE;
            case PETS -> Items.BONE;
            case COLLECTIONS -> Items.PAINTING;
            case MISCELLANEOUS -> Items.SHULKER_BOX;
            case UPGRADES -> Items.ENCHANTED_BOOK;
            case EQUIPMENT -> Items.LEATHER_CHESTPLATE;
            default -> Items.CHEST;
        };
        return MenuIcons.button(icon, title, titleColor, lore);
    }

    static ItemStack buildCategoryPreviewStack(SkyblockItem item, UpgradeFamily family) {
        return CatalogModel.buildItemPreview(item, family);
    }

    static List<Component> buildCategoryPreviewHints(SkyblockItem item, UpgradeFamily family) {
        return CatalogModel.buildCategoryPreviewHints(item, family);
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
