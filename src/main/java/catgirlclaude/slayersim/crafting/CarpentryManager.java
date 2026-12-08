package catgirlclaude.slayersim.crafting;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.SkillLevelUpNotifier;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.ui.ActionBarManager;
import catgirlclaude.slayersim.world.BreakableBlockManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Handles Carpentry Skill XP awards, level-up coin/health/SkyBlock XP rewards,
 * and Quick Crafting unlock checks (Carpentry III).
 */
public final class CarpentryManager {

    private CarpentryManager() {
    }

    public static double getCoinsRewardForLevel(int level) {
        return SkillLevelUpNotifier.getCoinsRewardForLevel(SkillType.CARPENTRY, level);
    }

    public static int getSkyblockXpRewardForLevel(int level) {
        return SkillLevelUpNotifier.getSkyblockXpRewardForLevel(SkillType.CARPENTRY, level);
    }

    public static int computeTotalSkyblockXp(int carpentryLevel) {
        int clamped = Math.clamp(carpentryLevel, 0, SkillType.CARPENTRY.getMaxLevel());
        int total = 0;
        for (int lvl = 1; lvl <= clamped; lvl++) {
            total += getSkyblockXpRewardForLevel(lvl);
        }
        return total;
    }

    public static double getHealthBonusForLevel(int carpentryLevel) {
        return Math.clamp(carpentryLevel, 0, SkillType.CARPENTRY.getMaxLevel());
    }

    public static boolean isQuickCraftingUnlocked(SkyblockProfile profile) {
        if (profile == null) {
            return false;
        }
        return profile.isSandboxMode() || profile.getSkillLevel(SkillType.CARPENTRY) >= 3;
    }

    public static void awardCraftXp(ServerPlayer player, SkyblockRecipe recipe, int crafts) {
        if (player == null || recipe == null || crafts <= 0) {
            return;
        }
        double perCraft = recipe.computeCarpentryXp();
        if (perCraft <= 0.0) {
            return;
        }
        double totalGained = perCraft * crafts;
        SkyblockProfile profile = ProfileManager.getProfile(player);
        int oldLevel = profile.getSkillLevel(SkillType.CARPENTRY);
        profile.addSkillXp(SkillType.CARPENTRY, totalGained);
        int newLevel = profile.getSkillLevel(SkillType.CARPENTRY);
        double totalSkillXp = profile.getSkillXp(SkillType.CARPENTRY);

        player.level().playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS,
                0.35f, 1.45f
        );
        ActionBarManager.showAbilityNotice(
                player,
                BreakableBlockManager.formatSkillXpNotice(SkillType.CARPENTRY, totalGained, totalSkillXp),
                30
        );

        if (newLevel > oldLevel) {
            SkillLevelUpNotifier.onSkillLevelUp(player, profile, SkillType.CARPENTRY, oldLevel, newLevel);
        }
    }
}
