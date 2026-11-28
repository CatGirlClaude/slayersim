package catgirlclaude.slayersim.world;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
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
 * Central registry of SkyBlock islands, warps, and sub-areas.
 *
 * <p>Default coordinates and bounding boxes are placeholders marked {@code placeholder = true}
 * until the Bobby {@code .mca} island maps are finalized.</p>
 */
public final class IslandRegistry {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final Map<String, WarpPoint> WARPS = new LinkedHashMap<>();
    private static final Map<String, String> ALIAS_TO_WARP_ID = new LinkedHashMap<>();
    private static final Map<IslandId, List<SubArea>> SUB_AREAS = new EnumMap<>(IslandId.class);

    static {
        resetDefaults();
    }

    private IslandRegistry() {
    }

    public static synchronized void resetDefaults() {
        WARPS.clear();
        ALIAS_TO_WARP_ID.clear();
        SUB_AREAS.clear();

        // TODO(world-maps): replace placeholder coordinates once Bobby .mca maps are ready.
        registerWarp(new WarpPoint("hub", "Hub", IslandId.HUB, 0.5, 70.0, 0.5, 0.0f, 0.0f,
                List.of("hub", "village"), true));
        registerWarp(new WarpPoint("end", "The End", IslandId.THE_END, 0.5, 70.0, 0.5, 0.0f, 0.0f,
                List.of("end"), true));
        registerWarp(new WarpPoint("drag", "Dragon's Nest", IslandId.THE_END, 64.5, 70.0, 0.5, 0.0f, 0.0f,
                List.of("drag", "nest"), true));
        registerWarp(new WarpPoint("sepulture", "Void Sepulture", IslandId.THE_END, 128.5, 70.0, 0.5, 0.0f, 0.0f,
                List.of("sepulture", "void"), true));
        registerWarp(new WarpPoint("crimson", "Crimson Isle", IslandId.CRIMSON_ISLE, 0.5, 70.0, 0.5, 0.0f, 0.0f,
                List.of("crimson", "isle"), true));
        registerWarp(new WarpPoint("smoldering", "Smoldering Tomb", IslandId.CRIMSON_ISLE, 64.5, 70.0, 0.5, 0.0f, 0.0f,
                List.of("smoldering", "tomb"), true));

        // TODO(world-maps): replace placeholder sub-area bounding boxes once Bobby .mca maps are ready.
        registerSubArea(new SubArea("village", "Village", IslandId.HUB, -64, 0, -64, 64, 255, 64, 10, true));
        registerSubArea(new SubArea("dragons_nest", "Dragon's Nest", IslandId.THE_END, 32, 0, -64, 96, 255, 64, 10, true));
        registerSubArea(new SubArea("void_sepulture", "Void Sepulture", IslandId.THE_END, 97, 0, -64, 180, 255, 64, 10, true));
        registerSubArea(new SubArea("stronghold", "Stronghold", IslandId.CRIMSON_ISLE, -48, 0, -48, 48, 255, 48, 5, true));
        registerSubArea(new SubArea("smoldering_tomb", "Smoldering Tomb", IslandId.CRIMSON_ISLE, 49, 0, -64, 128, 255, 64, 10, true));
        registerSubArea(new SubArea("scarleton", "Scarleton", IslandId.CRIMSON_ISLE, -128, 0, -64, -49, 255, 64, 10, true));
    }

    public static synchronized void registerWarp(WarpPoint warp) {
        String key = warp.id().toLowerCase(Locale.ROOT);
        WARPS.put(key, warp);
        ALIAS_TO_WARP_ID.put(key, key);
        for (String alias : warp.aliases()) {
            ALIAS_TO_WARP_ID.put(alias.toLowerCase(Locale.ROOT), key);
        }
    }

    public static synchronized void registerSubArea(SubArea area) {
        SUB_AREAS.computeIfAbsent(area.island(), k -> new ArrayList<>()).add(area);
    }

