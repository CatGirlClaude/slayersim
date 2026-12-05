package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.collection.CollectionCategory;
import catgirlclaude.slayersim.collection.CollectionDef;
import catgirlclaude.slayersim.collection.CollectionRegistry;
import catgirlclaude.slayersim.collection.CollectionReward;
import catgirlclaude.slayersim.collection.CollectionTier;
import catgirlclaude.slayersim.crafting.RecipeRegistry;
import catgirlclaude.slayersim.crafting.SkyblockRecipe;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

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

    private CollectionsGui() {
    }

    public static void open(ServerPlayer player) {
        CollectionRegistry.loadDefaults();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ServerGui gui = new ServerGui(6, Component.literal("Collections"));

        List<CollectionDef> regular = CollectionRegistry.allRegular();
        int unlockedRegular = countUnlocked(profile, regular);
        double unlockedPct = regular.isEmpty() ? 0.0 : (unlockedRegular * 100.0) / regular.size();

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
                                MenuIcons.text("Collections Unlocked: ", ChatFormatting.GRAY),
                                MenuIcons.text(formatPercent(unlockedPct), ChatFormatting.YELLOW),
                                MenuIcons.text("%", ChatFormatting.GOLD)
                        ),
                        MenuIcons.progressBar(unlockedPct, MenuIcons.line(
                                MenuIcons.text(String.valueOf(unlockedRegular), ChatFormatting.YELLOW),
                                MenuIcons.text("/", ChatFormatting.GOLD),
                                MenuIcons.text(String.valueOf(regular.size()), ChatFormatting.YELLOW)
                        ))
                )
        ));

        for (CollectionCategory category : CollectionCategory.values()) {
            gui.setSlot(category.getMenuSlot(), buildCategoryButton(profile, category),
                    (p, slot, action) -> openCategory(p, category));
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
                "Collection Rankings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Toggle displaying global collection", ChatFormatting.GRAY),
                        MenuIcons.plain("rankings in collection menus.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Status", showRankings ? "Enabled" : "Disabled",
                                showRankings ? ChatFormatting.GREEN : ChatFormatting.RED),
                        Component.empty(),
                        MenuIcons.plain("Click to toggle!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> {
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
        defs.sort(Comparator.comparing(CollectionDef::displayName, String.CASE_INSENSITIVE_ORDER));

        int unlocked = category.isBoss() ? countMaxed(profile, defs) : countUnlocked(profile, defs);
        double pct = defs.isEmpty() ? 0.0 : (unlocked * 100.0) / defs.size();
        String metricLabel = category.isBoss() ? "Boss Collections Maxed: " : "Collections Unlocked: ";

        gui.setSlot(4, MenuIcons.button(
                category.getIconItem(),
                category.getDisplayName(),
                category.getTitleColor(),
                List.of(
                        MenuIcons.plain("View your " + category.getDisplayName() + "!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text(metricLabel, ChatFormatting.GRAY),
                                MenuIcons.text(formatPercent(pct), ChatFormatting.YELLOW),
                                MenuIcons.text("%", ChatFormatting.GOLD)
                        ),
                        MenuIcons.progressBar(pct, MenuIcons.line(
                                MenuIcons.text(String.valueOf(unlocked), ChatFormatting.YELLOW),
                                MenuIcons.text("/", ChatFormatting.GOLD),
                                MenuIcons.text(String.valueOf(defs.size()), ChatFormatting.YELLOW)
                        ))
                )
        ));

        int limit = Math.min(defs.size(), CATEGORY_GRID_SLOTS.length);
        for (int i = 0; i < limit; i++) {
            CollectionDef def = defs.get(i);
            gui.setSlot(CATEGORY_GRID_SLOTS[i], buildCollectionEntryButton(profile, def),
                    (p, slot, action) -> openCollection(p, def));
        }

        MenuIcons.addNavigationRow(gui, 5, "Collections", CollectionsGui::open);

        if (!category.isBoss()) {
            long totalCollected = 0L;
            for (CollectionDef def : defs) {
                totalCollected += profile.getCollectionAmount(def.id());
            }
            gui.setSlot(50, MenuIcons.button(
                    Items.EXPERIENCE_BOTTLE,
                    "Your " + category.getShortName() + " Item Rankings",
                    ChatFormatting.GREEN,
                    List.of(
                            MenuIcons.plain("Total items collected across all", ChatFormatting.GRAY),
                            MenuIcons.plain(category.getDisplayName() + ".", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.line(
                                    MenuIcons.text("Total Collected: ", ChatFormatting.GRAY),
                                    MenuIcons.text(MenuIcons.formatCompactNumber(totalCollected), ChatFormatting.YELLOW)
                            )
                    )
            ));
        }

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openCollection(ServerPlayer player, CollectionDef def) {
        CollectionRegistry.loadDefaults();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        long amount = profile.getCollectionAmount(def.id());
        int currentTier = def.getTierForAmount(amount);
        CollectionCategory category = def.category();

        ServerGui gui = new ServerGui(6, Component.literal(def.displayName() + " Collection"));

        String countLabel = category.isBoss() ? "Boss Kills: " : "Total Collected: ";
        List<Component> headerLore = new ArrayList<>();
        headerLore.add(MenuIcons.plain("View all your " + def.displayName() + " Collection", ChatFormatting.GRAY));
        headerLore.add(MenuIcons.plain("progress and rewards!", ChatFormatting.GRAY));
        headerLore.add(Component.empty());
        headerLore.add(MenuIcons.line(
                MenuIcons.text(countLabel, ChatFormatting.GRAY),
                MenuIcons.text(String.format(Locale.ROOT, "%,d", amount), ChatFormatting.YELLOW)
        ));
        if (profile.getCollectionStorage().isShowRankings() && !category.isBoss()) {
            headerLore.add(MenuIcons.line(
                    MenuIcons.text("Profile Progress: ", ChatFormatting.GRAY),
                    MenuIcons.text("Tier " + currentTier + "/" + def.getMaxTier(), ChatFormatting.GOLD)
            ));
        }

        gui.setSlot(4, buildCollectionIcon(
                def,
                currentTier > 0 ? def.displayName() + " " + Enchant.toRoman(currentTier) : def.displayName(),
                currentTier > 0 ? ChatFormatting.YELLOW : ChatFormatting.GREEN,
                headerLore
        ));

        List<CollectionTier> tiers = def.tiers();
        int[] tierSlots = computeTierSlots(tiers.size());
        for (int i = 0; i < Math.min(tiers.size(), tierSlots.length); i++) {
            CollectionTier tier = tiers.get(i);
            boolean unlocked = amount >= tier.amountRequired();
            boolean inProgress = !unlocked && tier.tier() == currentTier + 1;
            Item pane = unlocked
                    ? Items.STAINED_GLASS_PANE.lime()
                    : (inProgress ? Items.STAINED_GLASS_PANE.yellow() : Items.STAINED_GLASS_PANE.red());
            ChatFormatting titleColor = unlocked
                    ? ChatFormatting.GREEN
                    : (inProgress ? ChatFormatting.YELLOW : ChatFormatting.RED);

            double pct = tier.amountRequired() <= 0
                    ? 100.0
                    : Math.clamp((amount * 100.0) / tier.amountRequired(), 0.0, 100.0);

            List<Component> lore = new ArrayList<>();
            lore.add(Component.empty());
            lore.add(MenuIcons.line(
                    MenuIcons.text("Progress: ", ChatFormatting.GRAY),
                    MenuIcons.text(formatPercent(pct) + "%", unlocked ? ChatFormatting.GREEN : ChatFormatting.YELLOW)
            ));
            lore.add(MenuIcons.skyblockBar(pct, 20, ChatFormatting.DARK_GREEN, ChatFormatting.WHITE,
                    MenuIcons.line(
                            MenuIcons.text(MenuIcons.formatCompactNumber(Math.min(amount, tier.amountRequired())),
                                    unlocked ? ChatFormatting.GREEN : ChatFormatting.YELLOW),
                            MenuIcons.text("/", ChatFormatting.GOLD),
                            MenuIcons.text(MenuIcons.formatCompactNumber(tier.amountRequired()), ChatFormatting.YELLOW)
                    )
            ));
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Rewards:", ChatFormatting.GRAY));
            if (tier.skyblockXp() > 0) {
                lore.add(MenuIcons.line(
                        MenuIcons.text("  +" + tier.skyblockXp() + " ", ChatFormatting.AQUA),
                        MenuIcons.text("SkyBlock XP", ChatFormatting.GRAY)
                ));
            }
            for (CollectionReward reward : tier.rewards()) {
                lore.add(formatRewardLore(reward));
            }
            if (tier.hasViewableRecipe()) {
                lore.add(Component.empty());
                lore.add(MenuIcons.plain("Click to view rewards!", ChatFormatting.YELLOW));
            }

            ItemStack tierStack = MenuIcons.button(
                    pane,
                    Math.max(1, tier.tier()),
                    MenuIcons.plain(def.displayName() + " " + Enchant.toRoman(tier.tier()), titleColor),
                    lore,
                    false
            );
            if (tier.hasViewableRecipe()) {
                gui.setSlot(tierSlots[i], tierStack, (p, slot, action) -> openTierRewards(p, def, tier));
            } else {
                gui.setSlot(tierSlots[i], tierStack);
            }
        }

        MenuIcons.addNavigationRow(gui, 5, category.getDisplayName(), p -> openCategory(p, category));
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openTierRewards(ServerPlayer player, CollectionDef def, CollectionTier tier) {
        RecipeRegistry.loadDefaults();
        String title = def.displayName() + " " + Enchant.toRoman(tier.tier()) + " Rewards";
        ServerGui gui = new ServerGui(6, Component.literal(title));

        gui.setSlot(4, buildCollectionIcon(
                def,
                def.displayName() + " " + Enchant.toRoman(tier.tier()),
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.kv("Required", String.format(Locale.ROOT, "%,d", tier.amountRequired()), ChatFormatting.YELLOW)
                )
        ));

        List<CollectionReward> recipeRewards = new ArrayList<>();
        for (CollectionReward reward : tier.rewards()) {
            if (reward.recipeId() != null && !reward.recipeId().isBlank()) {
                recipeRewards.add(reward);
            }
        }

        int count = Math.min(recipeRewards.size(), 7);
        int startSlot = 18 + (9 - Math.max(1, count)) / 2;
        for (int i = 0; i < count; i++) {
            CollectionReward reward = recipeRewards.get(i);
            SkyblockRecipe recipe = resolveRecipe(reward.recipeId());
            if (recipe != null) {
                ItemStack icon = RecipeBookGui.buildRecipePreviewStack(recipe, List.of(
                        Component.empty(),
                        MenuIcons.plain("Click to view recipe!", ChatFormatting.YELLOW)
                ));
                gui.setSlot(startSlot + i, icon, (p, slot, action) ->
                        RecipeBookGui.openRecipe(p, recipe, title,
                                backPlayer -> openTierRewards(backPlayer, def, tier)));
            } else {
                gui.setSlot(startSlot + i, MenuIcons.button(
                        Items.CRAFTING_TABLE,
                        reward.label(),
                        ChatFormatting.GREEN,
                        List.of(MenuIcons.plain("Recipe unlocked at this tier.", ChatFormatting.GRAY))
                ));
            }
        }

        MenuIcons.addNavigationRow(gui, 5, def.displayName() + " Collection", p -> openCollection(p, def));
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    /**
     * Computes symmetric row-2 and row-3 inventory slot indices matching Hypixel's
     * {@code Module:Collection/UI} tier grid layout.
     */
    public static int[] computeTierSlots(int totalTiers) {
        if (totalTiers <= 0) {
            return new int[0];
        }
        if (totalTiers <= 9) {
            int startCol = (9 - totalTiers) / 2;
            int[] slots = new int[totalTiers];
            for (int i = 0; i < totalTiers; i++) {
                slots[i] = 18 + startCol + i;
            }
            return slots;
        }
        int firstRowCount = Math.min(7, (totalTiers + 1) / 2);
        if (totalTiers > 14) {
            firstRowCount = (totalTiers + 1) / 2;
        }
        int secondRowCount = totalTiers - firstRowCount;
        int firstStartCol = (9 - firstRowCount) / 2;
        int secondStartCol = (9 - secondRowCount) / 2;
        int[] slots = new int[totalTiers];
        for (int i = 0; i < firstRowCount; i++) {
            slots[i] = 18 + firstStartCol + i;
        }
        for (int i = 0; i < secondRowCount; i++) {
            slots[firstRowCount + i] = 27 + secondStartCol + i;
        }
        return slots;
    }

    private static ItemStack buildCategoryButton(SkyblockProfile profile, CollectionCategory category) {
        List<CollectionDef> defs = CollectionRegistry.getByCategory(category);
        if (category.isBoss()) {
            int maxed = countMaxed(profile, defs);
            double pct = defs.isEmpty() ? 0.0 : (maxed * 100.0) / defs.size();
            return MenuIcons.button(
                    category.getIconItem(),
                    category.getDisplayName(),
                    category.getTitleColor(),
                    List.of(
                            MenuIcons.plain("View your boss collections and earn", ChatFormatting.GRAY),
                            MenuIcons.plain("rewards from defeating bosses!", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.line(
                                    MenuIcons.text("Boss Collections Maxed: ", ChatFormatting.GRAY),
                                    MenuIcons.text(formatPercent(pct), ChatFormatting.YELLOW),
                                    MenuIcons.text("%", ChatFormatting.GOLD)
                            ),
                            MenuIcons.progressBar(pct, MenuIcons.line(
                                    MenuIcons.text(String.valueOf(maxed), ChatFormatting.YELLOW),
                                    MenuIcons.text("/", ChatFormatting.GOLD),
                                    MenuIcons.text(String.valueOf(defs.size()), ChatFormatting.YELLOW)
                            )),
                            Component.empty(),
                            MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                    )
            );
        }

        int unlocked = countUnlocked(profile, defs);
        double pct = defs.isEmpty() ? 0.0 : (unlocked * 100.0) / defs.size();
        return MenuIcons.button(
                category.getIconItem(),
                category.getDisplayName(),
                category.getTitleColor(),
                List.of(
                        MenuIcons.plain("View your " + category.getDisplayName() + "!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Collections Unlocked: ", ChatFormatting.GRAY),
                                MenuIcons.text(formatPercent(pct), ChatFormatting.YELLOW),
                                MenuIcons.text("%", ChatFormatting.GOLD)
                        ),
                        MenuIcons.progressBar(pct, MenuIcons.line(
                                MenuIcons.text(String.valueOf(unlocked), ChatFormatting.YELLOW),
                                MenuIcons.text("/", ChatFormatting.GOLD),
                                MenuIcons.text(String.valueOf(defs.size()), ChatFormatting.YELLOW)
                        )),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        );
    }

    private static ItemStack buildCollectionEntryButton(SkyblockProfile profile, CollectionDef def) {
        long amount = profile.getCollectionAmount(def.id());
        if (amount <= 0L && !def.category().isBoss()) {
            return MenuIcons.button(
                    Items.DYE.gray(),
                    def.displayName(),
                    ChatFormatting.RED,
                    List.of(
                            MenuIcons.plain("Find this item to add it to your", ChatFormatting.GRAY),
                            MenuIcons.plain("collection and unlock collection", ChatFormatting.GRAY),
                            MenuIcons.plain("rewards!", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.plain("You haven't found this item yet!", ChatFormatting.RED),
                            Component.empty(),
                            MenuIcons.plain("Click to preview tiers!", ChatFormatting.YELLOW)
                    )
            );
        }

        int currentTier = def.getTierForAmount(amount);
        CollectionTier nextTier = def.getNextTier(amount);
        String title = currentTier > 0
                ? def.displayName() + " " + Enchant.toRoman(currentTier)
                : def.displayName();
        ChatFormatting titleColor = def.isMaxed(amount) ? ChatFormatting.GOLD : ChatFormatting.GREEN;

        List<Component> lore = new ArrayList<>();
        lore.add(MenuIcons.plain("View all your " + def.displayName() + " Collection", ChatFormatting.GRAY));
        lore.add(MenuIcons.plain("progress and rewards!", ChatFormatting.GRAY));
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
            lore.add(MenuIcons.skyblockBar(pct, 20, ChatFormatting.DARK_GREEN, ChatFormatting.WHITE,
                    MenuIcons.line(
                            MenuIcons.text(MenuIcons.formatCompactNumber(amount), ChatFormatting.YELLOW),
                            MenuIcons.text("/", ChatFormatting.GOLD),
                            MenuIcons.text(MenuIcons.formatCompactNumber(nextTier.amountRequired()), ChatFormatting.YELLOW)
                    )
            ));
            lore.add(Component.empty());
            lore.add(MenuIcons.plain(def.displayName() + " " + Enchant.toRoman(nextTier.tier()) + " Rewards:", ChatFormatting.GRAY));
            if (nextTier.skyblockXp() > 0) {
                lore.add(MenuIcons.line(
                        MenuIcons.text("  +" + nextTier.skyblockXp() + " ", ChatFormatting.AQUA),
                        MenuIcons.text("SkyBlock XP", ChatFormatting.GRAY)
                ));
            }
            for (CollectionReward reward : nextTier.rewards()) {
                lore.add(formatRewardLore(reward));
            }
        } else {
            String countLabel = def.category().isBoss() ? "Boss Kills: " : "Total Collected: ";
            lore.add(MenuIcons.line(
                    MenuIcons.text(countLabel, ChatFormatting.GRAY),
                    MenuIcons.text(String.format(Locale.ROOT, "%,d", amount), ChatFormatting.YELLOW)
            ));
            lore.add(MenuIcons.plain(SkyblockIcons.CHECK + " Collection Maxed!", ChatFormatting.GREEN));
        }

        lore.add(Component.empty());
        lore.add(MenuIcons.plain("Click to view!", ChatFormatting.YELLOW));
        return buildCollectionIcon(def, title, titleColor, lore);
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

    private static Component formatRewardLore(CollectionReward reward) {
        return switch (reward.type()) {
            case SKILL_XP -> MenuIcons.line(
                    MenuIcons.text("  +" + String.format(Locale.ROOT, "%,.0f", reward.skillXp()) + " ", ChatFormatting.DARK_AQUA),
                    MenuIcons.text((reward.skillType() != null ? reward.skillType().getDisplayName() : "") + " Experience", ChatFormatting.GRAY)
            );
            case RECIPE, TRADE -> MenuIcons.plain("  " + reward.label(), ChatFormatting.GREEN);
            case EXP_DISCOUNT -> MenuIcons.plain("  " + reward.label(), ChatFormatting.BLUE);
            case ITEM -> MenuIcons.plain("  " + reward.label(), ChatFormatting.GOLD);
            default -> MenuIcons.plain("  " + reward.label(), ChatFormatting.GRAY);
        };
    }

    private static SkyblockRecipe resolveRecipe(String recipeOrOutputId) {
        SkyblockRecipe byId = RecipeRegistry.get(recipeOrOutputId);
        if (byId != null) {
            return byId;
        }
        return RecipeRegistry.getPrimaryByOutputItem(recipeOrOutputId);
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
