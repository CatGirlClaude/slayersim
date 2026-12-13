package catgirlclaude.slayersim.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Persistent per-profile Item &amp; Material Stash storage.
 *
 * <p>Stackable plain SkyBlock materials are aggregated in {@code materialStash} (ID -> count),
 * while customized or non-stackable {@link ItemStack}s are preserved verbatim in {@code itemStash}.</p>
 */
public final class StashStorage {

    public static final Codec<StashStorage> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Codec.LONG)
                    .optionalFieldOf("materials", Map.of())
                    .forGetter(StashStorage::getRawMaterials),
            ItemStack.CODEC.listOf()
                    .optionalFieldOf("items", List.of())
                    .forGetter(StashStorage::getRawItems)
    ).apply(instance, StashStorage::new));

    private final Map<String, Long> materialStash = new LinkedHashMap<>();
    private final List<ItemStack> itemStash = new ArrayList<>();

    public StashStorage(Map<String, Long> materials, List<ItemStack> items) {
        if (materials != null) {
            materials.forEach((id, count) -> {
                String norm = normalizeId(id);
                if (norm != null && count != null && count > 0L) {
                    materialStash.merge(norm, count, StashStorage::saturatedSum);
                }
            });
        }
        if (items != null) {
            for (ItemStack stack : items) {
                if (stack != null && !stack.isEmpty()) {
                    itemStash.add(stack.copy());
                }
            }
        }
    }

    public static StashStorage empty() {
        return new StashStorage(Map.of(), List.of());
    }

    public static String normalizeId(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return null;
        }
        return itemId.trim().toUpperCase(Locale.ROOT);
    }

    private static long saturatedSum(long a, long b) {
        try {
            return Math.addExact(a, b);
        } catch (ArithmeticException overflow) {
            return Long.MAX_VALUE;
        }
    }

    public long addMaterial(String itemId, long amount) {
        String norm = normalizeId(itemId);
        if (norm == null || amount <= 0L) {
            return getMaterialCount(itemId);
        }
        long next = saturatedSum(materialStash.getOrDefault(norm, 0L), amount);
        materialStash.put(norm, next);
        return next;
    }

    public long getMaterialCount(String itemId) {
        String norm = normalizeId(itemId);
        return norm == null ? 0L : materialStash.getOrDefault(norm, 0L);
    }

    /**
     * Removes up to {@code maxAmount} of {@code itemId} from the material stash and returns
     * the actual quantity removed.
     */
    public long takeMaterial(String itemId, long maxAmount) {
        String norm = normalizeId(itemId);
        if (norm == null || maxAmount <= 0L) {
            return 0L;
        }
        long current = materialStash.getOrDefault(norm, 0L);
        if (current <= 0L) {
            return 0L;
        }
        long removed = Math.min(current, maxAmount);
        long remaining = current - removed;
        if (remaining <= 0L) {
            materialStash.remove(norm);
        } else {
            materialStash.put(norm, remaining);
        }
        return removed;
    }

    public Map<String, Long> getMaterialCounts() {
        return Collections.unmodifiableMap(materialStash);
    }

    public void addItem(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            itemStash.add(stack.copy());
        }
    }

    public ItemStack getItem(int index) {
        if (index < 0 || index >= itemStash.size()) {
            return ItemStack.EMPTY;
        }
        return itemStash.get(index);
    }

    public ItemStack removeItem(int index) {
        if (index < 0 || index >= itemStash.size()) {
            return ItemStack.EMPTY;
        }
        return itemStash.remove(index);
    }

    public void replaceItem(int index, ItemStack remaining) {
        if (index < 0 || index >= itemStash.size()) {
            return;
        }
        if (remaining == null || remaining.isEmpty()) {
            itemStash.remove(index);
        } else {
            itemStash.set(index, remaining.copy());
        }
    }

    public List<ItemStack> getItems() {
        return Collections.unmodifiableList(itemStash);
    }

    public long totalMaterialCount() {
        long total = 0L;
        for (long count : materialStash.values()) {
            total = saturatedSum(total, Math.max(0L, count));
        }
        return total;
    }

    public int totalItemCount() {
        int total = 0;
        for (ItemStack stack : itemStash) {
            total += stack.getCount();
        }
        return total;
    }

    public long totalCount() {
        return saturatedSum(totalMaterialCount(), totalItemCount());
    }

    public int materialTypeCount() {
        return materialStash.size();
    }

    public int itemEntryCount() {
        return itemStash.size();
    }

    public boolean isEmpty() {
        return materialStash.isEmpty() && itemStash.isEmpty();
    }

    public void clearMaterials() {
        materialStash.clear();
    }

    public void clearItems() {
        itemStash.clear();
    }

    public long clear() {
        long cleared = totalCount();
        materialStash.clear();
        itemStash.clear();
        return cleared;
    }

    private Map<String, Long> getRawMaterials() {
        return materialStash;
    }

    private List<ItemStack> getRawItems() {
        return itemStash;
    }
}
