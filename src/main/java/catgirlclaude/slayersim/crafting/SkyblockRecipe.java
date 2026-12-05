package catgirlclaude.slayersim.crafting;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.NpcPriceRegistry;
import catgirlclaude.slayersim.items.SkyblockItem;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Immutable SkyBlock crafting recipe definition (3x3 grid, unlock requirement, Carpentry metadata).
 */
public final class SkyblockRecipe {

    private final String id;
    private final String outputItemId;
    private final int outputCount;
    private final RecipeCategory category;
    private final boolean shapeless;
    private final boolean flexibleEnchanted;
    private final List<RecipeIngredient> grid;
    private final Map<String, Integer> totalIngredients;
    private final RecipeRequirement requirement;
    private final boolean vanillaLike;
    private final boolean transfersMetadata;

    public SkyblockRecipe(
            String id,
            String outputItemId,
            int outputCount,
            RecipeCategory category,
            boolean shapeless,
            boolean flexibleEnchanted,
            List<RecipeIngredient> grid,
            RecipeRequirement requirement,
            boolean vanillaLike,
            boolean transfersMetadata
    ) {
        this.id = id.toUpperCase(Locale.ROOT);
        this.outputItemId = outputItemId.toUpperCase(Locale.ROOT);
        this.outputCount = Math.max(1, outputCount);
        this.category = category != null ? category : RecipeCategory.CARPENTRY;
        this.shapeless = shapeless;
        this.flexibleEnchanted = flexibleEnchanted;
        if (grid == null || grid.size() != 9) {
            throw new IllegalArgumentException("Recipe grid must have exactly 9 slots for " + id);
        }
        this.grid = Collections.unmodifiableList(grid);
        Map<String, Integer> totals = new LinkedHashMap<>();
        for (RecipeIngredient ing : grid) {
            if (ing != null && !ing.itemId().isEmpty()) {
                totals.merge(ing.itemId(), ing.count(), Integer::sum);
            }
        }
        this.totalIngredients = Collections.unmodifiableMap(totals);
        this.requirement = requirement != null ? requirement : RecipeRequirement.NONE;
        this.vanillaLike = vanillaLike;
        this.transfersMetadata = transfersMetadata;
    }

    public String id() {
        return id;
    }

    public String outputItemId() {
        return outputItemId;
    }

    public int outputCount() {
        return outputCount;
    }

    public RecipeCategory category() {
        return category;
    }

    public boolean shapeless() {
        return shapeless;
    }

    public boolean flexibleEnchanted() {
        return flexibleEnchanted;
    }

    public List<RecipeIngredient> grid() {
        return grid;
    }

    public Map<String, Integer> totalIngredients() {
        return totalIngredients;
    }

    public RecipeRequirement requirement() {
        return requirement;
    }

    public boolean vanillaLike() {
        return vanillaLike;
    }

    public boolean transfersMetadata() {
        return transfersMetadata;
    }

    public SkyblockItem resolveOutputItem() {
        return ItemRegistry.get(outputItemId);
    }

    public boolean isUnlocked(SkyblockProfile profile) {
        return requirement.isUnlocked(profile);
    }

    public boolean canCraftWith(SkyblockProfile profile) {
        return (profile != null && profile.isSandboxMode()) || isUnlocked(profile);
    }

    public double computeIngredientNpcValue() {
        double total = 0.0;
        for (Map.Entry<String, Integer> entry : totalIngredients.entrySet()) {
            double price = NpcPriceRegistry.getPrice(entry.getKey());
            if (price <= 0.0) {
                // Fallback minimum 1 coin per SkyBlock material if price absent
                price = 1.0;
            }
            total += price * entry.getValue();
        }
        return total;
    }

    /**
     * Hypixel SkyBlock awards 3% of the total NPC sell price of all consumed ingredients
     * as Carpentry XP (0 XP for vanilla-equivalent recipes).
     */
    public double computeCarpentryXp() {
        if (vanillaLike || totalIngredients.isEmpty()) {
            return 0.0;
        }
        double raw = computeIngredientNpcValue() * 0.03;
        return Math.max(0.5, Math.round(raw * 10.0) / 10.0);
    }

    public int maxCraftsFromCounts(Map<String, Integer> availableCounts) {
        if (totalIngredients.isEmpty() || availableCounts == null) {
            return 0;
        }
        int maxCrafts = Integer.MAX_VALUE;
        for (Map.Entry<String, Integer> entry : totalIngredients.entrySet()) {
            int have = availableCounts.getOrDefault(entry.getKey(), 0);
            int need = entry.getValue();
            if (need <= 0) {
                continue;
            }
            maxCrafts = Math.min(maxCrafts, have / need);
        }
        if (maxCrafts == Integer.MAX_VALUE) {
            return 0;
        }
        if (transfersMetadata) {
            return Math.min(1, maxCrafts);
        }
        return maxCrafts;
    }
}
