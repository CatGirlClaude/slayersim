package catgirlclaude.slayersim.slayer;

import catgirlclaude.slayersim.data.SkyblockProfile;
import net.minecraft.ChatFormatting;

import java.util.List;

/**
 * Tabular Hypixel SkyBlock Slayer boss tier specifications (HP, DPS, Combat XP to spawn,
 * coin cost, Slayer XP reward, hitshield hits, and fight time limit).
 */
public record SlayerTierDef(
        SlayerType type,
        int tier,
        String roman,
        ChatFormatting color,
        String difficulty,
        double maxHealth,
        double dps,
        double combatXpRequired,
        long baseCost,
        long slayerXpReward,
        int hitshieldHits,
        int timeLimitSeconds
) {

    private static final List<SlayerTierDef> ENDERMAN_TIERS = List.of(
            new SlayerTierDef(SlayerType.ENDERMAN, 1, "I", ChatFormatting.GREEN, "Beginner",
                    300_000.0, 800.0, 2_750.0, 2_000L, 5L, 15, 180),
            new SlayerTierDef(SlayerType.ENDERMAN, 2, "II", ChatFormatting.YELLOW, "Strong",
                    12_000_000.0, 2_720.0, 6_600.0, 7_500L, 25L, 30, 180),
            new SlayerTierDef(SlayerType.ENDERMAN, 3, "III", ChatFormatting.RED, "Challenging",
                    50_000_000.0, 7_650.0, 11_000.0, 20_000L, 100L, 60, 180),
            new SlayerTierDef(SlayerType.ENDERMAN, 4, "IV", ChatFormatting.DARK_RED, "Guaranteed Doom",
                    210_000_000.0, 11_000.0, 22_000.0, 50_000L, 500L, 100, 180)
    );

    private static final List<SlayerTierDef> BLAZE_TIERS = List.of(
            new SlayerTierDef(SlayerType.BLAZE, 1, "I", ChatFormatting.GREEN, "Beginner",
                    2_500_000.0, 1_500.0, 6_000.0, 2_000L, 5L, 0, 240),
            new SlayerTierDef(SlayerType.BLAZE, 2, "II", ChatFormatting.YELLOW, "Strong",
                    25_000_000.0, 5_500.0, 14_400.0, 7_500L, 25L, 0, 240),
            new SlayerTierDef(SlayerType.BLAZE, 3, "III", ChatFormatting.RED, "Challenging",
                    75_000_000.0, 13_000.0, 18_000.0, 20_000L, 100L, 0, 240),
            new SlayerTierDef(SlayerType.BLAZE, 4, "IV", ChatFormatting.DARK_RED, "Guaranteed Doom",
                    150_000_000.0, 24_000.0, 28_000.0, 50_000L, 500L, 0, 240)
    );

    public static List<SlayerTierDef> getTiers(SlayerType type) {
        if (type == SlayerType.ENDERMAN) {
            return ENDERMAN_TIERS;
        }
        if (type == SlayerType.BLAZE) {
            return BLAZE_TIERS;
        }
        return List.of();
    }

    public static SlayerTierDef get(SlayerType type, int tier) {
        for (SlayerTierDef def : getTiers(type)) {
            if (def.tier() == tier) {
                return def;
            }
        }
        return null;
    }

    /**
     * Computes the coin cost to start this tier, applying the 4% Slayer Bonus Reward
     * discount when Zombie, Spider, and Wolf Slayers are all at least Level 7.
     */
    public long computeStartCost(SkyblockProfile profile) {
        if (SlayerRewards.hasSlayerBonusLvl7(profile)) {
            return Math.round(baseCost * 0.96);
        }
        return baseCost;
    }

    public String bossTitle() {
        return type.getBossName() + " " + roman;
    }
}
