package catgirlclaude.slayersim.ui;

import catgirlclaude.slayersim.logging.SlayerSimLogger;
import catgirlclaude.slayersim.ui.menu.SkyblockMenuItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.RemoteSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Zero-dependency server-side chest GUI wrapper over vanilla {@link ChestMenu}.
 *
 * <p>Prevents item extraction, insertion, shift-clicking, number-key swapping, and
 * drag-splitting across both GUI slots and the player's inventory while open, while
 * optionally dispatching clicks on player-inventory slots via {@link PlayerInventoryClickHandler}.</p>
 */
public class ServerGui {

    public static final int COLUMNS = 9;

    public enum ClickAction {
        LEFT,
        RIGHT,
        SHIFT_LEFT,
        SHIFT_RIGHT,
        MIDDLE,
        DROP,
        OTHER
    }

    @FunctionalInterface
    public interface ClickHandler {
        void onClick(ServerPlayer player, int slot, ClickAction action);
    }

    @FunctionalInterface
    public interface PlayerInventoryClickHandler {
        void onPlayerInventoryClick(ServerPlayer player, int playerInvIndex, ItemStack clickedStack, ClickAction action);
    }

    /**
     * Transforms copies of player-inventory stacks sent to the client while this GUI is open,
     * without mutating the underlying inventory stacks.
     */
    @FunctionalInterface
    public interface PlayerInventoryDisplayDecorator {
        ItemStack decorate(ServerPlayer player, int playerInvIndex, ItemStack realStack);
    }

    private final int rows;
    private final Component title;
    private final SimpleContainer container;
    private final Map<Integer, ClickHandler> handlers = new HashMap<>();
    private PlayerInventoryClickHandler playerInventoryClickHandler;
    private PlayerInventoryDisplayDecorator playerInventoryDisplayDecorator;
    private Consumer<ServerPlayer> closeHandler;

    public ServerGui(int rows, Component title) {
        if (rows < 1 || rows > 6) {
            throw new IllegalArgumentException("Chest GUI rows must be between 1 and 6, got " + rows);
        }
        this.rows = rows;
        this.title = Objects.requireNonNull(title, "title");
        this.container = new SimpleContainer(rows * COLUMNS);
    }

