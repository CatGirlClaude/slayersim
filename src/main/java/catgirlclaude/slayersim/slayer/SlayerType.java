package catgirlclaude.slayersim.slayer;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import java.util.Arrays;

/**
 * Supported Slayer bosses in SlayerSim.
 */
public enum SlayerType {
    ZOMBIE("zombie", "Zombie Slayer", "Revenant Horror"),
    SPIDER("spider", "Spider Slayer", "Tarantula Broodfather"),
    WOLF("wolf", "Wolf Slayer", "Sven Packmaster"),
    ENDERMAN("enderman", "Enderman Slayer", "Voidgloom Seraph"),
    BLAZE("blaze", "Blaze Slayer", "Inferno Demonlord");

    /**
     * Cumulative Slayer XP required for levels 1 through 9 (verified for Enderman & Blaze Slayer).
     */
    private static final long[] LEVEL_XP_THRESHOLDS = {
            5L,
            15L,
            200L,
            1_000L,
            5_000L,
            20_000L,
            100_000L,
            400_000L,
            1_000_000L
    };

    public static final Codec<SlayerType> CODEC = Codec.STRING.comapFlatMap(
            SlayerType::fromIdResult,
            SlayerType::getId
    );

    private final String id;
    private final String displayName;
    private final String bossName;

    SlayerType(String id, String displayName, String bossName) {
        this.id = id;
        this.displayName = displayName;
        this.bossName = bossName;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getBossName() {
        return bossName;
    }

    public int getLevelForXp(long xp) {
        long clamped = Math.max(0L, xp);
        int level = 0;
        for (long threshold : LEVEL_XP_THRESHOLDS) {
            if (clamped >= threshold) {
                level++;
            } else {
                break;
            }
        }
        return level;
    }

    public long getXpForLevel(int level) {
        if (level <= 0) {
            return 0L;
        }
        if (level > LEVEL_XP_THRESHOLDS.length) {
            return LEVEL_XP_THRESHOLDS[LEVEL_XP_THRESHOLDS.length - 1];
        }
        return LEVEL_XP_THRESHOLDS[level - 1];
    }

    public static SlayerType fromId(String id) {
        if (id == null) {
            return null;
        }
        for (SlayerType type : values()) {
            if (type.id.equalsIgnoreCase(id) || type.name().equalsIgnoreCase(id)) {
                return type;
            }
        }
        return null;
    }

    private static DataResult<SlayerType> fromIdResult(String id) {
        SlayerType type = fromId(id);
        if (type == null) {
            return DataResult.error(() -> "Unknown SlayerType '" + id + "', expected one of " + Arrays.toString(values()));
        }
        return DataResult.success(type);
    }
}
