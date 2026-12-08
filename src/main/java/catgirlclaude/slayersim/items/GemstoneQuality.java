package catgirlclaude.slayersim.items;

import net.minecraft.ChatFormatting;

/**
 * Gemstone quality tiers from Rough to Perfect.
 */
public enum GemstoneQuality {
    ROUGH("Rough", ChatFormatting.WHITE, Rarity.COMMON, 1.0, 50.0),
    FLAWED("Flawed", ChatFormatting.GREEN, Rarity.UNCOMMON, 100.0, 2_500.0),
    FINE("Fine", ChatFormatting.BLUE, Rarity.RARE, 10_000.0, 150_000.0),
    FLAWLESS("Flawless", ChatFormatting.DARK_PURPLE, Rarity.EPIC, 100_000.0, 2_500_000.0),
    PERFECT("Perfect", ChatFormatting.GOLD, Rarity.LEGENDARY, 500_000.0, 15_000_000.0);

    private final String displayName;
    private final ChatFormatting color;
    private final Rarity rarity;
    private final double removalCoinCost;
    private final double bazaarCoinCost;

    GemstoneQuality(
            String displayName,
            ChatFormatting color,
            Rarity rarity,
            double removalCoinCost,
            double bazaarCoinCost
    ) {
        this.displayName = displayName;
        this.color = color;
        this.rarity = rarity;
        this.removalCoinCost = removalCoinCost;
        this.bazaarCoinCost = bazaarCoinCost;
    }

    public String getDisplayName() {
        return displayName;
    }

    public ChatFormatting getColor() {
        return color;
    }

    public Rarity getRarity() {
        return rarity;
    }

    public double getRemovalCoinCost() {
        return removalCoinCost;
    }

    public double getBazaarCoinCost() {
        return bazaarCoinCost;
    }

    public String itemId(GemstoneType type) {
        return type == null ? null : name() + "_" + type.name() + "_GEM";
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
