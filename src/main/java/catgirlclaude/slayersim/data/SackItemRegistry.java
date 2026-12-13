package catgirlclaude.slayersim.data;

import catgirlclaude.slayersim.Slayersim;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemRegistry;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Registry of Hypixel SkyBlock Sack-eligible item IDs and default per-item capacities,
 * loaded from {@code data/slayersim/sacks.json}.
 */
public final class SackItemRegistry {

    public static final long DEFAULT_ITEM_CAPACITY = 20_160L;

    private static final String RESOURCE_PATH = "/data/slayersim/sacks.json";

    private static volatile LoadedData loadedData;

    private record LoadedData(Set<String> itemIds, Map<String, List<String>> itemToSacks) {
    }

    private SackItemRegistry() {
    }

    private static LoadedData ensureLoaded() {
        LoadedData existing = loadedData;
        if (existing != null) {
            return existing;
        }
        synchronized (SackItemRegistry.class) {
            if (loadedData != null) {
                return loadedData;
            }
            Set<String> ids = new LinkedHashSet<>();
            Map<String, List<String>> sackNamesByItem = new LinkedHashMap<>();
            try (InputStream stream = SackItemRegistry.class.getResourceAsStream(RESOURCE_PATH)) {
                if (stream == null) {
                    Slayersim.LOGGER.error("Missing bundled resource: {}", RESOURCE_PATH);
                } else {
                    JsonObject root = JsonParser.parseReader(
                            new InputStreamReader(stream, StandardCharsets.UTF_8)
                    ).getAsJsonObject();
                    if (root.has("sacks") && root.get("sacks").isJsonObject()) {
                        JsonObject sacksObj = root.getAsJsonObject("sacks");
                        for (Map.Entry<String, JsonElement> entry : sacksObj.entrySet()) {
                            if (!entry.getValue().isJsonObject()) {
                                continue;
                            }
                            String sackName = entry.getKey();
                            JsonObject sackObj = entry.getValue().getAsJsonObject();
                            if (!sackObj.has("contents") || !sackObj.get("contents").isJsonArray()) {
                                continue;
                            }
                            JsonArray contents = sackObj.getAsJsonArray("contents");
                            for (JsonElement elem : contents) {
                                if (!elem.isJsonPrimitive()) {
                                    continue;
                                }
                                String norm = SackStorage.normalizeId(elem.getAsString());
                                if (norm != null) {
                                    ids.add(norm);
                                    sackNamesByItem.computeIfAbsent(norm, k -> new ArrayList<>()).add(sackName);
                                }
                            }
                        }
                    }
                }
            } catch (Exception e) {
                Slayersim.LOGGER.error("Failed to load {}", RESOURCE_PATH, e);
            }

            Map<String, List<String>> frozenMap = new LinkedHashMap<>(sackNamesByItem.size());
            sackNamesByItem.forEach((id, names) -> frozenMap.put(id, List.copyOf(names)));
            LoadedData data = new LoadedData(Collections.unmodifiableSet(ids), Collections.unmodifiableMap(frozenMap));
            loadedData = data;
            return data;
        }
    }

    public static boolean isSackEligibleId(String itemId) {
        String norm = SackStorage.normalizeId(itemId);
        if (norm == null) {
            return false;
        }
        Set<String> allIds = ensureLoaded().itemIds();
        if (allIds.contains(norm)) {
            return true;
        }
        if (norm.indexOf(':') >= 0) {
            return allIds.contains(norm.replace(':', '-'));
        }
        return false;
    }

    public static boolean isSackEligibleStack(ItemStack stack) {
        if (!StashManager.isMaterialStashEligible(stack)) {
            return false;
        }
        if (ItemData.readFrom(stack) == null
                && (stack.has(DataComponents.CUSTOM_NAME) || stack.isEnchanted())) {
            return false;
        }
        return isSackEligibleId(ItemRegistry.resolveItemId(stack));
    }

    public static long getDefaultCapacity(String itemId) {
        return isSackEligibleId(itemId) ? DEFAULT_ITEM_CAPACITY : 0L;
    }

    public static Set<String> getAllSackItemIds() {
        return ensureLoaded().itemIds();
    }

    public static List<String> getSackNamesForItem(String itemId) {
        String norm = SackStorage.normalizeId(itemId);
        if (norm == null) {
            return List.of();
        }
        Map<String, List<String>> map = ensureLoaded().itemToSacks();
        List<String> names = map.get(norm);
        if (names != null) {
            return names;
        }
        if (norm.indexOf(':') >= 0) {
            return map.getOrDefault(norm.replace(':', '-'), List.of());
        }
        return List.of();
    }
}
