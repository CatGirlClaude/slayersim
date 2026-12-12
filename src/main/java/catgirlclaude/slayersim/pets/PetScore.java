package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.items.Rarity;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Computes Hypixel SkyBlock Pet Score and Magic Find milestone rewards.
 */
public final class PetScore {

    public static final int[] THRESHOLDS = {10, 25, 50, 75, 100, 130, 175, 225, 275, 325, 375, 450, 500};

    private PetScore() {
    }

    public static int rarityPoints(Rarity rarity) {
        if (rarity == null) {
            return 0;
        }
        return switch (rarity) {
            case COMMON -> 1;
            case UNCOMMON -> 2;
            case RARE -> 3;
            case EPIC -> 4;
            case LEGENDARY -> 5;
            case MYTHIC, DIVINE -> 6;
            case SPECIAL, VERY_SPECIAL -> 0;
        };
    }

    /**
     * Pet Score = sum over unique non-SPECIAL pet types of highest base rarity points (1..6),
     * plus +1 bonus per unique non-SPECIAL pet type owned at max level.
     * Note: Tier Boost does not increase Pet Score.
     */
    public static int compute(PetStorage storage) {
        if (storage == null) {
            return 0;
        }
        Map<String, Integer> highestPointsByType = new HashMap<>();
        Set<String> maxedTypes = new HashSet<>();

        for (PetStorage.PetRecord record : storage.getOwnedPets()) {
            PetType type = PetRegistry.get(record.petTypeId());
            if (type == null) {
                continue;
            }
            Rarity rarity = Rarity.fromName(record.rarity());
            int points = rarityPoints(rarity);
            if (points <= 0) {
                continue;
            }
            highestPointsByType.merge(type.id(), points, Math::max);
            int level = PetLeveling.getLevelForXp(type, rarity, record.xp());
            if (level >= type.maxLevel()) {
                maxedTypes.add(type.id());
            }
        }

        int total = 0;
        for (int pts : highestPointsByType.values()) {
            total += pts;
        }
        total += maxedTypes.size();
        return total;
    }

    public static int computeMagicFind(int petScore) {
        int mf = 0;
        for (int threshold : THRESHOLDS) {
            if (petScore >= threshold) {
                mf++;
            } else {
                break;
            }
        }
        return mf;
    }

    public static int activeMilestoneIndex(int petScore) {
        int idx = -1;
        for (int i = 0; i < THRESHOLDS.length; i++) {
            if (petScore >= THRESHOLDS[i]) {
                idx = i;
            }
        }
        return idx;
    }
}
