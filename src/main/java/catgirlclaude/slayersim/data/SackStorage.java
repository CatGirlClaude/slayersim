package catgirlclaude.slayersim.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Persistent per-profile Sack storage mapping SkyBlock item IDs to stored counts.
 *
 * <p>Queried and mutated alongside player inventory through
 * {@link catgirlclaude.slayersim.items.PlayerMaterials} so Kat, Crafting, NPCs,
 * and future systems share one unified material pool.</p>
 */
public final class SackStorage {

    public static final Codec<SackStorage> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Codec.LONG)
                    .optionalFieldOf("items", Map.of())
                    .forGetter(SackStorage::getRawCounts)
    ).apply(instance, SackStorage::new));

    private final Map<String, Long> items = new LinkedHashMap<>();

    public SackStorage(Map<String, Long> initial) {
        if (initial != null) {
            initial.forEach((id, count) -> {
                String norm = normalizeId(id);
                if (norm != null && count != null && count > 0L) {
                    items.merge(norm, count, Long::sum);
                }
            });
        }
    }

    public static SackStorage empty() {
        return new SackStorage(Map.of());
    }

    public static String normalizeId(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return null;
        }
        return itemId.trim().toUpperCase(Locale.ROOT);
    }

    public long getCount(String itemId) {
        String norm = normalizeId(itemId);
        return norm == null ? 0L : items.getOrDefault(norm, 0L);
    }

    public void setCount(String itemId, long count) {
        String norm = normalizeId(itemId);
        if (norm == null) {
            return;
        }
        if (count <= 0L) {
            items.remove(norm);
        } else {
            items.put(norm, count);
        }
    }

    public long add(String itemId, long amount) {
        String norm = normalizeId(itemId);
        if (norm == null || amount <= 0L) {
            return getCount(itemId);
        }
        long current = items.getOrDefault(norm, 0L);
        long next;
        try {
            next = Math.addExact(current, amount);
        } catch (ArithmeticException overflow) {
            next = Long.MAX_VALUE;
        }
        items.put(norm, next);
        return next;
    }

    public long getCapacity(String itemId) {
        return SackItemRegistry.getDefaultCapacity(itemId);
    }

    public long getRemainingSpace(String itemId) {
        long cap = getCapacity(itemId);
        if (cap <= 0L) {
            return 0L;
        }
        return Math.max(0L, cap - getCount(itemId));
    }

    /**
     * Inserts up to the default sack capacity for {@code itemId} and returns the exact amount inserted.
     */
    public long insertUpToCapacity(String itemId, long amount) {
        return insertUpToCapacity(itemId, amount, getCapacity(itemId));
    }

    /**
     * Inserts up to {@code capacity} for {@code itemId} and returns the exact amount inserted.
     * Existing counts already at or above {@code capacity} are left untouched.
     */
    public long insertUpToCapacity(String itemId, long amount, long capacity) {
        String norm = normalizeId(itemId);
        if (norm == null || amount <= 0L || capacity <= 0L) {
            return 0L;
        }
        long current = items.getOrDefault(norm, 0L);
        long space = Math.max(0L, capacity - current);
        long inserted = Math.min(amount, space);
        if (inserted <= 0L) {
            return 0L;
        }
        long next;
        try {
            next = Math.addExact(current, inserted);
        } catch (ArithmeticException overflow) {
            next = Long.MAX_VALUE;
        }
        items.put(norm, next);
        return inserted;
    }

    /**
     * Removes up to {@code amount} of {@code itemId} from sacks and returns the actual amount removed.
     */
    public long remove(String itemId, long amount) {
        String norm = normalizeId(itemId);
        if (norm == null || amount <= 0L) {
            return 0L;
        }
        long current = items.getOrDefault(norm, 0L);
        if (current <= 0L) {
            return 0L;
        }
        long removed = Math.min(current, amount);
        long remaining = current - removed;
        if (remaining <= 0L) {
            items.remove(norm);
        } else {
            items.put(norm, remaining);
        }
        return removed;
    }

    public void clear() {
        items.clear();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public Map<String, Long> getAllCounts() {
        return Collections.unmodifiableMap(items);
    }

    private Map<String, Long> getRawCounts() {
        return items;
    }
}
