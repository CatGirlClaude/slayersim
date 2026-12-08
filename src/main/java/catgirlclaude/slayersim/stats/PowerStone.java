package catgirlclaude.slayersim.stats;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemRequirement;

import java.util.EnumMap;
import java.util.Map;

/**
 * Maxwell Accessory Powers (Thaumaturgy) with wiki-aligned base power weights
 * and static Unique Power Bonuses.
 */
public enum PowerStone {
    NONE("none", "No Power", "None", "Starter Power", 0, Map.of(), StatBlock.empty(), null),

    HURTFUL("hurtful", "Hurtful", "Magma Urchin", "Master Stone Power", 25,
            Map.of(Stat.STRENGTH, 6.0, Stat.CRIT_DAMAGE, 24.0),
            StatBlock.builder().set(Stat.BONUS_ATTACK_SPEED, 15.0).build(),
            "+15 Attack Speed"),

    SILKY("silky", "Silky", "Luxurious Spool", "Intermediate Stone Power", 15,
            Map.of(Stat.CRIT_DAMAGE, 28.5, Stat.SPEED, 1.5),
            StatBlock.builder().set(Stat.BONUS_ATTACK_SPEED, 5.0).build(),
            "+5 Attack Speed"),

    BLOODY("bloody", "Bloody", "Beating Heart", "Advanced Stone Power", 20,
            Map.of(Stat.STRENGTH, 13.5, Stat.CRIT_DAMAGE, 13.5, Stat.INTELLIGENCE, 3.0),
            StatBlock.builder().set(Stat.BONUS_ATTACK_SPEED, 10.0).build(),
            "+10 Attack Speed"),

    SCORCHING("scorching", "Scorching", "Scorched Books", "Marvelous Stone Power", 35,
            Map.of(Stat.STRENGTH, 10.5, Stat.CRIT_DAMAGE, 12.0, Stat.BONUS_ATTACK_SPEED, 9.0),
            StatBlock.builder().set(Stat.FEROCITY, 7.0).build(),
            "+7 Ferocity"),

    SIGHTED("sighted", "Sighted", "Ender Monocle", "Intermediate Stone Power", 15,
            Map.of(Stat.INTELLIGENCE, 30.0),
            StatBlock.builder().set(Stat.ABILITY_DAMAGE, 3.0).build(),
            "+3 Ability Damage"),

    ITCHY("itchy", "Itchy", "Furball", "Advanced Stone Power", 20,
            Map.of(Stat.STRENGTH, 9.0, Stat.CRIT_DAMAGE, 9.0, Stat.BONUS_ATTACK_SPEED, 9.0, Stat.SPEED, 3.0),
            StatBlock.builder().set(Stat.STRENGTH, 15.0).set(Stat.CRIT_DAMAGE, 15.0).build(),
            "+15 Strength, +15 Crit Damage"),

    SLENDER("slender", "Slender", "Hazmat Enderman", "Grandiose Stone Power", 30,
            Map.of(
                    Stat.HEALTH, 7.5,
                    Stat.DEFENSE, 7.5,
                    Stat.STRENGTH, 3.75,
                    Stat.CRIT_DAMAGE, 3.75,
                    Stat.INTELLIGENCE, 3.75,
                    Stat.BONUS_ATTACK_SPEED, 3.75,
                    Stat.SPEED, 1.5
            ),
            StatBlock.builder().set(Stat.DEFENSE, 100.0).set(Stat.STRENGTH, 50.0).build(),
            "+100 Defense, +50 Strength"),

    FORTUITOUS("fortuitous", "Fortuitous", "Starter Power", "Starter Power", 0,
            Map.of(Stat.CRIT_CHANCE, 15.0, Stat.STRENGTH, 6.0, Stat.CRIT_DAMAGE, 6.0, Stat.HEALTH, 1.5, Stat.DEFENSE, 1.5),
            StatBlock.empty(),
            null),

    SHADED("shaded", "Shaded", "Dark Orb", "Advanced Stone Power", 20,
            Map.of(Stat.STRENGTH, 6.0, Stat.CRIT_DAMAGE, 22.5, Stat.SPEED, 1.5),
            StatBlock.builder().set(Stat.BONUS_ATTACK_SPEED, 3.0).set(Stat.FEROCITY, 3.0).build(),
            "+3 Attack Speed, +3 Ferocity"),

