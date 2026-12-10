package catgirlclaude.slayersim.stats;

import catgirlclaude.slayersim.collection.CollectionDef;
import catgirlclaude.slayersim.collection.CollectionRegistry;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Single authoritative source of truth for Hypixel SkyBlock Levels:
 * SkyBlock XP computation across Skills, Slayers, Collections, and bonus XP,
 * per-level Health (+5) & Strength (+1 every 5th level) rewards, prefix color tiers,
 * milestone unlocks, and chat/GUI reward line formatting.
 */
public final class SkyblockLevelRewards {

    public static final int XP_PER_LEVEL = 100;
    public static final int HEALTH_PER_LEVEL = 5;
    public static final int STRENGTH_INTERVAL = 5;
    public static final int STRENGTH_PER_MILESTONE = 1;
    public static final int MAX_TRACKED_REWARD_LEVEL = 500;
    public static final int AUTO_PICKUP_UNLOCK_LEVEL = 6;

    private static final int[] SLAYER_CUMULATIVE_SB_XP = {0, 15, 30, 45, 60, 85, 120, 170, 245, 345};

    public record PrefixTier(int level, String name, ChatFormatting color, Supplier<Item> dyeIconSupplier) {
        public Item dyeIcon() {
            return dyeIconSupplier.get();
        }
    }

    public enum SkyblockEmblem {
        NONE("none", "No Emblem", "", 0, () -> Items.BARRIER),
        DEFAULT("default", "Default Emblem", SkyblockIcons.Unicode.SPEED, 0, () -> Items.NETHER_STAR),
        STAR("star", "Star Emblem", SkyblockIcons.Unicode.MAGIC_FIND, 20, () -> Items.GOLD_NUGGET),
        HEART("heart", "Heart Emblem", SkyblockIcons.Unicode.HEALTH, 50, () -> Items.GOLDEN_APPLE),
        LIGHTNING("lightning", "Lightning Emblem", SkyblockIcons.LIGHTNING, 100, () -> Items.BLAZE_POWDER),
        SKULL("skull", "Skull Emblem", SkyblockIcons.SKULL, 200, () -> Items.WITHER_SKELETON_SKULL),
        CROWN("crown", "Crown Emblem", SkyblockIcons.CROWN, 300, () -> Items.GOLDEN_HELMET),
        BIOHAZARD("biohazard", "Biohazard Emblem", SkyblockIcons.BIOHAZARD, 400, () -> Items.FERMENTED_SPIDER_EYE);

        private final String id;
        private final String displayName;
        private final String symbol;
        private final int requiredLevel;
        private final Supplier<Item> iconSupplier;

        SkyblockEmblem(String id, String displayName, String symbol, int requiredLevel, Supplier<Item> iconSupplier) {
            this.id = id;
            this.displayName = displayName;
            this.symbol = symbol;
            this.requiredLevel = requiredLevel;
            this.iconSupplier = iconSupplier;
        }

        public String id() {
            return id;
        }

        public String displayName() {
            return displayName;
        }

        public String symbol() {
            return symbol;
        }

        public int requiredLevel() {
            return requiredLevel;
        }

        public Item icon() {
            return iconSupplier.get();
        }

        public boolean isUnlocked(int skyblockLevel) {
            return skyblockLevel >= requiredLevel;
        }

        public static SkyblockEmblem fromId(String id) {
            if (id == null || id.isBlank()) {
                return NONE;
            }
            String lower = id.trim().toLowerCase(Locale.ROOT);
            for (SkyblockEmblem emblem : values()) {
                if (emblem.id.equals(lower)) {
                    return emblem;
                }
            }
            return NONE;
        }
    }

    private record FeatureUnlock(String prefix, ChatFormatting prefixColor, String text, ChatFormatting textColor) {
    }

