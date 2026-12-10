package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.crafting.CarpentryManager;
import catgirlclaude.slayersim.crafting.RecipeMatcher;
import catgirlclaude.slayersim.crafting.RecipeRegistry;
import catgirlclaude.slayersim.crafting.SkyblockRecipe;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.AbilityItem;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemLoreBuilder;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.items.WeaponItem;
import catgirlclaude.slayersim.items.WearableItem;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Custom 6x9 SkyBlock Crafting Table ({@code /craft}, {@code /wb}, {@code /workbench}) with interactive
 * 3x3 grid, Recipe Required barrier, red/lime bottom indicator bar, 3 Quick Crafting slots,
 * "More Quick Craft Options" view, and full Quick Crafting sub-menu.
 * Matches {@code reference/guis/240_craft_item.md} and the Hypixel Wiki Quick Crafting screenshots.
 */
public final class CraftingGui {

    private static final int[] GRID_SLOTS = {
            10, 11, 12,
            19, 20, 21,
            28, 29, 30
    };

    private static final int OUTPUT_SLOT = 23;
    private static final int[] QUICK_CRAFT_SLOTS = {16, 25, 34};
    private static final int MORE_QUICK_CRAFT_SLOT = 26;
    private static final int PREV_PAGE_SLOT = 45;
    private static final int BACK_SLOT = 48;
    private static final int CLOSE_SLOT = 49;
    private static final int NEXT_PAGE_SLOT = 53;
    private static final int[] STATUS_BAR_SLOTS = {45, 46, 47, 50, 51, 52, 53};

    private static final int[] QUICK_MENU_GRID_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private CraftingGui() {
    }

    public static void open(ServerPlayer player) {
        RecipeRegistry.loadDefaults();
        player.openMenu(new SimpleMenuProvider(
                (containerId, playerInventory, p) -> new SkyblockCraftingMenu(containerId, playerInventory, player),
                Component.literal("Craft Item")
        ));
    }

    public static void openQuickCraftingMenu(ServerPlayer player, int page) {
        RecipeRegistry.loadDefaults();
        player.openMenu(new SimpleMenuProvider(
                (containerId, playerInventory, p) -> new QuickCraftingMenu(containerId, playerInventory, player, page),
                Component.literal("Quick Crafting")
        ));
    }

    private static ItemStack buildQuickCraftIcon(SkyblockRecipe recipe, int maxCrafts) {
        List<Component> extra = new ArrayList<>();
        extra.add(Component.empty());
        extra.add(MenuIcons.plain("Ingredients:", ChatFormatting.GRAY));
        for (Map.Entry<String, Integer> entry : recipe.totalIngredients().entrySet()) {
            SkyblockItem ingItem = ItemRegistry.get(entry.getKey());
            String name = ingItem != null ? ingItem.getDisplayName() : entry.getKey();
            extra.add(MenuIcons.plain("  " + entry.getValue() + "x " + name, ChatFormatting.DARK_GRAY));
        }
        extra.add(Component.empty());
        extra.add(MenuIcons.plain("Click to quick craft!", ChatFormatting.YELLOW));
        if (maxCrafts > 1) {
            extra.add(MenuIcons.plain("Shift-Click to craft " + maxCrafts + "x!", ChatFormatting.AQUA));
        }
        return RecipeBookGui.buildRecipePreviewStack(recipe, extra);
    }

    public static boolean canTakeOntoCursor(ItemStack carried, ItemStack produced) {
        if (produced == null || produced.isEmpty()) {
            return false;
        }
        if (carried == null || carried.isEmpty()) {
            return true;
        }
        return ItemStack.isSameItemSameComponents(carried, produced)
                && carried.getCount() + produced.getCount() <= carried.getMaxStackSize();
    }

    public static ItemStack mergeOntoCursor(ItemStack carried, ItemStack produced) {
        if (carried == null || carried.isEmpty()) {
            return produced.copy();
        }
        ItemStack merged = carried.copy();
        merged.grow(produced.getCount());
        return merged;
    }

    public static boolean isValidOutputSwapSlot(int button) {
        return (Inventory.isHotbarSlot(button) && button != SkyblockMenuItem.HOTBAR_SLOT)
                || button == Inventory.SLOT_OFFHAND;
    }

    public static boolean isOutputCraftInput(ContainerInput input) {
        return input == ContainerInput.PICKUP
                || input == ContainerInput.QUICK_MOVE
                || input == ContainerInput.SWAP
                || input == ContainerInput.THROW;
    }

    public static boolean isNavigationButtonInput(ContainerInput input) {
        return input == ContainerInput.PICKUP || input == ContainerInput.QUICK_MOVE;
    }