    public static synchronized WarpPoint getWarp(String idOrAlias) {
        if (idOrAlias == null) {
            return null;
        }
        String normalized = idOrAlias.toLowerCase(Locale.ROOT);
        String targetId = ALIAS_TO_WARP_ID.get(normalized);
        return targetId == null ? null : WARPS.get(targetId);
    }

    public static synchronized WarpPoint getDefaultWarp(IslandId island) {
        return switch (island) {
            case HUB -> getWarp("hub");
            case THE_END -> getWarp("end");
            case CRIMSON_ISLE -> getWarp("crimson");
        };
    }

    public static synchronized Collection<WarpPoint> getAllWarps() {
        return Collections.unmodifiableCollection(new ArrayList<>(WARPS.values()));
    }

    public static synchronized Collection<String> getAllWarpNamesAndAliases() {
        return Collections.unmodifiableSet(ALIAS_TO_WARP_ID.keySet());
    }

    public static synchronized void updateWarp(WarpPoint updated) {
        registerWarp(updated);
    }

    public static synchronized SubArea findSubArea(IslandId island, double x, double y, double z) {
        if (island == null) {
            return null;
        }
        List<SubArea> areas = SUB_AREAS.get(island);
        if (areas == null || areas.isEmpty()) {
            return null;
        }
        return areas.stream()
                .filter(a -> a.contains(x, y, z))
                .max(Comparator.comparingInt(SubArea::priority))
                .orElse(null);
    }

    public static synchronized String getDisplayLocation(IslandId island, double x, double y, double z) {
        if (island == null) {
            return "Wilderness";
        }
        SubArea sub = findSubArea(island, x, y, z);
        return sub != null ? sub.displayName() : island.getDisplayName();
    }

    public static synchronized void loadOverrides(Path warpsJsonPath) throws IOException {
        if (warpsJsonPath == null || !Files.exists(warpsJsonPath)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(warpsJsonPath)) {
            JsonElement parsed = JsonParser.parseReader(reader);
            if (!parsed.isJsonObject()) {
                return;
            }
            JsonObject root = parsed.getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
                if (!entry.getValue().isJsonObject()) {
                    continue;
                }
                WarpPoint existing = getWarp(entry.getKey());
                if (existing == null) {
                    continue;
                }
                JsonObject obj = entry.getValue().getAsJsonObject();
                IslandId island = obj.has("island")
                        ? IslandId.fromId(obj.get("island").getAsString())
                        : existing.island();
                if (island == null) {
                    island = existing.island();
                }
                double x = obj.has("x") ? obj.get("x").getAsDouble() : existing.x();
                double y = obj.has("y") ? obj.get("y").getAsDouble() : existing.y();
                double z = obj.has("z") ? obj.get("z").getAsDouble() : existing.z();
                float yaw = obj.has("yaw") ? obj.get("yaw").getAsFloat() : existing.yaw();
                float pitch = obj.has("pitch") ? obj.get("pitch").getAsFloat() : existing.pitch();
                boolean placeholder = obj.has("placeholder") && obj.get("placeholder").getAsBoolean();
                updateWarp(existing.withPosition(island, x, y, z, yaw, pitch, placeholder));
            }
        }
    }

    public static synchronized void saveOverrides(Path warpsJsonPath) throws IOException {
        if (warpsJsonPath == null) {
            return;
        }
        Files.createDirectories(warpsJsonPath.getParent());
        JsonObject root = new JsonObject();
        for (WarpPoint warp : WARPS.values()) {
            JsonObject obj = new JsonObject();
            obj.addProperty("island", warp.island().getId());
            obj.addProperty("x", warp.x());
            obj.addProperty("y", warp.y());
            obj.addProperty("z", warp.z());
            obj.addProperty("yaw", warp.yaw());
            obj.addProperty("pitch", warp.pitch());
            obj.addProperty("placeholder", warp.placeholder());
            root.add(warp.id(), obj);
        }
        try (Writer writer = Files.newBufferedWriter(warpsJsonPath)) {
            GSON.toJson(root, writer);
        }
    }
}
