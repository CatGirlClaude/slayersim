package catgirlclaude.slayersim.data;

import catgirlclaude.slayersim.items.InventoryHelper;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Coordinates Item &amp; Material Stash routing, overflow protection, claiming, sack insertion,
 * and player notifications.
 */
public final class StashManager {

    public enum PickupFilter {
        ALL,
        MATERIALS,
        ITEMS
    }

    public record PickupResult(long materialsPickedUp, int itemsPickedUp, long remainingTotal) {
    }

    private StashManager() {
    }

    /**
     * Returns {@code true} if {@code stack} represents a plain, uncustomized stackable material
     * that can safely be aggregated as {@code itemId -> count} in the Material Stash and
     * reconstructed via {@link ItemRegistry#createStack(String)}.
     */
    public static boolean isMaterialStashEligible(ItemStack stack) {
        if (stack == null || stack.isEmpty() || stack.getMaxStackSize() <= 1) {
            return false;
        }
        String itemId = ItemRegistry.resolveItemId(stack);
        if (itemId == null || itemId.isBlank()) {
            return false;
        }
        ItemData data = ItemData.readFrom(stack);
        if (data == null) {
            // Mapped vanilla material stack (no custom SkyBlock NBT modifiers).
            SkyblockItem registered = ItemRegistry.get(itemId);
            return registered == null || registered.isStackable();
        }
        SkyblockItem registered = ItemRegistry.get(data.id());
        if (registered == null || !registered.isStackable()) {
            return false;
        }
        return (data.reforge() == null || data.reforge().isEmpty())
                && !data.recombobulated()
                && data.enchants().isEmpty()
                && data.potatoBooks() == 0
                && !data.artOfWar()
                && data.gemstones().isEmpty()
                && data.kills() == 0L
                && data.attunement() == null
                && data.stars() == 0
                && data.dungeonStatBoost() == 0
                && data.dungeonFloor() == null
                && (data.uuid() == null || data.uuid().isEmpty());
    }

    /**
     * Pure profile-level stash helper usable in tests without a live {@link ServerPlayer}.
     */
    public static long stashInto(SkyblockProfile profile, ItemStack stack) {
        if (profile == null || stack == null || stack.isEmpty()) {
            return 0L;
        }
        StashStorage stash = profile.getStashStorage();
        int count = stack.getCount();
        if (isMaterialStashEligible(stack)) {
            String id = ItemRegistry.resolveItemId(stack);
            stash.addMaterial(id, count);
            profile.markDirty();
            return count;
        }
        int maxStack = Math.max(1, stack.getMaxStackSize());
        int remaining = count;
        while (remaining > 0) {
            int slice = Math.min(remaining, maxStack);
            ItemStack copy = stack.copy();
            copy.setCount(slice);
            stash.addItem(copy);
            remaining -= slice;
        }
        profile.markDirty();
        return count;
    }