    public static int clampQuickCraftCount(SkyblockRecipe recipe, int requestedCrafts, int maxPossible) {
        if (recipe == null || maxPossible <= 0) {
            return 0;
        }
        int crafts = Math.clamp(requestedCrafts, 1, maxPossible);
        SkyblockItem outItem = recipe.resolveOutputItem();
        if (outItem != null && !outItem.isStackable()) {
            return 1;
        }
        if (outItem != null) {
            int maxStack = outItem.createItemStack().getMaxStackSize();
            int perCraftOut = Math.max(1, recipe.outputCount());
            crafts = Math.min(crafts, Math.max(1, maxStack / perCraftOut));
        }
        return crafts;
    }

    private static boolean executeQuickCraft(
            AbstractContainerMenu menu,
            ServerPlayer player,
            SkyblockRecipe recipe,
            int button,
            ContainerInput input
    ) {
        if (!isOutputCraftInput(input)) {
            return false;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        if (recipe == null || !CarpentryManager.isQuickCraftingUnlocked(profile) || !recipe.canCraftWith(profile)) {
            return false;
        }
        Map<String, Integer> invCounts = RecipeMatcher.countInventoryItems(player.getInventory());
        int maxPossible = recipe.maxCraftsFromCounts(invCounts);
        if (maxPossible <= 0) {
            return false;
        }
        int requested = input == ContainerInput.QUICK_MOVE ? maxPossible : 1;
        int crafts = clampQuickCraftCount(recipe, requested, maxPossible);
        if (crafts <= 0) {
            return false;
        }

        ItemStack out = RecipeMatcher.buildOutputStack(recipe, crafts, null);
        if (out.isEmpty()) {
            return false;
        }
        ItemLoreBuilder.syncRequirementLore(out, profile);

        if (input == ContainerInput.PICKUP && !canTakeOntoCursor(menu.getCarried(), out)) {
            return false;
        }
        if (input == ContainerInput.SWAP
                && (!isValidOutputSwapSlot(button) || !player.getInventory().getItem(button).isEmpty())) {
            return false;
        }
        if (input == ContainerInput.THROW && !menu.getCarried().isEmpty()) {
            return false;
        }

        Map<String, Integer> required = new java.util.LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : recipe.totalIngredients().entrySet()) {
            required.put(entry.getKey(), Math.multiplyExact(entry.getValue(), crafts));
        }
        RecipeMatcher.consumeFromInventory(player.getInventory(), required);

        switch (input) {
            case PICKUP -> menu.setCarried(mergeOntoCursor(menu.getCarried(), out));
            case QUICK_MOVE -> {
                if (!player.getInventory().add(out)) {
                    player.drop(out, false);
                }
            }
            case SWAP -> player.getInventory().setItem(button, out);
            case THROW -> player.drop(out, true);
            default -> {
                return false;
            }
        }

        CarpentryManager.awardCraftXp(player, recipe, crafts);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5f, 1.25f);
        return true;
    }

    private static boolean isGridSlot(int containerSlot) {
        for (int g : GRID_SLOTS) {
            if (g == containerSlot) {
                return true;
            }
        }
        return false;
    }

    private static boolean isVanillaSafeIngredient(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return true;
        }
        if (stack.has(DataComponents.ENCHANTMENT_GLINT_OVERRIDE) || stack.getItem() == Items.PLAYER_HEAD) {
            return false;
        }
        String id = ItemRegistry.resolveItemId(stack);
        if (id == null) {
            return true;
        }
        if (id.startsWith("ENCHANTED_") || id.contains("COMPACTOR") || id.contains("MINION") || id.startsWith("BOX_OF_")) {
            return false;
        }
        SkyblockItem skyItem = ItemRegistry.get(id);
        return !(skyItem instanceof WeaponItem)
                && !(skyItem instanceof WearableItem)
                && !(skyItem instanceof AbilityItem);
    }

    private static final class LockedSlot extends Slot {
        private LockedSlot(Container container, int containerSlot, int x, int y) {
            super(container, containerSlot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }

    private static final class GridSlot extends Slot {
        private GridSlot(Container container, int containerSlot, int x, int y) {
            super(container, containerSlot, x, y);
        }
    }

    /**
     * Custom 6x9 {@link ChestMenu} supporting interactive 3x3 crafting + Quick Crafting +
     * protected UI chrome and SkyBlock Menu hotbar slot 8.
     */
    private static final class SkyblockCraftingMenu extends ChestMenu {

        private final ServerPlayer owner;
        private final SimpleContainer gridContainer;
        private final List<SkyblockRecipe> quickCraftOptions = new ArrayList<>();
        private RecipeMatcher.MatchResult currentSkyblockMatch;
        private ItemStack currentSkyblockPreview = ItemStack.EMPTY;
        private CraftingRecipe currentVanillaMatch;
        private CraftingInput currentVanillaInput;
        private ItemStack currentVanillaResult = ItemStack.EMPTY;
        private boolean suppressRefresh;
        private boolean gridReturned;

        private SkyblockCraftingMenu(int containerId, Inventory playerInventory, ServerPlayer owner) {
            super(MenuType.GENERIC_9x6, containerId, playerInventory, new SimpleContainer(54), 6);
            this.owner = owner;
            this.gridContainer = (SimpleContainer) getContainer();

            for (int i = 0; i < 54; i++) {
                Slot orig = this.slots.get(i);
                Slot replacement = isGridSlot(i)
                        ? new GridSlot(orig.container, orig.getContainerSlot(), orig.x, orig.y)
                        : new LockedSlot(orig.container, orig.getContainerSlot(), orig.x, orig.y);
                replacement.index = i;
                this.slots.set(i, replacement);
            }
            for (int i = 54; i < this.slots.size(); i++) {
                Slot orig = this.slots.get(i);
                if (orig.container == playerInventory && orig.getContainerSlot() == SkyblockMenuItem.HOTBAR_SLOT) {
                    Slot locked = new LockedSlot(orig.container, orig.getContainerSlot(), orig.x, orig.y);
                    locked.index = i;
                    this.slots.set(i, locked);
                }
            }

            refreshUi();
        }

        @Override
        public boolean stillValid(Player player) {
            return player.isAlive();
        }

        @Override
        public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
            if (slot.index >= 54) {
                return slot.getContainerSlot() != SkyblockMenuItem.HOTBAR_SLOT;
            }
            return isGridSlot(slot.index);
        }

        @Override
        public boolean canDragTo(Slot slot) {
            if (slot.index >= 54) {
                return slot.getContainerSlot() != SkyblockMenuItem.HOTBAR_SLOT;
            }
            return isGridSlot(slot.index);
        }

        @Override
        public void clicked(int slotId, int button, ContainerInput input, Player player) {
            if (suppressRefresh) {
                return;
            }
            if (input == ContainerInput.CLONE) {
                return;
            }
            if (input == ContainerInput.SWAP && button == SkyblockMenuItem.HOTBAR_SLOT) {
                return;
            }

            if (slotId >= 0 && slotId < 54 && !isGridSlot(slotId)) {
                if (input == ContainerInput.QUICK_CRAFT || input == ContainerInput.PICKUP_ALL) {
                    if (owner.containerMenu == this) {
                        broadcastChanges();
                    }
                    return;
                }
                handleUiSlotClick(slotId, button, input);
                if (owner.containerMenu == this) {
                    broadcastChanges();
                }
                return;
            }

            if (slotId >= 54 && slotId < this.slots.size()) {
                Slot pSlot = this.slots.get(slotId);
                if (pSlot.container == player.getInventory() && pSlot.getContainerSlot() == SkyblockMenuItem.HOTBAR_SLOT) {
                    return;
                }
            }

            super.clicked(slotId, button, input, player);
            refreshUi();
            broadcastChanges();
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            if (index < 0 || index >= this.slots.size()) {
                return ItemStack.EMPTY;
            }
            Slot clicked = this.slots.get(index);
            if (!clicked.hasItem()) {
                return ItemStack.EMPTY;
            }

            if (index < 54) {
                if (!isGridSlot(index)) {
                    return ItemStack.EMPTY;
                }
                ItemStack stack = clicked.getItem();
                ItemStack copy = stack.copy();
                if (!moveIntoPlayerInventory(stack)) {
                    return ItemStack.EMPTY;
                }
                if (stack.isEmpty()) {
                    clicked.setByPlayer(ItemStack.EMPTY);
                } else {
                    clicked.setChanged();
                }
                refreshUi();
                return copy;
            }

            if (clicked.getContainerSlot() == SkyblockMenuItem.HOTBAR_SLOT) {
                return ItemStack.EMPTY;
            }
            ItemStack stack = clicked.getItem();
            ItemStack copy = stack.copy();
            if (!moveIntoGrid(stack)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                clicked.setByPlayer(ItemStack.EMPTY);
            } else {
                clicked.setChanged();
            }
            refreshUi();
            return copy;
        }

        @Override
        public void removed(Player player) {
            returnGridItems(player);
            super.removed(player);
        }

        private void handleUiSlotClick(int slotId, int button, ContainerInput input) {
            if (slotId == CLOSE_SLOT) {
                if (isNavigationButtonInput(input)) {
                    owner.closeContainer();
                }
                return;
            }
            if (slotId == BACK_SLOT) {
                if (isNavigationButtonInput(input)) {
                    SkyblockMenuGui.open(owner);
                }
                return;
            }
            if (slotId == OUTPUT_SLOT) {
                if (isOutputCraftInput(input)) {
                    handleOutputClick(button, input);
                    refreshUi();
                }
                return;
            }
            if (slotId == MORE_QUICK_CRAFT_SLOT && quickCraftOptions.size() > 3
                    && CarpentryManager.isQuickCraftingUnlocked(ProfileManager.getProfile(owner))) {
                if (isNavigationButtonInput(input)) {
                    openQuickCraftingMenu(owner, 0);
                }
                return;
            }
            for (int q = 0; q < QUICK_CRAFT_SLOTS.length; q++) {
                if (slotId == QUICK_CRAFT_SLOTS[q] && q < quickCraftOptions.size()) {
                    SkyblockRecipe recipe = quickCraftOptions.get(q);
                    if (executeQuickCraft(this, owner, recipe, button, input)) {
                        refreshUi();
                    }
                    return;
                }
            }
        }

        private void handleOutputClick(int button, ContainerInput input) {
            boolean shiftClick = input == ContainerInput.QUICK_MOVE;
            if (currentSkyblockMatch != null) {
                SkyblockRecipe recipe = currentSkyblockMatch.recipe();
                int crafts = shiftClick ? Math.max(1, currentSkyblockMatch.maxCraftsFromGrid()) : 1;
                if (recipe.transfersMetadata()) {
                    crafts = 1;
                } else {
                    SkyblockItem outItem = recipe.resolveOutputItem();
                    if (outItem != null && !outItem.isStackable()) {
                        crafts = 1;
                    } else if (shiftClick && outItem != null) {
                        int maxStack = outItem.createItemStack().getMaxStackSize();
                        crafts = Math.min(crafts, Math.max(1, maxStack / Math.max(1, recipe.outputCount())));
                    }
                }
                ItemStack produced;
                if (crafts == 1 && !currentSkyblockPreview.isEmpty()) {
                    produced = currentSkyblockPreview.copy();
                } else {
                    produced = RecipeMatcher.buildOutputStack(recipe, crafts, currentSkyblockMatch.transferredData());
                    if (!produced.isEmpty()) {
                        ItemLoreBuilder.syncRequirementLore(produced, ProfileManager.getProfile(owner));
                    }
                }
                if (produced.isEmpty()) {
                    return;
                }
                if (!deliverOutput(produced, button, input)) {
                    return;
                }
                int[] consume = currentSkyblockMatch.slotConsumeCounts();
                for (int i = 0; i < 9; i++) {
                    if (consume[i] > 0) {
                        ItemStack slotStack = gridContainer.getItem(GRID_SLOTS[i]);
                        slotStack.shrink(consume[i] * crafts);
                        if (slotStack.isEmpty()) {
                            gridContainer.setItem(GRID_SLOTS[i], ItemStack.EMPTY);
                        }
                    }
                }
                CarpentryManager.awardCraftXp(owner, recipe, crafts);
                owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                        SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5f, 1.25f);
                return;
            }

            if (currentVanillaMatch != null && !currentVanillaResult.isEmpty()) {
                int maxVanillaCrafts = shiftClick ? computeMaxVanillaCrafts() : 1;
                if (maxVanillaCrafts <= 0) {
                    return;
                }
                ItemStack sample = currentVanillaResult.copy();
                int totalCount = Math.min(sample.getMaxStackSize(), sample.getCount() * maxVanillaCrafts);
                int crafts = Math.max(1, totalCount / Math.max(1, sample.getCount()));
                sample.setCount(sample.getCount() * crafts);
                if (!deliverOutput(sample, button, input)) {
                    return;
                }
                NonNullList<ItemStack> remaining = currentVanillaMatch.getRemainingItems(currentVanillaInput);
                for (int c = 0; c < crafts; c++) {
                    for (int i = 0; i < 9; i++) {
                        int guiSlot = GRID_SLOTS[i];
                        ItemStack s = gridContainer.getItem(guiSlot);
                        if (!s.isEmpty()) {
                            s.shrink(1);
                            if (s.isEmpty()) {
                                ItemStack rem = i < remaining.size() ? remaining.get(i).copy() : ItemStack.EMPTY;
                                gridContainer.setItem(guiSlot, rem);
                            }
                        }
                    }
                }
                owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                        SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.4f, 1.2f);
            }
        }

        private boolean deliverOutput(ItemStack produced, int button, ContainerInput input) {
            return switch (input) {
                case PICKUP -> {
                    ItemStack carried = getCarried();
                    if (!canTakeOntoCursor(carried, produced)) {
                        yield false;
                    }
                    setCarried(mergeOntoCursor(carried, produced));
                    yield true;
                }
                case QUICK_MOVE -> {
                    ItemStack remaining = produced.copy();
                    if (!owner.getInventory().add(remaining)) {
                        if (remaining.getCount() == produced.getCount()) {
                            yield false;
                        }
                        owner.drop(remaining, false);
                    }
                    yield true;
                }
                case SWAP -> {
                    if (!isValidOutputSwapSlot(button) || !owner.getInventory().getItem(button).isEmpty()) {
                        yield false;
                    }
                    owner.getInventory().setItem(button, produced);
                    yield true;
                }
                case THROW -> {
                    if (!getCarried().isEmpty()) {
                        yield false;
                    }
                    owner.drop(produced, true);
                    yield true;
                }
                default -> false;
            };
        }

        private int computeMaxVanillaCrafts() {
            int max = Integer.MAX_VALUE;
            for (int i = 0; i < 9; i++) {
                ItemStack s = gridContainer.getItem(GRID_SLOTS[i]);
                if (!s.isEmpty()) {
                    max = Math.min(max, s.getCount());
                }
            }
            return max == Integer.MAX_VALUE ? 0 : max;
        }

        private void refreshUi() {
            suppressRefresh = true;
            try {
                SkyblockProfile profile = ProfileManager.getProfile(owner);
                ItemStack[] grid9 = new ItemStack[9];
                boolean vanillaSafe = true;
                for (int i = 0; i < 9; i++) {
                    ItemStack s = gridContainer.getItem(GRID_SLOTS[i]);
                    grid9[i] = s == null ? ItemStack.EMPTY : s;
                    if (!isVanillaSafeIngredient(grid9[i])) {
                        vanillaSafe = false;
                    }
                }

                currentSkyblockMatch = RecipeMatcher.matchGrid(grid9, profile);
                currentSkyblockPreview = ItemStack.EMPTY;
                currentVanillaMatch = null;
                currentVanillaInput = null;
                currentVanillaResult = ItemStack.EMPTY;

                if (currentSkyblockMatch == null && vanillaSafe && owner.level() instanceof ServerLevel serverLevel) {
                    CraftingInput input = CraftingInput.of(3, 3, List.of(grid9));
                    Optional<RecipeHolder<CraftingRecipe>> found =
                            serverLevel.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, serverLevel);
                    if (found.isPresent()) {
                        CraftingRecipe recipe = found.get().value();
                        ItemStack assembled = recipe.assemble(input);
                        if (!assembled.isEmpty()) {
                            String skyId = ItemRegistry.resolveItemId(assembled);
                            SkyblockItem skyItem = skyId != null ? ItemRegistry.get(skyId) : null;
                            if (skyItem != null) {
                                ItemStack wrapped = skyItem.createItemStack();
                                ItemLoreBuilder.syncRequirementLore(wrapped, profile);
                                wrapped.setCount(Math.clamp(assembled.getCount(), 1, wrapped.getMaxStackSize()));
                                currentVanillaResult = wrapped;
                            } else {
                                currentVanillaResult = assembled;
                            }
                            currentVanillaMatch = recipe;
                            currentVanillaInput = input;
                        }
                    }
                }

                ItemStack filler = ServerGui.glassPaneFiller();
                for (int i = 0; i < 54; i++) {
                    if (!isGridSlot(i)) {
                        gridContainer.setItem(i, filler.copy());
                    }
                }

                boolean hasValidOutput = currentSkyblockMatch != null || !currentVanillaResult.isEmpty();
                if (currentSkyblockMatch != null) {
                    ItemStack preview = RecipeMatcher.buildOutputStack(
                            currentSkyblockMatch.recipe(), 1, currentSkyblockMatch.transferredData());
                    if (!preview.isEmpty()) {
                        ItemLoreBuilder.syncRequirementLore(preview, profile);
                    }
                    currentSkyblockPreview = preview.copy();
                    gridContainer.setItem(OUTPUT_SLOT, preview);
                } else if (!currentVanillaResult.isEmpty()) {
                    gridContainer.setItem(OUTPUT_SLOT, currentVanillaResult.copy());
                } else {
                    gridContainer.setItem(OUTPUT_SLOT, MenuIcons.button(
                            Items.BARRIER,
                            "Recipe Required",
                            ChatFormatting.RED,
                            List.of(
                                    MenuIcons.plain("Add the items for a valid recipe in", ChatFormatting.GRAY),
                                    MenuIcons.plain("the crafting grid to the left!", ChatFormatting.GRAY)
                            )
                    ));
                }

                Item statusPane = hasValidOutput
                        ? Items.STAINED_GLASS_PANE.lime()
                        : Items.STAINED_GLASS_PANE.red();
                ItemStack barPane = ServerGui.hiddenTooltipPane(statusPane);
                for (int barSlot : STATUS_BAR_SLOTS) {
                    gridContainer.setItem(barSlot, barPane.copy());
                }

                gridContainer.setItem(BACK_SLOT, MenuIcons.backButton("SkyBlock Menu"));
                gridContainer.setItem(CLOSE_SLOT, MenuIcons.closeButton());

                quickCraftOptions.clear();
                boolean quickUnlocked = CarpentryManager.isQuickCraftingUnlocked(profile);
                Map<String, Integer> invCounts = quickUnlocked
                        ? RecipeMatcher.countInventoryItems(owner.getInventory())
                        : Map.of();
                if (quickUnlocked) {
                    quickCraftOptions.addAll(RecipeMatcher.findQuickCraftable(invCounts, profile));
                }

                for (int q = 0; q < QUICK_CRAFT_SLOTS.length; q++) {
                    int slot = QUICK_CRAFT_SLOTS[q];
                    if (!quickUnlocked) {
                        gridContainer.setItem(slot, MenuIcons.button(
                                Items.STAINED_GLASS_PANE.red(),
                                "Quick Crafting Slot",
                                ChatFormatting.RED,
                                List.of(
                                        MenuIcons.plain("Quick crafting allows you to craft", ChatFormatting.GRAY),
                                        MenuIcons.plain("items without assembling the recipe.", ChatFormatting.GRAY),
                                        Component.empty(),
                                        MenuIcons.plain("Requires Carpentry Level III!", ChatFormatting.RED)
                                )
                        ));
                    } else if (q < quickCraftOptions.size()) {
                        SkyblockRecipe qr = quickCraftOptions.get(q);
                        gridContainer.setItem(slot, buildQuickCraftIcon(qr, qr.maxCraftsFromCounts(invCounts)));
                    } else {
                        gridContainer.setItem(slot, MenuIcons.button(
                                Items.STAINED_GLASS_PANE.gray(),
                                "Quick Crafting Slot",
                                ChatFormatting.RED,
                                List.of(
                                        MenuIcons.plain("Quick crafting allows you to craft", ChatFormatting.GRAY),
                                        MenuIcons.plain("items without assembling the recipe.", ChatFormatting.GRAY)
                                )
                        ));
                    }
                }

                if (quickUnlocked && quickCraftOptions.size() > 3) {
                    int extra = quickCraftOptions.size() - 3;
                    gridContainer.setItem(MORE_QUICK_CRAFT_SLOT, MenuIcons.texturedHead(
                            MenuIcons.TEX_GREEN_PLUS,
                            "More Quick Craft Options",
                            ChatFormatting.GREEN,
                            List.of(
                                    MenuIcons.plain("There are " + extra + " more recipes that", ChatFormatting.GRAY),
                                    MenuIcons.plain("you may quick craft!", ChatFormatting.GRAY),
                                    Component.empty(),
                                    MenuIcons.plain("Click to view them!", ChatFormatting.YELLOW)
                            )
                    ));
                }
            } finally {
                suppressRefresh = false;
            }
        }

        private void returnGridItems(Player player) {
            if (gridReturned) {
                return;
            }
            gridReturned = true;
            for (int slot : GRID_SLOTS) {
                ItemStack s = gridContainer.getItem(slot);
                if (!s.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(s.copy());
                    gridContainer.setItem(slot, ItemStack.EMPTY);
                }
            }
        }

        private boolean moveIntoGrid(ItemStack stack) {
            if (stack.isEmpty()) {
                return false;
            }
            for (int slotIdx : GRID_SLOTS) {
                Slot target = this.slots.get(slotIdx);
                ItemStack existing = target.getItem();
                if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, stack)) {
                    int space = Math.min(target.getMaxStackSize(stack), existing.getMaxStackSize()) - existing.getCount();
                    if (space > 0) {
                        int add = Math.min(space, stack.getCount());
                        existing.grow(add);
                        stack.shrink(add);
                        target.setChanged();
                        if (stack.isEmpty()) {
                            return true;
                        }
                    }
                }
            }
            for (int slotIdx : GRID_SLOTS) {
                Slot target = this.slots.get(slotIdx);
                if (target.getItem().isEmpty()) {
                    int add = Math.min(target.getMaxStackSize(stack), stack.getCount());
                    target.setByPlayer(stack.split(add));
                    if (stack.isEmpty()) {
                        return true;
                    }
                }
            }
            return false;
        }

        private boolean moveIntoPlayerInventory(ItemStack stack) {
            if (stack.isEmpty()) {
                return false;
            }
            for (int i = 54; i < this.slots.size(); i++) {
                Slot target = this.slots.get(i);
                if (target.getContainerSlot() == SkyblockMenuItem.HOTBAR_SLOT) {
                    continue;
                }
                ItemStack existing = target.getItem();
                if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, stack)) {
                    int space = Math.min(target.getMaxStackSize(stack), existing.getMaxStackSize()) - existing.getCount();
                    if (space > 0) {
                        int add = Math.min(space, stack.getCount());
                        existing.grow(add);
                        stack.shrink(add);
                        target.setChanged();
                        if (stack.isEmpty()) {
                            return true;
                        }
                    }
                }
            }
            for (int i = 54; i < this.slots.size(); i++) {
                Slot target = this.slots.get(i);
                if (target.getContainerSlot() == SkyblockMenuItem.HOTBAR_SLOT) {
                    continue;
                }
                if (target.getItem().isEmpty()) {
                    int add = Math.min(target.getMaxStackSize(stack), stack.getCount());
                    target.setByPlayer(stack.split(add));
                    if (stack.isEmpty()) {
                        return true;
                    }
                }
            }
            return false;
        }
    }

    /**
     * Custom 6x9 {@link ChestMenu} for the Quick Crafting sub-menu supporting picking up
     * crafted outputs onto the player's cursor as well as Shift-Click, hotbar swap, and drop.
     */
    private static final class QuickCraftingMenu extends ChestMenu {

        private final ServerPlayer owner;
        private final SimpleContainer menuContainer;
        private final List<SkyblockRecipe> quickCraftOptions = new ArrayList<>();
        private int page;
        private int totalPages = 1;
        private boolean suppressRefresh;

        private QuickCraftingMenu(int containerId, Inventory playerInventory, ServerPlayer owner, int initialPage) {
            super(MenuType.GENERIC_9x6, containerId, playerInventory, new SimpleContainer(54), 6);
            this.owner = owner;
            this.menuContainer = (SimpleContainer) getContainer();
            this.page = Math.max(0, initialPage);

            for (int i = 0; i < 54; i++) {
                Slot orig = this.slots.get(i);
                Slot locked = new LockedSlot(orig.container, orig.getContainerSlot(), orig.x, orig.y);
                locked.index = i;
                this.slots.set(i, locked);
            }
            for (int i = 54; i < this.slots.size(); i++) {
                Slot orig = this.slots.get(i);
                if (orig.container == playerInventory && orig.getContainerSlot() == SkyblockMenuItem.HOTBAR_SLOT) {
                    Slot locked = new LockedSlot(orig.container, orig.getContainerSlot(), orig.x, orig.y);
                    locked.index = i;
                    this.slots.set(i, locked);
                }
            }

            refreshUi();
        }

        @Override
        public boolean stillValid(Player player) {
            return player.isAlive();
        }

        @Override
        public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
            return slot.index >= 54 && slot.getContainerSlot() != SkyblockMenuItem.HOTBAR_SLOT;
        }

        @Override
        public boolean canDragTo(Slot slot) {
            return slot.index >= 54 && slot.getContainerSlot() != SkyblockMenuItem.HOTBAR_SLOT;
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public void clicked(int slotId, int button, ContainerInput input, Player player) {
            if (suppressRefresh) {
                return;
            }
            if (input == ContainerInput.CLONE) {
                return;
            }
            if (input == ContainerInput.SWAP && button == SkyblockMenuItem.HOTBAR_SLOT) {
                return;
            }

            if (slotId >= 0 && slotId < 54) {
                if (input == ContainerInput.QUICK_CRAFT || input == ContainerInput.PICKUP_ALL) {
                    if (owner.containerMenu == this) {
                        broadcastChanges();
                    }
                    return;
                }
                handleUiSlotClick(slotId, button, input);
                if (owner.containerMenu == this) {
                    broadcastChanges();
                }
                return;
            }

            if (slotId >= 54 && slotId < this.slots.size()) {
                Slot pSlot = this.slots.get(slotId);
                if (pSlot.container == player.getInventory() && pSlot.getContainerSlot() == SkyblockMenuItem.HOTBAR_SLOT) {
                    return;
                }
            }

            super.clicked(slotId, button, input, player);
            refreshUi();
            broadcastChanges();
        }

        private void handleUiSlotClick(int slotId, int button, ContainerInput input) {
            if (slotId == CLOSE_SLOT) {
                if (isNavigationButtonInput(input)) {
                    MenuIcons.playClickSound(owner);
                    owner.closeContainer();
                }
                return;
            }
            if (slotId == BACK_SLOT) {
                if (isNavigationButtonInput(input)) {
                    MenuIcons.playClickSound(owner);
                    CraftingGui.open(owner);
                }
                return;
            }
            if (slotId == PREV_PAGE_SLOT && page > 0) {
                if (isNavigationButtonInput(input)) {
                    MenuIcons.playClickSound(owner);
                    page--;
                    refreshUi();
                }
                return;
            }
            if (slotId == NEXT_PAGE_SLOT && page + 1 < totalPages) {
                if (isNavigationButtonInput(input)) {
                    MenuIcons.playClickSound(owner);
                    page++;
                    refreshUi();
                }
                return;
            }
            if (!isOutputCraftInput(input)) {
                return;
            }
            int perPage = QUICK_MENU_GRID_SLOTS.length;
            int start = page * perPage;
            for (int i = 0; i < perPage; i++) {
                if (slotId == QUICK_MENU_GRID_SLOTS[i]) {
                    int recipeIndex = start + i;
                    if (recipeIndex < quickCraftOptions.size()
                            && executeQuickCraft(this, owner, quickCraftOptions.get(recipeIndex), button, input)) {
                        refreshUi();
                    }
                    return;
                }
            }
        }

        private void refreshUi() {
            suppressRefresh = true;
            try {
                SkyblockProfile profile = ProfileManager.getProfile(owner);
                Map<String, Integer> invCounts = RecipeMatcher.countInventoryItems(owner.getInventory());
                quickCraftOptions.clear();
                boolean unlocked = CarpentryManager.isQuickCraftingUnlocked(profile);
                if (unlocked) {
                    quickCraftOptions.addAll(RecipeMatcher.findQuickCraftable(invCounts, profile));
                }

                int perPage = QUICK_MENU_GRID_SLOTS.length;
                totalPages = Math.max(1, (quickCraftOptions.size() + perPage - 1) / perPage);
                page = Math.clamp(page, 0, totalPages - 1);

                ItemStack filler = ServerGui.glassPaneFiller();
                for (int i = 0; i < 54; i++) {
                    menuContainer.setItem(i, filler.copy());
                }

                if (!unlocked) {
                    menuContainer.setItem(22, MenuIcons.button(
                            Items.STAINED_GLASS_PANE.red(),
                            "Quick Crafting Locked",
                            ChatFormatting.RED,
                            List.of(
                                    MenuIcons.plain("Reach Carpentry Level III to", ChatFormatting.GRAY),
                                    MenuIcons.plain("unlock Quick Crafting!", ChatFormatting.GRAY)
                            )
                    ));
                } else if (quickCraftOptions.isEmpty()) {
                    menuContainer.setItem(22, MenuIcons.button(
                            Items.BARRIER,
                            "No Quick Crafts Available",
                            ChatFormatting.RED,
                            List.of(
                                    MenuIcons.plain("Gather materials in your inventory", ChatFormatting.GRAY),
                                    MenuIcons.plain("to see Quick Crafting options!", ChatFormatting.GRAY)
                            )
                    ));
                } else {
                    int start = page * perPage;
                    int end = Math.min(quickCraftOptions.size(), start + perPage);
                    for (int i = start; i < end; i++) {
                        SkyblockRecipe recipe = quickCraftOptions.get(i);
                        int slot = QUICK_MENU_GRID_SLOTS[i - start];
                        int maxCrafts = recipe.maxCraftsFromCounts(invCounts);
                        menuContainer.setItem(slot, buildQuickCraftIcon(recipe, maxCrafts));
                    }
                }

                if (page > 0) {
                    menuContainer.setItem(PREV_PAGE_SLOT, MenuIcons.button(
                            Items.ARROW,
                            "Previous Page",
                            ChatFormatting.GREEN,
                            List.of(MenuIcons.plain("Page " + page, ChatFormatting.YELLOW))
                    ));
                }

                menuContainer.setItem(BACK_SLOT, MenuIcons.backButton("Craft Item"));
                menuContainer.setItem(CLOSE_SLOT, MenuIcons.closeButton());

                if (page + 1 < totalPages) {
                    menuContainer.setItem(NEXT_PAGE_SLOT, MenuIcons.button(
                            Items.ARROW,
                            "Next Page",
                            ChatFormatting.GREEN,
                            List.of(MenuIcons.plain("Page " + (page + 2), ChatFormatting.YELLOW))
                    ));
                }
            } finally {
                suppressRefresh = false;
            }
        }
    }
}
