package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;

import java.util.function.Predicate;

/**
 * Combat, armor, and Ultimate Enchantments for SlayerSim.
 */
public enum Enchant {
    // Melee / Weapon Enchants
    SHARPNESS("sharpness", "Sharpness", 7, false, ItemCategory::isMeleeWeapon),
    SMITE("smite", "Smite", 7, false, ItemCategory::isMeleeWeapon),
    ENDER_SLAYER("ender_slayer", "Ender Slayer", 7, false, ItemCategory::isMeleeWeapon),
    GIANT_KILLER("giant_killer", "Giant Killer", 7, false, ItemCategory::isMeleeWeapon),
    PROSECUTE("prosecute", "Prosecute", 6, false, ItemCategory::isMeleeWeapon),
    EXECUTE("execute", "Execute", 6, false, ItemCategory::isMeleeWeapon),
    FIRST_STRIKE("first_strike", "First Strike", 5, false, ItemCategory::isMeleeWeapon),
    TRIPLE_STRIKE("triple_strike", "Triple-Strike", 5, false, ItemCategory::isMeleeWeapon),
    SYPHON("syphon", "Syphon", 5, false, ItemCategory::isMeleeWeapon),
    CRITICAL("critical", "Critical", 7, false, ItemCategory::isWeapon),
    LETHALITY("lethality", "Lethality", 6, false, ItemCategory::isMeleeWeapon),
    THUNDERLORD("thunderlord", "Thunderlord", 7, false, ItemCategory::isMeleeWeapon),
    VENOMOUS("venomous", "Venomous", 6, false, ItemCategory::isMeleeWeapon),
    SMOLDERING("smoldering", "Smoldering", 5, false, ItemCategory::isMeleeWeapon),
    MANA_STEAL("mana_steal", "Mana Steal", 3, false, ItemCategory::isMeleeWeapon),
    VICIOUS("vicious", "Vicious", 5, false, ItemCategory::isWeapon),
    CHAMPION("champion", "Champion", 10, false, ItemCategory::isMeleeWeapon),

    // Bow Enchants
    POWER("power", "Power", 7, false, ItemCategory::isBow),
    OVERLOAD("overload", "Overload", 5, false, ItemCategory::isBow),
    INFINITE_QUIVER("infinite_quiver", "Infinite Quiver", 10, false, ItemCategory::isBow),
    SNIPE("snipe", "Snipe", 4, false, ItemCategory::isBow),
    CUBISM("cubism", "Cubism", 6, false, ItemCategory::isBow),
    PIERCING("piercing", "Piercing", 1, false, ItemCategory::isBow),
    CHANCE("chance", "Chance", 5, false, ItemCategory::isBow),

    // Armor Enchants
    GROWTH("growth", "Growth", 7, false, ItemCategory::isArmor),
    PROTECTION("protection", "Protection", 7, false, ItemCategory::isArmor),
    REJUVENATE("rejuvenate", "Rejuvenate", 5, false, ItemCategory::isArmor),
    TRUE_PROTECTION("true_protection", "True Protection", 1, false, cat -> cat == ItemCategory.CHESTPLATE),

    // Ultimate Enchants
    SWARM("swarm", "Swarm", 5, true, ItemCategory::isMeleeWeapon),
    SOUL_EATER("soul_eater", "Soul Eater", 5, true, ItemCategory::isWeapon),
    ULTIMATE_WISE("ultimate_wise", "Ultimate Wise", 5, true, ItemCategory::isWeapon),
    CHIMERA("chimera", "Chimera", 5, true, ItemCategory::isMeleeWeapon),
    INFERNO("inferno", "Inferno", 5, true, ItemCategory::isMeleeWeapon),
    FATAL_TEMPO("fatal_tempo", "Fatal Tempo", 5, true, ItemCategory::isWeapon),
    LEGION("legion", "Legion", 5, true, ItemCategory::isArmor),
    LAST_STAND("last_stand", "Last Stand", 5, true, ItemCategory::isArmor),
    HABANERO_TACTICS("habanero_tactics", "Habanero Tactics", 5, true, ItemCategory::isArmor),
    DUPLEX("duplex", "Duplex", 5, true, ItemCategory::isBow);

