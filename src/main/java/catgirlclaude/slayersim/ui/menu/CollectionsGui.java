package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.collection.CollectionCategory;
import catgirlclaude.slayersim.collection.CollectionDef;
import catgirlclaude.slayersim.collection.CollectionManager;
import catgirlclaude.slayersim.collection.CollectionRegistry;
import catgirlclaude.slayersim.collection.CollectionReward;
import catgirlclaude.slayersim.collection.CollectionTier;
import catgirlclaude.slayersim.crafting.RecipeRegistry;
import catgirlclaude.slayersim.crafting.SkyblockRecipe;
import catgirlclaude.slayersim.crafting.TradeRegistry;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Multi-screen SkyBlock Collections GUI ({@code /collection}, {@code /collections}) matching
 * {@code reference/guis/100_collections.md} through {@code 127_rift_collections.md}.
 */
public final class CollectionsGui {

    private static final int[] CATEGORY_GRID_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private static final int[][] FIRST_ROW_POSITIONS = {
            {},
            {22},
            {21, 23},
            {20, 22, 24},
            {19, 21, 23, 25},
            {20, 21, 22, 23, 24},
            {19, 20, 21, 23, 24, 25},
            {19, 20, 21, 22, 23, 24, 25},
            {18, 19, 20, 21, 23, 24, 25, 26}
    };

    private static final Pattern ITEM_QTY_PATTERN = Pattern.compile("^(.*?)(\\s+x\\d+)$");

    private CollectionsGui() {
    }

    public static boolean isCollectionUnlocked(SkyblockProfile profile, CollectionDef def) {
        if (profile == null || def == null) {
            return false;
        }
        return def.category().isBoss() || profile.getCollectionAmount(def.id()) > 0L;
    }

    public static boolean isTierUnlocked(long amount, CollectionTier tier) {
        return tier != null && amount >= tier.amountRequired();
    }

    public static void open(ServerPlayer player) {
        CollectionRegistry.loadDefaults();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ServerGui gui = new ServerGui(6, Component.literal("Collections"));

        List<CollectionDef> regular = CollectionRegistry.allRegular();
        int unlockedRegular = countUnlocked(profile, regular);
        int maxedRegular = countMaxed(profile, regular);
        boolean allRegularUnlocked = !regular.isEmpty() && unlockedRegular >= regular.size();
        int metricCount = allRegularUnlocked ? maxedRegular : unlockedRegular;
        String metricLabel = allRegularUnlocked ? "Collections Maxed Out: " : "Collections Unlocked: ";
        double pct = regular.isEmpty() ? 0.0 : (metricCount * 100.0) / regular.size();

        gui.setSlot(4, MenuIcons.button(
                Items.PAINTING,
                "Collections",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View all of the items available in", ChatFormatting.GRAY),
                        MenuIcons.plain("SkyBlock. Collect more of an item to", ChatFormatting.GRAY),
                        MenuIcons.plain("unlock rewards on your way to", ChatFormatting.GRAY),
                        MenuIcons.plain("becoming a master of SkyBlock!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text(metricLabel, ChatFormatting.GRAY),
                                MenuIcons.text(formatPercent(pct), pct >= 100.0 ? ChatFormatting.GREEN : ChatFormatting.YELLOW),
                                MenuIcons.text("%", ChatFormatting.GOLD)
                        ),
                        MenuIcons.progressBar(pct, MenuIcons.line(
                                MenuIcons.text(String.valueOf(metricCount), ChatFormatting.YELLOW),
                                MenuIcons.text("/", ChatFormatting.GOLD),
                                MenuIcons.text(String.valueOf(regular.size()), ChatFormatting.YELLOW)
                        )),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /collection.", ChatFormatting.DARK_GRAY)
                )
        ));

        for (CollectionCategory category : CollectionCategory.values()) {
            gui.setSlot(category.getMenuSlot(), buildCategoryButton(profile, category),
                    (p, slot, action) -> {
                        MenuIcons.playClickSound(p);
                        openCategory(p, category);
                    });
        }

