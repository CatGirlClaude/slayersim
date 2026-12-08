package catgirlclaude.slayersim.collection;

import catgirlclaude.slayersim.crafting.RecipeRegistry;
import catgirlclaude.slayersim.crafting.SkyblockRecipe;
import catgirlclaude.slayersim.crafting.TradeRegistry;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.stats.SkillLevelUpNotifier;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.SkyblockIcons;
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
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Handles player Collection progression, tier-up notifications, clickable chat links,
 * and reward grants.
 */
public final class CollectionManager {

    private static final String DIVIDER = "\u25AC".repeat(64);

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
            Map<SkillType, Double> skillXpRewards = new EnumMap<>(SkillType.class);
            for (int t = oldTier + 1; t <= newTier; t++) {
                CollectionTier tier = def.getTier(t);
                if (tier != null) {
                    collectTierSkillXp(tier, skillXpRewards);
                }
            }

            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.9f, 1.15f);
            for (int t = oldTier + 1; t <= newTier; t++) {
                for (Component line : buildLevelUpMessages(def, t - 1, t)) {
                    player.sendSystemMessage(line);
                }
            }

            for (Map.Entry<SkillType, Double> entry : skillXpRewards.entrySet()) {
                SkillType skill = entry.getKey();
                double xp = entry.getValue();
                int oldSkillLevel = profile.getSkillLevel(skill);
                profile.addSkillXp(skill, xp);
                StatPipeline.invalidate(player.getUUID());
                int newSkillLevel = profile.getSkillLevel(skill);
                if (newSkillLevel > oldSkillLevel) {
                    SkillLevelUpNotifier.onSkillLevelUp(player, profile, skill, oldSkillLevel, newSkillLevel);
                }
            }
        }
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
    }

    private static void collectTierSkillXp(CollectionTier tier, Map<SkillType, Double> out) {
        for (CollectionReward reward : tier.rewards()) {
            if (reward.type() == CollectionReward.RewardType.SKILL_XP
                    && reward.skillType() != null
                    && reward.skillXp() > 0.0) {
                out.merge(reward.skillType(), reward.skillXp(), Double::sum);
            }
        }
    }

    private static void sendUnlockedBanner(ServerPlayer player, CollectionDef def) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.35f);
        player.sendSystemMessage(buildUnlockedMessage(def));
    }

    public static Component buildUnlockedMessage(CollectionDef def) {
        if (def == null) {
            return Component.empty();
        }
        return MenuIcons.line(
                MenuIcons.bold("COLLECTION UNLOCKED ", ChatFormatting.GOLD),
                MenuIcons.text(def.displayName(), ChatFormatting.YELLOW)
        ).withStyle(s -> s
                .withClickEvent(new ClickEvent.RunCommand("/collection " + def.id()))
                .withHoverEvent(new HoverEvent.ShowText(MenuIcons.plain("Click to view collection!", ChatFormatting.YELLOW))));
    }

    public static List<Component> buildLevelUpMessages(CollectionDef def, int oldTier, int newTier) {
        if (def == null || newTier <= oldTier) {
            return List.of();
        }
        List<Component> lines = new ArrayList<>();
        String newRoman = Enchant.toRoman(newTier);

        lines.add(Component.literal(DIVIDER).withStyle(ChatFormatting.YELLOW));
        MutableComponent header = MenuIcons.line(
                MenuIcons.bold("  COLLECTION LEVEL UP ", ChatFormatting.GOLD),
                MenuIcons.text(def.displayName() + " ", ChatFormatting.YELLOW)
        );
        if (oldTier > 0) {
            header.append(MenuIcons.text(Enchant.toRoman(oldTier), ChatFormatting.DARK_GRAY));
            header.append(MenuIcons.text(SkyblockIcons.ARROW_RIGHT, ChatFormatting.DARK_GRAY));
        }
        header.append(MenuIcons.text(newRoman, ChatFormatting.YELLOW));
        header.withStyle(s -> s
                .withClickEvent(new ClickEvent.RunCommand("/collection " + def.id()))
                .withHoverEvent(new HoverEvent.ShowText(MenuIcons.plain("Click to view collection!", ChatFormatting.YELLOW))));
        lines.add(header);

        CollectionTier reached = def.getTier(newTier);
        if (reached != null && !reached.rewards().isEmpty()) {
            lines.add(Component.empty());
            String heading = reached.rewards().size() == 1 ? "  REWARD" : "  REWARDS";
            lines.add(MenuIcons.bold(heading, ChatFormatting.GREEN));
            for (CollectionReward reward : reached.rewards()) {
                lines.add(formatRewardChatLine(reward));
            }
        }
        lines.add(Component.literal(DIVIDER).withStyle(ChatFormatting.YELLOW));
        return lines;
    }

    public static SkyblockRecipe resolveRewardRecipe(CollectionReward reward) {
        if (reward == null || reward.type() != CollectionReward.RewardType.RECIPE) {
            return null;
        }
        RecipeRegistry.loadDefaults();
        if (reward.recipeId() != null && !reward.recipeId().isBlank()) {
            String id = reward.recipeId().trim();
            SkyblockRecipe byId = RecipeRegistry.get(id);
            if (byId != null) {
                return byId;
            }
            SkyblockRecipe byOut = RecipeRegistry.getPrimaryByOutputItem(id);
            if (byOut != null) {
                return byOut;
            }
        }
        String label = reward.label();
        if (label == null || label.isBlank()) {
            return null;
        }
        String base = stripRecipeSuffix(label).trim();
        if (base.isEmpty()) {
            return null;
        }
        String normalized = base.toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        SkyblockRecipe byId = RecipeRegistry.get(normalized);
        if (byId != null) {
            return byId;
        }
        SkyblockRecipe byOut = RecipeRegistry.getPrimaryByOutputItem(normalized);
        if (byOut != null) {
            return byOut;
        }
        for (SkyblockRecipe recipe : RecipeRegistry.all()) {
            SkyblockItem out = recipe.resolveOutputItem();
            if (out != null && out.getDisplayName().equalsIgnoreCase(base)) {
                return recipe;
            }
        }
        return null;
    }

    public static Component formatRewardChatLine(CollectionReward reward) {
        if (reward == null) {
            return Component.empty();
        }
        return switch (reward.type()) {
            case SKILL_XP -> MenuIcons.line(
                    MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(String.format(Locale.ROOT, "%,.0f ", reward.skillXp()), ChatFormatting.DARK_AQUA),
                    MenuIcons.text((reward.skillType() != null ? reward.skillType().getDisplayName() : "") + " Experience", ChatFormatting.GRAY)
            );
            case RECIPE -> formatRecipeRewardLine(reward);
            case TRADE -> formatTradeRewardLine(reward);
            case EXP_DISCOUNT -> formatExpDiscountRewardLine(reward.label());
            case ITEM -> formatItemRewardLine(reward.label());
            case OTHER -> formatOtherRewardLine(reward.label());
        };
    }

    private static Component formatRecipeRewardLine(CollectionReward reward) {
        String label = reward.label() == null ? "" : reward.label();
        SkyblockRecipe recipe = resolveRewardRecipe(reward);

        String suffix = "";
        String prefix = label;
        if (label.endsWith(" Recipes")) {
            prefix = label.substring(0, label.length() - " Recipes".length());
            suffix = " Recipes";
        } else if (label.endsWith(" Recipe")) {
            prefix = label.substring(0, label.length() - " Recipe".length());
            suffix = " Recipe";
        }

        MutableComponent line = MenuIcons.line(MenuIcons.text("    ", ChatFormatting.GRAY));
        if (prefix.startsWith("[Lvl ") && prefix.contains("] ")) {
            int closeIdx = prefix.indexOf("] ");
            String levelTag = prefix.substring(0, closeIdx + 2);
            String petName = prefix.substring(closeIdx + 2);
            line.append(MenuIcons.text(levelTag, ChatFormatting.GRAY));
            line.append(MenuIcons.text(petName, ChatFormatting.GREEN));
        } else {
            ChatFormatting nameColor = ChatFormatting.WHITE;
            if (recipe != null) {
                SkyblockItem outItem = recipe.resolveOutputItem();
                if (outItem != null) {
                    nameColor = outItem.getBaseRarity().getColor();
                }
            } else if (prefix.endsWith("Minion")) {
                nameColor = ChatFormatting.BLUE;
            } else if (prefix.endsWith("Potion")) {
                nameColor = ChatFormatting.GREEN;
            }
            line.append(MenuIcons.text(prefix, nameColor));
        }
        if (!suffix.isEmpty()) {
            line.append(MenuIcons.text(suffix, ChatFormatting.GRAY));
        }

        if (recipe != null) {
            line.withStyle(s -> s
                    .withClickEvent(new ClickEvent.RunCommand("/viewrecipe " + recipe.id()))
                    .withHoverEvent(new HoverEvent.ShowText(MenuIcons.plain("Click to view recipe!", ChatFormatting.YELLOW))));
        }
        return line;
    }

    private static Component formatTradeRewardLine(CollectionReward reward) {
        String label = reward.label() == null ? "" : reward.label();
        String prefix = label;
        String suffix = "";
        if (label.endsWith(" Trade")) {
            prefix = label.substring(0, label.length() - " Trade".length());
            suffix = " Trade";
        }
        ChatFormatting tradeColor = ChatFormatting.WHITE;
        for (TradeRegistry.SkyblockTrade trade : TradeRegistry.all()) {
            if (trade.displayName().equalsIgnoreCase(prefix.trim())) {
                tradeColor = trade.rarity().getColor();
                break;
            }
        }
        MutableComponent line = MenuIcons.line(
                MenuIcons.text("    ", ChatFormatting.GRAY),
                MenuIcons.text(prefix, tradeColor)
        );
        if (!suffix.isEmpty()) {
            line.append(MenuIcons.text(suffix, ChatFormatting.GRAY));
        }
        return line.withStyle(s -> s
                .withClickEvent(new ClickEvent.RunCommand("/trades"))
                .withHoverEvent(new HoverEvent.ShowText(MenuIcons.plain("Click to view trades!", ChatFormatting.YELLOW))));
    }

    private static Component formatExpDiscountRewardLine(String label) {
        if (label == null) {
            return Component.empty();
        }
        String marker = " Exp Discount ";
        int idx = label.indexOf(marker);
        if (idx > 0) {
            String enchantName = label.substring(0, idx);
            String discountPart = label.substring(idx + marker.length());
            return MenuIcons.line(
                    MenuIcons.text("    ", ChatFormatting.GRAY),
                    MenuIcons.text(enchantName, ChatFormatting.BLUE),
                    MenuIcons.text(marker, ChatFormatting.GRAY),
                    MenuIcons.text(discountPart, ChatFormatting.GREEN)
            );
        }
        return MenuIcons.plain("    " + label, ChatFormatting.BLUE);
    }

    private static Component formatItemRewardLine(String label) {
        if (label == null) {
            return Component.empty();
        }
        ChatFormatting color = ChatFormatting.GOLD;
        for (SkyblockItem item : ItemRegistry.allItems()) {
            if (item.getDisplayName().equalsIgnoreCase(label.trim())) {
                color = item.getBaseRarity().getColor();
                break;
            }
        }
        return MenuIcons.plain("    " + label, color);
    }

    private static Component formatOtherRewardLine(String label) {
        if (label == null) {
            return Component.empty();
        }
        if (label.contains("SkyBlock XP")) {
            return MenuIcons.line(
                    MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(label.replace("+", ""), ChatFormatting.AQUA)
            );
        }
        if (label.contains("Mining Fortune")) {
            return MenuIcons.line(
                    MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(label.startsWith("+") ? label.substring(1) : label, ChatFormatting.GOLD)
            );
        }
        if (label.startsWith("+")) {
            return MenuIcons.line(
                    MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(label.substring(1), ChatFormatting.GREEN)
            );
        }
        return MenuIcons.plain("    " + label, ChatFormatting.GREEN);
    }

    private static String stripRecipeSuffix(String label) {
        if (label.endsWith(" Recipes")) {
            return label.substring(0, label.length() - " Recipes".length());
        }
        if (label.endsWith(" Recipe")) {
            return label.substring(0, label.length() - " Recipe".length());
        }
        return label;
    }
}
