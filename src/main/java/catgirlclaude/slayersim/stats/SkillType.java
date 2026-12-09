package catgirlclaude.slayersim.stats;

import catgirlclaude.slayersim.combat.CombatXpManager;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

/**
 * SkyBlock Skills supported in SlayerSim (including non-cosmetic core skills,
 * cosmetic skills, and Dungeoneering).
 */
public enum SkillType {
    COMBAT("combat", "Combat", 60, false, true),
    FARMING("farming", "Farming", 60, false, true),
    FISHING("fishing", "Fishing", 50, false, true),
    MINING("mining", "Mining", 60, false, true),
    FORAGING("foraging", "Foraging", 50, false, true),
    ENCHANTING("enchanting", "Enchanting", 60, false, true),
    ALCHEMY("alchemy", "Alchemy", 50, false, true),
    CARPENTRY("carpentry", "Carpentry", 50, false, true),
    TAMING("taming", "Taming", 60, false, true),
    HUNTING("hunting", "Hunting", 50, false, true),
    RUNECRAFTING("runecrafting", "Runecrafting", 25, true, false),
    SOCIAL("social", "Social", 25, true, false),
    DUNGEONEERING("dungeoneering", "Dungeoneering", 50, false, false);

    public static final Codec<SkillType> CODEC = Codec.STRING.comapFlatMap(
            SkillType::fromIdResult,
            SkillType::getId
    );

    private final String id;
    private final String displayName;
    private final int maxLevel;
    private final boolean cosmetic;
    private final boolean countsForSkillAverage;

    SkillType(String id, String displayName, int maxLevel, boolean cosmetic, boolean countsForSkillAverage) {
        this.id = id;
        this.displayName = displayName;
        this.maxLevel = maxLevel;
        this.cosmetic = cosmetic;
        this.countsForSkillAverage = countsForSkillAverage;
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

    public boolean isCosmetic() {
        return cosmetic;
    }

    public boolean countsForSkillAverage() {
        return countsForSkillAverage;
    }

    public int getLevelForXp(double totalXp) {
        return Math.min(maxLevel, CombatXpManager.getLevelForXp(Math.max(0.0, totalXp)));
    }

    public double getXpForLevel(int level) {
        int clamped = Math.clamp(level, 0, maxLevel);
        return CombatXpManager.getXpForLevel(clamped);
    }

    public double getOverflowXp(double totalXp) {
        return Math.max(0.0, totalXp - getXpForLevel(maxLevel));
    }

    public static SkillType fromId(String id) {
        if (id == null) {
            return null;
        }
        for (SkillType type : values()) {
            if (type.id.equalsIgnoreCase(id) || type.name().equalsIgnoreCase(id)) {
                return type;
            }
        }
        return null;
    }

    private static DataResult<SkillType> fromIdResult(String id) {
        SkillType type = fromId(id);
        return type != null
                ? DataResult.success(type)
                : DataResult.error(() -> "Unknown SkillType: " + id);
    }
}
