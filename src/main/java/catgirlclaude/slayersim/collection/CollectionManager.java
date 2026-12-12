package catgirlclaude.slayersim.collection;

import catgirlclaude.slayersim.crafting.RecipeRegistry;
import catgirlclaude.slayersim.crafting.SkyblockRecipe;
import catgirlclaude.slayersim.crafting.TradeRegistry;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.pets.PetXpManager;
import catgirlclaude.slayersim.stats.SkillLevelUpNotifier;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.SkyblockLevelNotifier;
import catgirlclaude.slayersim.stats.SkyblockLevelRewards;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Handles player Collection progression, tier-up notifications, clickable chat links,
 * and reward grants.
 */
public final class CollectionManager {

    private static final String DIVIDER = "\u25AC".repeat(64);
    private static final Pattern BAG_SLOT_PATTERN = Pattern.compile("^\\+(\\d+)\\s+(.+?)\\s+(Slots?)$");
    private static final Pattern ITEM_QTY_PATTERN = Pattern.compile("^(.*?)(\\s+x\\d+)$");

    private static final Map<String, ChatFormatting> POTION_COLORS = Map.ofEntries(
            Map.entry("Resistance Potion", ChatFormatting.GREEN),
            Map.entry("Rabbit Potion", ChatFormatting.GREEN),
            Map.entry("Adrenaline Potion", ChatFormatting.RED),
            Map.entry("Archery Potion", ChatFormatting.AQUA),
            Map.entry("Pet Growth Potion", ChatFormatting.AQUA),
            Map.entry("Cold Resistance Potion", ChatFormatting.AQUA),
            Map.entry("Spelunker Potion", ChatFormatting.AQUA),
            Map.entry("Venomous Potion", ChatFormatting.DARK_PURPLE),
            Map.entry("Agility Potion", ChatFormatting.DARK_PURPLE),
            Map.entry("Mana Potion", ChatFormatting.BLUE),
            Map.entry("Experience Potion", ChatFormatting.BLUE),
            Map.entry("Dodge Potion", ChatFormatting.BLUE),
            Map.entry("Haste Potion", ChatFormatting.YELLOW),
            Map.entry("Absorption Potion", ChatFormatting.GOLD),
            Map.entry("Burning Potion", ChatFormatting.GOLD),
            Map.entry("Critical Potion", ChatFormatting.DARK_RED),
            Map.entry("Wounded Potion", ChatFormatting.DARK_RED),
            Map.entry("Knockback Potion", ChatFormatting.DARK_RED),
            Map.entry("Stun Potion", ChatFormatting.DARK_GRAY),
            Map.entry("Blindness Potion", ChatFormatting.WHITE)
    );