        MenuIcons.addNavigationRow(gui, 5, "SkyBlock Menu", SkyblockMenuGui::open);

        gui.setSlot(50, MenuIcons.texturedHead(
                MenuIcons.TEX_CRAFTED_MINIONS,
                "Crafted Minions",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Minions are not simulated in", ChatFormatting.GRAY),
                        MenuIcons.plain("SlayerSim sandbox mode.", ChatFormatting.GRAY)
                )
        ));

        boolean showRankings = profile.getCollectionStorage().isShowRankings();
        gui.setSlot(53, MenuIcons.button(
                Items.OAK_SIGN,
                showRankings ? "Hide Collection Rankings" : "Show Collection Rankings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain((showRankings ? "Hide" : "Show") + " the rankings display for your", ChatFormatting.GRAY),
                        MenuIcons.plain("Collections.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain(showRankings ? "Click to hide!" : "Click to show!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> {
            MenuIcons.playClickSound(p);
            profile.getCollectionStorage().setShowRankings(!showRankings);
            open(p);
        });

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openCategory(ServerPlayer player, CollectionCategory category) {
        CollectionRegistry.loadDefaults();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ServerGui gui = new ServerGui(6, Component.literal(category.getDisplayName()));

        List<CollectionDef> defs = new ArrayList<>(CollectionRegistry.getByCategory(category));
        if (!category.isBoss()) {
            defs.sort(Comparator.comparing(CollectionDef::displayName, String.CASE_INSENSITIVE_ORDER));
        }

        gui.setSlot(4, MenuIcons.button(
                category.getIconItem(),
                category.getDisplayName(),
                category.getTitleColor(),
                buildCategorySummaryLore(profile, category, defs, false)
        ));

        int limit = Math.min(defs.size(), CATEGORY_GRID_SLOTS.length);
        for (int i = 0; i < limit; i++) {
            CollectionDef def = defs.get(i);
            gui.setSlot(CATEGORY_GRID_SLOTS[i], buildCollectionEntryButton(profile, def),
                    (p, slot, action) -> {
                        if (!isCollectionUnlocked(ProfileManager.getProfile(p), def)) {
                            MenuIcons.playErrorSound(p);
                            p.sendSystemMessage(MenuIcons.plain("You have not unlocked this collection yet!", ChatFormatting.RED));
                            return;
                        }
                        MenuIcons.playClickSound(p);
                        openCollection(p, def);
                    });
        }

        MenuIcons.addNavigationRow(gui, 5, "Collections", CollectionsGui::open);

        if (!category.isBoss()) {
            List<CollectionDef> unlockedDefs = new ArrayList<>();
            for (CollectionDef def : defs) {
                if (profile.getCollectionAmount(def.id()) > 0L) {
                    unlockedDefs.add(def);
                }
            }
            unlockedDefs.sort(Comparator.comparingLong((CollectionDef d) -> profile.getCollectionAmount(d.id())).reversed());

            List<Component> rankingLore = new ArrayList<>();
            if (unlockedDefs.isEmpty()) {
                rankingLore.add(MenuIcons.plain("You haven't unlocked any", ChatFormatting.GRAY));
                rankingLore.add(MenuIcons.plain(category.getShortName().toLowerCase(Locale.ROOT) + " collections yet!", ChatFormatting.GRAY));
            } else {
                for (CollectionDef def : unlockedDefs) {
                    long amt = profile.getCollectionAmount(def.id());
                    rankingLore.add(MenuIcons.line(
                            MenuIcons.text(def.displayName() + ": ", ChatFormatting.GRAY),
                            MenuIcons.text(String.format(Locale.ROOT, "%,d", amt), ChatFormatting.GREEN)
                    ));
                }
            }
            gui.setSlot(50, MenuIcons.button(
                    Items.EXPERIENCE_BOTTLE,
                    "Your " + category.getShortName() + " Item Rankings",
                    ChatFormatting.GREEN,
                    rankingLore
            ));
        }

        gui.fillBorder(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openCollection(ServerPlayer player, CollectionDef def) {
        CollectionRegistry.loadDefaults();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        if (!isCollectionUnlocked(profile, def)) {
            MenuIcons.playErrorSound(player);
            player.sendSystemMessage(MenuIcons.plain("You have not unlocked this collection yet!", ChatFormatting.RED));
            return;
        }

        long amount = profile.getCollectionAmount(def.id());
        int currentTier = def.getTierForAmount(amount);
        CollectionCategory category = def.category();

        ServerGui gui = new ServerGui(6, Component.literal(def.displayName() + " Collection"));

        String countLabel = category.isBoss() ? "Boss Kills: " : "Total Collected: ";
        List<Component> headerLore = new ArrayList<>();
        appendCollectionDescriptionLines(headerLore, def);
        headerLore.add(Component.empty());
        headerLore.add(MenuIcons.line(
                MenuIcons.text(countLabel, ChatFormatting.GRAY),
                MenuIcons.text(String.format(Locale.ROOT, "%,d", amount), ChatFormatting.YELLOW)
        ));

        gui.setSlot(4, buildCollectionIcon(
                def,
                currentTier > 0 ? def.displayName() + " " + Enchant.toRoman(currentTier) : def.displayName(),
                def.isMaxed(amount) ? ChatFormatting.GREEN : ChatFormatting.YELLOW,
                headerLore
        ));

        List<CollectionTier> tiers = def.tiers();
        int[] tierSlots = computeTierSlots(tiers.size());
        for (int i = 0; i < Math.min(tiers.size(), tierSlots.length); i++) {
            CollectionTier tier = tiers.get(i);
            boolean unlocked = isTierUnlocked(amount, tier);
            boolean inProgress = !unlocked && tier.tier() == currentTier + 1;
            Item pane = unlocked
                    ? Items.STAINED_GLASS_PANE.lime()
                    : (inProgress ? Items.STAINED_GLASS_PANE.yellow() : Items.STAINED_GLASS_PANE.red());
            ChatFormatting titleColor = unlocked
                    ? ChatFormatting.GREEN
                    : (inProgress ? ChatFormatting.YELLOW : ChatFormatting.RED);

            List<CollectionReward> viewableRewards = getViewableRewards(tier);
            List<Component> lore = buildTierLore(def, tier, amount, unlocked && !viewableRewards.isEmpty());

            ItemStack tierStack = MenuIcons.button(
                    pane,
                    Math.max(1, tier.tier()),
                    MenuIcons.plain(def.displayName() + " " + Enchant.toRoman(tier.tier()), titleColor),
                    lore,
                    false
            );
            if (unlocked && !viewableRewards.isEmpty()) {
                gui.setSlot(tierSlots[i], tierStack, (p, slot, action) -> {
                    MenuIcons.playClickSound(p);
                    openTierRewards(p, def, tier);
                });
            } else if (!unlocked) {
                gui.setSlot(tierSlots[i], tierStack, (p, slot, action) -> MenuIcons.playErrorSound(p));
            } else {
                gui.setSlot(tierSlots[i], tierStack);
            }
        }

        MenuIcons.addNavigationRow(gui, 5, category.getDisplayName(), p -> openCategory(p, category));
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openTierRewards(ServerPlayer player, CollectionDef def, CollectionTier tier) {
        CollectionRegistry.loadDefaults();
        RecipeRegistry.loadDefaults();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        long amount = profile.getCollectionAmount(def.id());
        if (!isCollectionUnlocked(profile, def) || !isTierUnlocked(amount, tier)) {
            MenuIcons.playErrorSound(player);
            player.sendSystemMessage(MenuIcons.plain("You have not unlocked this tier yet!", ChatFormatting.RED));
            return;
        }

        String title = def.displayName() + " " + Enchant.toRoman(tier.tier()) + " Rewards";
        ServerGui gui = new ServerGui(6, Component.literal(title));

        gui.setSlot(4, buildCollectionIcon(
                def,
                def.displayName() + " " + Enchant.toRoman(tier.tier()),
                ChatFormatting.GREEN,
                buildTierLore(def, tier, amount, false)
        ));

        List<CollectionReward> viewableRewards = getViewableRewards(tier);
        int[] rewardSlots = computeTierSlots(viewableRewards.size());
        int limit = Math.min(viewableRewards.size(), rewardSlots.length);
        for (int i = 0; i < limit; i++) {
            CollectionReward reward = viewableRewards.get(i);
            placeRewardSlot(gui, rewardSlots[i], reward, title, def, tier);
        }

        MenuIcons.addNavigationRow(gui, 5, def.displayName() + " Collection", p -> openCollection(p, def));
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static void placeRewardSlot(
            ServerGui gui,
            int slot,
            CollectionReward reward,
            String rewardsTitle,
            CollectionDef def,
            CollectionTier tier
    ) {
        if (reward.type() == CollectionReward.RewardType.RECIPE) {
            SkyblockRecipe recipe = resolveRecipe(reward);
            if (recipe != null) {
                ItemStack icon = RecipeBookGui.buildRecipePreviewStack(recipe, List.of(
                        Component.empty(),
                        MenuIcons.plain("Click to view recipe!", ChatFormatting.YELLOW)
                ));
                gui.setSlot(slot, icon, (p, s, action) -> {
                    MenuIcons.playClickSound(p);
                    RecipeBookGui.openRecipe(p, recipe, rewardsTitle,
                            backPlayer -> openTierRewards(backPlayer, def, tier));
                });
                return;
            }
            ChatFormatting color = CollectionManager.resolveRewardItemColor(reward);
            String label = reward.label() == null ? "Recipe" : reward.label();
            Item iconItem = Items.CRAFTING_TABLE;
            String desc = "Recipe unlocked at this tier.";
            if (label.endsWith("Minion Recipes") || label.endsWith("Minion Recipe")) {
                iconItem = Items.PLAYER_HEAD;
                desc = "Unlocks crafting recipes for this minion.";
            } else if (label.contains("Potion")) {
                iconItem = Items.POTION;
                desc = "Unlocks brewing recipes for this potion.";
            } else if (label.startsWith("Enchanted Book")) {
                iconItem = Items.ENCHANTED_BOOK;
                desc = "Unlocks crafting this Enchanted Book.";
            } else if (label.endsWith("Dwarven Forge Recipe")) {
                iconItem = Items.ANVIL;
                desc = "Unlocks this Dwarven Forge recipe.";
            }
            gui.setSlot(slot, MenuIcons.button(
                    iconItem,
                    label,
                    color,
                    List.of(MenuIcons.plain(desc, ChatFormatting.GRAY))
            ));
            return;
        }

        if (reward.type() == CollectionReward.RewardType.TRADE) {
            String label = reward.label() == null ? "Trade" : reward.label();
            String tradeName = label.endsWith(" Trade")
                    ? label.substring(0, label.length() - " Trade".length()).trim()
                    : label.trim();
            TradeRegistry.SkyblockTrade matched = null;
            for (TradeRegistry.SkyblockTrade trade : TradeRegistry.all()) {
                if (trade.displayName().equalsIgnoreCase(tradeName)) {
                    matched = trade;
                    break;
                }
            }
            Item iconItem = matched != null ? matched.iconItem() : Items.EMERALD;
            ChatFormatting color = matched != null ? matched.rarity().getColor() : CollectionManager.resolveRewardItemColor(reward);
            List<Component> lore = new ArrayList<>();
            if (matched != null) {
                lore.add(MenuIcons.plain("Cost:", ChatFormatting.GRAY));
                if (matched.coinCost() > 0) {
                    lore.add(MenuIcons.plain(String.format(Locale.ROOT, "%,.0f Coins", matched.coinCost()), ChatFormatting.GOLD));
                }
                for (TradeRegistry.TradeCost cost : matched.itemCosts()) {
                    lore.add(MenuIcons.line(
                            MenuIcons.text(cost.displayName() + " ", ChatFormatting.WHITE),
                            MenuIcons.text("x" + cost.count(), ChatFormatting.DARK_GRAY)
                    ));
                }
                lore.add(Component.empty());
            }
            lore.add(MenuIcons.plain("Click to view trades!", ChatFormatting.YELLOW));
            gui.setSlot(slot, MenuIcons.button(iconItem, label, color, lore), (p, s, action) -> {
                MenuIcons.playClickSound(p);
                RecipeBookGui.openTrades(p);
            });
            return;
        }

        String label = reward.label() == null ? "Reward" : reward.label();
        String baseName = label;
        String qtySuffix = "";
        Matcher m = ITEM_QTY_PATTERN.matcher(label);
        if (m.matches()) {
            baseName = m.group(1);
            qtySuffix = m.group(2);
        }
        ChatFormatting color = CollectionManager.resolveRewardItemColor(reward);
        MutableComponent titleComp = MenuIcons.text(baseName, color);
        if (!qtySuffix.isEmpty()) {
            titleComp.append(MenuIcons.text(qtySuffix, ChatFormatting.DARK_GRAY));
        }

        Item iconItem = baseName.endsWith(" Essence") ? Items.AMETHYST_SHARD : Items.NETHER_STAR;
        for (SkyblockItem item : ItemRegistry.allItems()) {
            if (item.getDisplayName().equalsIgnoreCase(baseName.trim())) {
                iconItem = item.getVanillaItem();
                break;
            }
        }
        gui.setSlot(slot, MenuIcons.button(
                iconItem,
                titleComp,
                List.of(MenuIcons.plain("Boss Collection milestone reward.", ChatFormatting.GRAY)),
                false
        ));
    }

    /**
     * Computes exact inventory slot indices matching Hypixel's {@code Module:Collection/UI}
     * {@code firstRowPositions} (1–8 items) and multi-row {@code calcXY} (9–27 items).
     */
    public static int[] computeTierSlots(int totalTiers) {
        if (totalTiers <= 0) {
            return new int[0];
        }
        if (totalTiers < FIRST_ROW_POSITIONS.length) {
            return FIRST_ROW_POSITIONS[totalTiers].clone();
        }
        int clamped = Math.min(totalTiers, 27);
        int[] slots = new int[clamped];
        for (int i = 0; i < clamped; i++) {
            slots[i] = 18 + i;
        }
        return slots;
    }

    public static List<Component> buildTierLore(
            CollectionDef def,
            CollectionTier tier,
            long amount,
            boolean includeClickPrompt
    ) {
        boolean unlocked = isTierUnlocked(amount, tier);
        double pct = tier.amountRequired() <= 0
                ? 100.0
                : Math.clamp((amount * 100.0) / tier.amountRequired(), 0.0, 100.0);

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(MenuIcons.line(
                MenuIcons.text("Progress: ", ChatFormatting.GRAY),
                MenuIcons.text(formatPercent(pct), unlocked ? ChatFormatting.GREEN : ChatFormatting.YELLOW),
                MenuIcons.text("%", unlocked ? ChatFormatting.GREEN : ChatFormatting.GOLD)
        ));
        lore.add(MenuIcons.progressBar(pct, MenuIcons.line(
                MenuIcons.text(String.format(Locale.ROOT, "%,d", amount), ChatFormatting.YELLOW),
                MenuIcons.text("/", ChatFormatting.GOLD),
                MenuIcons.text(MenuIcons.formatCompactNumber(tier.amountRequired()), ChatFormatting.YELLOW)
        )));
        lore.add(Component.empty());
        appendTierRewardsLore(lore, def, tier, "Rewards:", "Reward:");
        if (includeClickPrompt) {
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Click to view rewards!", ChatFormatting.YELLOW));
        }
        return lore;
    }

    public record CollectionEntryPreview(
            Item iconItem,
            String title,
            ChatFormatting titleColor,
            List<Component> lore,
            boolean unlocked
    ) {
    }

    public static ItemStack buildCollectionEntryButton(SkyblockProfile profile, CollectionDef def) {
        CollectionEntryPreview preview = buildCollectionEntryPreview(profile, def);
        if (!preview.unlocked()) {
            return MenuIcons.button(preview.iconItem(), preview.title(), preview.titleColor(), preview.lore());
        }
        return buildCollectionIcon(def, preview.title(), preview.titleColor(), preview.lore());
    }

    public static CollectionEntryPreview buildCollectionEntryPreview(SkyblockProfile profile, CollectionDef def) {
        long amount = profile.getCollectionAmount(def.id());
        if (amount <= 0L && !def.category().isBoss()) {
            return new CollectionEntryPreview(
                    Items.DYE.gray(),
                    def.displayName(),
                    ChatFormatting.RED,
                    List.of(
                            MenuIcons.plain("Find this item to add it to your", ChatFormatting.GRAY),
                            MenuIcons.plain("collection and unlock collection", ChatFormatting.GRAY),
                            MenuIcons.plain("rewards!", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.plain("You haven't found this item yet!", ChatFormatting.RED)
                    ),
                    false
            );
        }

        int currentTier = def.getTierForAmount(amount);
        CollectionTier nextTier = def.getNextTier(amount);
        String title = currentTier > 0
                ? def.displayName() + " " + Enchant.toRoman(currentTier)
                : def.displayName();
        ChatFormatting titleColor = def.isMaxed(amount) ? ChatFormatting.GREEN : ChatFormatting.YELLOW;

        List<Component> lore = new ArrayList<>();
        appendCollectionDescriptionLines(lore, def);
        lore.add(Component.empty());

        if (nextTier != null) {
            double pct = nextTier.amountRequired() <= 0
                    ? 100.0
                    : Math.clamp((amount * 100.0) / nextTier.amountRequired(), 0.0, 100.0);
            lore.add(MenuIcons.line(
                    MenuIcons.text("Progress to " + def.displayName() + " " + Enchant.toRoman(nextTier.tier()) + ": ", ChatFormatting.GRAY),
                    MenuIcons.text(formatPercent(pct), ChatFormatting.YELLOW),
                    MenuIcons.text("%", ChatFormatting.GOLD)
            ));
            lore.add(MenuIcons.progressBar(pct, MenuIcons.line(
                    MenuIcons.text(String.format(Locale.ROOT, "%,d", amount), ChatFormatting.YELLOW),
                    MenuIcons.text("/", ChatFormatting.GOLD),
                    MenuIcons.text(MenuIcons.formatCompactNumber(nextTier.amountRequired()), ChatFormatting.YELLOW)
            )));
            lore.add(Component.empty());
            String tierPrefix = def.displayName() + " " + Enchant.toRoman(nextTier.tier());
            appendTierRewardsLore(lore, def, nextTier, tierPrefix + " Rewards:", tierPrefix + " Reward:");
        } else {
            String countLabel = def.category().isBoss() ? "Boss Kills: " : "Total Collected: ";
            lore.add(MenuIcons.line(
                    MenuIcons.text(countLabel, ChatFormatting.GRAY),
                    MenuIcons.text(String.format(Locale.ROOT, "%,d", amount), ChatFormatting.YELLOW)
            ));
        }

        lore.add(Component.empty());
        lore.add(MenuIcons.plain("Click to view!", ChatFormatting.YELLOW));
        return new CollectionEntryPreview(def.iconItem(), title, titleColor, List.copyOf(lore), true);
    }

    private static ItemStack buildCategoryButton(SkyblockProfile profile, CollectionCategory category) {
        List<CollectionDef> defs = CollectionRegistry.getByCategory(category);
        ItemStack stack = MenuIcons.button(
                category.getIconItem(),
                category.getDisplayName(),
                category.getTitleColor(),
                buildCategorySummaryLore(profile, category, defs, true)
        );
        if (!category.isBoss() && countUnlocked(profile, defs) > 0) {
            MenuIcons.enchantGlint(stack);
        }
        return stack;
    }

    private static List<Component> buildCategorySummaryLore(
            SkyblockProfile profile,
            CollectionCategory category,
            List<CollectionDef> defs,
            boolean includeClickPrompt
    ) {
        List<Component> lore = new ArrayList<>();
        if (category.isBoss()) {
            lore.add(MenuIcons.plain("View your progress and claim", ChatFormatting.GRAY));
            lore.add(MenuIcons.plain("rewards you have obtained from", ChatFormatting.GRAY));
            lore.add(MenuIcons.plain("defeating SkyBlock bosses!", ChatFormatting.GRAY));
            lore.add(Component.empty());
            int maxed = countMaxed(profile, defs);
            double pct = defs.isEmpty() ? 0.0 : (maxed * 100.0) / defs.size();
            lore.add(MenuIcons.line(
                    MenuIcons.text("Boss Collections Maxed Out: ", ChatFormatting.GRAY),
                    MenuIcons.text(formatPercent(pct), pct >= 100.0 ? ChatFormatting.GREEN : ChatFormatting.YELLOW),
                    MenuIcons.text("%", ChatFormatting.GOLD)
            ));
            lore.add(MenuIcons.progressBar(pct, MenuIcons.line(
                    MenuIcons.text(String.valueOf(maxed), ChatFormatting.YELLOW),
                    MenuIcons.text("/", ChatFormatting.GOLD),
                    MenuIcons.text(String.valueOf(defs.size()), ChatFormatting.YELLOW)
            )));
        } else {
            lore.add(MenuIcons.line(
                    MenuIcons.text("View your ", ChatFormatting.GRAY),
                    MenuIcons.text(category.getDisplayName(), ChatFormatting.GREEN),
                    MenuIcons.text("!", ChatFormatting.GRAY)
            ));
            lore.add(Component.empty());
            int unlocked = countUnlocked(profile, defs);
            int maxed = countMaxed(profile, defs);
            boolean allUnlocked = !defs.isEmpty() && unlocked >= defs.size();
            int metricCount = allUnlocked ? maxed : unlocked;
            String metricLabel = allUnlocked ? "Collections Maxed Out: " : "Collections Unlocked: ";
            double pct = defs.isEmpty() ? 0.0 : (metricCount * 100.0) / defs.size();
            lore.add(MenuIcons.line(
                    MenuIcons.text(metricLabel, ChatFormatting.GRAY),
                    MenuIcons.text(formatPercent(pct), pct >= 100.0 ? ChatFormatting.GREEN : ChatFormatting.YELLOW),
                    MenuIcons.text("%", ChatFormatting.GOLD)
            ));
            lore.add(MenuIcons.progressBar(pct, MenuIcons.line(
                    MenuIcons.text(String.valueOf(metricCount), ChatFormatting.YELLOW),
                    MenuIcons.text("/", ChatFormatting.GOLD),
                    MenuIcons.text(String.valueOf(defs.size()), ChatFormatting.YELLOW)
            )));
        }
        if (includeClickPrompt) {
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Click to view!", ChatFormatting.YELLOW));
        }
        return lore;
    }

    private static void appendCollectionDescriptionLines(List<Component> lore, CollectionDef def) {
        if (def.category().isBoss()) {
            String line1 = "View all your " + def.displayName();
            if ((line1 + " Collection").length() > 34) {
                lore.add(MenuIcons.plain(line1, ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("Collection progress and rewards!", ChatFormatting.GRAY));
            } else {
                lore.add(MenuIcons.plain(line1 + " Collection", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("progress and rewards!", ChatFormatting.GRAY));
            }
            return;
        }
        String firstPlain = "View all your " + def.displayName() + " Collection";
        if (firstPlain.length() > 34) {
            lore.add(MenuIcons.line(
                    MenuIcons.text("View all your ", ChatFormatting.GRAY),
                    MenuIcons.text(def.displayName(), ChatFormatting.GREEN)
            ));
            lore.add(MenuIcons.line(
                    MenuIcons.text("Collection ", ChatFormatting.GREEN),
                    MenuIcons.text("progress and rewards!", ChatFormatting.GRAY)
            ));
        } else {
            lore.add(MenuIcons.line(
                    MenuIcons.text("View all your ", ChatFormatting.GRAY),
                    MenuIcons.text(def.displayName() + " Collection", ChatFormatting.GREEN)
            ));
            lore.add(MenuIcons.plain("progress and rewards!", ChatFormatting.GRAY));
        }
    }

    private static void appendTierRewardsLore(
            List<Component> lore,
            CollectionDef def,
            CollectionTier tier,
            String pluralHeading,
            String singularHeading
    ) {
        List<Component> rewardLines = new ArrayList<>();
        boolean alreadyHasSbXp = false;
        for (CollectionReward reward : tier.rewards()) {
            rewardLines.add(CollectionManager.formatRewardLoreLine(reward));
            if (reward.label() != null && reward.label().contains("SkyBlock XP")) {
                alreadyHasSbXp = true;
            }
        }
        if (!def.category().isBoss() && tier.skyblockXp() > 0 && !alreadyHasSbXp) {
            rewardLines.add(CollectionManager.formatSkyblockXpReward(tier.skyblockXp(), "  "));
        }
        String heading = rewardLines.size() == 1 ? singularHeading : pluralHeading;
        lore.add(MenuIcons.plain(heading, ChatFormatting.GRAY));
        lore.addAll(rewardLines);
    }

    private static List<CollectionReward> getViewableRewards(CollectionTier tier) {
        List<CollectionReward> out = new ArrayList<>();
        for (CollectionReward reward : tier.rewards()) {
            if (reward.type() == CollectionReward.RewardType.RECIPE
                    || reward.type() == CollectionReward.RewardType.TRADE
                    || reward.type() == CollectionReward.RewardType.ITEM) {
                out.add(reward);
            }
        }
        return out;
    }

    private static ItemStack buildCollectionIcon(
            CollectionDef def,
            String title,
            ChatFormatting color,
            List<Component> lore
    ) {
        ItemStack stack;
        if (def.skullTexture() != null && !def.skullTexture().isBlank()) {
            stack = MenuIcons.texturedHead(def.skullTexture(), title, color, lore);
        } else {
            stack = MenuIcons.button(def.iconItem(), title, color, lore);
        }
        return MenuIcons.withItemModel(stack, def.itemModel());
    }

    private static SkyblockRecipe resolveRecipe(CollectionReward reward) {
        return CollectionManager.resolveRewardRecipe(reward);
    }

    private static int countUnlocked(SkyblockProfile profile, List<CollectionDef> defs) {
        int count = 0;
        for (CollectionDef def : defs) {
            if (profile.getCollectionAmount(def.id()) > 0L) {
                count++;
            }
        }
        return count;
    }

    private static int countMaxed(SkyblockProfile profile, List<CollectionDef> defs) {
        int count = 0;
        for (CollectionDef def : defs) {
            if (def.isMaxed(profile.getCollectionAmount(def.id()))) {
                count++;
            }
        }
        return count;
    }

    private static String formatPercent(double pct) {
        if (Math.abs(pct - Math.rint(pct)) < 0.05) {
            return String.format(Locale.ROOT, "%.0f", pct);
        }
        return String.format(Locale.ROOT, "%.1f", pct);
    }
}
