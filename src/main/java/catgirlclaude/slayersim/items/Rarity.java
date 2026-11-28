package catgirlclaude.slayersim.items;

import net.minecraft.ChatFormatting;

/**
 * Hypixel SkyBlock item rarities in ascending order, supporting Recombobulator 3000 upgrades.
 */
public enum Rarity {
    COMMON("COMMON", ChatFormatting.WHITE),
    UNCOMMON("UNCOMMON", ChatFormatting.GREEN),
    RARE("RARE", ChatFormatting.BLUE),
    EPIC("EPIC", ChatFormatting.DARK_PURPLE),
    LEGENDARY("LEGENDARY", ChatFormatting.GOLD),
    MYTHIC("MYTHIC", ChatFormatting.LIGHT_PURPLE),
    DIVINE("DIVINE", ChatFormatting.AQUA),
    SPECIAL("SPECIAL", ChatFormatting.RED),
    VERY_SPECIAL("VERY SPECIAL", ChatFormatting.RED);

    private final String displayName;
    private final ChatFormatting color;

    Rarity(String displayName, ChatFormatting color) {
        this.displayName = displayName;
        this.color = color;
    }

    public String getDisplayName() {
        return displayName;
    }

    public ChatFormatting getColor() {
        return color;
    }

    /**
     * Returns the next rarity tier when upgraded via Recombobulator 3000.
     */
    public Rarity next() {
        return switch (this) {
            case COMMON -> UNCOMMON;
            case UNCOMMON -> RARE;
            case RARE -> EPIC;
            case EPIC -> LEGENDARY;
            case LEGENDARY -> MYTHIC;
            case MYTHIC -> DIVINE;
            case DIVINE -> DIVINE;
            case SPECIAL -> VERY_SPECIAL;
            case VERY_SPECIAL -> VERY_SPECIAL;
        };
    }

    public static Rarity fromName(String name) {
        if (name == null) {
            return null;
        }
        for (Rarity rarity : values()) {
            if (rarity.name().equalsIgnoreCase(name) || rarity.displayName.equalsIgnoreCase(name)) {
                return rarity;
            }
        }
        return null;
    }
}