    private static final List<PrefixTier> PREFIX_TIERS = List.of(
            new PrefixTier(40, "White Level Prefix", ChatFormatting.WHITE, () -> Items.DYE.white()),
            new PrefixTier(80, "Yellow Level Prefix", ChatFormatting.YELLOW, () -> Items.DYE.yellow()),
            new PrefixTier(120, "Light Green Level Prefix", ChatFormatting.GREEN, () -> Items.DYE.lime()),
            new PrefixTier(160, "Green Level Prefix", ChatFormatting.DARK_GREEN, () -> Items.DYE.green()),
            new PrefixTier(200, "Light Blue Level Prefix", ChatFormatting.AQUA, () -> Items.DYE.lightBlue()),
            new PrefixTier(240, "Cyan Level Prefix", ChatFormatting.DARK_AQUA, () -> Items.DYE.cyan()),
            new PrefixTier(280, "Blue Level Prefix", ChatFormatting.BLUE, () -> Items.DYE.blue()),
            new PrefixTier(320, "Pink Level Prefix", ChatFormatting.LIGHT_PURPLE, () -> Items.DYE.pink()),
            new PrefixTier(360, "Purple Level Prefix", ChatFormatting.DARK_PURPLE, () -> Items.DYE.purple()),
            new PrefixTier(400, "Gold Level Prefix", ChatFormatting.GOLD, () -> Items.DYE.orange()),
            new PrefixTier(440, "Red Level Prefix", ChatFormatting.RED, () -> Items.DYE.red()),
            new PrefixTier(480, "Dark Red Level Prefix", ChatFormatting.DARK_RED, () -> Items.DYE.red())
    );

    private static final List<Integer> ALL_MILESTONE_LEVELS = List.of(
            3, 5, 6, 7, 12, 20, 25, 40, 50, 80, 100, 120, 160, 200, 240, 280, 300, 320, 360, 400, 440, 480, 500
    );

    private static final Map<Integer, List<FeatureUnlock>> MILESTONE_FEATURES = Map.ofEntries(
            Map.entry(3, List.of(new FeatureUnlock("", ChatFormatting.GREEN, "Community Shop Access", ChatFormatting.GREEN))),
            Map.entry(5, List.of(
                    new FeatureUnlock("", ChatFormatting.GREEN, "Wardrobe Access", ChatFormatting.GREEN),
                    new FeatureUnlock("", ChatFormatting.GREEN, "Garden Access", ChatFormatting.GREEN)
            )),
            Map.entry(6, List.of(new FeatureUnlock("", ChatFormatting.GREEN, "Auto-Pickup Drops", ChatFormatting.GREEN))),
            Map.entry(7, List.of(
                    new FeatureUnlock("", ChatFormatting.GREEN, "Bazaar Access", ChatFormatting.GREEN),
                    new FeatureUnlock("", ChatFormatting.GREEN, "Museum Access", ChatFormatting.GREEN)
            )),
            Map.entry(12, List.of(new FeatureUnlock("", ChatFormatting.GREEN, "Wizard Portal Access", ChatFormatting.GREEN))),
            Map.entry(25, List.of(new FeatureUnlock("+", ChatFormatting.DARK_GRAY, "Book of Progression", ChatFormatting.WHITE))),
            Map.entry(50, List.of(new FeatureUnlock("+", ChatFormatting.DARK_GRAY, "Daily Coin Trading Limit", ChatFormatting.GOLD))),
            Map.entry(100, List.of(
                    new FeatureUnlock("+", ChatFormatting.DARK_GRAY, "Book of Progression Upgrade", ChatFormatting.GOLD),
                    new FeatureUnlock("+", ChatFormatting.DARK_GRAY, "Daily Coin Trading Limit", ChatFormatting.GOLD)
            )),
            Map.entry(200, List.of(new FeatureUnlock("+", ChatFormatting.DARK_GRAY, "Book of Progression Upgrade", ChatFormatting.GOLD))),
            Map.entry(300, List.of(new FeatureUnlock("+", ChatFormatting.DARK_GRAY, "Book of Progression Upgrade", ChatFormatting.GOLD))),
            Map.entry(400, List.of(new FeatureUnlock("+", ChatFormatting.DARK_GRAY, "Book of Progression Upgrade", ChatFormatting.GOLD))),
            Map.entry(500, List.of(new FeatureUnlock("+", ChatFormatting.DARK_GRAY, "Book of Progression Upgrade", ChatFormatting.GOLD)))
    );

    private SkyblockLevelRewards() {
    }

    public static int computeSkillSkyblockXp(SkyblockProfile profile) {
        return SkillRewards.computeTotalSkyblockXp(profile);
    }

    public static int computeSlayerSkyblockXp(SkyblockProfile profile) {
        if (profile == null) {
            return 0;
        }
        int total = 0;
        for (SlayerType type : SlayerType.values()) {
            int slayerLvl = Math.clamp(profile.getSlayerLevel(type), 0, SLAYER_CUMULATIVE_SB_XP.length - 1);
            total += SLAYER_CUMULATIVE_SB_XP[slayerLvl];
        }
        return total;
    }

