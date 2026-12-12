package catgirlclaude.slayersim.stats;

import catgirlclaude.slayersim.combat.CombatXpManager;
import catgirlclaude.slayersim.data.SkyblockProfile;

/**
 * Single authoritative source of truth for per-level and cumulative Hypixel SkyBlock
 * rewards across all 13 skills (stats, coins, SkyBlock XP, perks, and unlocks).
 */
public final class SkillRewards {

    /**
     * Exact Coins awarded at each skill level (0..60) for standard skills
     * (Combat, Farming, Fishing, Mining, Foraging, Enchanting, Alchemy, Carpentry, Taming, Hunting, Social 1..25).
     */
    private static final double[] STANDARD_LEVEL_COINS = {
            0,
            100, 250, 500, 750, 1_000, 2_000, 3_000, 4_000, 5_000, 7_500,
            10_000, 15_000, 20_000, 25_000, 30_000, 40_000, 50_000, 65_000, 80_000, 100_000,
            125_000, 150_000, 175_000, 200_000, 225_000, 250_000, 275_000, 300_000, 325_000, 350_000,
            375_000, 400_000, 425_000, 450_000, 475_000, 500_000, 550_000, 600_000, 650_000, 700_000,
            750_000, 800_000, 850_000, 900_000, 1_000_000, 1_000_000, 1_000_000, 1_000_000, 1_000_000, 1_000_000,
            1_000_000, 1_000_000, 1_000_000, 1_000_000, 1_000_000, 1_000_000, 1_000_000, 1_000_000, 1_000_000, 1_000_000
    };

    public record SocialUnlock(String prefix, String highlight, String suffix) {
        public String fullText() {
            return prefix + highlight + suffix;
        }
    }

    private SkillRewards() {
    }

    public static double getCoinsForLevel(SkillType skill, int level) {
        if (skill == null || level <= 0 || level > skill.getMaxLevel()) {
            return 0.0;
        }
        if (skill == SkillType.RUNECRAFTING || skill == SkillType.DUNGEONEERING) {
            return 0.0;
        }
        return STANDARD_LEVEL_COINS[Math.min(level, STANDARD_LEVEL_COINS.length - 1)];
    }

    public static double sumCoins(SkillType skill, int oldLevel, int newLevel) {
        if (skill == null || newLevel <= oldLevel) {
            return 0.0;
        }
        double total = 0.0;
        for (int lvl = Math.max(1, oldLevel + 1); lvl <= Math.min(newLevel, skill.getMaxLevel()); lvl++) {
            total += getCoinsForLevel(skill, lvl);
        }
        return total;
    }

    public static int getSkyblockXpForLevel(SkillType skill, int level) {
        if (skill == null || level <= 0 || level > skill.getMaxLevel()) {
            return 0;
        }
        if (skill == SkillType.DUNGEONEERING) {
            return level <= 39 ? 20 : 40;
        }
        if (!skill.countsForSkillAverage()) {
            return 0;
        }
        if (level <= 10) {
            return 5;
        }
        if (level <= 25) {
            return 10;
        }
        if (level <= 50) {
            return 20;
        }
        return 30;
    }

    public static int sumSkyblockXp(SkillType skill, int oldLevel, int newLevel) {
        if (skill == null || newLevel <= oldLevel) {
            return 0;
        }
        int total = 0;
        for (int lvl = Math.max(1, oldLevel + 1); lvl <= Math.min(newLevel, skill.getMaxLevel()); lvl++) {
            total += getSkyblockXpForLevel(skill, lvl);
        }
        return total;
    }

    public static int computeTotalSkyblockXp(SkyblockProfile profile) {
        if (profile == null) {
            return 0;
        }
        int total = 0;
        for (SkillType skill : SkillType.values()) {
            total += sumSkyblockXp(skill, 0, profile.getSkillLevel(skill));
        }
        return total;
    }

    public static double getCombatMagicFindForLevel(int level) {
        if (level <= 0 || level > SkillType.COMBAT.getMaxLevel()) {
            return 0.0;
        }
        if (level <= 10) {
            return 0.1;
        }
        if (level <= 20) {
            return 0.2;
        }
        if (level <= 30) {
            return 0.3;
        }
        if (level <= 40) {
            return 0.4;
        }
        return 0.5;
    }

    public static double sumCombatMagicFind(int oldLevel, int newLevel) {
        double total = 0.0;
        for (int lvl = Math.max(1, oldLevel + 1); lvl <= Math.min(newLevel, SkillType.COMBAT.getMaxLevel()); lvl++) {
            total += getCombatMagicFindForLevel(lvl);
        }
        return roundTwoDecimals(total);
    }

    public static int getHealthBonusForLevel(SkillType skill, int level) {
        if (skill == null || level <= 0 || level > skill.getMaxLevel()) {
            return 0;
        }
        if (skill == SkillType.CARPENTRY) {
            return 1;
        }
        if (skill == SkillType.DUNGEONEERING) {
            return 2;
        }
        if (skill == SkillType.FARMING || skill == SkillType.FISHING) {
            if (level <= 14) {
                return 2;
            }
            if (level <= 19) {
                return 3;
            }
            if (level <= 25) {
                return 4;
            }
            return 5;
        }
        return 0;
    }

    public static int sumHealthBonus(SkillType skill, int oldLevel, int newLevel) {
        if (skill == null || newLevel <= oldLevel) {
            return 0;
        }
        int total = 0;
        for (int lvl = Math.max(1, oldLevel + 1); lvl <= Math.min(newLevel, skill.getMaxLevel()); lvl++) {
            total += getHealthBonusForLevel(skill, lvl);
        }
        return total;
    }

