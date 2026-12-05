package catgirlclaude.slayersim.crafting;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ActionBarManager;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import catgirlclaude.slayersim.world.BreakableBlockManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Handles Carpentry Skill XP awards, level-up coin/health/SkyBlock XP rewards,
 * and Quick Crafting unlock checks (Carpentry III).
 */
public final class CarpentryManager {

    private static final double[] LEVEL_COINS = {
            0,
            100, 250, 500, 750, 1_000,
            2_000, 3_000, 4_000, 5_000, 7_500,
            10_000, 15_000, 20_000, 25_000, 30_000,
            40_000, 50_000, 60_000, 75_000, 100_000,
            125_000, 150_000, 175_000, 200_000, 225_000,
            250_000, 275_000, 300_000, 325_000, 350_000,
            375_000, 400_000, 425_000, 450_000, 475_000,
            500_000, 550_000, 600_000, 650_000, 700_000,
            750_000, 800_000, 850_000, 900_000, 1_000_000,
            1_000_000, 1_000_000, 1_000_000, 1_000_000, 1_000_000
    };

    private CarpentryManager() {
    }

    public static double getCoinsRewardForLevel(int level) {
        if (level <= 0) {
            return 0.0;
        }
        return LEVEL_COINS[Math.min(level, LEVEL_COINS.length - 1)];
    }

    public static int getSkyblockXpRewardForLevel(int level) {
        if (level <= 0) {
            return 0;
        }
        if (level <= 10) {
            return 5;
        }
        if (level <= 25) {
            return 10;
        }
        return 20;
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
            for (int lvl = oldLevel + 1; lvl <= newLevel; lvl++) {
                profile.addPurse(getCoinsRewardForLevel(lvl));
            }
            StatPipeline.invalidate(player.getUUID());
            sendLevelUpBanner(player, oldLevel, newLevel);
        }
    }

    private static void sendLevelUpBanner(ServerPlayer player, int oldLevel, int newLevel) {
        player.level().playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS,
                1.0f, 1.0f
        );
        String divider = "\u25AC".repeat(64);
        String oldRoman = oldLevel <= 0 ? "0" : Enchant.toRoman(oldLevel);
        String newRoman = Enchant.toRoman(newLevel);

        player.sendSystemMessage(Component.literal(divider).withStyle(ChatFormatting.DARK_AQUA));
        player.sendSystemMessage(MenuIcons.line(
                MenuIcons.bold("  SKILL LEVEL UP ", ChatFormatting.AQUA),
                MenuIcons.text("Carpentry ", ChatFormatting.DARK_AQUA),
                MenuIcons.text(oldRoman, ChatFormatting.DARK_GRAY),
                MenuIcons.text(SkyblockIcons.ARROW_RIGHT, ChatFormatting.DARK_GRAY),
                MenuIcons.text(newRoman, ChatFormatting.DARK_AQUA)
        ));
        player.sendSystemMessage(Component.empty());
        player.sendSystemMessage(MenuIcons.plain("  REWARDS", ChatFormatting.GREEN));
        player.sendSystemMessage(MenuIcons.line(
                MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                MenuIcons.text("1" + SkyblockIcons.HEALTH + " Health", ChatFormatting.RED)
        ));
        if (oldLevel < 3 && newLevel >= 3) {
            player.sendSystemMessage(MenuIcons.plain("    Access to Quick Crafting System", ChatFormatting.GREEN));
        }
        player.sendSystemMessage(MenuIcons.line(
                MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                MenuIcons.text(MenuIcons.formatStatNumber(getCoinsRewardForLevel(newLevel)) + " Coins", ChatFormatting.GOLD)
        ));
        player.sendSystemMessage(MenuIcons.line(
                MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                MenuIcons.text(getSkyblockXpRewardForLevel(newLevel) + " SkyBlock XP", ChatFormatting.AQUA)
        ));
        player.sendSystemMessage(Component.literal(divider).withStyle(ChatFormatting.DARK_AQUA));
    }
}