    private static final Map<String, ChatFormatting> SPECIAL_ITEM_COLORS = Map.ofEntries(
            // Uncommon (GREEN)
            Map.entry("Small Backpack", ChatFormatting.GREEN),
            Map.entry("Magic For Pets In A Hurry", ChatFormatting.GREEN),
            Map.entry("Sparrow Shard", ChatFormatting.GREEN),
            Map.entry("Hawk Shard", ChatFormatting.GREEN),
            Map.entry("Honey Badger Shard", ChatFormatting.GREEN),
            Map.entry("Seagull Shard", ChatFormatting.GREEN),
            Map.entry("June Bug Shard", ChatFormatting.GREEN),
            Map.entry("Kuudra Chunk", ChatFormatting.GREEN),
            // Rare (BLUE)
            Map.entry("Dayswitch", ChatFormatting.BLUE),
            Map.entry("Enchanted Clock", ChatFormatting.BLUE),
            Map.entry("Capsaicin Eyedrops", ChatFormatting.BLUE),
            Map.entry("Salmon Helmet", ChatFormatting.BLUE),
            Map.entry("Salmon Chestplate", ChatFormatting.BLUE),
            Map.entry("Salmon Leggings", ChatFormatting.BLUE),
            Map.entry("Salmon Boots", ChatFormatting.BLUE),
            Map.entry("Tungsten Plate", ChatFormatting.BLUE),
            Map.entry("Umber Plate", ChatFormatting.BLUE),
            Map.entry("Red Nose", ChatFormatting.BLUE),
            Map.entry("Bonzo's Mask", ChatFormatting.BLUE),
            Map.entry("Bonzo's Staff", ChatFormatting.BLUE),
            Map.entry("Red Scarf", ChatFormatting.BLUE),
            Map.entry("Suspicious Vial", ChatFormatting.BLUE),
            Map.entry("Dark Orb", ChatFormatting.BLUE),
            Map.entry("Meaty Kuudra Chunk", ChatFormatting.BLUE),
            // Epic (DARK_PURPLE)
            Map.entry("Jinxed Voodoo Doll", ChatFormatting.DARK_PURPLE),
            Map.entry("Glacite Amalgamation", ChatFormatting.DARK_PURPLE),
            Map.entry("Scorched Topaz", ChatFormatting.DARK_PURPLE),
            Map.entry("Refined Tungsten", ChatFormatting.DARK_PURPLE),
            Map.entry("Tungsten Key", ChatFormatting.DARK_PURPLE),
            Map.entry("Refined Umber", ChatFormatting.DARK_PURPLE),
            Map.entry("Umber Key", ChatFormatting.DARK_PURPLE),
            Map.entry("Queen Bee Shard", ChatFormatting.DARK_PURPLE),
            Map.entry("Scarf's Thesis", ChatFormatting.DARK_PURPLE),
            Map.entry("Adaptive Blade", ChatFormatting.DARK_PURPLE),
            Map.entry("Adaptive Leggings", ChatFormatting.DARK_PURPLE),
            Map.entry("Adaptive Chestplate", ChatFormatting.DARK_PURPLE),
            Map.entry("Spirit Stone", ChatFormatting.DARK_PURPLE),
            Map.entry("Spirit Boots", ChatFormatting.DARK_PURPLE),
            Map.entry("Shadow Assassin Chestplate", ChatFormatting.DARK_PURPLE),
            Map.entry("Giant Tooth", ChatFormatting.DARK_PURPLE),
            Map.entry("Wither Blood", ChatFormatting.DARK_PURPLE),
            Map.entry("Hardened Kuudra Chunk", ChatFormatting.DARK_PURPLE),
            Map.entry("Kuudra Teeth", ChatFormatting.DARK_PURPLE),
            // Legendary (GOLD)
            Map.entry("Frigid Husk", ChatFormatting.GOLD),
            Map.entry("Recombobulator 3000", ChatFormatting.GOLD),
            Map.entry("Spirit Shortbow", ChatFormatting.GOLD),
            Map.entry("Livid Dagger", ChatFormatting.GOLD),
            Map.entry("Last Breath", ChatFormatting.GOLD),
            Map.entry("Necromancer Lord Helmet", ChatFormatting.GOLD),
            Map.entry("Necromancer Lord Chestplate", ChatFormatting.GOLD),
            Map.entry("Necromancer Sword", ChatFormatting.GOLD),
            Map.entry("Wither Helmet", ChatFormatting.GOLD),
            Map.entry("Wither Leggings", ChatFormatting.GOLD),
            Map.entry("Wither Chestplate", ChatFormatting.GOLD),
            Map.entry("Enriched Kuudra Chunk", ChatFormatting.GOLD),
            // Common (WHITE)
            Map.entry("Common Kuudra Pet", ChatFormatting.WHITE)
    );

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

            int gainedSbXp = def.getUnlockedSkyblockXp(newAmount) - def.getUnlockedSkyblockXp(oldAmount);
            if (gainedSbXp > 0) {
                int postColTotal = SkyblockLevelRewards.computeSkyblockXp(profile);
                SkyblockLevelNotifier.onSkyblockXpGained(
                        player,
                        profile,
                        Math.max(0, postColTotal - gainedSbXp),
                        postColTotal,
                        def.displayName() + " Collection"
                );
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
                PetXpManager.awardPetXp(player, skill, xp);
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
        return formatRewardComponent(reward, "    ", true);
    }

    public static Component formatRewardLoreLine(CollectionReward reward) {
        return formatRewardComponent(reward, "  ", false);
    }

    public static Component formatSkyblockXpReward(int xp, String indent) {
        String prefix = indent == null ? "" : indent;
        return MenuIcons.line(
                MenuIcons.text(prefix + "+", ChatFormatting.DARK_GRAY),
                MenuIcons.text(xp + " SkyBlock XP", ChatFormatting.AQUA)
        );
    }

