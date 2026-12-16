package catgirlclaude.slayersim.data;

import catgirlclaude.slayersim.ui.SkyblockIcons;
import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;

import java.util.Locale;

/**
 * SkyBlock profile game mode.
 */
public enum ProfileMode {
    CLASSIC("classic", "Classic", "", ChatFormatting.GREEN),
    IRONMAN("ironman", "Ironman", SkyblockIcons.IRONMAN, ChatFormatting.GRAY);

    public static final Codec<ProfileMode> CODEC = Codec.STRING.xmap(
            ProfileMode::fromId,
            ProfileMode::getId
    );

    private final String id;
    private final String displayName;
    private final String symbol;
    private final ChatFormatting color;

    ProfileMode(String id, String displayName, String symbol, ChatFormatting color) {
        this.id = id;
        this.displayName = displayName;
        this.symbol = symbol;
        this.color = color;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getSymbol() {
        return symbol;
    }

    public ChatFormatting getColor() {
        return color;
    }

    /**
     * Returns {@code "♲ "} for Ironman or {@code ""} for Classic.
     */
    public String formatDisplayPrefix() {
        return symbol.isEmpty() ? "" : symbol + " ";
    }

    public static ProfileMode fromId(String id) {
        if (id == null || id.isBlank()) {
            return CLASSIC;
        }
        String normalized = id.trim().toLowerCase(Locale.ROOT);
        for (ProfileMode mode : values()) {
            if (mode.id.equals(normalized)) {
                return mode;
            }
        }
        return CLASSIC;
    }
}
