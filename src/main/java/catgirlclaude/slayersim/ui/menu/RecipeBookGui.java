package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.crafting.RecipeCategory;
import catgirlclaude.slayersim.crafting.RecipeIngredient;
import catgirlclaude.slayersim.crafting.RecipeMatcher;
import catgirlclaude.slayersim.crafting.RecipeRegistry;
import catgirlclaude.slayersim.crafting.SkyblockRecipe;
import catgirlclaude.slayersim.crafting.SupercraftEngine;
import catgirlclaude.slayersim.crafting.TradeRegistry;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * SkyBlock Recipe Book, Search, Recipe Detail + Supercraft, and Trades GUIs matching
 * {@code reference/guis/133_recipe_book.md}, {@code 135_1_8_farming_recipes.md},
 * {@code 146_sss_recipes.md}, {@code 143_trades.md}, and the Hypixel Wiki Supercraft UI.
 */
public final class RecipeBookGui {

    private static final int[] GRID_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private static final int[] RECIPE_GRID_SLOTS = {
            10, 11, 12,
            19, 20, 21,
            28, 29, 30
    };

    private static final int ITEMS_PER_PAGE = GRID_SLOTS.length;

    private record SupercraftSelection(String recipeId, int crafts) {
    }

    private static final Map<UUID, SupercraftSelection> SUPERCRAFT_SELECTIONS = new HashMap<>();

    private RecipeBookGui() {
    }

