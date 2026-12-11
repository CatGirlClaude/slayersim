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
 * Central registry of SkyBlock islands, warps, and sub-areas calibrated to the
 * 4 Stillmap island worlds (Hub, Private Island, The End, Crimson Isle).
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

        // Verified against Stillmap chunk bounds for Hub, Private Island, The End, and Crimson Isle
        registerWarp(new WarpPoint("hub", "Hub", IslandId.HUB, 0.0, 77.0, -2.0, -180.0f, 0.0f,
                List.of("hub", "village"), false));
        registerWarp(new WarpPoint("is", "Private Island", IslandId.PRIVATE_ISLAND, 0.5, 13.5, -3.5, -35.0f, 0.0f,
                List.of("is", "island", "home"), false));
        registerWarp(new WarpPoint("end", "The End", IslandId.THE_END, -502.5, 101.0, -275.5, 90.0f, 0.0f,
                List.of("end"), false));
        registerWarp(new WarpPoint("drag", "Dragon's Nest", IslandId.THE_END, -671.5, 9.0, -275.5, 90.0f, 0.0f,
                List.of("drag", "nest"), false));
        registerWarp(new WarpPoint("sepulture", "Void Sepulture", IslandId.THE_END, -571.5, 7.0, -317.5, 180.0f, 0.0f,
                List.of("sepulture", "void"), false));
        registerWarp(new WarpPoint("crimson", "Crimson Isle", IslandId.CRIMSON_ISLE, -360.5, 80.0, -430.5, 180.0f, 0.0f,
                List.of("crimson", "isle"), false));
        registerWarp(new WarpPoint("smoldering", "Smoldering Tomb", IslandId.CRIMSON_ISLE, -355.5, 59.0, -1013.5, 180.0f, 0.0f,
                List.of("smoldering", "tomb"), false));
        registerWarp(new WarpPoint("scarleton", "Scarleton", IslandId.CRIMSON_ISLE, -64.5, 106.0, -777.5, 180.0f, 0.0f,
                List.of("scarleton"), false));

        // Sub-area bounding boxes matching the 4 island maps
        registerSubArea(new SubArea("village", "Village", IslandId.HUB, -110, 0, -130, 80, 255, 40, 10, false));
        registerSubArea(new SubArea("coal_mine", "Coal Mine", IslandId.HUB, -68, 50, -205, 32, 86, -131, 15, false));
        registerSubArea(new SubArea("your_island", "Your Island", IslandId.PRIVATE_ISLAND, -96, 0, -96, 95, 255, 95, 10, false));
        registerSubArea(new SubArea("dragons_nest", "Dragon's Nest", IslandId.THE_END, -760, 0, -350, -610, 60, -200, 10, false));
        registerSubArea(new SubArea("void_sepulture", "Void Sepulture", IslandId.THE_END, -625, 0, -375, -530, 58, -292, 15, false));
        registerSubArea(new SubArea("bruiser_hideout_main", "Zealot Bruiser Hideout", IslandId.THE_END, -605, 35, -291, -502, 60, -190, 12, false));
        registerSubArea(new SubArea("bruiser_hideout_north", "Zealot Bruiser Hideout", IslandId.THE_END, -534, 35, -326, -502, 44, -290, 16, false));
        registerSubArea(new SubArea("bruiser_hideout_upper", "Zealot Bruiser Hideout", IslandId.THE_END, -605, 60, -226, -552, 84, -184, 12, false));
        registerSubArea(new SubArea("stronghold", "Stronghold", IslandId.CRIMSON_ISLE, -460, 60, -680, -260, 160, -470, 5, false));
        registerSubArea(new SubArea("smoldering_tomb", "Smoldering Tomb", IslandId.CRIMSON_ISLE, -460, 30, -1120, -260, 120, -910, 10, false));
        registerSubArea(new SubArea("scarleton", "Scarleton", IslandId.CRIMSON_ISLE, -170, 50, -920, 40, 180, -650, 10, false));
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
            case PRIVATE_ISLAND -> getWarp("is");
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
