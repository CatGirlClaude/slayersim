package catgirlclaude.slayersim.crafting;

import catgirlclaude.slayersim.Slayersim;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.SkyblockItem;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Central registry of SkyBlock crafting recipes loaded from {@code data/slayersim/recipes.json}.
 */
public final class RecipeRegistry {

    private static final String RESOURCE_PATH = "/data/slayersim/recipes.json";

    private static final Map<String, SkyblockRecipe> BY_ID = new LinkedHashMap<>();
    private static final Map<String, List<SkyblockRecipe>> BY_OUTPUT = new LinkedHashMap<>();
    private static final Map<RecipeCategory, List<SkyblockRecipe>> BY_CATEGORY = new EnumMap<>(RecipeCategory.class);

    private RecipeRegistry() {
    }

    public static void loadDefaults() {
        if (!BY_ID.isEmpty()) {
            return;
        }
        for (RecipeCategory cat : RecipeCategory.values()) {
            BY_CATEGORY.put(cat, new ArrayList<>());
        }

        try (InputStream stream = RecipeRegistry.class.getResourceAsStream(RESOURCE_PATH)) {
            if (stream == null) {
                Slayersim.LOGGER.error("Missing bundled resource: {}", RESOURCE_PATH);
                return;
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonArray arr = root.getAsJsonArray("recipes");
            if (arr == null) {
                return;
            }
            for (JsonElement el : arr) {
                if (!el.isJsonObject()) {
                    continue;
                }
                SkyblockRecipe recipe = parseRecipe(el.getAsJsonObject());
                if (recipe == null) {
                    continue;
                }
                BY_ID.put(recipe.id(), recipe);
                BY_OUTPUT.computeIfAbsent(recipe.outputItemId(), k -> new ArrayList<>()).add(recipe);
                BY_CATEGORY.get(recipe.category()).add(recipe);
            }
            for (List<SkyblockRecipe> list : BY_CATEGORY.values()) {
                list.sort(Comparator.comparing(r -> {
                    SkyblockItem item = r.resolveOutputItem();
                    return item != null ? item.getDisplayName() : r.outputItemId();
                }, String.CASE_INSENSITIVE_ORDER));
            }
            Slayersim.LOGGER.info("Loaded {} SkyBlock crafting recipes.", BY_ID.size());
        } catch (Exception e) {
            Slayersim.LOGGER.error("Failed to load {}", RESOURCE_PATH, e);
        }
    }

    private static SkyblockRecipe parseRecipe(JsonObject obj) {
        String id = obj.get("id").getAsString().toUpperCase(Locale.ROOT);
        String outputId = obj.get("outputItemId").getAsString().toUpperCase(Locale.ROOT);
        if (ItemRegistry.get(outputId) == null) {
            return null;
        }
        int outputCount = obj.has("outputCount") ? obj.get("outputCount").getAsInt() : 1;
        RecipeCategory category = RecipeCategory.fromId(obj.has("category") ? obj.get("category").getAsString() : "CARPENTRY");
        boolean shapeless = obj.has("shapeless") && obj.get("shapeless").getAsBoolean();
        boolean flexibleEnchanted = obj.has("flexibleEnchanted") && obj.get("flexibleEnchanted").getAsBoolean();
        boolean vanillaLike = obj.has("vanillaLike") && obj.get("vanillaLike").getAsBoolean();
        boolean transfersMeta = obj.has("transfersMetadata") && obj.get("transfersMetadata").getAsBoolean();

        JsonArray gridArr = obj.getAsJsonArray("grid");
        if (gridArr == null || gridArr.size() != 9) {
            return null;
        }
        List<RecipeIngredient> grid = new ArrayList<>(9);
        for (int i = 0; i < 9; i++) {
            JsonElement cell = gridArr.get(i);
            if (cell == null || cell.isJsonNull()) {
                grid.add(null);
            } else {
                JsonObject ingObj = cell.getAsJsonObject();
                String ingId = ingObj.get("itemId").getAsString().toUpperCase(Locale.ROOT);
                if (ItemRegistry.get(ingId) == null) {
                    return null;
                }
                int cnt = ingObj.has("count") ? ingObj.get("count").getAsInt() : 1;
                grid.add(new RecipeIngredient(ingId, cnt));
            }
        }

        RecipeRequirement req = RecipeRequirement.NONE;
        if (obj.has("requirement") && obj.get("requirement").isJsonObject()) {
            JsonObject ro = obj.getAsJsonObject("requirement");
            String typeStr = ro.has("type") ? ro.get("type").getAsString() : "NONE";
            String target = ro.has("target") ? ro.get("target").getAsString() : "";
            int lvl = ro.has("level") ? ro.get("level").getAsInt() : 0;
            try {
                req = new RecipeRequirement(RecipeRequirement.Type.valueOf(typeStr.toUpperCase(Locale.ROOT)), target, lvl);
            } catch (IllegalArgumentException ignored) {
                req = RecipeRequirement.NONE;
            }
        }

        return new SkyblockRecipe(id, outputId, outputCount, category, shapeless, flexibleEnchanted,
                grid, req, vanillaLike, transfersMeta);
    }

    public static SkyblockRecipe get(String recipeId) {
        if (recipeId == null || recipeId.isBlank()) {
            return null;
        }
        return BY_ID.get(recipeId.toUpperCase(Locale.ROOT));
    }

    public static List<SkyblockRecipe> getByOutputItem(String outputItemId) {
        if (outputItemId == null || outputItemId.isBlank()) {
            return List.of();
        }
        List<SkyblockRecipe> list = BY_OUTPUT.get(outputItemId.toUpperCase(Locale.ROOT));
        return list == null ? List.of() : Collections.unmodifiableList(list);
    }

    public static SkyblockRecipe getPrimaryByOutputItem(String outputItemId) {
        List<SkyblockRecipe> list = getByOutputItem(outputItemId);
        return list.isEmpty() ? null : list.getFirst();
    }

    public static List<SkyblockRecipe> getByCategory(RecipeCategory category) {
        if (category == null) {
            return List.of();
        }
        List<SkyblockRecipe> list = BY_CATEGORY.get(category);
        return list == null ? List.of() : Collections.unmodifiableList(list);
    }

    public static Collection<SkyblockRecipe> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }

    public static List<SkyblockRecipe> search(String query) {
        if (query == null || query.isBlank()) {
            return List.copyOf(BY_ID.values());
        }
        String needle = query.trim().toLowerCase(Locale.ROOT);
        String needleUnderscore = needle.replace(' ', '_');
        List<SkyblockRecipe> exact = new ArrayList<>();
        List<SkyblockRecipe> starts = new ArrayList<>();
        List<SkyblockRecipe> contains = new ArrayList<>();

        for (SkyblockRecipe recipe : BY_ID.values()) {
            SkyblockItem item = recipe.resolveOutputItem();
            String disp = item != null ? item.getDisplayName().toLowerCase(Locale.ROOT) : "";
            String outId = recipe.outputItemId().toLowerCase(Locale.ROOT);
            String recId = recipe.id().toLowerCase(Locale.ROOT);
            if (disp.equals(needle) || outId.equals(needleUnderscore) || recId.equals(needleUnderscore)) {
                exact.add(recipe);
            } else if (disp.startsWith(needle) || outId.startsWith(needleUnderscore)) {
                starts.add(recipe);
            } else if (disp.contains(needle) || outId.contains(needleUnderscore)) {
                contains.add(recipe);
            }
        }
        exact.addAll(starts);
        exact.addAll(contains);
        return exact;
    }
}
