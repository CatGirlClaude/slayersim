package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.stats.SkillType;

/**
 * Pure Hypixel SkyBlock pet leveling tables, Golden Dragon 1–200 curve,
 * 0.28 Pet Growth XP multipliers, Exp Share rates, and Taming XP calculations.
 */
public final class PetLeveling {

    public static final double GOLDEN_DRAGON_POST_100_STEP_XP = 1_886_700.0;
    public static final double BASE_EXP_SHARE_RATE = 0.25;
    public static final double EXP_SHARE_TAMING_BONUS_PER_LEVEL = 0.002;
    public static final double EXP_SHARE_ITEM_BONUS = 0.15;
    public static final double TAMING_XP_RATIO = 0.25;

    /**
     * Exact 119 per-level XP deltas from {@code reference/neurepo/constants/pets.json}.
     * Rarity offsets slice 99 steps (Levels 1 -> 100) starting at offset 0/6/11/16/20.
     */
    private static final double[] PET_XP_DELTAS = {
            100, 110, 120, 130, 145, 160, 175, 190, 210, 230,
            250, 275, 300, 330, 360, 400, 440, 490, 540, 600,
            660, 730, 800, 880, 960, 1050, 1150, 1260, 1380, 1510,
            1650, 1800, 1960, 2130, 2310, 2500, 2700, 2920, 3160, 3420,
            3700, 4000, 4350, 4750, 5200, 5700, 6300, 7000, 7800, 8700,
            9700, 10800, 12000, 13300, 14700, 16200, 17800, 19500, 21300, 23200,
            25200, 27400, 29800, 32400, 35200, 38200, 41400, 44800, 48400, 52200,
            56200, 60400, 64800, 69400, 74200, 79200, 84700, 90700, 97200, 104200,
            111700, 119700, 128200, 137200, 146700, 156700, 167700, 179700, 192700, 206700,
            221700, 237700, 254700, 272700, 291700, 311700, 333700, 357700, 383700, 411700,
            441700, 476700, 516700, 561700, 611700, 666700, 726700, 791700, 861700, 936700,
            1016700, 1101700, 1191700, 1286700, 1386700, 1496700, 1616700, 1746700, 1886700
    };

    private PetLeveling() {
    }

    public static int getRarityOffset(Rarity rarity) {
        if (rarity == null) {
            return 0;
        }
        return switch (rarity) {
            case COMMON -> 0;
            case UNCOMMON -> 6;
            case RARE -> 11;
            case EPIC -> 16;
            case LEGENDARY, MYTHIC, DIVINE, SPECIAL, VERY_SPECIAL -> 20;
        };
    }

    public static double getXpDeltaForNextLevel(PetType type, Rarity rarity, int currentLevel) {
        int maxLevel = type != null ? type.maxLevel() : 100;
        if (currentLevel < 1 || currentLevel >= maxLevel) {
            return 0.0;
        }
        if (currentLevel >= 100 && maxLevel == 200) {
            return GOLDEN_DRAGON_POST_100_STEP_XP;
        }
        int offset = getRarityOffset(rarity);
        int idx = offset + (currentLevel - 1);
        if (idx < 0 || idx >= PET_XP_DELTAS.length) {
            return GOLDEN_DRAGON_POST_100_STEP_XP;
        }
        return PET_XP_DELTAS[idx];
    }

    public static double getTotalXpForLevel(PetType type, Rarity rarity, int level) {
        int maxLevel = type != null ? type.maxLevel() : 100;
        int clamped = Math.clamp(level, 1, maxLevel);
        double total = 0.0;
        for (int lvl = 1; lvl < clamped; lvl++) {
            total += getXpDeltaForNextLevel(type, rarity, lvl);
        }
        return total;
    }

    public static int getLevelForXp(PetType type, Rarity rarity, double xp) {
        int maxLevel = type != null ? type.maxLevel() : 100;
        double remaining = Math.max(0.0, xp);
        int level = 1;
        while (level < maxLevel) {
            double req = getXpDeltaForNextLevel(type, rarity, level);
            if (remaining + 1e-9 >= req) {
                remaining -= req;
                level++;
            } else {
                break;
            }
        }
        return level;
    }