    /**
     * Routes {@code stack} into the player's Item or Material Stash.
     */
    public static long stashItem(ServerPlayer player, ItemStack stack, boolean notify) {
        if (player == null || stack == null || stack.isEmpty()) {
            return 0L;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        long added = stashInto(profile, stack);
        if (notify && added > 0L) {
            boolean material = isMaterialStashEligible(stack);
            var msg = Component.literal(String.format(
                    Locale.ROOT,
                    "[STASH] %,d x %s didn't fit in your inventory and was added to your %s! ",
                    added,
                    stack.getHoverName().getString(),
                    material ? "material stash" : "item stash"
            )).withStyle(ChatFormatting.YELLOW).append(
                    Component.literal("[CLAIM]")
                            .withStyle(style -> style.withColor(ChatFormatting.GREEN).withBold(true)
                                    .withClickEvent(new ClickEvent.RunCommand("/pickupstash")))
            );
            player.sendSystemMessage(msg);
        }
        return added;
    }

    /**
     * Inserts {@code stack} into the player's main inventory (skipping locked hotbar slot 8),
     * routing any overflow into the Stash instead of dropping it on the ground.
     *
     * @return {@code true} if the entire stack fit in inventory; {@code false} if some or all went to Stash
     */
    public static boolean giveOrStash(ServerPlayer player, ItemStack stack) {
        if (player == null || stack == null || stack.isEmpty()) {
            return true;
        }
        ItemStack leftover = InventoryHelper.insertPartial(player.getInventory(), stack);
        player.inventoryMenu.sendAllDataToRemote();
        if (!leftover.isEmpty()) {
            stashItem(player, leftover, true);
            return false;
        }
        return true;
    }

    public static PickupResult pickupStash(ServerPlayer player) {
        return pickupStash(player, PickupFilter.ALL);
    }

    public static PickupResult pickupStash(ServerPlayer player, PickupFilter filter) {
        if (player == null) {
            return new PickupResult(0L, 0, 0L);
        }
        PickupFilter effectiveFilter = filter == null ? PickupFilter.ALL : filter;
        SkyblockProfile profile = ProfileManager.getProfile(player);
        StashStorage stash = profile.getStashStorage();
        if (stash.isEmpty()) {
            player.sendSystemMessage(Component.literal("Your stash is empty!").withStyle(ChatFormatting.RED));
            MenuIcons.playErrorSound(player);
            return new PickupResult(0L, 0, 0L);
        }

        Inventory inv = player.getInventory();
        long materialsClaimed = 0L;
        int itemsClaimed = 0;

        if (effectiveFilter == PickupFilter.ALL || effectiveFilter == PickupFilter.MATERIALS) {
            List<String> materialIds = new ArrayList<>(stash.getMaterialCounts().keySet());
            for (String itemId : materialIds) {
                long remaining = stash.getMaterialCount(itemId);
                while (remaining > 0L) {
                    ItemStack template = ItemRegistry.createStack(itemId);
                    if (template.isEmpty()) {
                        break;
                    }
                    int chunkSize = (int) Math.min(remaining, Math.max(1, template.getMaxStackSize()));
                    template.setCount(chunkSize);
                    ItemStack leftover = InventoryHelper.insertPartial(inv, template);
                    int inserted = chunkSize - leftover.getCount();
                    if (inserted <= 0) {
                        break;
                    }
                    stash.takeMaterial(itemId, inserted);
                    materialsClaimed += inserted;
                    remaining -= inserted;
                    if (!leftover.isEmpty()) {
                        break;
                    }
                }
            }
        }

        if (effectiveFilter == PickupFilter.ALL || effectiveFilter == PickupFilter.ITEMS) {
            int index = 0;
            while (index < stash.itemEntryCount()) {
                ItemStack stored = stash.getItem(index);
                if (stored.isEmpty()) {
                    stash.removeItem(index);
                    continue;
                }
                int before = stored.getCount();
                ItemStack leftover = InventoryHelper.insertPartial(inv, stored.copy());
                int inserted = before - leftover.getCount();
                if (inserted > 0) {
                    itemsClaimed += inserted;
                    if (leftover.isEmpty()) {
                        stash.removeItem(index);
                        continue;
                    }
                    stash.replaceItem(index, leftover);
                }
                if (!leftover.isEmpty()) {
                    break;
                }
                index++;
            }
        }

        if (materialsClaimed > 0L || itemsClaimed > 0) {
            profile.markDirty();
            player.inventoryMenu.sendAllDataToRemote();
            MenuIcons.playClickSound(player);
        } else {
            MenuIcons.playErrorSound(player);
        }

        long left = stash.totalCount();
        long claimedTotal = materialsClaimed + itemsClaimed;
        if (claimedTotal > 0L) {
            String msg = left > 0L
                    ? String.format(Locale.ROOT, "Picked up %,d items from your stash! (%,d still in stash)", claimedTotal, left)
                    : String.format(Locale.ROOT, "Picked up all %,d items from your stash!", claimedTotal);
            player.sendSystemMessage(Component.literal(msg).withStyle(ChatFormatting.GREEN));
        } else {
            player.sendSystemMessage(Component.literal("Couldn't pick up any items from your stash (inventory full or no matching entries)!")
                    .withStyle(ChatFormatting.RED));
        }
        return new PickupResult(materialsClaimed, itemsClaimed, left);
    }

    public static long insertMaterialStashIntoSacks(ServerPlayer player) {
        if (player == null) {
            return 0L;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        StashStorage stash = profile.getStashStorage();
        if (stash.getMaterialCounts().isEmpty()) {
            player.sendSystemMessage(Component.literal("Your material stash is empty!").withStyle(ChatFormatting.RED));
            MenuIcons.playErrorSound(player);
            return 0L;
        }
        SackStorage sacks = profile.getSackStorage();
        long moved = 0L;
        for (Map.Entry<String, Long> entry : List.copyOf(stash.getMaterialCounts().entrySet())) {
            long qty = entry.getValue();
            if (qty > 0L) {
                sacks.add(entry.getKey(), qty);
                moved += qty;
            }
        }
        stash.clearMaterials();
        profile.markDirty();
        MenuIcons.playClickSound(player);
        player.sendSystemMessage(Component.literal(String.format(
                Locale.ROOT,
                "Moved %,d materials from your stash into your Sacks!",
                moved
        )).withStyle(ChatFormatting.GREEN));
        return moved;
    }

    public static long clearStash(ServerPlayer player) {
        if (player == null) {
            return 0L;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        long cleared = profile.getStashStorage().clear();
        if (cleared > 0L) {
            profile.markDirty();
            MenuIcons.playClickSound(player);
            player.sendSystemMessage(Component.literal(String.format(
                    Locale.ROOT,
                    "Cleared %,d items from your stash.",
                    cleared
            )).withStyle(ChatFormatting.YELLOW));
        } else {
            player.sendSystemMessage(Component.literal("Your stash is already empty!").withStyle(ChatFormatting.GRAY));
        }
        return cleared;
    }

    public static void sendReminderIfNonEmpty(ServerPlayer player) {
        if (player == null) {
            return;
        }
        StashStorage stash = ProfileManager.getProfile(player).getStashStorage();
        if (stash.isEmpty()) {
            return;
        }
        var msg = Component.literal(String.format(
                Locale.ROOT,
                "You have %,d materials and %,d items in your stash! ",
                stash.totalMaterialCount(),
                stash.totalItemCount()
        )).withStyle(ChatFormatting.YELLOW).append(
                Component.literal("[VIEW]")
                        .withStyle(style -> style.withColor(ChatFormatting.AQUA).withBold(true)
                                .withClickEvent(new ClickEvent.RunCommand("/viewstash")))
        ).append(Component.literal(" ")).append(
                Component.literal("[CLAIM ALL]")
                        .withStyle(style -> style.withColor(ChatFormatting.GREEN).withBold(true)
                                .withClickEvent(new ClickEvent.RunCommand("/pickupstash")))
        );
        player.sendSystemMessage(msg);
    }
}
