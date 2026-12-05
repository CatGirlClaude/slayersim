package catgirlclaude.slayersim.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Persistent per-player Collection totals and crafting/collection UI toggles.
 */
public final class CollectionStorage {

    public static final Codec<CollectionStorage> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Codec.LONG)
                    .optionalFieldOf("amounts", Map.of())
                    .forGetter(CollectionStorage::getAmountsView),
            Codec.BOOL.optionalFieldOf("show_rankings", false)
                    .forGetter(CollectionStorage::isShowRankings),
            Codec.BOOL.optionalFieldOf("advanced_supercraft", true)
                    .forGetter(CollectionStorage::isAdvancedSupercraft)
    ).apply(instance, CollectionStorage::new));

    private final Map<String, Long> amounts = new LinkedHashMap<>();
    private boolean showRankings;
    private boolean advancedSupercraft;

    public CollectionStorage(Map<String, Long> amounts, boolean showRankings, boolean advancedSupercraft) {
        if (amounts != null) {
            amounts.forEach((k, v) -> {
                if (k != null && !k.isBlank() && v != null && v > 0L) {
                    this.amounts.put(k.toUpperCase(Locale.ROOT), v);
                }
            });
        }
        this.showRankings = showRankings;
        this.advancedSupercraft = advancedSupercraft;
    }

    public static CollectionStorage empty() {
        return new CollectionStorage(Map.of(), false, true);
    }

    public Map<String, Long> getAmountsView() {
        return Collections.unmodifiableMap(amounts);
    }

    public long getAmount(String collectionId) {
        if (collectionId == null || collectionId.isBlank()) {
            return 0L;
        }
        return amounts.getOrDefault(collectionId.toUpperCase(Locale.ROOT), 0L);
    }

    public void setAmount(String collectionId, long amount) {
        if (collectionId == null || collectionId.isBlank()) {
            return;
        }
        String key = collectionId.toUpperCase(Locale.ROOT);
        if (amount <= 0L) {
            amounts.remove(key);
        } else {
            amounts.put(key, amount);
        }
    }

    public void addAmount(String collectionId, long delta) {
        if (collectionId == null || collectionId.isBlank() || delta <= 0L) {
            return;
        }
        setAmount(collectionId, getAmount(collectionId) + delta);
    }

    public void clearAll() {
        amounts.clear();
    }

    public boolean isShowRankings() {
        return showRankings;
    }

    public void setShowRankings(boolean showRankings) {
        this.showRankings = showRankings;
    }

    public boolean isAdvancedSupercraft() {
        return advancedSupercraft;
    }

    public void setAdvancedSupercraft(boolean advancedSupercraft) {
        this.advancedSupercraft = advancedSupercraft;
    }
}
