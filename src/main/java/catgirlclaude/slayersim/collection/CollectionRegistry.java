package catgirlclaude.slayersim.collection;

import catgirlclaude.slayersim.Slayersim;
import catgirlclaude.slayersim.items.CollectionItems;
import catgirlclaude.slayersim.stats.SkillType;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Central registry of all 90 regular SkyBlock Collections and 8 Boss Collections,
 * loaded from {@code data/slayersim/collections.json}.
 */
public final class CollectionRegistry {

    public record ItemCollectionContribution(CollectionDef collection, long weight) {
    }

    private static final String RESOURCE_PATH = "/data/slayersim/collections.json";

    private static final Map<String, CollectionDef> BY_ID = new LinkedHashMap<>();
    private static final Map<CollectionCategory, List<CollectionDef>> BY_CATEGORY = new EnumMap<>(CollectionCategory.class);
    private static final Map<String, ItemCollectionContribution> BY_ITEM_ID = new HashMap<>();

    private CollectionRegistry() {
    }

    public static void loadDefaults() {
        if (!BY_ID.isEmpty()) {
            return;
        }
        for (CollectionCategory cat : CollectionCategory.values()) {
            BY_CATEGORY.put(cat, new ArrayList<>());
        }

        try (InputStream stream = CollectionRegistry.class.getResourceAsStream(RESOURCE_PATH)) {
            if (stream == null) {
                Slayersim.LOGGER.error("Missing bundled resource: {}", RESOURCE_PATH);
                return;
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonArray arr = root.getAsJsonArray("collections");
            if (arr == null) {
                return;
            }
            for (JsonElement el : arr) {
                if (!el.isJsonObject()) {
                    continue;
                }
                CollectionDef def = parseCollection(el.getAsJsonObject());
                if (def == null) {
                    continue;
                }
                String key = def.id().toUpperCase(Locale.ROOT);
                BY_ID.put(key, def);
                BY_CATEGORY.get(def.category()).add(def);
                for (Map.Entry<String, Long> wEntry : def.itemWeights().entrySet()) {
                    String itemKey = wEntry.getKey().toUpperCase(Locale.ROOT);
                    long w = Math.max(1L, wEntry.getValue());
                    BY_ITEM_ID.putIfAbsent(itemKey, new ItemCollectionContribution(def, w));
                }
            }
            Slayersim.LOGGER.info("Loaded {} SkyBlock collections ({} regular, {} boss).",
                    BY_ID.size(), allRegular().size(), allBoss().size());
        } catch (Exception e) {
            Slayersim.LOGGER.error("Failed to load {}", RESOURCE_PATH, e);
        }
    }

    private static CollectionDef parseCollection(JsonObject obj) {
        String id = obj.get("id").getAsString().toUpperCase(Locale.ROOT);
        CollectionCategory category = CollectionCategory.fromId(obj.get("category").getAsString());
        if (category == null) {
            return null;
        }
        String displayName = obj.get("displayName").getAsString();
        Item icon = CollectionItems.resolveVanillaItem(optString(obj, "vanillaIcon", "minecraft:paper"));
        if (icon == Items.AIR) {
            icon = Items.PAPER;
        }
        String skull = optString(obj, "skullTexture", null);
        String modelStr = optString(obj, "itemModel", null);
        Identifier itemModel = (modelStr != null && !modelStr.isBlank()) ? Identifier.tryParse(modelStr) : null;

        Map<String, Long> weights = new LinkedHashMap<>();
        if (obj.has("itemWeights") && obj.get("itemWeights").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : obj.getAsJsonObject("itemWeights").entrySet()) {
                weights.put(e.getKey().toUpperCase(Locale.ROOT), Math.max(1L, e.getValue().getAsLong()));
            }
        }

        List<String> family = new ArrayList<>();
        if (obj.has("upgradeFamilyIds") && obj.get("upgradeFamilyIds").isJsonArray()) {
            for (JsonElement fe : obj.getAsJsonArray("upgradeFamilyIds")) {
                family.add(fe.getAsString().toUpperCase(Locale.ROOT));
            }
        }

        List<CollectionTier> tiers = new ArrayList<>();
        if (obj.has("tiers") && obj.get("tiers").isJsonArray()) {
            for (JsonElement te : obj.getAsJsonArray("tiers")) {
                if (!te.isJsonObject()) {
                    continue;
                }
                JsonObject to = te.getAsJsonObject();
                int tierNum = to.get("tier").getAsInt();
                long req = to.get("amountRequired").getAsLong();
                int sbXp = to.has("skyblockXp") ? to.get("skyblockXp").getAsInt() : 0;
                List<CollectionReward> rewards = new ArrayList<>();
                if (to.has("rewards") && to.get("rewards").isJsonArray()) {
                    for (JsonElement reEl : to.getAsJsonArray("rewards")) {
                        if (!reEl.isJsonObject()) {
                            continue;
                        }
                        JsonObject ro = reEl.getAsJsonObject();
                        String label = ro.get("label").getAsString();
                        CollectionReward.RewardType rType = parseRewardType(optString(ro, "type", "OTHER"));
                        String recipeId = optString(ro, "recipeId", null);
                        String skillStr = optString(ro, "skillType", null);
                        SkillType skill = skillStr != null ? SkillType.fromId(skillStr) : null;
                        double skillXp = ro.has("skillXp") ? ro.get("skillXp").getAsDouble() : 0.0;
                        rewards.add(new CollectionReward(label, rType, recipeId, skill, skillXp));
                    }
                }
                tiers.add(new CollectionTier(tierNum, req, sbXp, rewards));
            }
        }

        return new CollectionDef(id, category, displayName, icon, skull, itemModel, weights, family, tiers);
    }

