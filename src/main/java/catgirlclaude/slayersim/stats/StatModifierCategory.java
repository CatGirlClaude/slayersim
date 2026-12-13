package catgirlclaude.slayersim.stats;

import java.util.List;
import java.util.Locale;

/**
 * Hypixel SkyBlock modifier categories shown in the Stats Breakdown drill-down menus.
 */
public enum StatModifierCategory {
    INNATE("Innate", List.of(
            "This is the base value of this stat",
            "which everybody starts with."
    )),
    SKYBLOCK_LEVELS("SkyBlock Levels", List.of(
            "Stats from leveling up your SkyBlock",
            "level."
    )),
    SKILL("Skill", List.of(
            "Level up your skills to gain",
            "permanent stats."
    )),
    SLAYER("Slayer", List.of(
            "Stats from slayer LVLs."
    )),
    ARMOR("Armor", List.of(
            "Stats on your equipped helmet,",
            "chestplate, leggings and boots."
    )),
    EQUIPMENT("Equipment", List.of(
            "Stats on your equipped necklace,",
            "cloak, belt and handwear."
    )),
    HELD_ITEM("Held Item", List.of(
            "Stats on the item you are holding."
    )),
    ACCESSORY_BAG("Accessory Bag", List.of(
            "Stats on the accessories in your",
            "accessory bag."
    )),
    THAUMATURGIST_POWER("Thaumaturgist Power", List.of(
            "Stats from your selected accessory",
            "bag power."
    )),
    TUNING_POINTS("Tuning Points", List.of(
            "Stats from tuning points you've",
            "assigned at the Thaumaturgist."
    )),
    PET_STATS("Pet Stats", List.of(
            "Stats on your equipped pet and",
            "possible other pets."
    )),
    PET_ITEM("Pet Item", List.of(
            "Stats from pet items."
    )),
    POTION_EFFECT("Potion Effect", List.of(
            "Stats from your active potion",
            "effects."
    )),
    ITEM_ABILITY("Item Ability (Passive)", List.of(
            "Stats from passive abilities on",
            "various items."
    )),
    BASIC("Basic", List.of(
            "Stats which are built into each item."
    )),
    REFORGE("Reforge", List.of(
            "Stats from the reforge applied to",
            "the item."
    )),
    ENCHANTMENT("Enchantment", List.of(
            "Stats from enchantments on the",
            "item."
    )),
    UPGRADE("Upgrade", List.of(
            "Stats from upgrades applied to",
            "the item."
    )),
    GEMSTONE("Gemstone", List.of(
            "Stats from filled gemstone slots on",
            "the item."
    )),
    UNCATEGORIZED("Uncategorized", List.of(
            "Permanent stats gained from",
            "sources which are unique like a",
            "snowflake."
    ));

    private final String displayName;
    private final List<String> description;

    StatModifierCategory(String displayName, List<String> description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public List<String> getDescription() {
        return description;
    }

    /**
     * Infers a sensible category from a legacy string-only modifier source name.
     */
    public static StatModifierCategory inferFromSource(String source) {
        if (source == null || source.isBlank()) {
            return UNCATEGORIZED;
        }
        String lower = source.toLowerCase(Locale.ROOT);
        if (lower.equals("base value")) {
            return INNATE;
        }
        if (lower.contains("skyblock level")) {
            return SKYBLOCK_LEVELS;
        }
        if (lower.endsWith(" skill")) {
            return SKILL;
        }
        if (lower.contains("slayer")
                || lower.contains("voidgloom")
                || lower.contains("inferno demonlord")
                || lower.contains("revenant horror")
                || lower.contains("tarantula broodfather")
                || lower.contains("sven packmaster")
                || lower.contains("riftstalker")
                || lower.contains("global combat wisdom")) {
            return SLAYER;
        }
        if (lower.startsWith("armor:")) {
            return ARMOR;
        }
        if (lower.startsWith("equipment:")) {
            return EQUIPMENT;
        }
        if (lower.startsWith("held:")) {
            return HELD_ITEM;
        }
        if (lower.startsWith("reforge:")) {
            return REFORGE;
        }
        if (lower.startsWith("power:") || lower.equals("thaumaturgy")) {
            return THAUMATURGIST_POWER;
        }
        if (lower.endsWith(" tuning")) {
            return TUNING_POINTS;
        }
        if (lower.startsWith("pet:") || lower.startsWith("pet score")) {
            return PET_STATS;
        }
        if (lower.equals("god potion") || lower.endsWith(" effect")) {
            return POTION_EFFECT;
        }
        if (lower.startsWith("buff:")) {
            return lower.contains("soulcry") ? ITEM_ABILITY : POTION_EFFECT;
        }
        return UNCATEGORIZED;
    }
}
