package catgirlclaude.slayersim.data;

import catgirlclaude.slayersim.items.ArrowType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.DoubleSupplier;

/**
 * Persistent SkyBlock Quiver storage holding up to {@link #MAX_CAPACITY} arrows
 * across {@link ArrowType} variants and tracking the player's selected active arrow.
 */
public final class QuiverStorage {

    public static final int MAX_CAPACITY = 2_880;

    public static final Codec<QuiverStorage> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("counts", Map.of()).forGetter(QuiverStorage::serializeCounts),
            Codec.STRING.optionalFieldOf("selected_arrow", ArrowType.FLINT.getId()).forGetter(q -> q.getSelectedArrow().getId())
    ).apply(instance, QuiverStorage::fromCodec));

    private final EnumMap<ArrowType, Integer> counts = new EnumMap<>(ArrowType.class);
    private ArrowType selectedArrow;

    private QuiverStorage(Map<ArrowType, Integer> initialCounts, ArrowType selectedArrow) {
        if (initialCounts != null) {
            initialCounts.forEach((type, count) -> {
                if (type != null && count != null && count > 0) {
                    counts.put(type, count);
                }
            });
        }
        this.selectedArrow = selectedArrow != null ? selectedArrow : ArrowType.FLINT;
    }

    public static QuiverStorage empty() {
        return new QuiverStorage(Map.of(), ArrowType.FLINT);
    }

    private static QuiverStorage fromCodec(Map<String, Integer> rawCounts, String selectedId) {
        EnumMap<ArrowType, Integer> parsed = new EnumMap<>(ArrowType.class);
        if (rawCounts != null) {
            rawCounts.forEach((id, count) -> {
                ArrowType type = ArrowType.fromId(id);
                if (type != null && count != null && count > 0) {
                    parsed.put(type, count);
                }
            });
        }
        ArrowType selected = ArrowType.fromId(selectedId);
        return new QuiverStorage(parsed, selected != null ? selected : ArrowType.FLINT);
    }

    private Map<String, Integer> serializeCounts() {
        Map<String, Integer> out = new LinkedHashMap<>();
        counts.forEach((type, count) -> {
            if (count != null && count > 0) {
                out.put(type.getId(), count);
            }
        });
        return out;
    }

    public int getCount(ArrowType type) {
        return type == null ? 0 : counts.getOrDefault(type, 0);
    }

    public int getTotalArrows() {
        int total = 0;
        for (int c : counts.values()) {
            total += c;
        }
        return total;
    }

    public int getRemainingCapacity() {
        return Math.max(0, MAX_CAPACITY - getTotalArrows());
    }

    public int addArrows(ArrowType type, int amount) {
        if (type == null || amount <= 0) {
            return 0;
        }
        int room = getRemainingCapacity();
        int added = Math.min(room, amount);
        if (added <= 0) {
            return 0;
        }
        counts.put(type, getCount(type) + added);
        return added;
    }

    public int removeArrows(ArrowType type, int amount) {
        if (type == null || amount <= 0) {
            return 0;
        }
        int existing = getCount(type);
        int removed = Math.min(existing, amount);
        if (removed <= 0) {
            return 0;
        }
        int remaining = existing - removed;
        if (remaining <= 0) {
            counts.remove(type);
        } else {
            counts.put(type, remaining);
        }
        return removed;
    }

    public void clearArrow(ArrowType type) {
        if (type != null) {
            counts.remove(type);
        }
    }

    public void clearAll() {
        counts.clear();
    }

    public ArrowType getSelectedArrow() {
        return selectedArrow;
    }

    public void setSelectedArrow(ArrowType selectedArrow) {
        if (selectedArrow != null) {
            this.selectedArrow = selectedArrow;
        }
    }

    public ArrowType resolveActiveArrow() {
        if (getCount(selectedArrow) > 0) {
            return selectedArrow;
        }
        for (ArrowType type : ArrowType.values()) {
            if (getCount(type) > 0) {
                return type;
            }
        }
        return null;
    }

    public ArrowType consumeOneArrow(double infiniteQuiverSaveChance01, DoubleSupplier rng01) {
        ArrowType active = resolveActiveArrow();
        if (active == null) {
            return null;
        }
        double saveChance = Math.clamp(infiniteQuiverSaveChance01, 0.0, 1.0);
        if (saveChance <= 0.0 || rng01.getAsDouble() >= saveChance) {
            removeArrows(active, 1);
        }
        return active;
    }
}