    public static MenuType<ChestMenu> menuTypeForRows(int rows) {
        return switch (rows) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 3 -> MenuType.GENERIC_9x3;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            case 6 -> MenuType.GENERIC_9x6;
            default -> throw new IllegalArgumentException("Invalid row count: " + rows);
        };
    }

    public int getRows() {
        return rows;
    }

    public int getSize() {
        return rows * COLUMNS;
    }

    public Component getTitle() {
        return title;
    }

    public ItemStack getSlotItem(int slot) {
        checkSlotBounds(slot);
        return container.getItem(slot);
    }

    public boolean canUpdateInPlace(ServerGui other) {
        return other != null && this.rows == other.rows && this.title.equals(other.title);
    }

    public void copyContentsFrom(ServerGui next) {
        Objects.requireNonNull(next, "next");
        if (this.rows != next.rows) {
            throw new IllegalArgumentException("Cannot copy GUI with " + next.rows + " rows into " + this.rows + " rows");
        }
        for (int i = 0; i < getSize(); i++) {
            this.container.setItem(i, next.container.getItem(i).copy());
        }
        this.handlers.clear();
        this.handlers.putAll(next.handlers);
        this.playerInventoryClickHandler = next.playerInventoryClickHandler;
        this.playerInventoryDisplayDecorator = next.playerInventoryDisplayDecorator;
        this.closeHandler = next.closeHandler;
    }

    public ServerGui setPlayerInventoryClickHandler(PlayerInventoryClickHandler handler) {
        this.playerInventoryClickHandler = handler;
        return this;
    }

    public ServerGui setPlayerInventoryDisplayDecorator(PlayerInventoryDisplayDecorator decorator) {
        this.playerInventoryDisplayDecorator = decorator;
        return this;
    }

    public PlayerInventoryDisplayDecorator getPlayerInventoryDisplayDecorator() {
        return playerInventoryDisplayDecorator;
    }

    public ServerGui setCloseHandler(Consumer<ServerPlayer> closeHandler) {
        this.closeHandler = closeHandler;
        return this;
    }

    public ServerGui setSlot(int slot, ItemStack stack) {
        return setSlot(slot, stack, null);
    }

    public ServerGui setSlot(int slot, ItemStack stack, ClickHandler handler) {
        checkSlotBounds(slot);
        container.setItem(slot, stack == null ? ItemStack.EMPTY : stack.copy());
        if (handler != null) {
            handlers.put(slot, handler);
        } else {
            handlers.remove(slot);
        }
        return this;
    }

    public ServerGui setSlot(int row, int column, ItemStack stack) {
        return setSlot(row, column, stack, null);
    }

    public ServerGui setSlot(int row, int column, ItemStack stack, ClickHandler handler) {
        if (row < 0 || row >= rows || column < 0 || column >= COLUMNS) {
            throw new IndexOutOfBoundsException("Invalid grid coordinate (" + row + ", " + column + ") for " + rows + "x9 GUI");
        }
        return setSlot(row * COLUMNS + column, stack, handler);
    }

    public ServerGui fillEmpty(ItemStack filler) {
        ItemStack copy = filler == null ? ItemStack.EMPTY : filler;
        for (int i = 0; i < getSize(); i++) {
            if (container.getItem(i).isEmpty()) {
                container.setItem(i, copy.copy());
            }
        }
        return this;
    }

    public ServerGui fillBorder(ItemStack border) {
        ItemStack copy = border == null ? ItemStack.EMPTY : border;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < COLUMNS; c++) {
                if (r == 0 || r == rows - 1 || c == 0 || c == COLUMNS - 1) {
                    int slot = r * COLUMNS + c;
                    if (container.getItem(slot).isEmpty()) {
                        container.setItem(slot, copy.copy());
                    }
                }
            }
        }
        return this;
    }

    public ServerGui clear() {
        container.clearContent();
        handlers.clear();
        return this;
    }

    public void open(ServerPlayer player) {
        if (player.containerMenu instanceof ReadOnlyChestMenu activeMenu
                && activeMenu.owner().canUpdateInPlace(this)) {
            activeMenu.applyInPlaceUpdate(this);
            SlayerSimLogger.verbose(SlayerSimLogger.Category.GUI,
                    "Updated GUI '" + title.getString() + "' in-place for " + player.getName().getString());
            return;
        }
        SlayerSimLogger.verbose(SlayerSimLogger.Category.GUI,
                "Opened GUI '" + title.getString() + "' for " + player.getName().getString());
        player.openMenu(new SimpleMenuProvider(
                (containerId, playerInventory, p) -> new ReadOnlyChestMenu(containerId, playerInventory),
                title
        ));
    }

    public static final TooltipDisplay HIDDEN_TOOLTIP = new TooltipDisplay(true, new LinkedHashSet<>());

    public static ItemStack glassPaneFiller() {
        return hiddenTooltipPane(Items.STAINED_GLASS_PANE.black());
    }

    public static ItemStack hiddenTooltipPane(Item item) {
        ItemStack pane = new ItemStack(item);
        pane.set(DataComponents.CUSTOM_NAME, Component.literal("").setStyle(Style.EMPTY.withItalic(false)));
        pane.set(DataComponents.TOOLTIP_DISPLAY, HIDDEN_TOOLTIP);
        return pane;
    }

    private void checkSlotBounds(int slot) {
        if (slot < 0 || slot >= getSize()) {
            throw new IndexOutOfBoundsException("Slot " + slot + " out of bounds [0, " + getSize() + ")");
        }
    }

    private ClickAction resolveAction(int button, ContainerInput input) {
        return switch (input) {
            case PICKUP -> button == 1 ? ClickAction.RIGHT : ClickAction.LEFT;
            case QUICK_MOVE -> button == 1 ? ClickAction.SHIFT_RIGHT : ClickAction.SHIFT_LEFT;
            case CLONE -> ClickAction.MIDDLE;
            case THROW -> ClickAction.DROP;
            default -> ClickAction.OTHER;
        };
    }

    private final class ReadOnlyChestMenu extends ChestMenu {

        private final ServerPlayer viewer;
        private boolean closeDispatched;
        private boolean sentDecoratedInventory;

        private ReadOnlyChestMenu(int containerId, Inventory playerInventory) {
            super(menuTypeForRows(ServerGui.this.rows), containerId, playerInventory, ServerGui.this.container, ServerGui.this.rows);
            this.viewer = playerInventory.player instanceof ServerPlayer sp ? sp : null;
        }

        ServerGui owner() {
            return ServerGui.this;
        }

        void applyInPlaceUpdate(ServerGui next) {
            ServerGui.this.copyContentsFrom(next);
            broadcastChanges();
            sendAllDataToRemote();
        }

        @Override
        public void setSynchronizer(ContainerSynchronizer synchronizer) {
            super.setSynchronizer(synchronizer == null ? null : new DecoratingSynchronizer(synchronizer));
        }

        private ItemStack decoratePlayerSlot(int menuSlotIdx, ItemStack stack) {
            PlayerInventoryDisplayDecorator decorator = ServerGui.this.playerInventoryDisplayDecorator;
            if (decorator == null || viewer == null || stack.isEmpty()) {
                return stack;
            }
            int invIndex = getSlot(menuSlotIdx).getContainerSlot();
            if (invIndex == SkyblockMenuItem.HOTBAR_SLOT) {
                return stack;
            }
            ItemStack decorated = decorator.decorate(viewer, invIndex, stack.copy());
            return decorated == null ? stack : decorated;
        }

        private final class DecoratingSynchronizer implements ContainerSynchronizer {

            private final ContainerSynchronizer delegate;

            private DecoratingSynchronizer(ContainerSynchronizer delegate) {
                this.delegate = delegate;
            }

            @Override
            public void sendInitialData(AbstractContainerMenu menu, List<ItemStack> items, ItemStack carried, int[] data) {
                if (ServerGui.this.playerInventoryDisplayDecorator != null && viewer != null) {
                    sentDecoratedInventory = true;
                    List<ItemStack> transformed = new ArrayList<>(items.size());
                    int containerSize = ServerGui.this.getSize();
                    int totalSlots = Math.min(items.size(), slots.size());
                    for (int i = 0; i < items.size(); i++) {
                        ItemStack stack = items.get(i);
                        if (i >= containerSize && i < totalSlots) {
                            transformed.add(decoratePlayerSlot(i, stack));
                        } else {
                            transformed.add(stack);
                        }
                    }
                    delegate.sendInitialData(menu, transformed, carried, data);
                    return;
                }
                delegate.sendInitialData(menu, items, carried, data);
            }

            @Override
            public void sendSlotChange(AbstractContainerMenu menu, int slotIdx, ItemStack stack) {
                if (ServerGui.this.playerInventoryDisplayDecorator != null
                        && viewer != null
                        && slotIdx >= ServerGui.this.getSize()
                        && slotIdx < slots.size()) {
                    sentDecoratedInventory = true;
                    delegate.sendSlotChange(menu, slotIdx, decoratePlayerSlot(slotIdx, stack));
                    return;
                }
                delegate.sendSlotChange(menu, slotIdx, stack);
            }

            @Override
            public void sendCarriedChange(AbstractContainerMenu menu, ItemStack stack) {
                delegate.sendCarriedChange(menu, stack);
            }

            @Override
            public void sendDataChange(AbstractContainerMenu menu, int id, int value) {
                delegate.sendDataChange(menu, id, value);
            }

            @Override
            public RemoteSlot createSlot() {
                return delegate.createSlot();
            }
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
            return false;
        }

        @Override
        public boolean canDragTo(Slot slot) {
            return false;
        }

        @Override
        public void removed(Player player) {
            super.removed(player);
            if (!closeDispatched && player instanceof ServerPlayer serverPlayer) {
                closeDispatched = true;
                if (sentDecoratedInventory) {
                    serverPlayer.inventoryMenu.sendAllDataToRemote();
                }
                Consumer<ServerPlayer> handler = ServerGui.this.closeHandler;
                if (handler != null) {
                    handler.accept(serverPlayer);
                }
            }
        }

        @Override
        public void clicked(int slotId, int button, ContainerInput input, Player player) {
            if (!(player instanceof ServerPlayer serverPlayer)) {
                return;
            }
            ClickAction action = resolveAction(button, input);
            if (slotId >= 0 && slotId < ServerGui.this.getSize()) {
                ClickHandler handler = handlers.get(slotId);
                if (handler != null) {
                    handler.onClick(serverPlayer, slotId, action);
                }
            } else if (slotId >= ServerGui.this.getSize()
                    && slotId < slots.size()
                    && playerInventoryClickHandler != null) {
                Slot clickedSlot = getSlot(slotId);
                int invIndex = clickedSlot.getContainerSlot();
                ItemStack clickedStack = clickedSlot.getItem();
                if (invIndex != SkyblockMenuItem.HOTBAR_SLOT && !clickedStack.isEmpty()) {
                    playerInventoryClickHandler.onPlayerInventoryClick(
                            serverPlayer,
                            invIndex,
                            clickedStack.copy(),
                            action
                    );
                }
            }
            if (serverPlayer.containerMenu == this) {
                setCarried(ItemStack.EMPTY);
                sendAllDataToRemote();
            }
        }
    }
}
