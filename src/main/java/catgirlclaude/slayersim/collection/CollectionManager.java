package catgirlclaude.slayersim.collection;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.Locale;

/**
 * Handles player Collection progression, tier-up notifications, and reward grants.
 */
public final class CollectionManager {

    private CollectionManager() {
    }

    public static void onItemCollected(ServerPlayer player, String skyblockItemId, int count) {
        if (player == null || skyblockItemId == null || count <= 0) {
            return;
        }
        CollectionRegistry.ItemCollectionContribution contrib = CollectionRegistry.findByItemId(skyblockItemId);
        if (contrib == null) {
            return;
        }
        long delta = Math.multiplyExact((long) count, contrib.weight());
        addCollection(player, contrib.collection().id(), delta);
    }

    public static void addCollection(ServerPlayer player, String collectionId, long delta) {
        if (player == null || collectionId == null || delta <= 0L) {
            return;
        }
        CollectionDef def = CollectionRegistry.get(collectionId);
        if (def == null) {
            return;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        long oldAmount = profile.getCollectionAmount(def.id());
        int oldTier = def.getTierForAmount(oldAmount);
        long newAmount = oldAmount + delta;
        profile.setCollectionAmount(def.id(), newAmount);
        int newTier = def.getTierForAmount(newAmount);

        if (oldAmount == 0L) {
            sendUnlockedBanner(player, def);
        }
        if (newTier > oldTier) {
            for (int t = oldTier + 1; t <= newTier; t++) {
                CollectionTier tier = def.getTier(t);
                if (tier != null) {
                    grantTierRewards(player, profile, tier);
                }
            }
            sendLevelUpBanner(player, def, oldTier, newTier);
        }
        StatPipeline.invalidate(player.getUUID());
    }

    public static void setCollection(ServerPlayer player, String collectionId, long amount) {
        if (player == null || collectionId == null) {
            return;
        }
        CollectionDef def = CollectionRegistry.get(collectionId);
        if (def == null) {
            return;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        profile.setCollectionAmount(def.id(), Math.max(0L, amount));
        StatPipeline.invalidate(player.getUUID());
    }

    private static void grantTierRewards(ServerPlayer player, SkyblockProfile profile, CollectionTier tier) {
        for (CollectionReward reward : tier.rewards()) {
            if (reward.type() == CollectionReward.RewardType.SKILL_XP
                    && reward.skillType() != null
                    && reward.skillXp() > 0.0) {
                profile.addSkillXp(reward.skillType(), reward.skillXp());
                StatPipeline.invalidate(player.getUUID());
            }
        }
    }

    private static void sendUnlockedBanner(ServerPlayer player, CollectionDef def) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.35f);
        player.sendSystemMessage(MenuIcons.line(
                MenuIcons.bold("  COLLECTION UNLOCKED ", ChatFormatting.GOLD),
                MenuIcons.text(def.displayName(), ChatFormatting.YELLOW)
        ));
    }

    private static void sendLevelUpBanner(ServerPlayer player, CollectionDef def, int oldTier, int newTier) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.9f, 1.15f);
        String divider = "\u25AC".repeat(64);
        String oldRoman = oldTier <= 0 ? "0" : Enchant.toRoman(oldTier);
        String newRoman = Enchant.toRoman(newTier);

        player.sendSystemMessage(Component.literal(divider).withStyle(ChatFormatting.YELLOW));
        player.sendSystemMessage(MenuIcons.line(
                MenuIcons.bold("  COLLECTION LEVEL UP ", ChatFormatting.GOLD),
                MenuIcons.text(def.displayName() + " ", ChatFormatting.YELLOW),
                MenuIcons.text(oldRoman, ChatFormatting.DARK_GRAY),
                MenuIcons.text(SkyblockIcons.ARROW_RIGHT, ChatFormatting.DARK_GRAY),
                MenuIcons.text(newRoman, ChatFormatting.YELLOW)
        ));
        CollectionTier reached = def.getTier(newTier);
        if (reached != null && !reached.rewards().isEmpty()) {
            player.sendSystemMessage(Component.empty());
            player.sendSystemMessage(MenuIcons.plain("  REWARDS", ChatFormatting.GREEN));
            for (CollectionReward reward : reached.rewards()) {
                player.sendSystemMessage(formatRewardChatLine(reward));
            }
        }
        player.sendSystemMessage(Component.literal(divider).withStyle(ChatFormatting.YELLOW));
    }

    public static Component formatRewardChatLine(CollectionReward reward) {
        return switch (reward.type()) {
            case SKILL_XP -> MenuIcons.line(
                    MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(String.format(Locale.ROOT, "%,.0f ", reward.skillXp()), ChatFormatting.DARK_AQUA),
                    MenuIcons.text((reward.skillType() != null ? reward.skillType().getDisplayName() : "") + " Experience", ChatFormatting.GRAY)
            );
            case RECIPE -> MenuIcons.plain("    " + reward.label(), ChatFormatting.GREEN);
            case TRADE -> MenuIcons.plain("    " + reward.label(), ChatFormatting.GREEN);
            case EXP_DISCOUNT -> MenuIcons.plain("    " + reward.label(), ChatFormatting.BLUE);
            case ITEM -> MenuIcons.plain("    " + reward.label(), ChatFormatting.GOLD);
            default -> {
                if (reward.label().contains("SkyBlock XP")) {
                    yield MenuIcons.line(
                            MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                            MenuIcons.text(reward.label().replace("+", ""), ChatFormatting.AQUA)
                    );
                }
                yield MenuIcons.plain("    " + reward.label(), ChatFormatting.GRAY);
            }
        };
    }
}