    public static double getXpIntoCurrentLevel(PetType type, Rarity rarity, double xp) {
        int level = getLevelForXp(type, rarity, xp);
        if (isMaxLevel(type, rarity, xp)) {
            return 0.0;
        }
        double floorXp = getTotalXpForLevel(type, rarity, level);
        return Math.max(0.0, xp - floorXp);
    }

    public static double getXpRequiredForNextLevel(PetType type, Rarity rarity, double xp) {
        int level = getLevelForXp(type, rarity, xp);
        int maxLevel = type != null ? type.maxLevel() : 100;
        if (level >= maxLevel) {
            return 0.0;
        }
        return getXpDeltaForNextLevel(type, rarity, level);
    }

    public static double getProgressPercent(PetType type, Rarity rarity, double xp) {
        double req = getXpRequiredForNextLevel(type, rarity, xp);
        if (req <= 0.0) {
            return 100.0;
        }
        double into = getXpIntoCurrentLevel(type, rarity, xp);
        return Math.clamp((into / req) * 100.0, 0.0, 100.0);
    }

    public static boolean isMaxLevel(PetType type, Rarity rarity, double xp) {
        int maxLevel = type != null ? type.maxLevel() : 100;
        return getLevelForXp(type, rarity, xp) >= maxLevel;
    }

    public static boolean isPetLevelableSkill(SkillType skill) {
        if (skill == null) {
            return false;
        }
        return switch (skill) {
            case COMBAT, MINING, FARMING, FISHING, FORAGING, ENCHANTING, ALCHEMY -> true;
            default -> false;
        };
    }

    /**
     * Hypixel SkyBlock skill-match multiplier for Pet XP:
     * <ul>
     *   <li>1.0 if gained skill matches the pet's favorite skill</li>
     *   <li>1/12 if gained skill is Alchemy or Enchanting and does not match</li>
     *   <li>1/3 otherwise</li>
     * </ul>
     */
    public static double getSkillMatchMultiplier(SkillType petFavoriteSkill, SkillType gainedSkill) {
        if (petFavoriteSkill == null || gainedSkill == null) {
            return 1.0 / 3.0;
        }
        if (petFavoriteSkill == gainedSkill) {
            return 1.0;
        }
        if (gainedSkill == SkillType.ALCHEMY || gainedSkill == SkillType.ENCHANTING) {
            return 1.0 / 12.0;
        }
        return 1.0 / 3.0;
    }

    /**
     * 0.28 Pet Growth XP formula:
     * {@code rawSkillXp * skillMatchMultiplier * (1 + (playerPetGrowth + petItemSkillGrowth) / 100)}.
     */
    public static double computePetXpGain(
            double rawSkillXp,
            SkillType petFavoriteSkill,
            SkillType sourceSkill,
            double playerPetGrowth,
            double petItemSkillGrowth
    ) {
        if (rawSkillXp <= 0.0) {
            return 0.0;
        }
        double skillMatch = getSkillMatchMultiplier(petFavoriteSkill, sourceSkill);
        double totalGrowth = Math.max(0.0, playerPetGrowth) + Math.max(0.0, petItemSkillGrowth);
        return rawSkillXp * skillMatch * (1.0 + totalGrowth / 100.0);
    }

    /**
     * Exp Share fraction: {@code 0.25 + 0.002 * TamingLevel + (hasExpShareItem ? 0.15 : 0.0)}.
     */
    public static double computeExpShareRate(int tamingLevel, boolean hasExpShareItem) {
        int clamped = Math.clamp(tamingLevel, 0, SkillType.TAMING.getMaxLevel());
        return BASE_EXP_SHARE_RATE
                + EXP_SHARE_TAMING_BONUS_PER_LEVEL * clamped
                + (hasExpShareItem ? EXP_SHARE_ITEM_BONUS : 0.0);
    }

    public static double computeTamingXpFromPetXp(double petXpGained) {
        return petXpGained > 0.0 ? petXpGained * TAMING_XP_RATIO : 0.0;
    }
}
