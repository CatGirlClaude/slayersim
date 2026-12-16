package catgirlclaude.slayersim.data;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Official Hypixel SkyBlock fruit and vegetable profile names.
 */
public final class ProfileFruitNames {

    private static final List<String> ALL_NAMES = List.of(
            "Apple",
            "Banana",
            "Blueberry",
            "Coconut",
            "Cucumber",
            "Grapes",
            "Kiwi",
            "Lemon",
            "Lime",
            "Mango",
            "Orange",
            "Papaya",
            "Peach",
            "Pear",
            "Pineapple",
            "Pomegranate",
            "Raspberry",
            "Strawberry",
            "Tomato",
            "Watermelon",
            "Zucchini"
    );

    private ProfileFruitNames() {
    }

    public static List<String> all() {
        return ALL_NAMES;
    }

    public static String pickUnused(Collection<String> usedNames) {
        return pickUnused(usedNames, ThreadLocalRandom.current());
    }

    public static String pickUnused(Collection<String> usedNames, Random rng) {
        Set<String> usedLower = new HashSet<>();
        if (usedNames != null) {
            for (String name : usedNames) {
                if (name != null && !name.isBlank()) {
                    usedLower.add(name.trim().toLowerCase(Locale.ROOT));
                }
            }
        }

        List<String> candidates = new ArrayList<>(ALL_NAMES.size());
        for (String name : ALL_NAMES) {
            if (!usedLower.contains(name.toLowerCase(Locale.ROOT))) {
                candidates.add(name);
            }
        }

        Random random = rng != null ? rng : ThreadLocalRandom.current();
        if (!candidates.isEmpty()) {
            return candidates.get(random.nextInt(candidates.size()));
        }

        // Defensive fallback if > 21 profiles ever exist in a synthetic test
        int suffix = 2;
        while (true) {
            for (String base : ALL_NAMES) {
                String candidate = base + " " + suffix;
                if (!usedLower.contains(candidate.toLowerCase(Locale.ROOT))) {
                    return candidate;
                }
            }
            suffix++;
        }
    }
}