    private static final double[] SHARPNESS_PCT = {5, 10, 15, 20, 30, 40, 50};
    private static final double[] POWER_PCT = {8, 16, 24, 32, 40, 50, 65};
    private static final double[] SMITE_PCT = {10, 20, 30, 40, 60, 80, 100};
    private static final double[] ENDER_SLAYER_PCT = {12, 24, 36, 48, 60, 80, 100};
    private static final double[] SMOLDERING_PCT = {5, 10, 15, 20, 30};
    private static final double[] GIANT_KILLER_RATE = {0.1, 0.2, 0.3, 0.4, 0.6, 0.9, 1.2};
    private static final double[] GIANT_KILLER_CAP = {5, 10, 15, 20, 30, 45, 65};
    private static final double[] PROSECUTE_RATE = {0.1, 0.2, 0.3, 0.4, 0.7, 1.0};
    private static final double[] EXECUTE_RATE = {0.2, 0.4, 0.6, 0.8, 1.0, 1.25};
    private static final double[] CRITICAL_STAT = {10, 20, 30, 40, 50, 70, 100};
    private static final double[] SYPHON_PCT = {0.2, 0.3, 0.4, 0.5, 0.6};
    private static final double[] MANA_STEAL_PCT = {0.2, 0.5, 0.8};
    private static final double[] LETHALITY_PCT = {1.2, 2.4, 3.6, 4.8, 6.0, 9.0};

    private final String id;
    private final String displayName;
    private final int maxLevel;
    private final boolean ultimate;
    private final Predicate<ItemCategory> applicablePredicate;

