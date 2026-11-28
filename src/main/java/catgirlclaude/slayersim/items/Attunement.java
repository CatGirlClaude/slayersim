package catgirlclaude.slayersim.items;

import net.minecraft.ChatFormatting;

/**
 * Blaze Slayer Hellion Shield & Slayer Dagger attunements.
 */
public enum Attunement {
    ASHEN("ashen", "Ashen", ChatFormatting.DARK_GRAY),
    AURIC("auric", "Auric", ChatFormatting.YELLOW),
    SPIRIT("spirit", "Spirit", ChatFormatting.WHITE),
    CRYSTAL("crystal", "Crystal", ChatFormatting.AQUA);

    private final String id;
    private final String displayName;
    private final ChatFormatting color;

    Attunement(String id, String displayName, ChatFormatting color) {
        this.id = id;
        this.displayName = displayName;
        this.color = color;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public ChatFormatting getColor() {
        return color;
    }

    /**
     * Cycles between the two attunements belonging to the same dagger family:
     * Pyrochaos line (Ashen <-> Auric) and Deathripper line (Spirit <-> Crystal).
     */
    public Attunement oppositePair() {
        return switch (this) {
            case ASHEN -> AURIC;
            case AURIC -> ASHEN;
            case SPIRIT -> CRYSTAL;
            case CRYSTAL -> SPIRIT;
        };
    }

    /**
     * Standard Hellion Shield sequential rotation: Ashen -> Spirit -> Auric -> Crystal.
     */
    public Attunement nextInCycle() {
        return switch (this) {
            case ASHEN -> SPIRIT;
            case SPIRIT -> AURIC;
            case AURIC -> CRYSTAL;
            case CRYSTAL -> ASHEN;
        };
    }

    public static Attunement fromId(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        for (Attunement attunement : values()) {
            if (attunement.id.equalsIgnoreCase(id) || attunement.name().equalsIgnoreCase(id)) {
                return attunement;
            }
        }
        return null;
    }
}