    public static int getSingleOrDoubleStatForLevel(int level) {
        if (level <= 0) {
            return 0;
        }
        return level <= 14 ? 1 : 2;
    }

    public static int sumSingleOrDoubleStat(int oldLevel, int newLevel, int maxLevel) {
        int total = 0;
        for (int lvl = Math.max(1, oldLevel + 1); lvl <= Math.min(newLevel, maxLevel); lvl++) {
            total += getSingleOrDoubleStatForLevel(lvl);
        }
        return total;
    }

    /**
     * Catacombs dungeon item stat and healing boost percentage inside The Catacombs:
     * Lv 0 = 10%, Lv 1–5 = +5% per level (15%–35%), Lv 6–50 = +10% per level (45%–485%).
     */
    public static int getCatacombsStatBoostPercent(int level) {
        int clamped = Math.clamp(level, 0, SkillType.DUNGEONEERING.getMaxLevel());
        if (clamped <= 5) {
            return 10 + 5 * clamped;
        }
        return 35 + 10 * (clamped - 5);
    }

    public static SocialUnlock getSocialUnlockForLevel(int level) {
        return switch (level) {
            case 1 -> new SocialUnlock("Ability to purchase ", "Parkour Blocks", " from Amelia");
            case 2 -> new SocialUnlock("Ability to purchase ", "Social Display", " from Amelia");
            case 3 -> new SocialUnlock("Ability to purchase ", "Egg Hunt", " from Amelia");
            case 4 -> new SocialUnlock("Unlock ", "/social Commands", "");
            case 5 -> new SocialUnlock("Ability to purchase ", "Island NPCs", " from Amelia");
            case 6 -> new SocialUnlock("Ability to purchase ", "Tic Tac Toe", " from Amelia");
            case 7 -> new SocialUnlock("Ability to purchase ", "Four in a Row", " from Amelia");
            case 8 -> new SocialUnlock("Ability to purchase ", "Rock Paper Shears", " from Amelia");
            case 9 -> new SocialUnlock("Unlock ", "Island Ranks", "");
            case 10 -> new SocialUnlock("Ability to purchase ", "Showcase Block", " from Amelia");
            case 20 -> new SocialUnlock("Unlock ", "Island Naming", "");
            default -> null;
        };
    }

    /**
     * Computes the permanent passive {@link StatBlock} contributed by a single skill at {@code level}.
     */
    public static StatBlock computeSkillStats(SkillType skill, int level) {
        if (skill == null || level <= 0) {
            return StatBlock.empty();
        }
        int clamped = Math.clamp(level, 0, skill.getMaxLevel());
        StatBlock.Builder builder = StatBlock.builder();
        switch (skill) {
            case COMBAT -> {
                builder.add(Stat.CRIT_CHANCE, CombatXpManager.getCombatCritChanceBonus(clamped));
                builder.add(Stat.MAGIC_FIND, sumCombatMagicFind(0, clamped));
            }
            case FARMING -> {
                builder.add(Stat.FARMING_FORTUNE, clamped * 4.0);
                builder.add(Stat.HEALTH, sumHealthBonus(SkillType.FARMING, 0, clamped));
            }
            case FISHING -> {
                builder.add(Stat.TREASURE_CHANCE, roundTwoDecimals(clamped * 0.1));
                builder.add(Stat.HEALTH, sumHealthBonus(SkillType.FISHING, 0, clamped));
            }
            case MINING -> {
                builder.add(Stat.MINING_FORTUNE, clamped * 4.0);
                builder.add(Stat.DEFENSE, sumSingleOrDoubleStat(0, clamped, SkillType.MINING.getMaxLevel()));
            }
            case FORAGING -> {
                builder.add(Stat.FORAGING_FORTUNE, clamped * 4.0);
                builder.add(Stat.STRENGTH, sumSingleOrDoubleStat(0, clamped, SkillType.FORAGING.getMaxLevel()));
            }
            case ENCHANTING -> {
                builder.add(Stat.ABILITY_DAMAGE, clamped * 0.5);
                builder.add(Stat.INTELLIGENCE, sumSingleOrDoubleStat(0, clamped, SkillType.ENCHANTING.getMaxLevel()));
            }
            case ALCHEMY -> builder.add(Stat.INTELLIGENCE, sumSingleOrDoubleStat(0, clamped, SkillType.ALCHEMY.getMaxLevel()));
            case CARPENTRY -> builder.add(Stat.HEALTH, sumHealthBonus(SkillType.CARPENTRY, 0, clamped));
            case TAMING -> builder.add(Stat.PET_GROWTH, clamped);
            case HUNTING -> {
                builder.add(Stat.CHARM_CHANCE, roundTwoDecimals(clamped * 0.04));
                builder.add(Stat.HUNTING_FORTUNE, clamped);
            }
            case DUNGEONEERING -> builder.add(Stat.HEALTH, sumHealthBonus(SkillType.DUNGEONEERING, 0, clamped));
            case RUNECRAFTING, SOCIAL -> {
                // Cosmetic skills grant no combat or gathering stats.
            }
        }
        return builder.build();
    }

    /**
     * Computes the combined passive {@link StatBlock} across all 13 skills for a profile.
     */
    public static StatBlock computeTotalSkillStats(SkyblockProfile profile) {
        if (profile == null) {
            return StatBlock.empty();
        }
        StatBlock.Builder builder = StatBlock.builder();
        for (SkillType skill : SkillType.values()) {
            builder.addAll(computeSkillStats(skill, profile.getSkillLevel(skill)));
        }
        return builder.build();
    }

    public static double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