    Enchant(
            String id,
            String displayName,
            int maxLevel,
            boolean ultimate,
            Predicate<ItemCategory> applicablePredicate
    ) {
        this.id = id;
        this.displayName = displayName;
        this.maxLevel = maxLevel;
        this.ultimate = ultimate;
        this.applicablePredicate = applicablePredicate;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getMaxLevel() {
        return maxLevel;
    }

    public boolean isUltimate() {
        return ultimate;
    }

    public boolean isApplicableTo(ItemCategory category) {
        return category != null && applicablePredicate.test(category);
    }

    public int clampLevel(int level) {
        return Math.clamp(level, 0, maxLevel);
    }

    /**
     * Flat stats contributed directly by wearing or holding an item with this enchantment.
     */
    public StatBlock getFlatStats(int level) {
        int lvl = clampLevel(level);
        if (lvl <= 0) {
            return StatBlock.empty();
        }
        return switch (this) {
            case CRITICAL -> StatBlock.builder().set(Stat.CRIT_DAMAGE, CRITICAL_STAT[lvl - 1]).build();
            case VICIOUS -> StatBlock.builder().set(Stat.FEROCITY, lvl).build();
            case CHAMPION -> StatBlock.builder().set(Stat.COMBAT_WISDOM, lvl).build();
            case GROWTH -> StatBlock.builder().set(Stat.HEALTH, lvl * 15.0).build();
            case PROTECTION -> StatBlock.builder().set(Stat.DEFENSE, lvl * 4.0).build();
            case REJUVENATE -> StatBlock.builder().set(Stat.HEALTH_REGEN, lvl * 2.0).build();
            case TRUE_PROTECTION -> StatBlock.builder().set(Stat.TRUE_DEFENSE, 5.0).build();
            case OVERLOAD -> StatBlock.builder()
                    .set(Stat.CRIT_CHANCE, lvl)
                    .set(Stat.CRIT_DAMAGE, lvl)
                    .build();
            default -> StatBlock.empty();
        };
    }

    public double getSharpnessBonusPercent(int level) {
        int lvl = clampLevel(level);
        return lvl > 0 ? SHARPNESS_PCT[lvl - 1] : 0.0;
    }

    public double getSmiteBonusPercent(int level) {
        int lvl = clampLevel(level);
        return lvl > 0 ? SMITE_PCT[lvl - 1] : 0.0;
    }

    public double getEnderSlayerBonusPercent(int level) {
        int lvl = clampLevel(level);
        return lvl > 0 ? ENDER_SLAYER_PCT[lvl - 1] : 0.0;
    }

    public double getSmolderingBonusPercent(int level) {
        int lvl = clampLevel(level);
        return lvl > 0 ? SMOLDERING_PCT[lvl - 1] : 0.0;
    }

    public double getGiantKillerBonusPercent(int level, double playerMaxHp, double targetCurrentHp) {
        int lvl = clampLevel(level);
        if (lvl <= 0 || playerMaxHp <= 0.0 || targetCurrentHp <= playerMaxHp) {
            return 0.0;
        }
        double extraPercent = ((targetCurrentHp - playerMaxHp) / playerMaxHp) * 100.0;
        return Math.min(GIANT_KILLER_CAP[lvl - 1], extraPercent * GIANT_KILLER_RATE[lvl - 1]);
    }

    public double getProsecuteBonusPercent(int level, double targetCurrentHp, double targetMaxHp) {
        int lvl = clampLevel(level);
        if (lvl <= 0 || targetMaxHp <= 0.0) {
            return 0.0;
        }
        double hpPct = Math.clamp((targetCurrentHp / targetMaxHp) * 100.0, 0.0, 100.0);
        return hpPct * PROSECUTE_RATE[lvl - 1];
    }

    public double getExecuteBonusPercent(int level, double targetCurrentHp, double targetMaxHp) {
        int lvl = clampLevel(level);
        if (lvl <= 0 || targetMaxHp <= 0.0) {
            return 0.0;
        }
        double missingPct = Math.clamp(((targetMaxHp - targetCurrentHp) / targetMaxHp) * 100.0, 0.0, 100.0);
        return missingPct * EXECUTE_RATE[lvl - 1];
    }

    public double getSyphonHealAmount(int level, double playerMaxHp, double critDamage) {
        int lvl = clampLevel(level);
        if (lvl <= 0 || playerMaxHp <= 0.0) {
            return 0.0;
        }
        double cappedSteps = Math.min(1000.0, Math.max(0.0, critDamage)) / 100.0;
        return playerMaxHp * (SYPHON_PCT[lvl - 1] / 100.0) * cappedSteps;
    }

    public double getManaStealRestore(int level, double maxMana) {
        int lvl = clampLevel(level);
        if (lvl <= 0 || maxMana <= 0.0) {
            return 0.0;
        }
        return maxMana * (MANA_STEAL_PCT[lvl - 1] / 100.0);
    }

    public double getLethalityReductionPerStackPercent(int level) {
        int lvl = clampLevel(level);
        return lvl > 0 ? LETHALITY_PCT[lvl - 1] : 0.0;
    }

    public static double getUltimateWiseManaMultiplier(int level) {
        int clamped = Math.clamp(level, 0, ULTIMATE_WISE.maxLevel);
        return 1.0 - (clamped * 0.10);
    }

    public double getPowerBonusPercent(int level) {
        int lvl = clampLevel(level);
        return lvl > 0 ? POWER_PCT[lvl - 1] : 0.0;
    }

    public double getOverloadMegaCritMultiplier(int level) {
        int lvl = clampLevel(level);
        return 1.0 + (lvl * 0.10);
    }

    public double getInfiniteQuiverSaveChance(int level) {
        return clampLevel(level) * 0.03;
    }

    public double getSnipeBonusPercent(int level, double distanceBlocks) {
        int lvl = clampLevel(level);
        if (lvl <= 0 || distanceBlocks <= 0.0) {
            return 0.0;
        }
        return lvl * (distanceBlocks / 10.0);
    }

    public double getCubismBonusPercent(int level) {
        return clampLevel(level) * 10.0;
    }

    public double getDuplexArrowMultiplier(int level) {
        return clampLevel(level) * 0.04;
    }

    public static Enchant fromId(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        for (Enchant enchant : values()) {
            if (enchant.id.equalsIgnoreCase(id) || enchant.name().equalsIgnoreCase(id)) {
                return enchant;
            }
        }
        return null;
    }

    private static final int[] ROMAN_VALUES = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
    private static final String[] ROMAN_NUMERALS = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};

    public static String toRoman(int level) {
        if (level <= 0 || level >= 4000) {
            return Integer.toString(level);
        }
        StringBuilder sb = new StringBuilder();
        int remaining = level;
        for (int i = 0; i < ROMAN_VALUES.length && remaining > 0; i++) {
            while (remaining >= ROMAN_VALUES[i]) {
                sb.append(ROMAN_NUMERALS[i]);
                remaining -= ROMAN_VALUES[i];
            }
        }
        return sb.toString();
    }
}
