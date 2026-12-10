package catgirlclaude.slayersim.slayer;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.SkyblockLevelNotifier;
import catgirlclaude.slayersim.stats.SkyblockLevelRewards;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.List;

/**
 * Announces Hypixel SkyBlock Slayer level-ups, refreshes cached stats,
 * and bridges newly unlocked SkyBlock XP into {@link SkyblockLevelNotifier}.
 */
public final class SlayerLevelUpNotifier {

    private static final String CHAT_INDENT = "    ";

    private SlayerLevelUpNotifier() {
    }

    public static void onSlayerLevelUp(
            ServerPlayer player,
            SkyblockProfile profile,
            SlayerType type,
            int oldLevel,
            int newLevel
    ) {
        if (player == null || profile == null || type == null || newLevel <= oldLevel) {
            return;
        }
        StatPipeline.invalidate(player.getUUID());
        player.level().playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS,
                1.0f, 1.0f
        );

        for (Component line : buildLevelUpMessages(type, oldLevel, newLevel)) {
            player.sendSystemMessage(line);
        }

        int gainedSbXp = SkyblockLevelRewards.sumSlayerSkyblockXp(oldLevel, newLevel);
        if (gainedSbXp > 0) {
            int newTotal = SkyblockLevelRewards.computeSkyblockXp(profile);
            int oldTotal = Math.max(0, newTotal - gainedSbXp);
            SkyblockLevelNotifier.onSkyblockXpGained(player, profile, oldTotal, newTotal, type.getDisplayName() + " LVL " + newLevel);
        }
    }

    public static List<Component> buildLevelUpMessages(SlayerType type, int oldLevel, int newLevel) {
        if (type == null || newLevel <= oldLevel) {
            return List.of();
        }
        List<Component> lines = new ArrayList<>();
        lines.add(MenuIcons.line(
                MenuIcons.text("  ", ChatFormatting.GOLD),
                MenuIcons.bold("SLAYER LVL UP! ", ChatFormatting.GOLD),
                MenuIcons.text(type.getDisplayName() + " ", ChatFormatting.DARK_PURPLE),
                MenuIcons.text("LVL " + oldLevel + SkyblockIcons.ARROW_RIGHT, ChatFormatting.DARK_GRAY),
                MenuIcons.text(Integer.toString(newLevel), ChatFormatting.GOLD)
        ));

        List<Component> rewards = new ArrayList<>();
        for (int lvl = oldLevel + 1; lvl <= newLevel; lvl++) {
            SlayerRewards.LevelRewardDef def = SlayerRewards.getLevelReward(type, lvl);
            if (def != null) {
                rewards.addAll(SlayerRewards.buildRewardLines(type, def, CHAT_INDENT));
            }
        }
        if (!rewards.isEmpty()) {
            lines.add(MenuIcons.bold("  REWARDS:", ChatFormatting.GREEN));
            lines.addAll(rewards);
        }
        return lines;
    }
}
