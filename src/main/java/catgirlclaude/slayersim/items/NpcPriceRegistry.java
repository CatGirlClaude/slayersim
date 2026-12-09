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
        if (skyblockId == null || skyblockId.isBlank()) {
            return 0.0;
        }
        String upper = skyblockId.toUpperCase(Locale.ROOT);
        Double direct = PRICES.get(upper);
        if (direct != null) {
            return direct;
        }
        if (upper.indexOf('-') >= 0) {
            Double colon = PRICES.get(upper.replace('-', ':'));
            if (colon != null) {
                return colon;
            }
        } else if (upper.indexOf(':') >= 0) {
            Double dash = PRICES.get(upper.replace(':', '-'));
            if (dash != null) {
                return dash;
            }
        }
        return 0.0;
    }

    public static void clear() {
        PRICES.clear();
    }
}
