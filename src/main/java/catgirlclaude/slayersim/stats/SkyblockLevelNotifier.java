package catgirlclaude.slayersim.stats;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.ui.ActionBarManager;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.TabListManager;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles Hypixel SkyBlock XP gain feedback (action bar + experience/pling chimes)
 * and SkyBlock Level Up chat announcement banners.
 */
public final class SkyblockLevelNotifier {

    private static final String DIVIDER = "\u25AC".repeat(64);
    private static final String CHAT_INDENT = "    ";
    public static final int XP_ACTION_BAR_TICKS = 60;

    private SkyblockLevelNotifier() {
    }

    /**
     * Notifies the player when SkyBlock XP is earned: invalidates stats, displays the
     * base-game action bar notice, plays the SkyBlock XP chime (or level-up fanfare),
     * and sends the SkyBlock Level Up chat banner if a level boundary was crossed.
     */
    public static void onSkyblockXpGained(
            ServerPlayer player,
            SkyblockProfile profile,
            int oldTotalXp,
            int newTotalXp,
            String sourceReason
    ) {
        if (player == null || profile == null || newTotalXp <= oldTotalXp) {
            return;
        }
        int gained = newTotalXp - oldTotalXp;
        int oldLevel = Math.max(0, oldTotalXp) / SkyblockLevelRewards.XP_PER_LEVEL;
        int newLevel = newTotalXp / SkyblockLevelRewards.XP_PER_LEVEL;

        StatPipeline.invalidate(player.getUUID());
        ActionBarManager.showAbilityNotice(
                player,
                buildXpGainActionBar(gained, sourceReason, newTotalXp),
                XP_ACTION_BAR_TICKS
        );

        if (newLevel > oldLevel) {
            player.level().playSound(
                    null,
                    player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_LEVELUP,
                    SoundSource.PLAYERS,
                    1.0f, 0.85f
            );
            player.level().playSound(
                    null,
                    player.getX(), player.getY(), player.getZ(),
                    SoundEvents.NOTE_BLOCK_PLING.value(),
                    SoundSource.PLAYERS,
                    0.6f, 2.0f
            );
            for (Component line : buildLevelUpMessages(oldLevel, newLevel)) {
                player.sendSystemMessage(line);
            }
            TabListManager.updatePlayer(player);
        } else {
            player.level().playSound(
                    null,
                    player.getX(), player.getY(), player.getZ(),
                    SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.PLAYERS,
                    0.65f, 1.0f
            );
            player.level().playSound(
                    null,
                    player.getX(), player.getY(), player.getZ(),
                    SoundEvents.NOTE_BLOCK_PLING.value(),
                    SoundSource.PLAYERS,
                    0.45f, 1.8f
            );
        }
    }

    /**
     * Builds the base-game SkyBlock XP action bar notice:
     * {@code §b+<gained> SkyBlock XP §7(<reason>) §b(<progress>/100)}.
     */
    public static Component buildXpGainActionBar(int gainedXp, String sourceReason, int newTotalXp) {
        int clampedGained = Math.max(0, gainedXp);
        int clampedTotal = Math.max(0, newTotalXp);
        int oldTotal = Math.max(0, clampedTotal - clampedGained);
        int oldLevel = oldTotal / SkyblockLevelRewards.XP_PER_LEVEL;
        int newLevel = clampedTotal / SkyblockLevelRewards.XP_PER_LEVEL;

        int progress = (clampedTotal > 0
                && clampedTotal % SkyblockLevelRewards.XP_PER_LEVEL == 0
                && newLevel > oldLevel)
                ? SkyblockLevelRewards.XP_PER_LEVEL
                : (clampedTotal % SkyblockLevelRewards.XP_PER_LEVEL);

        MutableComponent line = Component.literal("+" + clampedGained + " SkyBlock XP ")
                .withStyle(ChatFormatting.AQUA);
        if (sourceReason != null && !sourceReason.isBlank()) {
            line.append(Component.literal("(" + sourceReason + ") ").withStyle(ChatFormatting.GRAY));
        }
        line.append(Component.literal("(" + progress + "/" + SkyblockLevelRewards.XP_PER_LEVEL + ")")
                .withStyle(ChatFormatting.AQUA));
        return line;
    }

    /**
     * Builds the exact multi-line Hypixel SkyBlock Level Up chat announcement banner.
     */
    public static List<Component> buildLevelUpMessages(int oldLevel, int newLevel) {
        int clampedOld = Math.max(0, oldLevel);
        if (newLevel <= clampedOld || newLevel <= 0) {
            return List.of();
        }

        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(DIVIDER).withStyle(ChatFormatting.DARK_AQUA));

        MutableComponent header = MenuIcons.line(
                MenuIcons.text("  ", ChatFormatting.DARK_AQUA),
                MenuIcons.bold("SKYBLOCK LEVEL UP ", ChatFormatting.DARK_AQUA),
                MenuIcons.text("Level ", ChatFormatting.AQUA),
                MenuIcons.text(clampedOld + SkyblockIcons.ARROW_RIGHT, ChatFormatting.DARK_GRAY),
                MenuIcons.text(Integer.toString(newLevel), MenuIcons.skyblockLevelColor(newLevel))
        );
        header.withStyle(s -> s
                .withClickEvent(new ClickEvent.RunCommand("/levels"))
                .withHoverEvent(new HoverEvent.ShowText(MenuIcons.plain("Click to view your SkyBlock Level!", ChatFormatting.YELLOW))));
        lines.add(header);

        List<Component> rewardLines = SkyblockLevelRewards.buildRewardLinesForRange(clampedOld, newLevel, CHAT_INDENT);
        if (!rewardLines.isEmpty()) {
            lines.add(Component.empty());
            lines.add(MenuIcons.bold(rewardLines.size() == 1 ? "  REWARD" : "  REWARDS", ChatFormatting.GREEN));
            lines.addAll(rewardLines);
        }

        lines.add(Component.literal(DIVIDER).withStyle(ChatFormatting.DARK_AQUA));
        return lines;
    }
}
