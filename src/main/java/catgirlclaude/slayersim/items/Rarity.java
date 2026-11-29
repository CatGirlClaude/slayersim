package catgirlclaude.slayersim.items;

import net.minecraft.ChatFormatting;
import net.minecraft.resources.Identifier;

/**
 * Hypixel SkyBlock item rarities in ascending order, supporting Recombobulator 3000 upgrades.
 */
public enum Rarity {
    COMMON("COMMON", ChatFormatting.WHITE, "common"),
    UNCOMMON("UNCOMMON", ChatFormatting.GREEN, "uncommon"),
    RARE("RARE", ChatFormatting.BLUE, "rare"),
    EPIC("EPIC", ChatFormatting.DARK_PURPLE, "epic"),
    LEGENDARY("LEGENDARY", ChatFormatting.GOLD, "legendary"),
    MYTHIC("MYTHIC", ChatFormatting.LIGHT_PURPLE, "mythic"),
    DIVINE("DIVINE", ChatFormatting.AQUA, "supreme"),
    SPECIAL("SPECIAL", ChatFormatting.RED, "special"),
    VERY_SPECIAL("VERY SPECIAL", ChatFormatting.RED, "very_special");

    private final String displayName;
    private final ChatFormatting color;
    private final String tooltipStylePath;

    Rarity(String displayName, ChatFormatting color, String tooltipStylePath) {
        this.displayName = displayName;
        this.color = color;
        this.tooltipStylePath = tooltipStylePath;
    }

    public String getDisplayName() {
        return displayName;
    }

    public ChatFormatting getColor() {
        return color;
    }

    public Identifier getTooltipStyleId() {
        return Identifier.fromNamespaceAndPath("hypixel_skyblock", tooltipStylePath);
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
            case MYTHIC, DIVINE -> DIVINE;
            case SPECIAL, VERY_SPECIAL -> VERY_SPECIAL;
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
