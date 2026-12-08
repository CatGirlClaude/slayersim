package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;

/**
 * Definition and runtime state of a single Gemstone slot on an item.
 */
public record GemstoneSlot(
        GemstoneSlotType slotType,
        GemstoneType appliedType,
        GemstoneQuality quality
) {
    public enum GemstoneSlotType {
        COMBAT("Combat", SkyblockIcons.Unicode.ATTACK_SPEED, ChatFormatting.RED),
        OFFENSIVE("Offensive", SkyblockIcons.SKULL, ChatFormatting.LIGHT_PURPLE),
        DEFENSIVE("Defensive", SkyblockIcons.GEMSTONE_DEFENSIVE, ChatFormatting.GREEN),
        UNIVERSAL("Universal", SkyblockIcons.Unicode.TRUE_DEFENSE, ChatFormatting.WHITE),
        RUBY("Ruby", SkyblockIcons.HEALTH, ChatFormatting.RED),
        SAPPHIRE("Sapphire", SkyblockIcons.INTELLIGENCE, ChatFormatting.AQUA),
        AMETHYST("Amethyst", SkyblockIcons.DEFENSE, ChatFormatting.DARK_PURPLE),
        JASPER("Jasper", SkyblockIcons.STRENGTH, ChatFormatting.LIGHT_PURPLE),
        ONYX("Onyx", SkyblockIcons.CRIT_DAMAGE, ChatFormatting.DARK_GRAY),
        OPAL("Opal", SkyblockIcons.TRUE_DEFENSE, ChatFormatting.WHITE);

        private final String displayName;
        private final String symbol;
        private final ChatFormatting color;

        GemstoneSlotType(String displayName, String symbol, ChatFormatting color) {
            this.displayName = displayName;
            this.symbol = symbol;
            this.color = color;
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

        public boolean accepts(GemstoneType type) {
            return switch (this) {
                case UNIVERSAL, COMBAT -> true;
                case OFFENSIVE -> type == GemstoneType.JASPER || type == GemstoneType.ONYX || type == GemstoneType.SAPPHIRE;
                case DEFENSIVE -> type == GemstoneType.RUBY || type == GemstoneType.AMETHYST || type == GemstoneType.OPAL;
                case JASPER -> type == GemstoneType.JASPER;
                case RUBY -> type == GemstoneType.RUBY;
                case SAPPHIRE -> type == GemstoneType.SAPPHIRE;
                case ONYX -> type == GemstoneType.ONYX;
                case OPAL -> type == GemstoneType.OPAL;
                case AMETHYST -> type == GemstoneType.AMETHYST;
            };
        }
    }

    public static GemstoneSlot empty(GemstoneSlotType slotType) {
        return new GemstoneSlot(slotType, null, null);
    }

    public boolean isPopulated() {
        return appliedType != null && quality != null;
    }

    public boolean accepts(GemstoneType type) {
        return type != null && slotType.accepts(type);
    }
}
