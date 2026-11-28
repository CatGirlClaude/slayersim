package catgirlclaude.slayersim.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Persistent storage for up to {@value #MAX_LOADOUTS} named {@link LoadoutPreset}s per player.
 */
public final class LoadoutStorage {

    public static final int MAX_LOADOUTS = 18;

    public static final Codec<LoadoutStorage> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            LoadoutPreset.CODEC.listOf().optionalFieldOf("presets", List.of()).forGetter(LoadoutStorage::encodePresets)
    ).apply(instance, LoadoutStorage::new));

    private final Map<String, LoadoutPreset> presets = new LinkedHashMap<>();

    public LoadoutStorage(List<LoadoutPreset> loaded) {
        if (loaded != null) {
            for (LoadoutPreset preset : loaded) {
                if (presets.size() >= MAX_LOADOUTS) {
                    break;
                }
                presets.put(normalizeKey(preset.name()), preset);
            }
        }
    }

    public static LoadoutStorage empty() {
        return new LoadoutStorage(List.of());
    }

    private List<LoadoutPreset> encodePresets() {
        return new ArrayList<>(presets.values());
    }

    public boolean save(LoadoutPreset preset) {
        if (preset == null || preset.name() == null || preset.name().isBlank()) {
            return false;
        }
        String key = normalizeKey(preset.name());
        if (!presets.containsKey(key) && presets.size() >= MAX_LOADOUTS) {
            return false;
        }
        presets.put(key, preset);
        return true;
    }

    public LoadoutPreset get(String name) {
        if (name == null) {
            return null;
        }
        return presets.get(normalizeKey(name));
    }

    public boolean delete(String name) {
        if (name == null) {
            return false;
        }
        return presets.remove(normalizeKey(name)) != null;
    }

    public Collection<LoadoutPreset> all() {
        return Collections.unmodifiableCollection(presets.values());
    }

    public List<String> names() {
        return presets.values().stream().map(LoadoutPreset::name).toList();
    }

    public int size() {
        return presets.size();
    }

    private static String normalizeKey(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }
}