    public static int sumSlayerSkyblockXp(int oldLevel, int newLevel) {
        int clampedOld = Math.clamp(oldLevel, 0, SLAYER_CUMULATIVE_SB_XP.length - 1);
        int clampedNew = Math.clamp(newLevel, 0, SLAYER_CUMULATIVE_SB_XP.length - 1);
        if (clampedNew <= clampedOld) {
            return 0;
        }
        return SLAYER_CUMULATIVE_SB_XP[clampedNew] - SLAYER_CUMULATIVE_SB_XP[clampedOld];
    }

    public static int computeCollectionSkyblockXp(SkyblockProfile profile) {
        if (profile == null || profile.getCollectionStorage().getAmountsView().isEmpty()) {
            return 0;
        }
        CollectionRegistry.loadDefaults();
        int total = 0;
        for (CollectionDef def : CollectionRegistry.allRegular()) {
            long amt = profile.getCollectionAmount(def.id());
            if (amt > 0L) {
                total += def.getUnlockedSkyblockXp(amt);
            }
        }
        return total;
    }

    public static int computeSkyblockXp(SkyblockProfile profile) {
        if (profile == null) {
            return 0;
        }
        return computeSkillSkyblockXp(profile)
                + computeSlayerSkyblockXp(profile)
                + computeCollectionSkyblockXp(profile)
                + Math.max(0, profile.getBonusSkyblockXp());
    }

    public static int computeSkyblockLevel(SkyblockProfile profile) {
        return computeSkyblockXp(profile) / XP_PER_LEVEL;
    }

    public static boolean hasAutoPickup(int skyblockLevel) {
        return skyblockLevel >= AUTO_PICKUP_UNLOCK_LEVEL;
    }

    public static boolean hasAutoPickup(SkyblockProfile profile) {
        return profile != null && hasAutoPickup(computeSkyblockLevel(profile));
    }

    public static int getXpIntoCurrentLevel(int totalXp) {
        return Math.max(0, totalXp) % XP_PER_LEVEL;
    }

    public static int computeMaxSkillSkyblockXp() {
        int total = 0;
        for (SkillType skill : SkillType.values()) {
            total += SkillRewards.sumSkyblockXp(skill, 0, skill.getMaxLevel());
        }
        return total;
    }

    public static int computeMaxSlayerSkyblockXp() {
        return SlayerType.values().length * SLAYER_CUMULATIVE_SB_XP[SLAYER_CUMULATIVE_SB_XP.length - 1];
    }

    public static int computeMaxCollectionSkyblockXp() {
        CollectionRegistry.loadDefaults();
        int total = 0;
        for (CollectionDef def : CollectionRegistry.allRegular()) {
            total += def.getUnlockedSkyblockXp(Long.MAX_VALUE);
        }
        return total;
    }

    public static int computeMaxObtainableSkyblockXp() {
        return computeMaxSkillSkyblockXp() + computeMaxSlayerSkyblockXp() + computeMaxCollectionSkyblockXp();
    }

    public static int getHealthRewardForLevel(int level) {
        return level >= 1 ? HEALTH_PER_LEVEL : 0;
    }

    public static int getStrengthRewardForLevel(int level) {
        return (level >= STRENGTH_INTERVAL && level % STRENGTH_INTERVAL == 0) ? STRENGTH_PER_MILESTONE : 0;
    }

    public static int sumHealthReward(int oldLevel, int newLevel) {
        int clampedOld = Math.max(0, oldLevel);
        if (newLevel <= clampedOld) {
            return 0;
        }
        return (newLevel - clampedOld) * HEALTH_PER_LEVEL;
    }

    public static int sumStrengthReward(int oldLevel, int newLevel) {
        int clampedOld = Math.max(0, oldLevel);
        if (newLevel <= clampedOld) {
            return 0;
        }
        return (newLevel / STRENGTH_INTERVAL) - (clampedOld / STRENGTH_INTERVAL);
    }

    public static int getTotalHealthBonus(int level) {
        return sumHealthReward(0, level);
    }

    public static int getTotalStrengthBonus(int level) {
        return sumStrengthReward(0, level);
    }

    /**
     * Computes the permanent passive {@link StatBlock} granted by a SkyBlock Level.
     */
    public static StatBlock computeStats(int skyblockLevel) {
        if (skyblockLevel <= 0) {
            return StatBlock.empty();
        }
        return StatBlock.builder()
                .add(Stat.HEALTH, getTotalHealthBonus(skyblockLevel))
                .add(Stat.STRENGTH, getTotalStrengthBonus(skyblockLevel))
                .build();
    }

    public static List<PrefixTier> getPrefixTiers() {
        return PREFIX_TIERS;
    }

