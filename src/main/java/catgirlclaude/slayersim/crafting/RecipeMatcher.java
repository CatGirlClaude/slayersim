package catgirlclaude.slayersim.crafting;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.ui.menu.SkyblockMenuItem;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure recipe matching, shaped sub-grid shifting, flexible 5x32 enchanted matching,
 * metadata transfer, and Quick Craft priority sorting.
 */
public final class RecipeMatcher {

    public record MatchResult(
            SkyblockRecipe recipe,
            int maxCraftsFromGrid,
            int[] slotConsumeCounts,
            ItemData transferredData
    ) {
    }

    private RecipeMatcher() {
    }

    public static MatchResult matchGrid(ItemStack[] grid9, SkyblockProfile profile) {
        if (grid9 == null || grid9.length != 9) {
            return null;
        }
        String[] itemIds = new String[9];
        int[] counts = new int[9];
        boolean anyNonEmpty = false;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = grid9[i];
            if (stack != null && !stack.isEmpty()) {
                String id = ItemRegistry.resolveItemId(stack);
                if (id == null) {
                    return null;
                }
                itemIds[i] = id;
                counts[i] = stack.getCount();
                anyNonEmpty = true;
            }
        }
        if (!anyNonEmpty) {
            return null;
        }

        // Prefer non-vanilla custom SkyBlock recipes before vanilla-like recipes if ambiguous
        return matchResolvedGrid(grid9, itemIds, counts, profile);
    }

    /**
     * Pure item-ID/count grid matcher for deterministic headless unit tests without creating
     * Minecraft {@link ItemStack} instances.
     */
    public static MatchResult matchGridIds(String[] itemIds, int[] counts, SkyblockProfile profile) {
        if (itemIds == null || counts == null || itemIds.length != 9 || counts.length != 9) {
            return null;
        }
        String[] normalizedIds = new String[9];
        boolean anyNonEmpty = false;
        for (int i = 0; i < 9; i++) {
            if (itemIds[i] != null && !itemIds[i].isBlank() && counts[i] > 0) {
                normalizedIds[i] = itemIds[i].toUpperCase(java.util.Locale.ROOT);
                anyNonEmpty = true;
            }
        }
        if (!anyNonEmpty) {
            return null;
        }
        return matchResolvedGrid(null, normalizedIds, counts, profile);
    }

    private static MatchResult matchResolvedGrid(
            ItemStack[] grid9,
            String[] itemIds,
            int[] counts,
            SkyblockProfile profile
    ) {
        for (SkyblockRecipe recipe : RecipeRegistry.all()) {
            if (!recipe.vanillaLike() && recipe.canCraftWith(profile)) {
                MatchResult match = tryMatchSingle(recipe, grid9, itemIds, counts);
                if (match != null) {
                    return match;
                }
            }
        }
        for (SkyblockRecipe recipe : RecipeRegistry.all()) {
            if (recipe.vanillaLike() && recipe.canCraftWith(profile)) {
                MatchResult match = tryMatchSingle(recipe, grid9, itemIds, counts);
                if (match != null) {
                    return match;
                }
            }
        }
        return null;
    }

    private static MatchResult tryMatchSingle(
            SkyblockRecipe recipe,
            ItemStack[] grid9,
            String[] itemIds,
            int[] counts
    ) {
        if (recipe.flexibleEnchanted()) {
            MatchResult flex = tryFlexibleEnchanted(recipe, itemIds, counts);
            if (flex != null) {
                return flex;
            }
        }
        if (recipe.shapeless()) {
            return tryShapeless(recipe, grid9, itemIds, counts);
        }
        MatchResult shaped = tryShaped(recipe, grid9, itemIds, counts, false);
        if (shaped != null) {
            return shaped;
        }
        return tryShaped(recipe, grid9, itemIds, counts, true);
    }

    private static MatchResult tryFlexibleEnchanted(SkyblockRecipe recipe, String[] itemIds, int[] counts) {
        String targetIng = null;
        int needed = 32;
        for (Map.Entry<String, Integer> entry : recipe.totalIngredients().entrySet()) {
            targetIng = entry.getKey();
            needed = Math.max(1, entry.getValue() / 5);
            break;
        }
        if (targetIng == null) {
            return null;
        }
        int occupied = 0;
        int minCrafts = Integer.MAX_VALUE;
        int[] consume = new int[9];
        for (int i = 0; i < 9; i++) {
            if (itemIds[i] == null) {
                continue;
            }
            if (!itemIds[i].equals(targetIng) || counts[i] < needed) {
                return null;
            }
            occupied++;
            consume[i] = needed;
            minCrafts = Math.min(minCrafts, counts[i] / needed);
        }
        if (occupied != 5 || minCrafts <= 0) {
            return null;
        }
        return new MatchResult(recipe, minCrafts, consume, null);
    }

    private static MatchResult tryShapeless(
            SkyblockRecipe recipe,
            ItemStack[] grid9,
            String[] itemIds,
            int[] counts
    ) {
        List<RecipeIngredient> reqs = new ArrayList<>();
        for (RecipeIngredient ing : recipe.grid()) {
            if (ing != null) {
                reqs.add(ing);
            }
        }
        List<Integer> filledSlots = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            if (itemIds[i] != null) {
                filledSlots.add(i);
            }
        }
        if (filledSlots.size() != reqs.size()) {
            return null;
        }
        boolean[] usedSlot = new boolean[9];
        int[] consume = new int[9];
        int maxCrafts = Integer.MAX_VALUE;
        for (RecipeIngredient req : reqs) {
            int matchedSlot = -1;
            for (int idx : filledSlots) {
                if (!usedSlot[idx] && itemIds[idx].equals(req.itemId()) && counts[idx] >= req.count()) {
                    matchedSlot = idx;
                    break;
                }
            }
            if (matchedSlot < 0) {
                return null;
            }
            usedSlot[matchedSlot] = true;
            consume[matchedSlot] = req.count();
            maxCrafts = Math.min(maxCrafts, counts[matchedSlot] / req.count());
        }
        ItemData transferred = recipe.transfersMetadata() ? extractTransferredData(recipe, grid9, consume) : null;
        if (recipe.transfersMetadata()) {
            maxCrafts = Math.min(1, maxCrafts);
        }
        return new MatchResult(recipe, maxCrafts, consume, transferred);
    }

    private static MatchResult tryShaped(
            SkyblockRecipe recipe,
            ItemStack[] grid9,
            String[] itemIds,
            int[] counts,
            boolean mirrorX
    ) {
        // Bounding box of recipe
        int rMinR = 3, rMaxR = -1, rMinC = 3, rMaxC = -1;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                int srcC = mirrorX ? (2 - c) : c;
                if (recipe.grid().get(r * 3 + srcC) != null) {
                    rMinR = Math.min(rMinR, r);
                    rMaxR = Math.max(rMaxR, r);
                    rMinC = Math.min(rMinC, c);
                    rMaxC = Math.max(rMaxC, c);
                }
            }
        }
        // Bounding box of input grid
        int gMinR = 3, gMaxR = -1, gMinC = 3, gMaxC = -1;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                if (itemIds[r * 3 + c] != null) {
                    gMinR = Math.min(gMinR, r);
                    gMaxR = Math.max(gMaxR, r);
                    gMinC = Math.min(gMinC, c);
                    gMaxC = Math.max(gMaxC, c);
                }
            }
        }
        if (rMaxR < rMinR || gMaxR < gMinR) {
            return null;
        }
        int rH = rMaxR - rMinR + 1;
        int rW = rMaxC - rMinC + 1;
        int gH = gMaxR - gMinR + 1;
        int gW = gMaxC - gMinC + 1;
        if (rH != gH || rW != gW) {
            return null;
        }

        int[] consume = new int[9];
        int maxCrafts = Integer.MAX_VALUE;
        for (int dr = 0; dr < rH; dr++) {
            for (int dc = 0; dc < rW; dc++) {
                int recC = rMinC + dc;
                int srcC = mirrorX ? (2 - recC) : recC;
                RecipeIngredient ing = recipe.grid().get((rMinR + dr) * 3 + srcC);
                int gSlot = (gMinR + dr) * 3 + (gMinC + dc);
                String actualId = itemIds[gSlot];
                if (ing == null) {
                    if (actualId != null) {
                        return null;
                    }
                } else {
                    if (actualId == null || !actualId.equals(ing.itemId()) || counts[gSlot] < ing.count()) {
                        return null;
                    }
                    consume[gSlot] = ing.count();
                    maxCrafts = Math.min(maxCrafts, counts[gSlot] / ing.count());
                }
            }
        }
        if (maxCrafts <= 0 || maxCrafts == Integer.MAX_VALUE) {
            return null;
        }
        ItemData transferred = recipe.transfersMetadata() ? extractTransferredData(recipe, grid9, consume) : null;
        if (recipe.transfersMetadata()) {
            maxCrafts = Math.min(1, maxCrafts);
        }
        return new MatchResult(recipe, maxCrafts, consume, transferred);
    }

    public static ItemData extractTransferredData(SkyblockRecipe recipe, ItemStack[] grid9, int[] consume) {
        if (grid9 == null || !recipe.transfersMetadata()) {
            return null;
        }
        for (int i = 0; i < 9; i++) {
            if (consume[i] <= 0 || grid9[i] == null || grid9[i].isEmpty()) {
                continue;
            }
            ItemData srcData = ItemData.readFrom(grid9[i]);
            if (srcData == null) {
                continue;
            }
            SkyblockItem srcItem = ItemRegistry.get(srcData.id());
            if (srcItem != null && !srcItem.isStackable()) {
                return buildTransferredData(recipe.outputItemId(), srcData);
            }
        }
        return null;
    }

    public static ItemData buildTransferredData(String outputItemId, ItemData sourceData) {
        SkyblockItem outItem = ItemRegistry.get(outputItemId);
        if (sourceData == null || outItem == null) {
            return null;
        }
        ItemData.Builder b = outItem.createDefaultData().toBuilder()
                .recombobulated(sourceData.recombobulated())
                .potatoBooks(sourceData.potatoBooks())
                .artOfWar(sourceData.artOfWar())
                .kills(sourceData.kills())
                .stars(sourceData.stars());
        if (sourceData.reforge() != null) {
            b.reforge(sourceData.reforge());
        }
        if (sourceData.attunement() != null) {
            b.attunement(sourceData.attunement());
        }
        sourceData.enchants().forEach(b::enchant);
        for (ItemData.AppliedGemstone gem : sourceData.gemstones()) {
            if (gem.slotIndex() < outItem.getGemstoneSlotTypes().size()) {
                b.gemstone(gem.slotIndex(), gem.type(), gem.quality());
            }
        }
        return b.build();
    }

    public static ItemStack buildOutputStack(SkyblockRecipe recipe, int craftCount, ItemData transferredData) {
        SkyblockItem item = recipe.resolveOutputItem();
        if (item == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = transferredData != null
                ? item.createItemStack(transferredData)
                : item.createItemStack();
        int totalCount = Math.multiplyExact(recipe.outputCount(), Math.max(1, craftCount));
        stack.setCount(Math.clamp(totalCount, 1, stack.getMaxStackSize()));
        return stack;
    }

    /**
     * Returns all unlocked (or sandbox-enabled) non-metadata-transferring recipes that can be
     * quick-crafted using {@code invCounts}, sorted by SkyBlock value descending.
     */
    public static List<SkyblockRecipe> findQuickCraftable(Map<String, Integer> invCounts, SkyblockProfile profile) {
        if (invCounts == null || invCounts.isEmpty()) {
            return List.of();
        }
        List<SkyblockRecipe> candidates = new ArrayList<>();
        for (SkyblockRecipe recipe : RecipeRegistry.all()) {
            if (recipe.transfersMetadata() || !recipe.canCraftWith(profile)) {
                continue;
            }
            if (recipe.maxCraftsFromCounts(invCounts) > 0) {
                candidates.add(recipe);
            }
        }
        candidates.sort(
                Comparator.comparing(SkyblockRecipe::vanillaLike)
                        .thenComparing(Comparator.comparingDouble(SkyblockRecipe::computeIngredientNpcValue).reversed())
                        .thenComparing(Comparator.comparingInt((SkyblockRecipe r) -> {
                            SkyblockItem out = r.resolveOutputItem();
                            return out != null ? out.getBaseRarity().ordinal() : Rarity.COMMON.ordinal();
                        }).reversed())
                        .thenComparing(r -> {
                            SkyblockItem out = r.resolveOutputItem();
                            return out != null ? out.getDisplayName() : r.outputItemId();
                        }, String.CASE_INSENSITIVE_ORDER)
        );
        return candidates;
    }

    public static Map<String, Integer> countInventoryItems(Inventory inv) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        if (inv == null) {
            return counts;
        }
        for (int slot = 0; slot < 36; slot++) {
            if (slot == SkyblockMenuItem.HOTBAR_SLOT) {
                continue;
            }
            ItemStack stack = inv.getItem(slot);
            String id = ItemRegistry.resolveItemId(stack);
            if (id != null && !stack.isEmpty()) {
                counts.merge(id, stack.getCount(), Integer::sum);
            }
        }
        return counts;
    }

    public static void consumeFromInventory(Inventory inv, Map<String, Integer> required) {
        if (inv == null || required == null) {
            return;
        }
        for (Map.Entry<String, Integer> entry : required.entrySet()) {
            String targetId = entry.getKey();
            int remaining = entry.getValue();
            if (remaining <= 0) {
                continue;
            }
            for (int slot = 0; slot < 36 && remaining > 0; slot++) {
                if (slot == SkyblockMenuItem.HOTBAR_SLOT) {
                    continue;
                }
                ItemStack stack = inv.getItem(slot);
                String id = ItemRegistry.resolveItemId(stack);
                if (targetId.equals(id)) {
                    int take = Math.min(remaining, stack.getCount());
                    stack.shrink(take);
                    if (stack.isEmpty()) {
                        inv.setItem(slot, ItemStack.EMPTY);
                    }
                    remaining -= take;
                }
            }
        }
    }
}
