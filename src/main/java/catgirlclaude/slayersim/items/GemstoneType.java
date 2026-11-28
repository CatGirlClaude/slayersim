package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.stats.Stat;
import net.minecraft.ChatFormatting;

/**
 * Combat and defensive Gemstone types supported in SlayerSim.
 */
public enum GemstoneType {
    JASPER("Jasper", Stat.STRENGTH, ChatFormatting.LIGHT_PURPLE),
    RUBY("Ruby", Stat.HEALTH, ChatFormatting.RED),
    SAPPHIRE("Sapphire", Stat.INTELLIGENCE, ChatFormatting.AQUA),
    ONYX("Onyx", Stat.CRIT_DAMAGE, ChatFormatting.DARK_GRAY),
    OPAL("Opal", Stat.TRUE_DEFENSE, ChatFormatting.WHITE),
    AMETHYST("Amethyst", Stat.DEFENSE, ChatFormatting.DARK_PURPLE);

    private final String displayName;
    private final Stat stat;
    private final ChatFormatting color;

    GemstoneType(String displayName, Stat stat, ChatFormatting color) {
        this.displayName = displayName;
        this.stat = stat;
        this.color = color;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Stat getStat() {
        return stat;
    }

    public ChatFormatting getColor() {
        return color;
    }

    public static GemstoneType fromName(String name) {
        if (name == null) {
            return null;
        }
        for (GemstoneType type : values()) {
            if (type.name().equalsIgnoreCase(name) || type.displayName.equalsIgnoreCase(name)) {
                return type;
            }
        }
        return null;
    }
}