    SWEET("sweet", "Sweet", "Starter Power", "Intermediate Stone Power", 0,
            Map.of(Stat.HEALTH, 13.5, Stat.DEFENSE, 13.5, Stat.SPEED, 3.0),
            StatBlock.builder().set(Stat.SPEED, 5.0).build(),
            "+5 Speed"),

    WARRIOR("warrior", "Warrior", "Starter Power", "Starter Power", 0,
            Map.of(Stat.HEALTH, 4.5, Stat.DEFENSE, 1.5, Stat.STRENGTH, 10.5, Stat.CRIT_CHANCE, 4.5, Stat.CRIT_DAMAGE, 9.0),
            StatBlock.empty(),
            null);

    private final String id;
    private final String displayName;
    private final String stoneName;
    private final String tierSubtitle;
    private final int requiredCombatLevel;
    private final Map<Stat, Double> basePowers;
    private final StatBlock uniqueBonus;
    private final String uniqueBonusDescription;

    PowerStone(
            String id,
            String displayName,
            String stoneName,
            String tierSubtitle,
            int requiredCombatLevel,
            Map<Stat, Double> basePowers,
            StatBlock uniqueBonus,
            String uniqueBonusDescription
    ) {
        this.id = id;
        this.displayName = displayName;
        this.stoneName = stoneName;
        this.tierSubtitle = tierSubtitle;
        this.requiredCombatLevel = requiredCombatLevel;
        EnumMap<Stat, Double> map = new EnumMap<>(Stat.class);
        map.putAll(basePowers);
        this.basePowers = Map.copyOf(map);
        this.uniqueBonus = uniqueBonus;
        this.uniqueBonusDescription = uniqueBonusDescription;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getStoneName() {
        return stoneName;
    }

    public String getTierSubtitle() {
        return tierSubtitle;
    }

    public int getRequiredCombatLevel() {
        return requiredCombatLevel;
    }

    public ItemRequirement getRequirement() {
        return requiredCombatLevel > 0 ? ItemRequirement.skill(SkillType.COMBAT, requiredCombatLevel) : null;
    }

    public boolean meetsRequirement(SkyblockProfile profile) {
        ItemRequirement req = getRequirement();
        return req == null || req.isMet(profile);
    }

    public Map<Stat, Double> getBasePowers() {
        return basePowers;
    }

    public StatBlock getUniqueBonus() {
        return uniqueBonus;
    }

    public String getUniqueBonusDescription() {
        return uniqueBonusDescription;
    }

    /**
     * Computes scaled Power stats (excluding the static Unique Power Bonus) for GUI display.
     */
    public StatBlock computeScaledBaseStats(int magicalPower) {
        if (this == NONE) {
            return StatBlock.empty();
        }
        double statsMult = MagicalPower.computeStatsMultiplier(magicalPower);
        StatBlock.Builder builder = StatBlock.builder();
        for (Map.Entry<Stat, Double> entry : basePowers.entrySet()) {
            Stat stat = entry.getKey();
            double value = Math.round(entry.getValue() * MagicalPower.statMultiplierFor(stat) * statsMult);
            if (value > 0.0) {
                builder.add(stat, value);
            }
        }
        return builder.build();
    }

    /**
     * Computes scaled Power stats + static Unique Power Bonus for the given Magical Power.
     */
    public StatBlock computeStats(int magicalPower) {
        if (this == NONE) {
            return StatBlock.empty();
        }
        StatBlock.Builder builder = StatBlock.builder();
        builder.addAll(computeScaledBaseStats(magicalPower));
        builder.addAll(uniqueBonus);
        return builder.build();
    }

    public static PowerStone fromId(String id) {
        if (id == null || id.isEmpty()) {
            return NONE;
        }
        for (PowerStone stone : values()) {
            if (stone.id.equalsIgnoreCase(id) || stone.name().equalsIgnoreCase(id)) {
                return stone;
            }
        }
        return NONE;
    }
}
