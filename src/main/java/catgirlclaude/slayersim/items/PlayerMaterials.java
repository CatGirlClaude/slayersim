package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.data.SackStorage;
import catgirlclaude.slayersim.data.SkyblockProfile;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Unified project-wide material availability and atomic consumption service combining the
 * player's inventory and persistent {@link SackStorage}.
 *
 * <p>All material-consuming features (Kat upgrades, Crafting/Supercraft, NPCs, etc.) should use
 * this service rather than scanning {@link Inventory} directly.</p>
 */
public final class PlayerMaterials {

    public record Ingredient(String itemId, long count) {
        public Ingredient {
            itemId = SackStorage.normalizeId(itemId);
            count = Math.max(0L, count);
        }
    }

    public record MaterialAvailability(String itemId, long inInventory, long inSacks) {
        public long total() {
            try {
                return Math.addExact(Math.max(0L, inInventory), Math.max(0L, inSacks));
            } catch (ArithmeticException overflow) {
                return Long.MAX_VALUE;
            }
        }
    }

    public record ConsumptionPlan(long fromSacks, long fromInventory, boolean satisfied) {
    }

    private PlayerMaterials() {
    }

    /**
     * Pure planner deciding how much to draw from Sacks (first) and Inventory (second).
     */
    public static ConsumptionPlan planConsumption(long needed, long inSacks, long inInventory) {
        if (needed <= 0L) {
            return new ConsumptionPlan(0L, 0L, true);
        }
        long safeSacks = Math.max(0L, inSacks);
        long safeInv = Math.max(0L, inInventory);
        long available;
        try {
            available = Math.addExact(safeSacks, safeInv);
        } catch (ArithmeticException overflow) {
            available = Long.MAX_VALUE;
        }
        if (available < needed) {
            return new ConsumptionPlan(0L, 0L, false);
        }
        long fromSacks = Math.min(needed, safeSacks);
        long fromInventory = needed - fromSacks;
        return new ConsumptionPlan(fromSacks, fromInventory, true);
    }

    public static long countInventory(ServerPlayer player, String itemId) {
        String norm = SackStorage.normalizeId(itemId);
        if (player == null || norm == null) {
            return 0L;
        }
        Inventory inv = player.getInventory();
        long total = 0L;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && norm.equalsIgnoreCase(ItemRegistry.resolveItemId(stack))) {
                total += stack.getCount();
            }
        }
        return total;
    }

    public static MaterialAvailability inspect(ServerPlayer player, SkyblockProfile profile, String itemId) {
        String norm = SackStorage.normalizeId(itemId);
        if (norm == null) {
            return new MaterialAvailability("", 0L, 0L);
        }
        long inv = countInventory(player, norm);
        long sacks = profile != null ? profile.getSackStorage().getCount(norm) : 0L;
        return new MaterialAvailability(norm, inv, sacks);
    }

    public static boolean hasAll(ServerPlayer player, SkyblockProfile profile, List<Ingredient> ingredients) {
        if (ingredients == null || ingredients.isEmpty()) {
            return true;
        }
        Map<String, Long> totalsNeeded = aggregate(ingredients);
        for (Map.Entry<String, Long> entry : totalsNeeded.entrySet()) {
            if (entry.getValue() <= 0L) {
                continue;
            }
            MaterialAvailability avail = inspect(player, profile, entry.getKey());
            if (avail.total() < entry.getValue()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Atomically verifies and consumes all required ingredients from Sacks first, then Inventory.
     */
    public static boolean consumeAll(ServerPlayer player, SkyblockProfile profile, List<Ingredient> ingredients) {
        if (ingredients == null || ingredients.isEmpty()) {
            return true;
        }
        if (player == null || profile == null || !hasAll(player, profile, ingredients)) {
            return false;
        }

        Map<String, Long> totalsNeeded = aggregate(ingredients);
        SackStorage sacks = profile.getSackStorage();
        boolean touchedInventory = false;
        boolean touchedSacks = false;

        for (Map.Entry<String, Long> entry : totalsNeeded.entrySet()) {
            String itemId = entry.getKey();
            long needed = entry.getValue();
            if (needed <= 0L) {
                continue;
            }
            ConsumptionPlan plan = planConsumption(needed, sacks.getCount(itemId), countInventory(player, itemId));
            if (!plan.satisfied()) {
                return false;
            }
            if (plan.fromSacks() > 0L) {
                sacks.remove(itemId, plan.fromSacks());
                touchedSacks = true;
            }
            if (plan.fromInventory() > 0L) {
                consumeFromInventory(player.getInventory(), itemId, plan.fromInventory());
                touchedInventory = true;
            }
        }

        if (touchedSacks) {
            profile.markDirty();
        }
        if (touchedInventory) {
            player.getInventory().setChanged();
            player.inventoryMenu.sendAllDataToRemote();
        }
        return true;
    }

    private static Map<String, Long> aggregate(List<Ingredient> ingredients) {
        Map<String, Long> totals = new LinkedHashMap<>();
        for (Ingredient ing : ingredients) {
            if (ing != null && ing.itemId() != null && ing.count() > 0L) {
                totals.merge(ing.itemId(), ing.count(), Long::sum);
            }
        }
        return totals;
    }

    private static void consumeFromInventory(Inventory inv, String itemId, long count) {
        long remaining = count;
        for (int i = 0; i < inv.getContainerSize() && remaining > 0L; i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && itemId.equalsIgnoreCase(ItemRegistry.resolveItemId(stack))) {
                int take = (int) Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
            }
        }
    }
}