    public static Component formatRewardComponent(CollectionReward reward, String indent, boolean withChatEvents) {
        if (reward == null) {
            return Component.empty();
        }
        String pad = indent == null ? "" : indent;
        return switch (reward.type()) {
            case SKILL_XP -> MenuIcons.line(
                    MenuIcons.text(pad + "+", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(String.format(Locale.ROOT, "%,.0f ", reward.skillXp()), ChatFormatting.DARK_AQUA),
                    MenuIcons.text((reward.skillType() != null ? reward.skillType().getDisplayName() : "") + " Experience", ChatFormatting.GRAY)
            );
            case RECIPE -> formatRecipeRewardLine(reward, pad, withChatEvents);
            case TRADE -> formatTradeRewardLine(reward, pad, withChatEvents);
            case EXP_DISCOUNT -> formatExpDiscountRewardLine(reward.label(), pad);
            case ITEM -> formatItemRewardLine(reward.label(), pad);
            case OTHER -> formatOtherRewardLine(reward.label(), pad);
        };
    }

    public static ChatFormatting resolveRewardItemColor(CollectionReward reward) {
        if (reward == null) {
            return ChatFormatting.WHITE;
        }
        return switch (reward.type()) {
            case RECIPE -> {
                SkyblockRecipe recipe = resolveRewardRecipe(reward);
                String prefix = stripRecipeSuffix(reward.label() == null ? "" : reward.label());
                yield resolveRecipeNameColor(recipe, prefix);
            }
            case TRADE -> resolveTradeColor(stripTradeSuffix(reward.label() == null ? "" : reward.label()));
            case ITEM -> resolveItemRewardBaseColor(stripItemQuantitySuffix(reward.label() == null ? "" : reward.label()));
            default -> ChatFormatting.GREEN;
        };
    }

    private static Component formatRecipeRewardLine(CollectionReward reward, String indent, boolean withChatEvents) {
        String label = reward.label() == null ? "" : reward.label();
        SkyblockRecipe recipe = resolveRewardRecipe(reward);

        String suffix = "";
        String prefix = label;
        if (label.endsWith(" Dwarven Forge Recipe")) {
            prefix = label.substring(0, label.length() - " Dwarven Forge Recipe".length());
            suffix = " Dwarven Forge Recipe";
        } else if (label.endsWith(" Recipes")) {
            prefix = label.substring(0, label.length() - " Recipes".length());
            suffix = " Recipes";
        } else if (label.endsWith(" Recipe")) {
            prefix = label.substring(0, label.length() - " Recipe".length());
            suffix = " Recipe";
        }

        MutableComponent line = MenuIcons.line(MenuIcons.text(indent, ChatFormatting.GRAY));
        if (prefix.startsWith("[Lvl ") && prefix.contains("] ")) {
            int closeIdx = prefix.indexOf("] ");
            String levelTag = prefix.substring(0, closeIdx + 2);
            String petName = prefix.substring(closeIdx + 2);
            line.append(MenuIcons.text(levelTag, ChatFormatting.GRAY));
            line.append(MenuIcons.text(petName, ChatFormatting.WHITE));
        } else {
            ChatFormatting nameColor = resolveRecipeNameColor(recipe, prefix);
            line.append(MenuIcons.text(prefix, nameColor));
        }
        if (!suffix.isEmpty()) {
            line.append(MenuIcons.text(suffix, ChatFormatting.GRAY));
        }

        if (withChatEvents && recipe != null) {
            line.withStyle(s -> s
                    .withClickEvent(new ClickEvent.RunCommand("/viewrecipe " + recipe.id()))
                    .withHoverEvent(new HoverEvent.ShowText(MenuIcons.plain("Click to view recipe!", ChatFormatting.YELLOW))));
        }
        return line;
    }

    private static ChatFormatting resolveRecipeNameColor(SkyblockRecipe recipe, String rawPrefix) {
        if (recipe != null) {
            SkyblockItem outItem = recipe.resolveOutputItem();
            if (outItem != null) {
                return outItem.getBaseRarity().getColor();
            }
        }
        String cleanPrefix = stripLeadingPuaIcon(rawPrefix == null ? "" : rawPrefix).trim();
        if (cleanPrefix.endsWith("Minion")) {
            return ChatFormatting.BLUE;
        }
        ChatFormatting potionColor = POTION_COLORS.get(cleanPrefix);
        if (potionColor != null) {
            return potionColor;
        }
        if (cleanPrefix.endsWith("Potion")) {
            return ChatFormatting.GREEN;
        }
        SkyblockItem byName = findRegisteredItemByNameOrId(cleanPrefix);
        if (byName != null) {
            return byName.getBaseRarity().getColor();
        }
        if (cleanPrefix.startsWith("Enchanted Book")) {
            return ChatFormatting.WHITE;
        }
        if (cleanPrefix.endsWith(" Gemstone")) {
            if (cleanPrefix.startsWith("Perfect ")) {
                return ChatFormatting.GOLD;
            }
            if (cleanPrefix.startsWith("Flawless ")) {
                return ChatFormatting.DARK_PURPLE;
            }
            if (cleanPrefix.startsWith("Fine ")) {
                return ChatFormatting.BLUE;
            }
            if (cleanPrefix.startsWith("Flawed ")) {
                return ChatFormatting.GREEN;
            }
        }
        if (isBossHeadName(cleanPrefix)) {
            return ChatFormatting.RED;
        }
        ChatFormatting special = SPECIAL_ITEM_COLORS.get(cleanPrefix);
        if (special != null) {
            return special;
        }
        return ChatFormatting.WHITE;
    }

    private static Component formatTradeRewardLine(CollectionReward reward, String indent, boolean withChatEvents) {
        String label = reward.label() == null ? "" : reward.label();
        String prefix = stripTradeSuffix(label);
        String suffix = label.endsWith(" Trade") ? " Trade" : "";
        ChatFormatting tradeColor = resolveTradeColor(prefix);
        MutableComponent line = MenuIcons.line(
                MenuIcons.text(indent, ChatFormatting.GRAY),
                MenuIcons.text(prefix, tradeColor)
        );
        if (!suffix.isEmpty()) {
            line.append(MenuIcons.text(suffix, ChatFormatting.GRAY));
        }
        if (withChatEvents) {
            line.withStyle(s -> s
                    .withClickEvent(new ClickEvent.RunCommand("/trades"))
                    .withHoverEvent(new HoverEvent.ShowText(MenuIcons.plain("Click to view trades!", ChatFormatting.YELLOW))));
        }
        return line;
    }

    private static ChatFormatting resolveTradeColor(String tradeName) {
        String trimmed = tradeName == null ? "" : tradeName.trim();
        for (TradeRegistry.SkyblockTrade trade : TradeRegistry.all()) {
            if (trade.displayName().equalsIgnoreCase(trimmed)) {
                return trade.rarity().getColor();
            }
        }
        return ChatFormatting.WHITE;
    }

    private static Component formatExpDiscountRewardLine(String label, String indent) {
        if (label == null) {
            return Component.empty();
        }
        String marker = " Exp Discount ";
        int idx = label.indexOf(marker);
        if (idx > 0) {
            String enchantName = label.substring(0, idx);
            String discountPart = label.substring(idx + marker.length());
            return MenuIcons.line(
                    MenuIcons.text(indent, ChatFormatting.GRAY),
                    MenuIcons.text(enchantName, ChatFormatting.BLUE),
                    MenuIcons.text(marker, ChatFormatting.GRAY),
                    MenuIcons.text(discountPart, ChatFormatting.GREEN)
            );
        }
        return MenuIcons.plain(indent + label, ChatFormatting.BLUE);
    }

    private static Component formatItemRewardLine(String label, String indent) {
        if (label == null) {
            return Component.empty();
        }
        String baseName = label;
        String qtySuffix = "";
        Matcher m = ITEM_QTY_PATTERN.matcher(label);
        if (m.matches()) {
            baseName = m.group(1);
            qtySuffix = m.group(2);
        }
        ChatFormatting color = resolveItemRewardBaseColor(baseName);
        MutableComponent line = MenuIcons.line(
                MenuIcons.text(indent, ChatFormatting.GRAY),
                MenuIcons.text(baseName, color)
        );
        if (!qtySuffix.isEmpty()) {
            line.append(MenuIcons.text(qtySuffix, ChatFormatting.DARK_GRAY));
        }
        return line;
    }

    private static ChatFormatting resolveItemRewardBaseColor(String rawName) {
        String trimmed = rawName == null ? "" : rawName.trim();
        if (trimmed.endsWith(" Essence")) {
            return ChatFormatting.LIGHT_PURPLE;
        }
        if (isBossHeadName(trimmed)) {
            return ChatFormatting.RED;
        }
        SkyblockItem registered = findRegisteredItemByNameOrId(trimmed);
        if (registered != null) {
            return registered.getBaseRarity().getColor();
        }
        ChatFormatting special = SPECIAL_ITEM_COLORS.get(trimmed);
        if (special != null) {
            return special;
        }
        return ChatFormatting.GOLD;
    }

    private static Component formatOtherRewardLine(String label, String indent) {
        if (label == null) {
            return Component.empty();
        }
        if (label.contains("SkyBlock XP")) {
            return MenuIcons.line(
                    MenuIcons.text(indent + "+", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(label.startsWith("+") ? label.substring(1) : label, ChatFormatting.AQUA)
            );
        }
        if (label.contains("Mining Fortune")) {
            return MenuIcons.plain(indent + label, ChatFormatting.GOLD);
        }
        if (label.contains("Foraging Level Cap")) {
            int capIdx = label.indexOf("Level Cap");
            String mid = capIdx > 1 ? label.substring(1, capIdx) : label;
            return MenuIcons.line(
                    MenuIcons.text(indent + "+", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(mid, ChatFormatting.GREEN),
                    MenuIcons.text("Level Cap", ChatFormatting.GRAY)
            );
        }
        Matcher slotMatch = BAG_SLOT_PATTERN.matcher(label);
        if (slotMatch.matches()) {
            String amt = slotMatch.group(1);
            String bagName = slotMatch.group(2);
            String unit = slotMatch.group(3);
            return MenuIcons.line(
                    MenuIcons.text(indent + "+" + amt + " ", ChatFormatting.GRAY),
                    MenuIcons.text(bagName, ChatFormatting.GREEN),
                    MenuIcons.text(" " + unit, ChatFormatting.GRAY)
            );
        }
        if (label.contains("/bank")) {
            int bankIdx = label.indexOf("/bank");
            String before = label.substring(0, bankIdx);
            String after = label.substring(bankIdx + "/bank".length());
            return MenuIcons.line(
                    MenuIcons.text(indent + before, ChatFormatting.GRAY),
                    MenuIcons.text("/bank", ChatFormatting.GREEN),
                    MenuIcons.text(after, ChatFormatting.DARK_GRAY)
            );
        }
        if (label.equals("Potion Bag") || label.equals("Quiver")
                || label.equals("Small Sack of Sacks") || label.equals("Time Pocket Bag")) {
            return MenuIcons.plain(indent + label, ChatFormatting.GREEN);
        }
        if (label.startsWith("+")) {
            return MenuIcons.line(
                    MenuIcons.text(indent + "+", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(label.substring(1), ChatFormatting.GREEN)
            );
        }
        return MenuIcons.plain(indent + label, ChatFormatting.GREEN);
    }

    private static SkyblockItem findRegisteredItemByNameOrId(String displayName) {
        if (displayName == null || displayName.isBlank()) {
            return null;
        }
        String trimmed = displayName.trim();
        for (SkyblockItem item : ItemRegistry.allItems()) {
            if (item.getDisplayName().equalsIgnoreCase(trimmed)) {
                return item;
            }
        }
        String normalized = trimmed.toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_').replace("'", "");
        return ItemRegistry.get(normalized);
    }

    private static String stripLeadingPuaIcon(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        char first = text.charAt(0);
        if (first >= '\uE000' && first <= '\uF8FF') {
            int idx = 1;
            while (idx < text.length() && text.charAt(idx) == ' ') {
                idx++;
            }
            return text.substring(idx);
        }
        return text;
    }

    private static boolean isBossHeadName(String name) {
        return (name.startsWith("Golden ") || name.startsWith("Diamond ")) && name.endsWith(" Head");
    }

    private static String stripItemQuantitySuffix(String label) {
        if (label == null) {
            return "";
        }
        Matcher m = ITEM_QTY_PATTERN.matcher(label);
        return m.matches() ? m.group(1) : label;
    }

    private static String stripTradeSuffix(String label) {
        if (label == null) {
            return "";
        }
        return label.endsWith(" Trade") ? label.substring(0, label.length() - " Trade".length()) : label;
    }

    private static String stripRecipeSuffix(String label) {
        if (label == null) {
            return "";
        }
        if (label.endsWith(" Dwarven Forge Recipe")) {
            return label.substring(0, label.length() - " Dwarven Forge Recipe".length());
        }
        if (label.endsWith(" Recipes")) {
            return label.substring(0, label.length() - " Recipes".length());
        }
        if (label.endsWith(" Recipe")) {
            return label.substring(0, label.length() - " Recipe".length());
        }
        return label;
    }
}
