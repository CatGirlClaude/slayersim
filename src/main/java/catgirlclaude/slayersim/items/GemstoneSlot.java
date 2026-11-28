package catgirlclaude.slayersim.items;

/**
 * Definition and runtime state of a single Gemstone slot on an item.
 */
public record GemstoneSlot(
        GemstoneSlotType slotType,
        GemstoneType appliedType,
        GemstoneQuality quality
) {
    public enum GemstoneSlotType {
        COMBAT("Combat", "⚔"),
        OFFENSIVE("Offensive", "⚔"),
        DEFENSIVE("Defensive", "❈"),
        UNIVERSAL("Universal", "❂"),
        JASPER("Jasper", "❁"),
        RUBY("Ruby", "❤"),
        SAPPHIRE("Sapphire", "✎"),
        ONYX("Onyx", "☠"),
        OPAL("Opal", "❂"),
        AMETHYST("Amethyst", "❈");

        private final String displayName;
        private final String symbol;

        GemstoneSlotType(String displayName, String symbol) {
            this.displayName = displayName;
            this.symbol = symbol;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getSymbol() {
            return symbol;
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
