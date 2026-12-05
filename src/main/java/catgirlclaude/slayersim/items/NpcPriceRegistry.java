package catgirlclaude.slayersim.items;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry of base SkyBlock NPC sell prices (used for Carpentry XP and Quick Craft sorting).
 */
public final class NpcPriceRegistry {

    private static final Map<String, Double> PRICES = new ConcurrentHashMap<>();

    private NpcPriceRegistry() {
    }

    public static void put(String skyblockId, double npcSellPrice) {
        if (skyblockId != null && !skyblockId.isBlank() && npcSellPrice > 0.0) {
            PRICES.put(skyblockId.toUpperCase(Locale.ROOT), npcSellPrice);
        }
    }

    public static double getPrice(String skyblockId) {
        if (skyblockId == null) {
            return 0.0;
        }
        return PRICES.getOrDefault(skyblockId.toUpperCase(Locale.ROOT), 0.0);
    }

    public static void clear() {
        PRICES.clear();
    }
}