    public static void open(ServerPlayer player) {
        RecipeRegistry.loadDefaults();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ServerGui gui = new ServerGui(6, Component.literal("Recipe Book"));

        Collection<SkyblockRecipe> all = RecipeRegistry.all();
        int unlocked = countUnlocked(profile, all);
        double pct = all.isEmpty() ? 0.0 : (unlocked * 100.0) / all.size();

        gui.setSlot(4, MenuIcons.button(
                Items.BOOK,
                "Recipe Book",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Through your adventure, you will", ChatFormatting.GRAY),
                        MenuIcons.plain("unlock recipes for all kinds of", ChatFormatting.GRAY),
                        MenuIcons.plain("special items! You can view how to", ChatFormatting.GRAY),
                        MenuIcons.plain("craft these items here.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Recipes Unlocked: ", ChatFormatting.GRAY),
                                MenuIcons.text(formatPercent(pct), ChatFormatting.YELLOW),
                                MenuIcons.text("%", ChatFormatting.GOLD)
                        ),
                        MenuIcons.progressBar(pct, MenuIcons.line(
                                MenuIcons.text(String.valueOf(unlocked), ChatFormatting.YELLOW),
                                MenuIcons.text("/", ChatFormatting.GOLD),
                                MenuIcons.text(MenuIcons.formatCompactNumber(all.size()), ChatFormatting.YELLOW)
                        )),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /recipes", ChatFormatting.DARK_GRAY)
                )
        ));

        for (RecipeCategory category : RecipeCategory.values()) {
            List<SkyblockRecipe> catRecipes = RecipeRegistry.getByCategory(category);
            int catUnlocked = countUnlocked(profile, catRecipes);
            double catPct = catRecipes.isEmpty() ? 0.0 : (catUnlocked * 100.0) / catRecipes.size();
            gui.setSlot(category.getMenuSlot(), MenuIcons.button(
                    category.getIconItem(),
                    category.getDisplayName(),
                    ChatFormatting.GREEN,
                    List.of(
                            MenuIcons.plain("View all of the " + category.getDisplayName(), ChatFormatting.GRAY),
                            MenuIcons.plain("that you have unlocked!", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.line(
                                    MenuIcons.text("Recipes Unlocked: ", ChatFormatting.GRAY),
                                    MenuIcons.text(formatPercent(catPct), ChatFormatting.YELLOW),
                                    MenuIcons.text("%", ChatFormatting.GOLD)
                            ),
                            MenuIcons.progressBar(catPct, MenuIcons.line(
                                    MenuIcons.text(String.valueOf(catUnlocked), ChatFormatting.YELLOW),
                                    MenuIcons.text("/", ChatFormatting.GOLD),
                                    MenuIcons.text(String.valueOf(catRecipes.size()), ChatFormatting.YELLOW)
                            )),
                            Component.empty(),
                            MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                    )
            ), (p, slot, action) -> openCategory(p, category, 0));
        }

        MenuIcons.addNavigationRow(gui, 5, "SkyBlock Menu", SkyblockMenuGui::open);

        List<TradeRegistry.SkyblockTrade> trades = TradeRegistry.all();
        gui.setSlot(50, MenuIcons.button(
                Items.EMERALD,
                "Trades",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View all available trades you've", ChatFormatting.GRAY),
                        MenuIcons.plain("unlocked throughout your", ChatFormatting.GRAY),
                        MenuIcons.plain("adventures!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Trades Unlocked: ", ChatFormatting.GRAY),
                                MenuIcons.text("100", ChatFormatting.YELLOW),
                                MenuIcons.text("%", ChatFormatting.GOLD)
                        ),
                        MenuIcons.progressBar(100.0, MenuIcons.line(
                                MenuIcons.text(String.valueOf(trades.size()), ChatFormatting.YELLOW),
                                MenuIcons.text("/", ChatFormatting.GOLD),
                                MenuIcons.text(String.valueOf(trades.size()), ChatFormatting.YELLOW)
                        )),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> openTrades(p));

        gui.setSlot(51, MenuIcons.button(
                Items.OAK_SIGN,
                "Search Recipes",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Search through all SkyBlock recipes!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Use /recipe <item> to search", ChatFormatting.YELLOW),
                        MenuIcons.plain("or open a recipe directly.", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> {
            p.closeContainer();
            p.sendSystemMessage(MenuIcons.plain("Use /recipe <item name or ID> to search recipes!", ChatFormatting.YELLOW));
        });

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openCategory(ServerPlayer player, RecipeCategory category, int page) {
        RecipeRegistry.loadDefaults();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        List<SkyblockRecipe> recipes = RecipeRegistry.getByCategory(category);
        int totalPages = Math.max(1, (recipes.size() + ITEMS_PER_PAGE - 1) / ITEMS_PER_PAGE);
        int clampedPage = Math.clamp(page, 0, totalPages - 1);

        String title = "(" + (clampedPage + 1) + "/" + totalPages + ") " + category.getDisplayName();
        ServerGui gui = new ServerGui(6, Component.literal(title));

        int start = clampedPage * ITEMS_PER_PAGE;
        int end = Math.min(recipes.size(), start + ITEMS_PER_PAGE);
        for (int i = start; i < end; i++) {
            SkyblockRecipe recipe = recipes.get(i);
            int slot = GRID_SLOTS[i - start];
            gui.setSlot(slot, buildListEntryStack(profile, recipe), (p, s, a) -> {
                if (recipe.canCraftWith(profile)) {
                    openRecipe(p, recipe, category.getDisplayName(), backPlayer -> openCategory(backPlayer, category, clampedPage));
                }
            });
        }

        if (clampedPage > 0) {
            gui.setSlot(45, MenuIcons.button(
                    Items.ARROW,
                    "Previous Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + clampedPage, ChatFormatting.YELLOW))
            ), (p, s, a) -> openCategory(p, category, clampedPage - 1));
        }

        MenuIcons.addNavigationRow(gui, 5, "Recipe Book", RecipeBookGui::open);

        if (clampedPage + 1 < totalPages) {
            gui.setSlot(53, MenuIcons.button(
                    Items.ARROW,
                    "Next Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (clampedPage + 2), ChatFormatting.YELLOW))
            ), (p, s, a) -> openCategory(p, category, clampedPage + 1));
        }

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openSearch(ServerPlayer player, String query, int page) {
        RecipeRegistry.loadDefaults();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        String cleanQuery = query == null ? "" : query.trim();
        List<SkyblockRecipe> results = RecipeRegistry.search(cleanQuery);
        int totalPages = Math.max(1, (results.size() + ITEMS_PER_PAGE - 1) / ITEMS_PER_PAGE);
        int clampedPage = Math.clamp(page, 0, totalPages - 1);

        String rawTitle = "\"" + cleanQuery + "\" Recipes";
        if (rawTitle.length() > 32) {
            rawTitle = rawTitle.substring(0, 29) + "...";
        }
        ServerGui gui = new ServerGui(6, Component.literal(rawTitle));

        if (results.isEmpty()) {
            gui.setSlot(22, MenuIcons.button(
                    Items.BARRIER,
                    "No Results",
                    ChatFormatting.RED,
                    List.of(
                            MenuIcons.plain("No recipes matched \"" + cleanQuery + "\".", ChatFormatting.GRAY)
                    )
            ));
        } else {
            int start = clampedPage * ITEMS_PER_PAGE;
            int end = Math.min(results.size(), start + ITEMS_PER_PAGE);
            for (int i = start; i < end; i++) {
                SkyblockRecipe recipe = results.get(i);
                int slot = GRID_SLOTS[i - start];
                gui.setSlot(slot, buildListEntryStack(profile, recipe), (p, s, a) ->
                        openRecipe(p, recipe, "Search Results", backPlayer -> openSearch(backPlayer, cleanQuery, clampedPage)));
            }
        }

        if (clampedPage > 0) {
            gui.setSlot(45, MenuIcons.button(
                    Items.ARROW,
                    "Previous Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + clampedPage, ChatFormatting.YELLOW))
            ), (p, s, a) -> openSearch(p, cleanQuery, clampedPage - 1));
        }

        MenuIcons.addNavigationRow(gui, 5, "Recipe Book", RecipeBookGui::open);

        gui.setSlot(50, MenuIcons.button(
                Items.OAK_SIGN,
                "Search Recipes",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Current query: \"" + cleanQuery + "\"", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Use /recipe <item> to search again!", ChatFormatting.YELLOW)
                )
        ));

        if (clampedPage + 1 < totalPages) {
            gui.setSlot(53, MenuIcons.button(
                    Items.ARROW,
                    "Next Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (clampedPage + 2), ChatFormatting.YELLOW))
            ), (p, s, a) -> openSearch(p, cleanQuery, clampedPage + 1));
        }

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openRecipe(ServerPlayer player, SkyblockRecipe recipe) {
        openRecipe(player, recipe, "Recipe Book", RecipeBookGui::open);
    }

    public static void openRecipe(
            ServerPlayer player,
            SkyblockRecipe recipe,
            String backLabel,
            Consumer<ServerPlayer> backAction
    ) {
        if (recipe == null) {
            return;
        }
        RecipeRegistry.loadDefaults();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        SkyblockItem outItem = recipe.resolveOutputItem();
        String itemName = outItem != null ? outItem.getDisplayName() : recipe.outputItemId();

        String rawTitle = itemName + " Recipe";
        if (rawTitle.length() > 32) {
            rawTitle = rawTitle.substring(0, 29) + "...";
        }
        ServerGui gui = new ServerGui(6, Component.literal(rawTitle));

        List<RecipeIngredient> grid = recipe.grid();
        for (int i = 0; i < 9; i++) {
            RecipeIngredient ing = grid.get(i);
            int guiSlot = RECIPE_GRID_SLOTS[i];
            if (ing == null || ing.itemId().isEmpty()) {
                gui.setSlot(guiSlot, ItemStack.EMPTY);
                continue;
            }
            SkyblockRecipe ingRecipe = RecipeRegistry.getPrimaryByOutputItem(ing.itemId());
            ItemStack ingStack = buildIngredientStack(ing, ingRecipe != null);
            if (ingRecipe != null) {
                gui.setSlot(guiSlot, ingStack, (p, s, a) ->
                        openRecipe(p, ingRecipe, itemName + " Recipe",
                                backPlayer -> openRecipe(backPlayer, recipe, backLabel, backAction)));
            } else {
                gui.setSlot(guiSlot, ingStack);
            }
        }

        List<SkyblockRecipe> variants = RecipeRegistry.getByOutputItem(recipe.outputItemId());
        int variantIndex = Math.max(0, variants.indexOf(recipe));
        List<Component> craftTableLore = new ArrayList<>();
        craftTableLore.add(MenuIcons.plain("Craft this recipe by using a", ChatFormatting.GRAY));
        craftTableLore.add(MenuIcons.plain("crafting table!", ChatFormatting.GRAY));
        if (recipe.flexibleEnchanted()) {
            craftTableLore.add(Component.empty());
            craftTableLore.add(MenuIcons.plain("Supports shaped 5x32 or shapeless stacks.", ChatFormatting.DARK_GRAY));
        }
        if (variants.size() > 1) {
            craftTableLore.add(Component.empty());
            craftTableLore.add(MenuIcons.kv("Variant", (variantIndex + 1) + "/" + variants.size(), ChatFormatting.YELLOW));
            craftTableLore.add(MenuIcons.plain("Click to switch variant!", ChatFormatting.YELLOW));
        } else {
            craftTableLore.add(Component.empty());
            craftTableLore.add(MenuIcons.plain("Click to open Crafting Table!", ChatFormatting.YELLOW));
        }

        gui.setSlot(23, MenuIcons.button(
                Items.CRAFTING_TABLE,
                "Crafting Table",
                ChatFormatting.GREEN,
                craftTableLore
        ), (p, s, a) -> {
            if (variants.size() > 1) {
                SkyblockRecipe next = variants.get((variantIndex + 1) % variants.size());
                openRecipe(p, next, backLabel, backAction);
            } else {
                CraftingGui.open(p);
            }
        });

        gui.setSlot(25, RecipeMatcher.buildOutputStack(recipe, 1, null));

        int requestedCrafts = getRequestedCrafts(player.getUUID(), recipe);
        SupercraftEngine.SupercraftPlan plan = SupercraftEngine.plan(player, profile, recipe, requestedCrafts);
        gui.setSlot(32, buildSupercraftButton(player, profile, recipe, requestedCrafts, plan), (p, s, action) -> {
            if (action == ServerGui.ClickAction.RIGHT || action == ServerGui.ClickAction.SHIFT_RIGHT) {
                cycleRequestedCrafts(p.getUUID(), recipe, plan);
                openRecipe(p, recipe, backLabel, backAction);
            } else {
                if (SupercraftEngine.execute(p, profile, recipe, requestedCrafts)) {
                    openRecipe(p, recipe, backLabel, backAction);
                }
            }
        });

        MenuIcons.addNavigationRow(gui, 5, backLabel != null ? backLabel : "Recipe Book",
                backAction != null ? backAction : RecipeBookGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openTrades(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        List<TradeRegistry.SkyblockTrade> trades = TradeRegistry.all();
        ServerGui gui = new ServerGui(6, Component.literal("Trades"));

        gui.setSlot(4, MenuIcons.button(
                Items.EMERALD,
                "Trades",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View all available trades you've", ChatFormatting.GRAY),
                        MenuIcons.plain("unlocked throughout your", ChatFormatting.GRAY),
                        MenuIcons.plain("adventures!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Trades Unlocked: ", ChatFormatting.GRAY),
                                MenuIcons.text("100", ChatFormatting.YELLOW),
                                MenuIcons.text("%", ChatFormatting.GOLD)
                        ),
                        MenuIcons.progressBar(100.0, MenuIcons.line(
                                MenuIcons.text(String.valueOf(trades.size()), ChatFormatting.YELLOW),
                                MenuIcons.text("/", ChatFormatting.GOLD),
                                MenuIcons.text(String.valueOf(trades.size()), ChatFormatting.YELLOW)
                        ))
                )
        ));

        Map<String, Integer> invCounts = RecipeMatcher.countInventoryItems(player.getInventory());
        int limit = Math.min(trades.size(), GRID_SLOTS.length);
        for (int i = 0; i < limit; i++) {
            TradeRegistry.SkyblockTrade trade = trades.get(i);
            boolean canAfford = canAffordTrade(profile, invCounts, trade);
            List<Component> lore = new ArrayList<>();
            for (String desc : trade.descriptionLines()) {
                lore.add(MenuIcons.plain(desc, ChatFormatting.GRAY));
            }
            if (!trade.descriptionLines().isEmpty()) {
                lore.add(Component.empty());
            }
            lore.add(MenuIcons.plain("Cost", ChatFormatting.GRAY));
            if (trade.coinCost() > 0) {
                lore.add(MenuIcons.plain(MenuIcons.formatCompactNumber(trade.coinCost()) + " Coins", ChatFormatting.GOLD));
            }
            for (TradeRegistry.TradeCost cost : trade.itemCosts()) {
                int have = invCounts.getOrDefault(cost.itemId(), 0);
                ChatFormatting col = have >= cost.count() ? ChatFormatting.GREEN : ChatFormatting.RED;
                lore.add(MenuIcons.line(
                        MenuIcons.text(cost.displayName() + " ", ChatFormatting.GRAY),
                        MenuIcons.text("x" + cost.count(), col)
                ));
            }
            lore.add(Component.empty());
            lore.add(canAfford
                    ? MenuIcons.plain("Click to trade!", ChatFormatting.YELLOW)
                    : MenuIcons.plain("Missing required items or coins!", ChatFormatting.RED));

            ItemStack icon = MenuIcons.button(
                    trade.iconItem(),
                    Math.max(1, trade.outputCount()),
                    MenuIcons.plain(trade.displayName(), trade.rarity().getColor()),
                    lore,
                    trade.glint()
            );
            gui.setSlot(GRID_SLOTS[i], icon, (p, s, a) -> {
                if (executeTrade(p, trade)) {
                    openTrades(p);
                }
            });
        }

        gui.setSlot(48, MenuIcons.button(
                Items.ARROW,
                "Go Back",
                ChatFormatting.GREEN,
                List.of(MenuIcons.plain("To Recipe Book", ChatFormatting.GRAY))
        ), (p, s, a) -> open(p));

        gui.setSlot(49, MenuIcons.button(
                Items.HOPPER,
                "Sell Item",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Opens the Booster Cookie / NPC", ChatFormatting.GRAY),
                        MenuIcons.plain("sell interface in full SkyBlock.", ChatFormatting.GRAY)
                )
        ), (p, s, a) -> p.closeContainer());

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static ItemStack buildRecipePreviewStack(SkyblockRecipe recipe, List<Component> extraLore) {
        ItemStack out = RecipeMatcher.buildOutputStack(recipe, 1, null);
        if (out.isEmpty()) {
            SkyblockItem item = recipe.resolveOutputItem();
            out = MenuIcons.button(
                    Items.CRAFTING_TABLE,
                    item != null ? item.getDisplayName() : recipe.outputItemId(),
                    ChatFormatting.GREEN,
                    extraLore
            );
            return out;
        }
        if (extraLore != null && !extraLore.isEmpty()) {
            var existing = out.get(net.minecraft.core.component.DataComponents.LORE);
            List<Component> combined = new ArrayList<>();
            if (existing != null) {
                combined.addAll(existing.lines());
            }
            combined.addAll(extraLore);
            out.set(net.minecraft.core.component.DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(combined));
        }
        return out;
    }

    private static ItemStack buildListEntryStack(SkyblockProfile profile, SkyblockRecipe recipe) {
        boolean craftable = recipe.canCraftWith(profile);
        String reqText = recipe.requirement().formatDisplay();
        if (!craftable) {
            return MenuIcons.button(
                    Items.DYE.gray(),
                    "???",
                    ChatFormatting.RED,
                    List.of(
                            MenuIcons.plain("Locked Recipe", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.plain("Requires: " + reqText, ChatFormatting.RED)
                    )
            );
        }

        List<Component> extra = new ArrayList<>();
        extra.add(Component.empty());
        if (!reqText.isEmpty() && !recipe.isUnlocked(profile) && profile.isSandboxMode()) {
            extra.add(MenuIcons.plain("Requirement: " + reqText + " (Sandbox Unlocked)", ChatFormatting.DARK_GRAY));
        }
        extra.add(MenuIcons.plain("Click to view recipe!", ChatFormatting.YELLOW));
        return buildRecipePreviewStack(recipe, extra);
    }

    private static ItemStack buildIngredientStack(RecipeIngredient ing, boolean hasSubRecipe) {
        SkyblockItem item = ItemRegistry.get(ing.itemId());
        ItemStack stack = item != null ? item.createItemStack() : MenuIcons.button(Items.PAPER, ing.itemId(), ChatFormatting.WHITE, List.of());
        stack.setCount(Math.clamp(ing.count(), 1, 64));
        if (hasSubRecipe) {
            var existing = stack.get(net.minecraft.core.component.DataComponents.LORE);
            List<Component> lore = new ArrayList<>();
            if (existing != null) {
                lore.addAll(existing.lines());
            }
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Click to view recipe!", ChatFormatting.YELLOW));
            stack.set(net.minecraft.core.component.DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(lore));
        }
        return stack;
    }

    private static ItemStack buildSupercraftButton(
            ServerPlayer player,
            SkyblockProfile profile,
            SkyblockRecipe recipe,
            int requestedCrafts,
            SupercraftEngine.SupercraftPlan plan
    ) {
        SkyblockItem outItem = recipe.resolveOutputItem();
        boolean multiAllowed = !recipe.transfersMetadata() && (outItem == null || outItem.isStackable());
        boolean advanced = profile.isAdvancedSupercraft();

        Component title;
        if (requestedCrafts > 1 && multiAllowed) {
            title = MenuIcons.line(
                    MenuIcons.text("Supercraft ", ChatFormatting.GREEN),
                    MenuIcons.text("(" + requestedCrafts + "x crafts)", ChatFormatting.AQUA)
            );
        } else if (advanced && multiAllowed && plan.maxPossibleCrafts() > 1) {
            title = MenuIcons.line(
                    MenuIcons.text("Supercraft ", ChatFormatting.GREEN),
                    MenuIcons.text("(" + plan.maxPossibleCrafts() + "x max)", ChatFormatting.DARK_GRAY)
            );
        } else {
            title = MenuIcons.plain("Supercraft", ChatFormatting.GREEN);
        }

        List<Component> lore = new ArrayList<>();
        lore.add(MenuIcons.plain("Crafts this item using ingredients", ChatFormatting.GRAY));
        lore.add(MenuIcons.plain("from your Inventory and Ender", ChatFormatting.GRAY));
        lore.add(MenuIcons.plain("Chest!", ChatFormatting.GRAY));
        lore.add(Component.empty());
        lore.add(MenuIcons.plain("Ingredients:", ChatFormatting.GRAY));

        for (SupercraftEngine.IngredientStatus st : plan.breakdown()) {
            SkyblockItem ingItem = ItemRegistry.get(st.itemId());
            String ingName = ingItem != null ? ingItem.getDisplayName() : st.itemId();
            ChatFormatting itemColor = ingItem != null ? ingItem.getBaseRarity().getColor() : ChatFormatting.WHITE;
            boolean ok = st.hasEnough();
            lore.add(MenuIcons.line(
                    MenuIcons.text(" " + (ok ? SkyblockIcons.CHECK : SkyblockIcons.CROSS) + " ",
                            ok ? ChatFormatting.GREEN : ChatFormatting.RED),
                    MenuIcons.text(String.valueOf(st.totalAvailable()), ok ? ChatFormatting.GREEN : ChatFormatting.RED),
                    MenuIcons.text("/" + st.totalNeeded() + " ", ChatFormatting.GRAY),
                    MenuIcons.text(ingName, itemColor)
            ));
            if (advanced && st.totalNeeded() > 0) {
                if (st.usedFromInventory() > 0) {
                    lore.add(MenuIcons.plain("   (" + st.usedFromInventory() + "x from Inventory)", ChatFormatting.DARK_GRAY));
                }
                if (st.usedFromEnderChest() > 0) {
                    lore.add(MenuIcons.plain("   (" + st.usedFromEnderChest() + "x from Ender Chest)", ChatFormatting.DARK_GRAY));
                }
            }
        }

        String reqText = recipe.requirement().formatDisplay();
        if (!reqText.isEmpty() && !recipe.canCraftWith(profile)) {
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Requires " + reqText + "!", ChatFormatting.RED));
        }

        lore.add(Component.empty());
        if (multiAllowed) {
            lore.add(MenuIcons.plain("Right-Click to set amount!", ChatFormatting.YELLOW));
        }
        lore.add(plan.canExecute()
                ? MenuIcons.plain("Click to craft!", ChatFormatting.YELLOW)
                : MenuIcons.plain(plan.errorMessage(), ChatFormatting.RED));

        return MenuIcons.button(Items.GOLDEN_PICKAXE, title, lore, false);
    }

    private static int getRequestedCrafts(UUID playerId, SkyblockRecipe recipe) {
        SupercraftSelection sel = SUPERCRAFT_SELECTIONS.get(playerId);
        if (sel != null && sel.recipeId().equals(recipe.id())) {
            return Math.max(1, sel.crafts());
        }
        return 1;
    }

    private static void cycleRequestedCrafts(UUID playerId, SkyblockRecipe recipe, SupercraftEngine.SupercraftPlan plan) {
        SkyblockItem outItem = recipe.resolveOutputItem();
        if (recipe.transfersMetadata() || (outItem != null && !outItem.isStackable())) {
            SUPERCRAFT_SELECTIONS.put(playerId, new SupercraftSelection(recipe.id(), 1));
            return;
        }
        int current = getRequestedCrafts(playerId, recipe);
        int[] presets = {1, 4, 16, 32, 64};
        int next = 1;
        boolean pickedPreset = false;
        for (int p : presets) {
            if (p > current) {
                next = p;
                pickedPreset = true;
                break;
            }
        }
        if (!pickedPreset) {
            if (plan.maxPossibleCrafts() > current && plan.maxPossibleCrafts() <= 640) {
                next = plan.maxPossibleCrafts();
            } else {
                next = 1;
            }
        }
        SUPERCRAFT_SELECTIONS.put(playerId, new SupercraftSelection(recipe.id(), next));
    }

    private static boolean canAffordTrade(
            SkyblockProfile profile,
            Map<String, Integer> invCounts,
            TradeRegistry.SkyblockTrade trade
    ) {
        if (profile.getPurse() < trade.coinCost()) {
            return false;
        }
        for (TradeRegistry.TradeCost cost : trade.itemCosts()) {
            if (invCounts.getOrDefault(cost.itemId(), 0) < cost.count()) {
                return false;
            }
        }
        return true;
    }

    private static boolean executeTrade(ServerPlayer player, TradeRegistry.SkyblockTrade trade) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        Map<String, Integer> invCounts = RecipeMatcher.countInventoryItems(player.getInventory());
        if (!canAffordTrade(profile, invCounts, trade)) {
            player.sendSystemMessage(MenuIcons.plain("You cannot afford this trade!", ChatFormatting.RED));
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.7f, 1.0f);
            return false;
        }

        if (trade.coinCost() > 0) {
            profile.setPurse(profile.getPurse() - trade.coinCost());
        }
        if (!trade.itemCosts().isEmpty()) {
            Map<String, Integer> required = new HashMap<>();
            for (TradeRegistry.TradeCost cost : trade.itemCosts()) {
                required.merge(cost.itemId(), cost.count(), Integer::sum);
            }
            RecipeMatcher.consumeFromInventory(player.getInventory(), required);
        }

        SkyblockItem outItem = ItemRegistry.get(trade.outputItemId());
        ItemStack outStack = outItem != null
                ? outItem.createItemStack()
                : new ItemStack(trade.iconItem());
        outStack.setCount(Math.clamp(trade.outputCount(), 1, outStack.getMaxStackSize()));
        if (!player.getInventory().add(outStack)) {
            player.drop(outStack, false);
        }

        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.2f);
        return true;
    }

    private static int countUnlocked(SkyblockProfile profile, Collection<SkyblockRecipe> recipes) {
        int count = 0;
        for (SkyblockRecipe recipe : recipes) {
            if (recipe.isUnlocked(profile)) {
                count++;
            }
        }
        return count;
    }

    private static String formatPercent(double pct) {
        if (Math.abs(pct - Math.rint(pct)) < 0.05) {
            return String.format(Locale.ROOT, "%.0f", pct);
        }
        return String.format(Locale.ROOT, "%.1f", pct);
    }
}
