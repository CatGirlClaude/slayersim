package catgirlclaude.slayersim.items;

import net.minecraft.ChatFormatting;

/**
 * Gemstone quality tiers from Rough to Perfect.
 */
public enum GemstoneQuality {
    ROUGH("Rough", ChatFormatting.WHITE),
    FLAWED("Flawed", ChatFormatting.GREEN),
    FINE("Fine", ChatFormatting.BLUE),
    FLAWLESS("Flawless", ChatFormatting.DARK_PURPLE),
    PERFECT("Perfect", ChatFormatting.GOLD);

    private final String displayName;
    private final ChatFormatting color;

    GemstoneQuality(String displayName, ChatFormatting color) {
        this.displayName = displayName;
        this.color = color;
    }

    public String getDisplayName() {
        return displayName;
    }

    public ChatFormatting getColor() {
        return color;
    }

    public static GemstoneQuality fromName(String name) {
        if (name == null) {
            return null;
        }
        for (GemstoneQuality q : values()) {
            if (q.name().equalsIgnoreCase(name) || q.displayName.equalsIgnoreCase(name)) {
                return q;
            }
        }
        return null;
    }
}
