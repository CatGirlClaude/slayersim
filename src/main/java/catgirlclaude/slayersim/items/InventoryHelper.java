package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.ui.menu.MenuIcons;
import catgirlclaude.slayersim.ui.menu.SkyblockMenuItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Centralizes safe inventory insertion for GUI extractions, claims, and Sandbox grants.
 *
 * <p>Never drops overflow onto the ground when the player's inventory is full; callers should abort
 * the extraction cleanly so items stay intact in their source menu/storage.</p>
 */
public final class InventoryHelper {

    public static final int MAIN_INVENTORY_SIZE = 36;

    private InventoryHelper() {
    }

    /**
     * Pure helper for deterministic unit tests simulating empty slots + partial stack capacity.
     */
    public static boolean canFitSimulated(int emptySlots, int existingSpaceForItem, int count, int maxStackSize) {
        if (count <= 0) {
            return true;
        }
        int stackCap = Math.max(1, maxStackSize);
        long totalCapacity = Math.max(0L, existingSpaceForItem) + (long) Math.max(0, emptySlots) * stackCap;
        return totalCapacity >= count;
    }

    public static boolean canFit(Inventory inv, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return true;
        }
        return canFitAll(inv, List.of(stack));
    }

    public static boolean canFitAll(Inventory inv, List<ItemStack> stacks) {
        if (inv == null) {
            return false;
        }
        if (stacks == null || stacks.isEmpty()) {
            return true;
        }

        // Snapshot slots 0..35 (excluding SkyBlock Menu slot 8) for multi-stack simulation
        List<ItemStack> simulated = new ArrayList<>(MAIN_INVENTORY_SIZE);
        for (int slot = 0; slot < MAIN_INVENTORY_SIZE; slot++) {
            ItemStack existing = inv.getItem(slot);
            simulated.add(existing.isEmpty() ? ItemStack.EMPTY : existing.copy());
        }

        for (ItemStack raw : stacks) {
            if (raw == null || raw.isEmpty()) {
                continue;
            }
            if (!simulateInsert(simulated, raw.copy())) {
                return false;
            }
        }
        return true;
    }

    public static boolean tryGive(ServerPlayer player, ItemStack stack) {
        if (player == null) {
            return false;
        }
        if (stack == null || stack.isEmpty()) {
            return true;
        }
        return tryGiveAll(player, List.of(stack));
    }

    public static boolean tryGiveAll(ServerPlayer player, List<ItemStack> stacks) {
        if (player == null) {
            return false;
        }
        if (stacks == null || stacks.isEmpty()) {
            return true;
        }
        Inventory inv = player.getInventory();
        if (!canFitAll(inv, stacks)) {
            notifyInventoryFull(player);
            return false;
        }

        for (ItemStack raw : stacks) {
            if (raw == null || raw.isEmpty()) {
                continue;
            }
            insertIntoInventory(inv, raw.copy());
        }
        inv.setChanged();
        player.inventoryMenu.sendAllDataToRemote();
        return true;
    }

    public static void notifyInventoryFull(ServerPlayer player) {
        if (player == null) {
            return;
        }
        MenuIcons.playErrorSound(player);
        player.sendSystemMessage(Component.literal("Your inventory is full!").withStyle(ChatFormatting.RED));
    }

    /**
     * Inserts as much of {@code stack} as fits into slots {@code 0..35} (skipping locked hotbar slot 8)
     * and returns any leftover stack ({@link ItemStack#EMPTY} if everything fit).
     */
    public static ItemStack insertPartial(Inventory inv, ItemStack stack) {
        if (inv == null || stack == null || stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int remaining = stack.getCount();
        int maxStack = Math.max(1, stack.getMaxStackSize());

        if (maxStack > 1) {
            for (int i = 0; i < MAIN_INVENTORY_SIZE && remaining > 0; i++) {
                if (i == SkyblockMenuItem.HOTBAR_SLOT) {
                    continue;
                }
                ItemStack existing = inv.getItem(i);
                if (!existing.isEmpty()
                        && existing.getCount() < maxStack
                        && ItemStack.isSameItemSameComponents(existing, stack)) {
                    int add = Math.min(remaining, maxStack - existing.getCount());
                    existing.grow(add);
                    remaining -= add;
                }
            }
        }

        for (int i = 0; i < MAIN_INVENTORY_SIZE && remaining > 0; i++) {
            if (i == SkyblockMenuItem.HOTBAR_SLOT) {
                continue;
            }
            if (inv.getItem(i).isEmpty()) {
                int add = Math.min(remaining, maxStack);
                ItemStack placed = stack.copy();
                placed.setCount(add);
                inv.setItem(i, placed);
                remaining -= add;
            }
        }

        if (remaining != stack.getCount()) {
            inv.setChanged();
        }
        if (remaining <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack leftover = stack.copy();
        leftover.setCount(remaining);
        return leftover;
    }

    private static boolean simulateInsert(List<ItemStack> slots, ItemStack stack) {
        int remaining = stack.getCount();
        int maxStack = Math.max(1, stack.getMaxStackSize());

        // Pass 1: merge into compatible existing stacks
        if (maxStack > 1) {
            for (int i = 0; i < slots.size() && remaining > 0; i++) {
                if (i == SkyblockMenuItem.HOTBAR_SLOT) {
                    continue;
                }
                ItemStack existing = slots.get(i);
                if (!existing.isEmpty()
                        && existing.getCount() < maxStack
                        && ItemStack.isSameItemSameComponents(existing, stack)) {
                    int add = Math.min(remaining, maxStack - existing.getCount());
                    existing.grow(add);
                    remaining -= add;
                }
            }
        }

        // Pass 2: occupy empty slots
        for (int i = 0; i < slots.size() && remaining > 0; i++) {
            if (i == SkyblockMenuItem.HOTBAR_SLOT) {
                continue;
            }
            if (slots.get(i).isEmpty()) {
                int add = Math.min(remaining, maxStack);
                ItemStack placed = stack.copy();
                placed.setCount(add);
                slots.set(i, placed);
                remaining -= add;
            }
        }
        return remaining <= 0;
    }

    private static void insertIntoInventory(Inventory inv, ItemStack stack) {
        int remaining = stack.getCount();
        int maxStack = Math.max(1, stack.getMaxStackSize());

        if (maxStack > 1) {
            for (int i = 0; i < MAIN_INVENTORY_SIZE && remaining > 0; i++) {
                if (i == SkyblockMenuItem.HOTBAR_SLOT) {
                    continue;
                }
                ItemStack existing = inv.getItem(i);
                if (!existing.isEmpty()
                        && existing.getCount() < maxStack
                        && ItemStack.isSameItemSameComponents(existing, stack)) {
                    int add = Math.min(remaining, maxStack - existing.getCount());
                    existing.grow(add);
                    remaining -= add;
                }
            }
        }

        for (int i = 0; i < MAIN_INVENTORY_SIZE && remaining > 0; i++) {
            if (i == SkyblockMenuItem.HOTBAR_SLOT) {
                continue;
            }
            if (inv.getItem(i).isEmpty()) {
                int add = Math.min(remaining, maxStack);
                ItemStack placed = stack.copy();
                placed.setCount(add);
                inv.setItem(i, placed);
                remaining -= add;
            }
        }
    }
}
