package catgirlclaude.slayersim.stats;

import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;

/**
 * Core Hypixel SkyBlock combat and survival statistics.
 *
 * <p>Base values match a fresh SkyBlock profile before skills, gear, accessories, or pets:
 * 100 Health, 30% Crit Chance, 50% Crit Damage, 100 Speed, 100 Health Regen,
 * 100 Vitality, 100 Mending, and 0 for all other stats.</p>
 */
public enum Stat {
    HEALTH("Health", SkyblockIcons.HEALTH, ChatFormatting.RED, 100.0, 1.0, Double.POSITIVE_INFINITY, false),
    DEFENSE("Defense", SkyblockIcons.DEFENSE, ChatFormatting.GREEN, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    TRUE_DEFENSE("True Defense", SkyblockIcons.TRUE_DEFENSE, ChatFormatting.WHITE, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    STRENGTH("Strength", SkyblockIcons.STRENGTH, ChatFormatting.RED, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    CRIT_CHANCE("Crit Chance", SkyblockIcons.CRIT_CHANCE, ChatFormatting.BLUE, 30.0, 0.0, Double.POSITIVE_INFINITY, true),
    CRIT_DAMAGE("Crit Damage", SkyblockIcons.CRIT_DAMAGE, ChatFormatting.BLUE, 50.0, 0.0, Double.POSITIVE_INFINITY, true),
    BONUS_ATTACK_SPEED("Attack Speed", SkyblockIcons.ATTACK_SPEED, ChatFormatting.YELLOW, 0.0, -100.0, 100.0, true),
    FEROCITY("Ferocity", SkyblockIcons.FEROCITY, ChatFormatting.RED, 0.0, 0.0, 500.0, false),
    INTELLIGENCE("Intelligence", SkyblockIcons.INTELLIGENCE, ChatFormatting.AQUA, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    ABILITY_DAMAGE("Ability Damage", SkyblockIcons.ABILITY_DAMAGE, ChatFormatting.RED, 0.0, 0.0, Double.POSITIVE_INFINITY, true),
    SPEED("Speed", SkyblockIcons.SPEED, ChatFormatting.WHITE, 100.0, 0.0, 400.0, false),
    HEALTH_REGEN("Health Regen", SkyblockIcons.HEALTH_REGEN, ChatFormatting.RED, 100.0, 0.0, Double.POSITIVE_INFINITY, false),
    VITALITY("Vitality", SkyblockIcons.VITALITY, ChatFormatting.DARK_RED, 100.0, 0.0, Double.POSITIVE_INFINITY, false),
    MENDING("Mending", SkyblockIcons.MENDING, ChatFormatting.GREEN, 100.0, 0.0, Double.POSITIVE_INFINITY, false),
    MAGIC_FIND("Magic Find", SkyblockIcons.MAGIC_FIND, ChatFormatting.AQUA, 0.0, 0.0, 500.0, false),
    COMBAT_WISDOM("Combat Wisdom", SkyblockIcons.WISDOM, ChatFormatting.DARK_AQUA, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    DAMAGE("Damage", SkyblockIcons.DAMAGE, ChatFormatting.RED, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    SOULFLOW("Soulflow", SkyblockIcons.SOULFLOW, ChatFormatting.DARK_AQUA, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    SWING_RANGE("Swing Range", SkyblockIcons.SWING_RANGE, ChatFormatting.YELLOW, 3.0, 0.0, 15.0, false),
    PET_GROWTH("Pet Growth", SkyblockIcons.PET_GROWTH, ChatFormatting.LIGHT_PURPLE, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    MINING_SPEED("Mining Speed", SkyblockIcons.MINING_SPEED, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    PRISTINE("Pristine", SkyblockIcons.PRISTINE, ChatFormatting.DARK_PURPLE, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    SEA_CREATURE_CHANCE("Sea Creature Chance", SkyblockIcons.SEA_CREATURE_CHANCE, ChatFormatting.DARK_AQUA, 20.0, 0.0, Double.POSITIVE_INFINITY, true),
    HEAT_RESISTANCE("Heat Resistance", SkyblockIcons.HEAT_RESISTANCE, ChatFormatting.RED, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    COLD_RESISTANCE("Cold Resistance", SkyblockIcons.COLD_RESISTANCE, ChatFormatting.AQUA, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    RESPIRATION("Respiration", SkyblockIcons.RESPIRATION, ChatFormatting.DARK_AQUA, 30.0, 0.0, Double.POSITIVE_INFINITY, false),
    PRESSURE_RESISTANCE("Pressure Resistance", SkyblockIcons.PRESSURE_RESISTANCE, ChatFormatting.BLUE, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    FEAR("Fear", SkyblockIcons.FEAR, ChatFormatting.DARK_PURPLE, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    TRACKING("Tracking", SkyblockIcons.TRACKING, ChatFormatting.LIGHT_PURPLE, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    FARMING_FORTUNE("Farming Fortune", SkyblockIcons.FARMING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    MINING_FORTUNE("Mining Fortune", SkyblockIcons.MINING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    FORAGING_FORTUNE("Foraging Fortune", SkyblockIcons.FORAGING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    TREASURE_CHANCE("Treasure Chance", SkyblockIcons.TREASURE_CHANCE, ChatFormatting.GOLD, 0.0, 0.0, 100.0, true),
    HUNTING_FORTUNE("Hunting Fortune", SkyblockIcons.HUNTING_FORTUNE, ChatFormatting.LIGHT_PURPLE, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    CHARM_CHANCE("Charm Chance", SkyblockIcons.HEART_EXCLAMATION, ChatFormatting.AQUA, 0.0, 0.0, 100.0, true),
    BREAKING_POWER("Breaking Power", SkyblockIcons.BREAKING_POWER, ChatFormatting.DARK_GREEN, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    MINING_SPREAD("Mining Spread", SkyblockIcons.MINING_SPREAD, ChatFormatting.YELLOW, 0.0, 0.0, 10000.0, false),
    GEMSTONE_SPREAD("Gemstone Spread", SkyblockIcons.GEMSTONE_SPREAD, ChatFormatting.YELLOW, 0.0, 0.0, 10000.0, false),
    ORE_FORTUNE("Ore Fortune", SkyblockIcons.MINING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    BLOCK_FORTUNE("Block Fortune", SkyblockIcons.MINING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    DWARVEN_METAL_FORTUNE("Dwarven Metal Fortune", SkyblockIcons.MINING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    GEMSTONE_FORTUNE("Gemstone Fortune", SkyblockIcons.MINING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    BONUS_PEST_CHANCE("Bonus Pest Chance", SkyblockIcons.BONUS_PEST_CHANCE, ChatFormatting.DARK_GREEN, 0.0, 0.0, Double.POSITIVE_INFINITY, true),
    OVERBLOOM("Overbloom", SkyblockIcons.OVERBLOOM, ChatFormatting.YELLOW, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    WHEAT_FORTUNE("Wheat Fortune", SkyblockIcons.FARMING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    CARROT_FORTUNE("Carrot Fortune", SkyblockIcons.FARMING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    POTATO_FORTUNE("Potato Fortune", SkyblockIcons.FARMING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    PUMPKIN_FORTUNE("Pumpkin Fortune", SkyblockIcons.FARMING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    SUGAR_CANE_FORTUNE("Sugar Cane Fortune", SkyblockIcons.FARMING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    MELON_SLICE_FORTUNE("Melon Slice Fortune", SkyblockIcons.FARMING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    CACTUS_FORTUNE("Cactus Fortune", SkyblockIcons.FARMING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    COCOA_BEANS_FORTUNE("Cocoa Beans Fortune", SkyblockIcons.FARMING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    MUSHROOM_FORTUNE("Mushroom Fortune", SkyblockIcons.FARMING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    NETHER_WART_FORTUNE("Nether Wart Fortune", SkyblockIcons.FARMING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    SUNFLOWER_FORTUNE("Sunflower Fortune", SkyblockIcons.FARMING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    MOONFLOWER_FORTUNE("Moonflower Fortune", SkyblockIcons.FARMING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    WILD_ROSE_FORTUNE("Wild Rose Fortune", SkyblockIcons.FARMING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    SWEEP("Sweep", SkyblockIcons.SWEEP, ChatFormatting.DARK_GREEN, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    FIG_FORTUNE("Fig Fortune", SkyblockIcons.FORAGING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    MANGROVE_FORTUNE("Mangrove Fortune", SkyblockIcons.FORAGING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    HELIX_FORTUNE("Helix Fortune", SkyblockIcons.FORAGING_FORTUNE, ChatFormatting.GOLD, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    TIMBER("Timber", SkyblockIcons.TIMBER, ChatFormatting.DARK_RED, 0.0, 0.0, 100.0, true),
    FISHING_SPEED("Fishing Speed", SkyblockIcons.FISHING_SPEED, ChatFormatting.AQUA, 0.0, 0.0, 300.0, false),
    DOUBLE_HOOK_CHANCE("Double Hook Chance", SkyblockIcons.DOUBLE_HOOK_CHANCE, ChatFormatting.BLUE, 0.0, 0.0, 100.0, true),
    TROPHY_CHANCE("Trophy Chance", SkyblockIcons.TROPHY_CHANCE, ChatFormatting.GOLD, 0.0, 0.0, 150.0, true),
    PULL("Pull", SkyblockIcons.PULL, ChatFormatting.AQUA, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    FARMING_WISDOM("Farming Wisdom", SkyblockIcons.WISDOM, ChatFormatting.DARK_AQUA, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    FISHING_WISDOM("Fishing Wisdom", SkyblockIcons.WISDOM, ChatFormatting.DARK_AQUA, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    MINING_WISDOM("Mining Wisdom", SkyblockIcons.WISDOM, ChatFormatting.DARK_AQUA, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    FORAGING_WISDOM("Foraging Wisdom", SkyblockIcons.WISDOM, ChatFormatting.DARK_AQUA, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    ENCHANTING_WISDOM("Enchanting Wisdom", SkyblockIcons.WISDOM, ChatFormatting.DARK_AQUA, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    ALCHEMY_WISDOM("Alchemy Wisdom", SkyblockIcons.WISDOM, ChatFormatting.DARK_AQUA, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    CARPENTRY_WISDOM("Carpentry Wisdom", SkyblockIcons.WISDOM, ChatFormatting.DARK_AQUA, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    RUNECRAFTING_WISDOM("Runecrafting Wisdom", SkyblockIcons.WISDOM, ChatFormatting.DARK_AQUA, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    TAMING_WISDOM("Taming Wisdom", SkyblockIcons.WISDOM, ChatFormatting.DARK_AQUA, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    SOCIAL_WISDOM("Social Wisdom", SkyblockIcons.WISDOM, ChatFormatting.DARK_AQUA, 0.0, 0.0, Double.POSITIVE_INFINITY, false),
    HUNTING_WISDOM("Hunting Wisdom", SkyblockIcons.WISDOM, ChatFormatting.DARK_AQUA, 0.0, 0.0, Double.POSITIVE_INFINITY, false);

    private final String displayName;
    private final String icon;
    private final ChatFormatting color;
    private final double baseValue;
    private final double minValue;
    private final double maxValue;
    private final boolean percentage;

    Stat(
            String displayName,
            String icon,
            ChatFormatting color,
            double baseValue,
            double minValue,
            double maxValue,
            boolean percentage
    ) {
        this.displayName = displayName;
        this.icon = icon;
        this.color = color;
        this.baseValue = baseValue;
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.percentage = percentage;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getIcon() {
        return icon;
    }

    public ChatFormatting getColor() {
        return color;
    }

    public double getBaseValue() {
        return baseValue;
    }

    public double getMinValue() {
        return minValue;
    }

    public double getMaxValue() {
        return maxValue;
    }

    public boolean isPercentage() {
        return percentage;
    }

    public boolean hasCap() {
        return Double.isFinite(maxValue);
    }

    public double clamp(double value) {
        if (value < minValue) {
            return minValue;
        }
        if (value > maxValue) {
            return maxValue;
        }
        return value;
    }
}