    private static CollectionReward.RewardType parseRewardType(String raw) {
        try {
            return CollectionReward.RewardType.valueOf(raw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return CollectionReward.RewardType.OTHER;
        }
    }

    private static String optString(JsonObject obj, String key, String def) {
        if (!obj.has(key) || obj.get(key).isJsonNull()) {
            return def;
        }
        return obj.get(key).getAsString();
    }

    public static CollectionDef get(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        return BY_ID.get(id.toUpperCase(Locale.ROOT));
    }

    public static CollectionDef findByDisplayNameOrId(String query) {
        if (query == null || query.isBlank()) {
            return null;
        }
        String trimmed = query.trim();
        CollectionDef direct = BY_ID.get(trimmed.toUpperCase(Locale.ROOT));
        if (direct != null) {
            return direct;
        }
        String normalizedId = trimmed.toUpperCase(Locale.ROOT).replace(' ', '_');
        CollectionDef byNormalized = BY_ID.get(normalizedId);
        if (byNormalized != null) {
            return byNormalized;
        }
        for (CollectionDef def : BY_ID.values()) {
            if (def.displayName().equalsIgnoreCase(trimmed)) {
                return def;
            }
        }
        return null;
    }

    public static List<CollectionDef> getByCategory(CollectionCategory category) {
        if (category == null) {
            return List.of();
        }
        List<CollectionDef> list = BY_CATEGORY.get(category);
        return list == null ? List.of() : Collections.unmodifiableList(list);
    }

    public static Collection<CollectionDef> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }

    public static List<CollectionDef> allRegular() {
        List<CollectionDef> out = new ArrayList<>();
        for (CollectionDef def : BY_ID.values()) {
            if (!def.category().isBoss()) {
                out.add(def);
            }
        }
        return out;
    }

    public static List<CollectionDef> allBoss() {
        return getByCategory(CollectionCategory.BOSS);
    }

    public static ItemCollectionContribution findByItemId(String skyblockItemId) {
        if (skyblockItemId == null || skyblockItemId.isBlank()) {
            return null;
        }
        return BY_ITEM_ID.get(skyblockItemId.toUpperCase(Locale.ROOT));
    }

    public static List<CollectionDef> search(String query) {
        if (query == null || query.isBlank()) {
            return List.copyOf(BY_ID.values());
        }
        String needle = query.trim().toLowerCase(Locale.ROOT);
        List<CollectionDef> exact = new ArrayList<>();
        List<CollectionDef> partial = new ArrayList<>();
        for (CollectionDef def : BY_ID.values()) {
            String name = def.displayName().toLowerCase(Locale.ROOT);
            String id = def.id().toLowerCase(Locale.ROOT);
            if (name.equals(needle) || id.equals(needle)) {
                exact.add(def);
            } else if (name.contains(needle) || id.contains(needle)) {
                partial.add(def);
            }
        }
        exact.addAll(partial);
        return exact;
    }
}
