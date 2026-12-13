package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.List;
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
    FEATHER_FALLING("feather_falling", "Feather Falling", 10, false, cat -> cat == ItemCategory.BOOTS),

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
    private static final double[] THUNDERLORD_PCT = {8, 16, 24, 32, 40, 50, 60};
    private static final double[] INFERNO_MULT = {1.25, 1.5, 1.75, 2.0, 2.25};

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

    /**
     * Mutually exclusive non-ultimate enchantments that will be replaced if this enchantment
     * is applied through The Hex. Ultimate exclusivity is handled separately via {@link #isUltimate()}.
     */
    public List<Enchant> getConflicts() {
        return switch (this) {
            case SYPHON -> List.of(MANA_STEAL);
            case MANA_STEAL -> List.of(SYPHON);
            case EXECUTE -> List.of(PROSECUTE);
            case PROSECUTE -> List.of(EXECUTE);
            case FIRST_STRIKE -> List.of(TRIPLE_STRIKE);
            case TRIPLE_STRIKE -> List.of(FIRST_STRIKE);
            default -> List.of();
        };
    }

    /**
     * Returns Hypixel SkyBlock colored description lines for this enchantment at {@code level}.
     */
    public List<Component> getDescriptionLines(int level) {
        int lvl = Math.clamp(level, 1, maxLevel);
        return switch (this) {
            case SHARPNESS -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Increases melee damage dealt by ", ChatFormatting.GRAY),
                            MenuIcons.text(fmt(SHARPNESS_PCT[lvl - 1]) + "%", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case SMITE -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Increases damage dealt to ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.SKELETAL, ChatFormatting.WHITE)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("Skeletal", ChatFormatting.WHITE),
                            MenuIcons.text(", ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.WITHER + " Wither ", ChatFormatting.DARK_GRAY),
                            MenuIcons.text("and ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.UNDEAD + " Undead", ChatFormatting.DARK_GREEN)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("mobs by ", ChatFormatting.GRAY),
                            MenuIcons.text(fmt(SMITE_PCT[lvl - 1]) + "%", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case ENDER_SLAYER -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Increases damage dealt to ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.ENDER + " Ender", ChatFormatting.DARK_PURPLE)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("mobs by ", ChatFormatting.GRAY),
                            MenuIcons.text(fmt(ENDER_SLAYER_PCT[lvl - 1]) + "%", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case GIANT_KILLER -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Increases damage dealt by ", ChatFormatting.GRAY),
                            MenuIcons.text(fmt(GIANT_KILLER_RATE[lvl - 1]) + "% ", ChatFormatting.GREEN),
                            MenuIcons.text("for", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("each percent of extra health that", ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text("your target has above you up to ", ChatFormatting.GRAY),
                            MenuIcons.text(fmt(GIANT_KILLER_CAP[lvl - 1]) + "%", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case PROSECUTE -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Increases damage dealt by ", ChatFormatting.GRAY),
                            MenuIcons.text(fmt(PROSECUTE_RATE[lvl - 1]) + "% ", ChatFormatting.GREEN),
                            MenuIcons.text("for", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("each percent of health your target", ChatFormatting.GRAY),
                    MenuIcons.plain("has.", ChatFormatting.GRAY)
            );
            case EXECUTE -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Increases damage dealt by ", ChatFormatting.GRAY),
                            MenuIcons.text(fmt(EXECUTE_RATE[lvl - 1]) + "% ", ChatFormatting.GREEN),
                            MenuIcons.text("for", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("each percent of health missing on", ChatFormatting.GRAY),
                    MenuIcons.plain("your target.", ChatFormatting.GRAY)
            );
            case FIRST_STRIKE -> List.of(
                    MenuIcons.plain("Increases melee damage dealt by", ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text(fmt(25.0 * lvl) + "% ", ChatFormatting.GREEN),
                            MenuIcons.text("for the first hit on a mob.", ChatFormatting.GRAY)
                    )
            );
            case TRIPLE_STRIKE -> List.of(
                    MenuIcons.plain("Increases melee damage dealt by", ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text(fmt(10.0 * lvl) + "% ", ChatFormatting.GREEN),
                            MenuIcons.text("for the first three hits", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("on a mob.", ChatFormatting.GRAY)
            );
            case SYPHON -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Heals for ", ChatFormatting.GRAY),
                            MenuIcons.text(fmt(SYPHON_PCT[lvl - 1]) + "% ", ChatFormatting.GREEN),
                            MenuIcons.text("of your max ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.HEALTH + " Health", ChatFormatting.RED)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("per 100 ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.CRIT_DAMAGE + " Crit Damage ", ChatFormatting.BLUE),
                            MenuIcons.text("on critical", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("hits, up to 1,000 ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.CRIT_DAMAGE + " Crit Damage", ChatFormatting.BLUE),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case CRITICAL -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Increases ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.CRIT_DAMAGE + " Crit Damage ", ChatFormatting.BLUE),
                            MenuIcons.text("by ", ChatFormatting.GRAY),
                            MenuIcons.text(fmt(CRITICAL_STAT[lvl - 1]) + "%", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case LETHALITY -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Reduces the ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.DEFENSE + " Defense ", ChatFormatting.GREEN),
                            MenuIcons.text("of your", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("target by ", ChatFormatting.GRAY),
                            MenuIcons.text(fmt(LETHALITY_PCT[lvl - 1]) + "% ", ChatFormatting.GREEN),
                            MenuIcons.text("for ", ChatFormatting.GRAY),
                            MenuIcons.text("4s ", ChatFormatting.GOLD),
                            MenuIcons.text("each time you", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("hit them with melee. Stacks up to ", ChatFormatting.GRAY),
                            MenuIcons.text("4", ChatFormatting.GREEN)
                    ),
                    MenuIcons.plain("times.", ChatFormatting.GRAY)
            );
            case THUNDERLORD -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Every ", ChatFormatting.GRAY),
                            MenuIcons.text("3 ", ChatFormatting.RED),
                            MenuIcons.text("hits on a monster, strike", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("lightning, dealing ", ChatFormatting.GRAY),
                            MenuIcons.text(fmt(THUNDERLORD_PCT[lvl - 1]) + "% ", ChatFormatting.GREEN),
                            MenuIcons.text("of the hit's", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("damage.", ChatFormatting.GRAY)
            );
            case VENOMOUS -> List.of(
                    MenuIcons.plain("Reduces the target's walk speed by", ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text(fmt(2.0 * lvl) + "% ", ChatFormatting.GREEN),
                            MenuIcons.text("and deals ", ChatFormatting.GRAY),
                            MenuIcons.text("+" + fmt(0.2 * lvl) + "% ", ChatFormatting.DARK_GREEN),
                            MenuIcons.text("of your damage", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("per second per hit, stacking up to", ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text("40 ", ChatFormatting.GREEN),
                            MenuIcons.text("times.", ChatFormatting.GRAY)
                    )
            );
            case SMOLDERING -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Increases damage dealt to ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.INFERNAL, ChatFormatting.DARK_RED)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("Infernal", ChatFormatting.DARK_RED),
                            MenuIcons.text(" mobs by ", ChatFormatting.GRAY),
                            MenuIcons.text(fmt(SMOLDERING_PCT[lvl - 1]) + "%", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case MANA_STEAL -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Regain ", ChatFormatting.GRAY),
                            MenuIcons.text(fmt(MANA_STEAL_PCT[lvl - 1]) + "% ", ChatFormatting.AQUA),
                            MenuIcons.text("of your mana on hit.", ChatFormatting.GRAY)
                    )
            );
            case VICIOUS -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants ", ChatFormatting.GRAY),
                            MenuIcons.text("+" + lvl + SkyblockIcons.FEROCITY + " Ferocity", ChatFormatting.RED),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case CHAMPION -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants ", ChatFormatting.GRAY),
                            MenuIcons.text("+" + lvl + SkyblockIcons.WISDOM + " Combat Wisdom", ChatFormatting.DARK_AQUA),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case POWER -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Increases bow damage by ", ChatFormatting.GRAY),
                            MenuIcons.text(fmt(POWER_PCT[lvl - 1]) + "%", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case OVERLOAD -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Increases ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.CRIT_DAMAGE + " Crit Damage ", ChatFormatting.BLUE),
                            MenuIcons.text("by ", ChatFormatting.GRAY),
                            MenuIcons.text(lvl + "% ", ChatFormatting.GREEN),
                            MenuIcons.text("and", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text(SkyblockIcons.CRIT_CHANCE + " Crit Chance ", ChatFormatting.BLUE),
                            MenuIcons.text("by ", ChatFormatting.GRAY),
                            MenuIcons.text(lvl + "%", ChatFormatting.GREEN),
                            MenuIcons.text(". Having a", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("Crit Chance above ", ChatFormatting.GRAY),
                            MenuIcons.text("100% ", ChatFormatting.BLUE),
                            MenuIcons.text("grants a", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("chance to deal ", ChatFormatting.GRAY),
                            MenuIcons.text((10 * lvl) + "% ", ChatFormatting.GREEN),
                            MenuIcons.text("more damage.", ChatFormatting.GRAY)
                    )
            );
            case INFINITE_QUIVER -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Saves arrows ", ChatFormatting.GRAY),
                            MenuIcons.text((3 * lvl) + "% ", ChatFormatting.GREEN),
                            MenuIcons.text("of the time", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("when you fire your bow.", ChatFormatting.GRAY)
            );
            case SNIPE -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Arrows deal ", ChatFormatting.GRAY),
                            MenuIcons.text("+" + lvl + "% ", ChatFormatting.GREEN),
                            MenuIcons.text("damage for", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("every ", ChatFormatting.GRAY),
                            MenuIcons.text("10 ", ChatFormatting.GREEN),
                            MenuIcons.text("blocks travelled.", ChatFormatting.GRAY)
                    )
            );
            case CUBISM -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Increases damage dealt to ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.CUBIC + " Cubic", ChatFormatting.GREEN)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("mobs by ", ChatFormatting.GRAY),
                            MenuIcons.text((10 * lvl) + "%", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case PIERCING -> List.of(
                    MenuIcons.plain("Arrows travel through enemies.", ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text("The extra targets hit take ", ChatFormatting.GRAY),
                            MenuIcons.text("25%", ChatFormatting.GREEN)
                    ),
                    MenuIcons.plain("of the damage.", ChatFormatting.GRAY)
            );
            case CHANCE -> List.of(
                    MenuIcons.plain("Increases the chance of a", ChatFormatting.GRAY),
                    MenuIcons.plain("monster dropping an item by", ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text((15 * lvl) + "%", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case GROWTH -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants ", ChatFormatting.GRAY),
                            MenuIcons.text("+" + (15 * lvl) + " ", ChatFormatting.GREEN),
                            MenuIcons.text(SkyblockIcons.HEALTH + " Health", ChatFormatting.RED),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case PROTECTION -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants ", ChatFormatting.GRAY),
                            MenuIcons.text("+" + (4 * lvl) + SkyblockIcons.DEFENSE + " Defense", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case REJUVENATE -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants ", ChatFormatting.GRAY),
                            MenuIcons.text("+" + (2 * lvl) + SkyblockIcons.HEALTH_REGEN + " Health Regen", ChatFormatting.RED),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case TRUE_PROTECTION -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants ", ChatFormatting.GRAY),
                            MenuIcons.text("+5" + SkyblockIcons.TRUE_DEFENSE + " True Defense", ChatFormatting.WHITE),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case FEATHER_FALLING -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Increases how high you can fall", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("before taking fall damage by ", ChatFormatting.GRAY),
                            MenuIcons.text(lvl + " ", ChatFormatting.GREEN),
                            MenuIcons.text("and", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("reduces fall damage by ", ChatFormatting.GRAY),
                            MenuIcons.text((5 * lvl) + "%", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case SWARM -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Increases your damage by ", ChatFormatting.GRAY),
                            MenuIcons.text((2 * lvl) + "% ", ChatFormatting.RED),
                            MenuIcons.text("for", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("each enemy within ", ChatFormatting.GRAY),
                            MenuIcons.text("10 ", ChatFormatting.YELLOW),
                            MenuIcons.text("blocks. Maximum", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("of ", ChatFormatting.GRAY),
                            MenuIcons.text("10 ", ChatFormatting.RED),
                            MenuIcons.text("enemies.", ChatFormatting.GRAY)
                    )
            );
            case SOUL_EATER -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Your weapon gains ", ChatFormatting.GRAY),
                            MenuIcons.text((2 * lvl) + "x ", ChatFormatting.RED),
                            MenuIcons.text("the Mob", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("Damage of the latest monster killed", ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text("and adds it as ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.STRENGTH + " Strength ", ChatFormatting.RED),
                            MenuIcons.text("on your", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("next critical hit. ", ChatFormatting.GRAY),
                            MenuIcons.text("(Max 5k outside", ChatFormatting.DARK_GRAY)
                    ),
                    MenuIcons.plain("Dungeons).", ChatFormatting.DARK_GRAY)
            );
            case ULTIMATE_WISE -> List.of(
                    MenuIcons.plain("Reduces the ability mana cost of this", ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text("item by ", ChatFormatting.GRAY),
                            MenuIcons.text((10 * lvl) + "%", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case CHIMERA -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Copies ", ChatFormatting.GRAY),
                            MenuIcons.text((20 * lvl) + "% ", ChatFormatting.GREEN),
                            MenuIcons.text("of your active pet's stats.", ChatFormatting.GRAY)
                    )
            );
            case INFERNO -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Every ", ChatFormatting.GRAY),
                            MenuIcons.text("10th ", ChatFormatting.RED),
                            MenuIcons.text("hit on a mob traps it for", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("5s ", ChatFormatting.RED),
                            MenuIcons.text("and deals ", ChatFormatting.GRAY),
                            MenuIcons.text(fmt(INFERNO_MULT[lvl - 1]) + "x ", ChatFormatting.RED),
                            MenuIcons.text("of that hit's", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("damage over the trap duration.", ChatFormatting.GRAY)
            );
            case FATAL_TEMPO -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Attacking increases your ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.FEROCITY + " Ferocity", ChatFormatting.RED)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("by ", ChatFormatting.GRAY),
                            MenuIcons.text((10 * lvl) + "% ", ChatFormatting.RED),
                            MenuIcons.text("per hit, capped at ", ChatFormatting.GRAY),
                            MenuIcons.text("200% ", ChatFormatting.RED),
                            MenuIcons.text("for 3", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("seconds after your last attack.", ChatFormatting.GRAY)
            );
            case LEGION -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Increases all ", ChatFormatting.GRAY),
                            MenuIcons.text("Combat ", ChatFormatting.RED),
                            MenuIcons.text("stats and ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.MAGIC_FIND, ChatFormatting.AQUA)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("Magic Find ", ChatFormatting.AQUA),
                            MenuIcons.text("by ", ChatFormatting.GRAY),
                            MenuIcons.text(fmt(0.07 * lvl) + "% ", ChatFormatting.YELLOW),
                            MenuIcons.text("per player within", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("30 ", ChatFormatting.AQUA),
                            MenuIcons.text("blocks of you, up to ", ChatFormatting.GRAY),
                            MenuIcons.text("20 ", ChatFormatting.RED),
                            MenuIcons.text("players.", ChatFormatting.GRAY)
                    )
            );
            case LAST_STAND -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("When falling below ", ChatFormatting.GRAY),
                            MenuIcons.text("40% " + SkyblockIcons.HEALTH + " Health", ChatFormatting.RED),
                            MenuIcons.text(":", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("- ", ChatFormatting.DARK_GRAY),
                            MenuIcons.text("Gain ", ChatFormatting.GRAY),
                            MenuIcons.text("+" + fmt(2.5 * lvl) + "% " + SkyblockIcons.DEFENSE + " Defense ", ChatFormatting.GREEN),
                            MenuIcons.text("for ", ChatFormatting.GRAY),
                            MenuIcons.text("10s", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("- ", ChatFormatting.DARK_GRAY),
                            MenuIcons.text("Regen ", ChatFormatting.GRAY),
                            MenuIcons.text((2 * lvl) + SkyblockIcons.VITALITY + " Vitality", ChatFormatting.DARK_RED),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case HABANERO_TACTICS -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Heal ", ChatFormatting.GRAY),
                            MenuIcons.text("+" + fmt(1.5 * lvl) + "% ", ChatFormatting.GREEN),
                            MenuIcons.text("more from wands.", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("Deal ", ChatFormatting.GRAY),
                            MenuIcons.text("+" + (5 * lvl) + "% damage ", ChatFormatting.RED),
                            MenuIcons.text("against ", ChatFormatting.GRAY),
                            MenuIcons.text("Slayer Bosses", ChatFormatting.DARK_RED)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("with ", ChatFormatting.GRAY),
                            MenuIcons.text("Slayer Weapons", ChatFormatting.DARK_RED),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case DUPLEX -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Shoot a second arrow dealing ", ChatFormatting.GRAY),
                            MenuIcons.text((4 * lvl) + "% ", ChatFormatting.RED),
                            MenuIcons.text("of", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("the first arrow's damage.", ChatFormatting.GRAY)
            );
        };
    }

    private static String fmt(double value) {
        return MenuIcons.formatStatNumber(value);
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