    public static PrefixTier getPrefixTierForLevel(int level) {
        for (PrefixTier tier : PREFIX_TIERS) {
            if (tier.level() == level) {
                return tier;
            }
        }
        return null;
    }

    public static List<Integer> getAllMilestoneLevels() {
        return ALL_MILESTONE_LEVELS;
    }

    public static int countUnlockedMilestones(int currentLevel) {
        int count = 0;
        for (int milestone : ALL_MILESTONE_LEVELS) {
            if (currentLevel >= milestone) {
                count++;
            }
        }
        return count;
    }

    public static int getNextMilestoneLevel(int currentLevel) {
        for (int milestone : ALL_MILESTONE_LEVELS) {
            if (milestone > currentLevel) {
                return milestone;
            }
        }
        return ((Math.max(0, currentLevel) / 40) + 1) * 40;
    }

    public static Item getMilestoneIcon(int level) {
        PrefixTier prefix = getPrefixTierForLevel(level);
        if (prefix != null) {
            return prefix.dyeIcon();
        }
        return switch (level) {
            case 3 -> Items.EMERALD;
            case 5 -> Items.LEATHER_CHESTPLATE;
            case 6 -> Items.HOPPER;
            case 7 -> Items.GOLD_INGOT;
            case 12 -> Items.ENDER_PEARL;
            case 20 -> Items.GOLD_NUGGET;
            case 25 -> Items.BOOK;
            case 50 -> Items.GOLD_BLOCK;
            case 100, 300, 500 -> Items.ENCHANTED_BOOK;
            default -> Items.EXPERIENCE_BOTTLE;
        };
    }

    /**
     * Builds reward lines for leveling up across {@code (oldLevel, newLevel]} using the exact
     * ordering and formatting of Hypixel SkyBlock's SkyBlock Leveling GUI & chat banners.
     */
    public static List<Component> buildRewardLinesForRange(int oldLevel, int newLevel, String indent) {
        int clampedOld = Math.max(0, oldLevel);
        if (newLevel <= clampedOld) {
            return List.of();
        }
        String pad = indent == null ? "" : indent;
        List<Component> out = new ArrayList<>();

        // 1. Prefix color upgrades
        for (PrefixTier tier : PREFIX_TIERS) {
            if (tier.level() > clampedOld && tier.level() <= newLevel) {
                out.add(MenuIcons.plain(pad + tier.name(), tier.color()));
            }
        }

        // 2. Book of Progression / feature unlocks in ascending level order
        for (int milestone : ALL_MILESTONE_LEVELS) {
            if (milestone > clampedOld && milestone <= newLevel) {
                List<FeatureUnlock> features = MILESTONE_FEATURES.get(milestone);
                if (features != null) {
                    for (FeatureUnlock feature : features) {
                        if (feature.prefix().isEmpty()) {
                            out.add(MenuIcons.plain(pad + feature.text(), feature.textColor()));
                        } else {
                            out.add(MenuIcons.line(
                                    MenuIcons.text(pad + feature.prefix(), feature.prefixColor()),
                                    MenuIcons.text(feature.text(), feature.textColor())
                            ));
                        }
                    }
                }
            }
        }

        // 3. Emblem unlocks
        for (SkyblockEmblem emblem : SkyblockEmblem.values()) {
            if (emblem.requiredLevel() > clampedOld && emblem.requiredLevel() <= newLevel) {
                out.add(MenuIcons.line(
                        MenuIcons.text(pad + emblem.displayName() + " ", ChatFormatting.WHITE),
                        MenuIcons.text(emblem.symbol(), ChatFormatting.GRAY)
                ));
            }
        }

        // 4. Strength (+1 every 5th level)
        int str = sumStrengthReward(clampedOld, newLevel);
        if (str > 0) {
            out.add(MenuIcons.line(
                    MenuIcons.text(pad + "+", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(String.valueOf(str), ChatFormatting.RED),
                    MenuIcons.text(SkyblockIcons.STRENGTH + " Strength", ChatFormatting.RED)
            ));
        }

        // 5. Health (+5 every level)
        int hp = sumHealthReward(clampedOld, newLevel);
        if (hp > 0) {
            out.add(MenuIcons.line(
                    MenuIcons.text(pad + "+", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(String.valueOf(hp), ChatFormatting.RED),
                    MenuIcons.text(SkyblockIcons.HEALTH + " Health", ChatFormatting.RED)
            ));
        }

        return out;
    }

    public static List<Component> buildRewardLinesForLevel(int level, String indent) {
        if (level <= 0) {
            return List.of();
        }
        return buildRewardLinesForRange(level - 1, level, indent);
    }
}
