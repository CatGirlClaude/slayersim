package catgirlclaude.slayersim.crafting;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemLoreBuilder;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import catgirlclaude.slayersim.ui.menu.SkyblockMenuItem;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Supercraft engine pulling ingredients across player Inventory and Ender Chest,
 * preserving metadata on 1-craft upgrades, and executing atomic batch crafts.
 */
public final class SupercraftEngine {

    public record IngredientStatus(
            String itemId,
            int neededPerCraft,
            int totalNeeded,
            int inInventory,
            int inEnderChest,
            int maxCraftsForIngredient
    ) {
        public int totalAvailable() {
            return inInventory + inEnderChest;
        }

        public boolean hasEnough() {
            return totalAvailable() >= totalNeeded;
        }

        public int usedFromInventory() {
            return Math.min(totalNeeded, inInventory);
        }

        public int usedFromEnderChest() {
            return Math.max(0, Math.min(inEnderChest, totalNeeded - usedFromInventory()));
        }
    }

    public record SupercraftPlan(
            SkyblockRecipe recipe,
            int requestedCrafts,
            int maxPossibleCrafts,
            boolean canExecute,
            List<IngredientStatus> breakdown,
            String errorMessage
    ) {
    }

    private SupercraftEngine() {
    }

    public static SupercraftPlan plan(
            ServerPlayer player,
            SkyblockProfile profile,
            SkyblockRecipe recipe,
            int requestedCrafts
    ) {
        Map<String, Integer> invCounts = countContainer(player.getInventory(), true);
        Map<String, Integer> enderCounts = countContainer(player.getEnderChestInventory(), false);
        return planFromCounts(recipe, profile, requestedCrafts, invCounts, enderCounts);
    }

    /**
     * Pure deterministic Supercraft planning helper suitable for unit testing.
     */
    public static SupercraftPlan planFromCounts(
            SkyblockRecipe recipe,
            SkyblockProfile profile,
            int requestedCrafts,
            Map<String, Integer> invCounts,
            Map<String, Integer> enderCounts
    ) {
        if (recipe == null) {
            return new SupercraftPlan(null, 0, 0, false, List.of(), "Invalid recipe.");
        }
        int clampedReq = Math.max(1, requestedCrafts);
        SkyblockItem outItem = recipe.resolveOutputItem();
        boolean singleOnly = recipe.transfersMetadata() || (outItem != null && !outItem.isStackable());
        if (singleOnly) {
            clampedReq = 1;
        }

        int maxPossible = Integer.MAX_VALUE;
        List<IngredientStatus> breakdown = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : recipe.totalIngredients().entrySet()) {
            String ingId = entry.getKey();
            int perCraft = entry.getValue();
            int haveInv = invCounts.getOrDefault(ingId, 0);
            int haveEnder = enderCounts.getOrDefault(ingId, 0);
            int totalHave = haveInv + haveEnder;
            int maxForIng = perCraft > 0 ? totalHave / perCraft : 0;
            maxPossible = Math.min(maxPossible, maxForIng);
            breakdown.add(new IngredientStatus(
                    ingId,
                    perCraft,
                    perCraft * clampedReq,
                    haveInv,
                    haveEnder,
                    maxForIng
            ));
        }
        if (maxPossible == Integer.MAX_VALUE) {
            maxPossible = 0;
        }
        if (singleOnly) {
            maxPossible = Math.min(1, maxPossible);
        }

        if (!recipe.canCraftWith(profile)) {
            return new SupercraftPlan(
                    recipe,
                    clampedReq,
                    0,
                    false,
                    breakdown,
                    "Requires " + recipe.requirement().formatDisplay() + "!"
            );
        }
        if (maxPossible <= 0) {
            return new SupercraftPlan(
                    recipe,
                    clampedReq,
                    0,
                    false,
                    breakdown,
                    "You don't have the ingredients required to craft even one of those!"
            );
        }
        if (clampedReq > maxPossible) {
            return new SupercraftPlan(
                    recipe,
                    clampedReq,
                    maxPossible,
                    false,
                    breakdown,
                    "You are missing some ingredients to execute this Supercraft!"
            );
        }
        return new SupercraftPlan(recipe, clampedReq, maxPossible, true, breakdown, null);
    }

    public static boolean execute(
            ServerPlayer player,
            SkyblockProfile profile,
            SkyblockRecipe recipe,
            int requestedCrafts
    ) {
        SupercraftPlan plan = plan(player, profile, recipe, requestedCrafts);
        if (!plan.canExecute()) {
            player.sendSystemMessage(MenuIcons.plain(plan.errorMessage(), ChatFormatting.RED));
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.7f, 1.0f);
            return false;
        }

        // Capture source metadata before consuming if recipe transfers metadata
        ItemData transferred = null;
        if (recipe.transfersMetadata()) {
            transferred = findFirstMetadataSource(player, recipe);
        }

        // Consume ingredients (Inventory first, then Ender Chest)
        for (IngredientStatus st : plan.breakdown()) {
            int remaining = st.totalNeeded();
            remaining = consumeFromContainer(player.getInventory(), true, st.itemId(), remaining);
            if (remaining > 0) {
                consumeFromContainer(player.getEnderChestInventory(), false, st.itemId(), remaining);
            }
        }

        // Give output items
        SkyblockItem outItem = recipe.resolveOutputItem();
        if (outItem != null) {
            int totalToGive = Math.multiplyExact(recipe.outputCount(), plan.requestedCrafts());
            int maxStack = outItem.createItemStack().getMaxStackSize();
            while (totalToGive > 0) {
                int batch = Math.min(totalToGive, maxStack);
                ItemStack stack = transferred != null
                        ? outItem.createItemStack(transferred)
                        : outItem.createItemStack();
                ItemLoreBuilder.syncRequirementLore(stack, profile);
                stack.setCount(batch);
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false);
                }
                totalToGive -= batch;
                transferred = null; // 1-craft when transferring
            }
        }

        CarpentryManager.awardCraftXp(player, recipe, plan.requestedCrafts());
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.25f);
        String outName = outItem != null ? outItem.getDisplayName() : recipe.outputItemId();
        int totalOut = recipe.outputCount() * plan.requestedCrafts();
        player.sendSystemMessage(MenuIcons.line(
                MenuIcons.text("Supercrafted ", ChatFormatting.GREEN),
                MenuIcons.text(outName + " ", outItem != null ? outItem.getBaseRarity().getColor() : ChatFormatting.WHITE),
                MenuIcons.text("x" + totalOut, ChatFormatting.DARK_GRAY),
                MenuIcons.text("!", ChatFormatting.GREEN)
        ));
        return true;
    }

    private static ItemData findFirstMetadataSource(ServerPlayer player, SkyblockRecipe recipe) {
        for (String ingId : recipe.totalIngredients().keySet()) {
            SkyblockItem ingItem = ItemRegistry.get(ingId);
            if (ingItem == null || ingItem.isStackable()) {
                continue;
            }
            ItemData fromInv = findMetadataInContainer(player.getInventory(), true, ingId);
            if (fromInv != null) {
                return RecipeMatcher.buildTransferredData(recipe.outputItemId(), fromInv);
            }
            ItemData fromEnder = findMetadataInContainer(player.getEnderChestInventory(), false, ingId);
            if (fromEnder != null) {
                return RecipeMatcher.buildTransferredData(recipe.outputItemId(), fromEnder);
            }
        }
        return null;
    }

    private static ItemData findMetadataInContainer(Container container, boolean isMainInv, String targetId) {
        int limit = isMainInv ? 36 : container.getContainerSize();
        for (int i = 0; i < limit; i++) {
            if (isMainInv && i == SkyblockMenuItem.HOTBAR_SLOT) {
                continue;
            }
            ItemStack stack = container.getItem(i);
            String id = ItemRegistry.resolveItemId(stack);
            if (targetId.equals(id)) {
                ItemData data = ItemData.readFrom(stack);
                if (data != null) {
                    return data;
                }
            }
        }
        return null;
    }

    private static Map<String, Integer> countContainer(Container container, boolean isMainInv) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        if (container == null) {
            return counts;
        }
        int limit = isMainInv ? 36 : container.getContainerSize();
        for (int i = 0; i < limit; i++) {
            if (isMainInv && i == SkyblockMenuItem.HOTBAR_SLOT) {
                continue;
            }
            ItemStack stack = container.getItem(i);
            String id = ItemRegistry.resolveItemId(stack);
            if (id != null && !stack.isEmpty()) {
                counts.merge(id, stack.getCount(), Integer::sum);
            }
        }
        return counts;
    }

    private static int consumeFromContainer(Container container, boolean isMainInv, String targetId, int amount) {
        int remaining = amount;
        int limit = isMainInv ? 36 : container.getContainerSize();
        for (int i = 0; i < limit && remaining > 0; i++) {
            if (isMainInv && i == SkyblockMenuItem.HOTBAR_SLOT) {
                continue;
            }
            ItemStack stack = container.getItem(i);
            String id = ItemRegistry.resolveItemId(stack);
            if (targetId.equals(id)) {
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                if (stack.isEmpty()) {
                    container.setItem(i, ItemStack.EMPTY);
                }
                remaining -= take;
            }
        }
        return remaining;
    }
}
