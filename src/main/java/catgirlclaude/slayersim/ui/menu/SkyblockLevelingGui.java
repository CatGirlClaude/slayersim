package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.collection.CollectionDef;
import catgirlclaude.slayersim.collection.CollectionRegistry;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.SkyblockLevelRewards;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.TabListManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 1:1 Hypixel SkyBlock "SkyBlock Leveling" menu (6x9, {@code reference/guis/152_skyblock_leveling.md})
 * plus drill-down views for Leveling Rewards, Ways to Level Up (SkyBlock XP Guide), and Prefix Emblems.
 */
public final class SkyblockLevelingGui {

    public static final int SLOT_RANKING = 4;
    public static final int SLOT_WAYS_TO_LEVEL_UP = 16;
    public static final int SLOT_LEVEL_CURRENT = 19;
    public static final int SLOT_LEVEL_NEXT = 20;
    public static final int SLOT_LEVEL_PLUS_2 = 21;
    public static final int SLOT_LEVEL_PLUS_3 = 22;
    public static final int SLOT_LEVEL_PLUS_4 = 23;
    public static final int SLOT_XP_GUIDE = 25;
    public static final int SLOT_NEXT_MILESTONE = 30;
    public static final int SLOT_LEVELING_REWARDS = 34;
    public static final int SLOT_PREFIX_EMBLEMS = 43;
    public static final int SLOT_GO_BACK = 48;
    public static final int SLOT_CLOSE = 49;
    public static final int SLOT_LEVELS_IN_CHAT = 50;

    private static final int[] INNER_GRID_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private SkyblockLevelingGui() {
    }

    public static void open(ServerPlayer player) {
        open(player, true);
    }

    public static void open(ServerPlayer player, boolean fromSkyblockMenu) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        int totalXp = SkyblockLevelRewards.computeSkyblockXp(profile);
        int currentLevel = totalXp / SkyblockLevelRewards.XP_PER_LEVEL;
        int xpIntoLevel = SkyblockLevelRewards.getXpIntoCurrentLevel(totalXp);
        int maxObtainableXp = Math.max(1, SkyblockLevelRewards.computeMaxObtainableSkyblockXp());
        double completionPct = Math.min(100.0, (totalXp * 100.0) / maxObtainableXp);

        ChatFormatting levelColor = MenuIcons.skyblockLevelColor(currentLevel);
        int totalHp = SkyblockLevelRewards.getTotalHealthBonus(currentLevel);
        int totalStr = SkyblockLevelRewards.getTotalStrengthBonus(currentLevel);

        ServerGui gui = new ServerGui(6, Component.literal("SkyBlock Leveling"));

        // Slot 4: Your SkyBlock Level Ranking
        gui.setSlot(SLOT_RANKING, MenuIcons.button(
                Items.PAINTING,
                "Your SkyBlock Level Ranking",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain(profile.isSandboxMode() ? "Sandbox Mode" : "Classic Mode", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.kv("Your level", String.valueOf(currentLevel), levelColor),
                        MenuIcons.kv("You have", String.format(Locale.ROOT, "%,d XP", totalXp), ChatFormatting.AQUA),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("You have completed ", ChatFormatting.GRAY),
                                MenuIcons.text(String.format(Locale.ROOT, "%.1f%%", completionPct), ChatFormatting.DARK_AQUA),
                                MenuIcons.text(" of the", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("total SkyBlock XP Tasks.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Permanent Stat Bonuses:", ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text(" +", ChatFormatting.DARK_GRAY),
                                MenuIcons.text(String.format(Locale.ROOT, "%,d%s Health", totalHp, SkyblockIcons.HEALTH), ChatFormatting.RED)
                        ),
                        MenuIcons.line(
                                MenuIcons.text(" +", ChatFormatting.DARK_GRAY),
                                MenuIcons.text(String.format(Locale.ROOT, "%,d%s Strength", totalStr, SkyblockIcons.STRENGTH), ChatFormatting.RED)
                        ),
                        Component.empty(),
                        MenuIcons.plain("Singleplayer Sandbox Profile", ChatFormatting.DARK_GRAY)
                )
        ));

        // Slot 16: Ways to Level Up
        gui.setSlot(SLOT_WAYS_TO_LEVEL_UP, MenuIcons.button(
                Items.REDSTONE_TORCH,
                "Ways to Level Up",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Learn more about the different ways", ChatFormatting.GRAY),
                        MenuIcons.plain("to earn SkyBlock XP.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Also see a specific breakdown of", ChatFormatting.GRAY),
                        MenuIcons.plain("where all your XP comes from!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> {
            MenuIcons.playClickSound(p);
            openWaysToLevelUp(p);
        });

        // Slot 19: Current Level
        List<Component> currentLore = new ArrayList<>();
        currentLore.add(MenuIcons.plain("Your Level", ChatFormatting.DARK_GRAY));
        currentLore.add(Component.empty());
        if (currentLevel > 0) {
            List<Component> rewards = SkyblockLevelRewards.buildRewardLinesForLevel(currentLevel, " ");
            currentLore.add(MenuIcons.plain(rewards.size() == 1 ? "Reward:" : "Rewards:", ChatFormatting.GRAY));
            currentLore.addAll(rewards);
            currentLore.add(Component.empty());
            currentLore.add(MenuIcons.bold("UNLOCKED", ChatFormatting.GREEN));
        } else {
            currentLore.add(MenuIcons.line(
                    MenuIcons.text("Earn ", ChatFormatting.GRAY),
                    MenuIcons.text("100 SkyBlock XP", ChatFormatting.AQUA),
                    MenuIcons.text(" to reach", ChatFormatting.GRAY)
            ));
            currentLore.add(MenuIcons.plain("your first SkyBlock Level!", ChatFormatting.GRAY));
        }
        currentLore.add(Component.empty());
        currentLore.add(MenuIcons.plain("Click to view rewards!", ChatFormatting.YELLOW));

        gui.setSlot(SLOT_LEVEL_CURRENT, MenuIcons.button(
                Items.STAINED_GLASS.lime(),
                MenuIcons.text("Level " + currentLevel, levelColor),
                currentLore
        ), (p, slot, action) -> {
            MenuIcons.playClickSound(p);
            openLevelingRewards(p, 0, false);
        });

        // Slot 20: Next Level (L + 1)
        int nextLevel = currentLevel + 1;
        List<Component> nextRewards = SkyblockLevelRewards.buildRewardLinesForLevel(nextLevel, " ");
        List<Component> nextLore = new ArrayList<>();
        nextLore.add(MenuIcons.plain("Next Level", ChatFormatting.DARK_GRAY));
        nextLore.add(Component.empty());
        nextLore.add(MenuIcons.plain(nextRewards.size() == 1 ? "Reward:" : "Rewards:", ChatFormatting.GRAY));
        nextLore.addAll(nextRewards);
        nextLore.add(Component.empty());
        nextLore.add(MenuIcons.plain("Progress to Level Up:", ChatFormatting.GRAY));
        nextLore.add(MenuIcons.skyblockBar(
                xpIntoLevel,
                25,
                ChatFormatting.GOLD,
                ChatFormatting.WHITE,
                MenuIcons.line(
                        MenuIcons.text(String.valueOf(xpIntoLevel), ChatFormatting.GOLD),
                        MenuIcons.text("/", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(SkyblockLevelRewards.XP_PER_LEVEL + " XP", ChatFormatting.GOLD)
                )
        ));
        nextLore.add(Component.empty());
        nextLore.add(MenuIcons.plain("Click to view rewards!", ChatFormatting.YELLOW));

        gui.setSlot(SLOT_LEVEL_NEXT, MenuIcons.button(
                Items.STAINED_GLASS_PANE.yellow(),
                MenuIcons.text("Level " + nextLevel, MenuIcons.skyblockLevelColor(nextLevel)),
                nextLore
        ), (p, slot, action) -> {
            MenuIcons.playClickSound(p);
            openLevelingRewards(p, 0, false);
        });

        // Slots 21..23: Upcoming Levels (L + 2 .. L + 4)
        int[] upcomingSlots = {SLOT_LEVEL_PLUS_2, SLOT_LEVEL_PLUS_3, SLOT_LEVEL_PLUS_4};
        for (int i = 0; i < upcomingSlots.length; i++) {
            int futureLevel = currentLevel + 2 + i;
            List<Component> futureRewards = SkyblockLevelRewards.buildRewardLinesForLevel(futureLevel, " ");
            List<Component> futureLore = new ArrayList<>();
            futureLore.add(MenuIcons.plain(futureRewards.size() == 1 ? "Reward:" : "Rewards:", ChatFormatting.GRAY));
            futureLore.addAll(futureRewards);
            futureLore.add(Component.empty());
            futureLore.add(MenuIcons.plain("Click to view rewards!", ChatFormatting.YELLOW));

            gui.setSlot(upcomingSlots[i], MenuIcons.button(
                    Items.STAINED_GLASS_PANE.red(),
                    MenuIcons.text("Level " + futureLevel, MenuIcons.skyblockLevelColor(futureLevel)),
                    futureLore
            ), (p, slot, action) -> {
                MenuIcons.playClickSound(p);
                openLevelingRewards(p, 0, false);
            });
        }

        // Slot 25: SkyBlock XP Guide
        gui.setSlot(SLOT_XP_GUIDE, MenuIcons.texturedHead(
                MenuIcons.TEX_SKYBLOCK_LEVEL,
                SkyblockIcons.FLAG + " SkyBlock XP Guide",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Your ", ChatFormatting.GRAY),
                                MenuIcons.text("SkyBlock XP Guide ", ChatFormatting.GOLD),
                                MenuIcons.text("tracks the", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("progress you have made through", ChatFormatting.GRAY),
                        MenuIcons.plain("SkyBlock.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Complete tasks within your current", ChatFormatting.GRAY),
                        MenuIcons.plain("game stage to increase your", ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text("SkyBlock Level ", ChatFormatting.AQUA),
                                MenuIcons.text("and become a ", ChatFormatting.GRAY),
                                MenuIcons.text("Master", ChatFormatting.LIGHT_PURPLE)
                        ),
                        MenuIcons.plain("of SkyBlock!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /skyblockxp", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> {
            MenuIcons.playClickSound(p);
            openWaysToLevelUp(p);
        });

        // Slot 30: Next Milestone Level
        int nextMilestone = SkyblockLevelRewards.getNextMilestoneLevel(currentLevel);
        int xpLeft = Math.max(0, (nextMilestone * SkyblockLevelRewards.XP_PER_LEVEL) - totalXp);
        int levelsLeft = Math.max(1, nextMilestone - currentLevel);
        List<Component> milestoneRewards = SkyblockLevelRewards.buildRewardLinesForLevel(nextMilestone, " ");
        List<Component> milestoneLore = new ArrayList<>();
        milestoneLore.add(MenuIcons.plain("Next Milestone Level", ChatFormatting.DARK_GRAY));
        milestoneLore.add(Component.empty());
        milestoneLore.add(MenuIcons.plain(milestoneRewards.size() == 1 ? "Reward:" : "Rewards:", ChatFormatting.GRAY));
        milestoneLore.addAll(milestoneRewards);
        milestoneLore.add(Component.empty());
        milestoneLore.add(MenuIcons.line(
                MenuIcons.text("XP Left to Gain: ", ChatFormatting.GRAY),
                MenuIcons.text(String.format(Locale.ROOT, "%,d XP ", xpLeft), ChatFormatting.AQUA),
                MenuIcons.text("(" + levelsLeft + (levelsLeft == 1 ? " Level)" : " Levels)"), ChatFormatting.DARK_GRAY)
        ));
        milestoneLore.add(Component.empty());
        milestoneLore.add(MenuIcons.plain("Click to view rewards!", ChatFormatting.YELLOW));

        gui.setSlot(SLOT_NEXT_MILESTONE, MenuIcons.button(
                SkyblockLevelRewards.getMilestoneIcon(nextMilestone),
                MenuIcons.text("Level " + nextMilestone, MenuIcons.skyblockLevelColor(nextMilestone)),
                milestoneLore
        ), (p, slot, action) -> {
            MenuIcons.playClickSound(p);
            openLevelingRewards(p, 0, false);
        });

        // Slot 34: Leveling Rewards
        int totalMilestones = SkyblockLevelRewards.getAllMilestoneLevels().size();
        int unlockedMilestones = SkyblockLevelRewards.countUnlockedMilestones(currentLevel);
        double milestonePct = totalMilestones == 0 ? 0.0 : (unlockedMilestones * 100.0) / totalMilestones;
        gui.setSlot(SLOT_LEVELING_REWARDS, MenuIcons.button(
                Items.CHEST,
                "Leveling Rewards",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View all the rewards you can unlock", ChatFormatting.GRAY),
                        MenuIcons.plain("by leveling up your SkyBlock Level.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Progress to Max: ", ChatFormatting.GRAY),
                                MenuIcons.text(String.format(Locale.ROOT, "%.1f%%", milestonePct), ChatFormatting.DARK_AQUA)
                        ),
                        MenuIcons.skyblockBar(
                                milestonePct,
                                25,
                                ChatFormatting.DARK_AQUA,
                                ChatFormatting.WHITE,
                                MenuIcons.line(
                                        MenuIcons.text(String.valueOf(unlockedMilestones), ChatFormatting.DARK_AQUA),
                                        MenuIcons.text("/", ChatFormatting.AQUA),
                                        MenuIcons.text(String.valueOf(totalMilestones), ChatFormatting.DARK_AQUA)
                                )
                        ),
                        Component.empty(),
                        MenuIcons.plain("Click to view rewards!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> {
            MenuIcons.playClickSound(p);
            openLevelingRewards(p, 0, false);
        });

        // Slot 43: Prefix Emblems
        SkyblockLevelRewards.SkyblockEmblem activeEmblem =
                SkyblockLevelRewards.SkyblockEmblem.fromId(profile.getSelectedEmblem());
        String emblemSummary = activeEmblem == SkyblockLevelRewards.SkyblockEmblem.NONE
                ? "None"
                : activeEmblem.displayName() + " " + activeEmblem.symbol();
        gui.setSlot(SLOT_PREFIX_EMBLEMS, MenuIcons.button(
                Items.NAME_TAG,
                "Prefix Emblems",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Add some spice by having an emblem", ChatFormatting.GRAY),
                        MenuIcons.plain("next to your name in chat and in tab!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Emblems are unlocked through", ChatFormatting.GRAY),
                        MenuIcons.plain("various activities such as leveling up", ChatFormatting.GRAY),
                        MenuIcons.plain("or completing achievements!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Selected Emblem", emblemSummary, ChatFormatting.AQUA),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> {
            MenuIcons.playClickSound(p);
            openPrefixEmblems(p);
        });

        // Row 5 Navigation & Settings
        MenuIcons.addNavigationRow(gui, 5, fromSkyblockMenu);

        boolean showInChat = profile.isShowSkyblockLevelsInChat();
        gui.setSlot(SLOT_LEVELS_IN_CHAT, MenuIcons.button(
                showInChat ? Items.DYE.lime() : Items.DYE.gray(),
                "SkyBlock Levels in Chat",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.plain("View other players' SkyBlock Level", ChatFormatting.GRAY),
                        MenuIcons.plain("and their selected emblem in their", ChatFormatting.GRAY),
                        MenuIcons.plain("chat messages.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.bold(showInChat ? "ENABLED" : "DISABLED",
                                showInChat ? ChatFormatting.GREEN : ChatFormatting.RED),
                        Component.empty(),
                        MenuIcons.plain(showInChat ? "Click to disable!" : "Click to enable!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> {
            MenuIcons.playClickSound(p);
            profile.setShowSkyblockLevelsInChat(!showInChat);
            open(p, fromSkyblockMenu);
        });

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openLevelingRewards(ServerPlayer player, int page, boolean showAllLevels) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        int totalXp = SkyblockLevelRewards.computeSkyblockXp(profile);
        int currentLevel = totalXp / SkyblockLevelRewards.XP_PER_LEVEL;
        int totalHp = SkyblockLevelRewards.getTotalHealthBonus(currentLevel);
        int totalStr = SkyblockLevelRewards.getTotalStrengthBonus(currentLevel);

        List<Integer> entries;
        if (showAllLevels) {
            entries = new ArrayList<>(SkyblockLevelRewards.MAX_TRACKED_REWARD_LEVEL);
            for (int lvl = 1; lvl <= SkyblockLevelRewards.MAX_TRACKED_REWARD_LEVEL; lvl++) {
                entries.add(lvl);
            }
        } else {
            entries = SkyblockLevelRewards.getAllMilestoneLevels();
        }

        int perPage = INNER_GRID_SLOTS.length;
        int totalPages = Math.max(1, (entries.size() + perPage - 1) / perPage);
        int clampedPage = Math.clamp(page, 0, totalPages - 1);

        ServerGui gui = new ServerGui(6, Component.literal("Leveling Rewards"));

        gui.setSlot(4, MenuIcons.button(
                Items.CHEST,
                "Leveling Rewards",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.kv("Your SkyBlock Level", String.valueOf(currentLevel), MenuIcons.skyblockLevelColor(currentLevel)),
                        MenuIcons.kv("Milestones Unlocked",
                                SkyblockLevelRewards.countUnlockedMilestones(currentLevel) + "/"
                                        + SkyblockLevelRewards.getAllMilestoneLevels().size(),
                                ChatFormatting.DARK_AQUA),
                        Component.empty(),
                        MenuIcons.plain("Cumulative Stat Bonuses:", ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text(" +", ChatFormatting.DARK_GRAY),
                                MenuIcons.text(String.format(Locale.ROOT, "%,d%s Health", totalHp, SkyblockIcons.HEALTH), ChatFormatting.RED)
                        ),
                        MenuIcons.line(
                                MenuIcons.text(" +", ChatFormatting.DARK_GRAY),
                                MenuIcons.text(String.format(Locale.ROOT, "%,d%s Strength", totalStr, SkyblockIcons.STRENGTH), ChatFormatting.RED)
                        )
                )
        ));

        int nextMilestone = SkyblockLevelRewards.getNextMilestoneLevel(currentLevel);
        int start = clampedPage * perPage;
        for (int i = 0; i < perPage; i++) {
            int idx = start + i;
            if (idx >= entries.size()) {
                break;
            }
            int lvl = entries.get(idx);
            boolean unlocked = currentLevel >= lvl;
            boolean isNextTarget = showAllLevels ? (lvl == currentLevel + 1) : (lvl == nextMilestone);

            Item icon;
            if (unlocked) {
                icon = Items.STAINED_GLASS_PANE.lime();
            } else if (isNextTarget) {
                icon = Items.STAINED_GLASS_PANE.yellow();
            } else {
                icon = showAllLevels ? Items.STAINED_GLASS_PANE.red() : SkyblockLevelRewards.getMilestoneIcon(lvl);
            }

            List<Component> rewards = SkyblockLevelRewards.buildRewardLinesForLevel(lvl, " ");
            List<Component> lore = new ArrayList<>();
            if (unlocked) {
                lore.add(MenuIcons.plain("Unlocked", ChatFormatting.GREEN));
            } else if (isNextTarget) {
                lore.add(MenuIcons.plain("Next Target", ChatFormatting.YELLOW));
            } else {
                lore.add(MenuIcons.plain("Locked", ChatFormatting.RED));
            }
            lore.add(Component.empty());
            lore.add(MenuIcons.plain(rewards.size() == 1 ? "Reward:" : "Rewards:", ChatFormatting.GRAY));
            lore.addAll(rewards);
            if (!unlocked) {
                int xpLeft = Math.max(0, (lvl * SkyblockLevelRewards.XP_PER_LEVEL) - totalXp);
                lore.add(Component.empty());
                lore.add(MenuIcons.kv("XP Left", String.format(Locale.ROOT, "%,d XP", xpLeft), ChatFormatting.AQUA));
            } else {
                lore.add(Component.empty());
                lore.add(MenuIcons.bold("UNLOCKED", ChatFormatting.GREEN));
            }

            gui.setSlot(INNER_GRID_SLOTS[i], MenuIcons.button(
                    icon,
                    MenuIcons.text("Level " + lvl, MenuIcons.skyblockLevelColor(lvl)),
                    lore
            ));
        }

        if (clampedPage > 0) {
            gui.setSlot(45, MenuIcons.texturedHead(
                    MenuIcons.TEX_PREV_PAGE,
                    "Previous Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + clampedPage + "/" + totalPages, ChatFormatting.YELLOW))
            ), (p, slot, action) -> {
                MenuIcons.playClickSound(p);
                openLevelingRewards(p, clampedPage - 1, showAllLevels);
            });
        }
        if (clampedPage + 1 < totalPages) {
            gui.setSlot(53, MenuIcons.texturedHead(
                    MenuIcons.TEX_NEXT_PAGE,
                    "Next Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (clampedPage + 2) + "/" + totalPages, ChatFormatting.YELLOW))
            ), (p, slot, action) -> {
                MenuIcons.playClickSound(p);
                openLevelingRewards(p, clampedPage + 1, showAllLevels);
            });
        }

        MenuIcons.addNavigationRow(gui, 5, "SkyBlock Leveling", p -> open(p, true));

        gui.setSlot(50, MenuIcons.button(
                showAllLevels ? Items.BOOK : Items.COMPASS,
                showAllLevels ? "View Milestones Only" : "View All Levels",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.plain(showAllLevels
                                ? "Currently showing Levels 1-" + SkyblockLevelRewards.MAX_TRACKED_REWARD_LEVEL + "."
                                : "Currently showing major milestone levels.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to switch view!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> {
            MenuIcons.playClickSound(p);
            openLevelingRewards(p, 0, !showAllLevels);
        });

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openWaysToLevelUp(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        int skillXp = SkyblockLevelRewards.computeSkillSkyblockXp(profile);
        int maxSkillXp = Math.max(1, SkyblockLevelRewards.computeMaxSkillSkyblockXp());
        int colXp = SkyblockLevelRewards.computeCollectionSkyblockXp(profile);
        int maxColXp = Math.max(1, SkyblockLevelRewards.computeMaxCollectionSkyblockXp());
        int slayerXp = SkyblockLevelRewards.computeSlayerSkyblockXp(profile);
        int maxSlayerXp = Math.max(1, SkyblockLevelRewards.computeMaxSlayerSkyblockXp());
        int bonusXp = profile.getBonusSkyblockXp();
        int totalXp = skillXp + colXp + slayerXp + bonusXp;
        int currentLevel = totalXp / SkyblockLevelRewards.XP_PER_LEVEL;
        int maxObtainable = Math.max(1, SkyblockLevelRewards.computeMaxObtainableSkyblockXp());
        double totalPct = Math.min(100.0, (totalXp * 100.0) / maxObtainable);

        ServerGui gui = new ServerGui(6, Component.literal("Ways to Level Up"));

        gui.setSlot(4, MenuIcons.button(
                Items.REDSTONE_TORCH,
                "SkyBlock XP Breakdown",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.kv("SkyBlock Level", String.valueOf(currentLevel), MenuIcons.skyblockLevelColor(currentLevel)),
                        MenuIcons.kv("Total SkyBlock XP", String.format(Locale.ROOT, "%,d XP", totalXp), ChatFormatting.AQUA),
                        MenuIcons.kv("Completion", String.format(Locale.ROOT, "%.1f%%", totalPct), ChatFormatting.DARK_AQUA),
                        Component.empty(),
                        MenuIcons.plain("Click any category below to jump", ChatFormatting.GRAY),
                        MenuIcons.plain("straight to its progression menu!", ChatFormatting.GRAY)
                )
        ));

        // Slot 20: Skills
        double skillPct = Math.min(100.0, (skillXp * 100.0) / maxSkillXp);
        gui.setSlot(20, MenuIcons.button(
                Items.DIAMOND_SWORD,
                "Skills",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Level up Skills to earn SkyBlock XP,", ChatFormatting.GRAY),
                        MenuIcons.plain("Coins, and permanent stats.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("SkyBlock XP Earned",
                                String.format(Locale.ROOT, "%,d/%,d XP", skillXp, maxSkillXp),
                                ChatFormatting.AQUA),
                        MenuIcons.skyblockBar(skillPct, 25, ChatFormatting.DARK_AQUA, ChatFormatting.WHITE,
                                MenuIcons.text(String.format(Locale.ROOT, "%.1f%%", skillPct), ChatFormatting.AQUA)),
                        Component.empty(),
                        MenuIcons.plain("Click to view Skills!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> {
            MenuIcons.playClickSound(p);
            SkillsGui.open(p);
        });

        // Slot 22: Collections
        CollectionRegistry.loadDefaults();
        int unlockedTiers = 0;
        int totalTiers = 0;
        for (CollectionDef def : CollectionRegistry.allRegular()) {
            long amt = profile.getCollectionAmount(def.id());
            unlockedTiers += def.getTierForAmount(amt);
            totalTiers += def.getMaxTier();
        }
        double colPct = Math.min(100.0, (colXp * 100.0) / maxColXp);
        gui.setSlot(22, MenuIcons.button(
                Items.PAINTING,
                "Collections",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Unlock Collection tiers to earn", ChatFormatting.GRAY),
                        MenuIcons.plain("recipes, Skill XP, and SkyBlock XP.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Tiers Unlocked", unlockedTiers + "/" + totalTiers, ChatFormatting.YELLOW),
                        MenuIcons.kv("SkyBlock XP Earned",
                                String.format(Locale.ROOT, "%,d/%,d XP", colXp, maxColXp),
                                ChatFormatting.AQUA),
                        MenuIcons.skyblockBar(colPct, 25, ChatFormatting.DARK_AQUA, ChatFormatting.WHITE,
                                MenuIcons.text(String.format(Locale.ROOT, "%.1f%%", colPct), ChatFormatting.AQUA)),
                        Component.empty(),
                        MenuIcons.plain("Click to view Collections!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> {
            MenuIcons.playClickSound(p);
            CollectionsGui.open(p);
        });

        // Slot 24: Slayers
        double slayerPct = Math.min(100.0, (slayerXp * 100.0) / maxSlayerXp);
        List<Component> slayerLore = new ArrayList<>();
        slayerLore.add(MenuIcons.plain("Defeat Slayer bosses and level up", ChatFormatting.GRAY));
        slayerLore.add(MenuIcons.plain("Slayer types for SkyBlock XP.", ChatFormatting.GRAY));
        slayerLore.add(Component.empty());
        for (SlayerType type : SlayerType.values()) {
            slayerLore.add(MenuIcons.kv(" " + type.getDisplayName(),
                    "Lv " + profile.getSlayerLevel(type) + "/9",
                    ChatFormatting.LIGHT_PURPLE));
        }
        slayerLore.add(Component.empty());
        slayerLore.add(MenuIcons.kv("SkyBlock XP Earned",
                String.format(Locale.ROOT, "%,d/%,d XP", slayerXp, maxSlayerXp),
                ChatFormatting.AQUA));
        slayerLore.add(MenuIcons.skyblockBar(slayerPct, 25, ChatFormatting.DARK_AQUA, ChatFormatting.WHITE,
                MenuIcons.text(String.format(Locale.ROOT, "%.1f%%", slayerPct), ChatFormatting.AQUA)));
        slayerLore.add(Component.empty());
        slayerLore.add(MenuIcons.plain("Click to view Slayers!", ChatFormatting.YELLOW));

        gui.setSlot(24, MenuIcons.texturedHead(
                MenuIcons.TEX_SLAYER_ICON,
                "Slayers",
                ChatFormatting.GREEN,
                slayerLore
        ), (p, slot, action) -> {
            MenuIcons.playClickSound(p);
            MaddoxGui.open(p);
        });

        if (bonusXp > 0) {
            gui.setSlot(31, MenuIcons.button(
                    Items.NETHER_STAR,
                    "Bonus SkyBlock XP",
                    ChatFormatting.AQUA,
                    List.of(
                            MenuIcons.plain("Additional SkyBlock XP granted via", ChatFormatting.GRAY),
                            MenuIcons.plain("sandbox commands or bonuses.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.kv("Bonus XP", String.format(Locale.ROOT, "+%,d XP", bonusXp), ChatFormatting.AQUA)
                    )
            ));
        }

        MenuIcons.addNavigationRow(gui, 5, "SkyBlock Leveling", p -> open(p, true));
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openPrefixEmblems(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        int currentLevel = SkyblockLevelRewards.computeSkyblockLevel(profile);
        ChatFormatting levelColor = MenuIcons.skyblockLevelColor(currentLevel);
        SkyblockLevelRewards.SkyblockEmblem selected =
                SkyblockLevelRewards.SkyblockEmblem.fromId(profile.getSelectedEmblem());

        ServerGui gui = new ServerGui(6, Component.literal("Prefix Emblems"));

        String previewSymbol = (selected.isUnlocked(currentLevel) && !selected.symbol().isEmpty())
                ? selected.symbol()
                : "";
        gui.setSlot(4, MenuIcons.button(
                Items.NAME_TAG,
                "Prefix Emblems",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Choose an unlocked emblem to display", ChatFormatting.GRAY),
                        MenuIcons.plain("beside your SkyBlock Level in Tab & Chat!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Preview: ", ChatFormatting.GRAY),
                                MenuIcons.text("[", ChatFormatting.DARK_GRAY),
                                MenuIcons.text(String.valueOf(currentLevel), levelColor),
                                MenuIcons.text(previewSymbol, ChatFormatting.GRAY),
                                MenuIcons.text("] ", ChatFormatting.DARK_GRAY),
                                MenuIcons.text(player.getName().getString(), ChatFormatting.WHITE)
                        )
                )
        ));

        SkyblockLevelRewards.SkyblockEmblem[] emblems = SkyblockLevelRewards.SkyblockEmblem.values();
        for (int i = 0; i < emblems.length && i < 8; i++) {
            SkyblockLevelRewards.SkyblockEmblem emblem = emblems[i];
            boolean unlocked = emblem.isUnlocked(currentLevel);
            boolean isSelected = selected == emblem;

            List<Component> lore = new ArrayList<>();
            if (!emblem.symbol().isEmpty()) {
                lore.add(MenuIcons.line(
                        MenuIcons.text("Preview: ", ChatFormatting.GRAY),
                        MenuIcons.text("[", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.valueOf(currentLevel), levelColor),
                        MenuIcons.text(emblem.symbol(), unlocked ? ChatFormatting.WHITE : ChatFormatting.DARK_GRAY),
                        MenuIcons.text("]", ChatFormatting.DARK_GRAY)
                ));
                lore.add(Component.empty());
            }
            if (emblem.requiredLevel() > 0) {
                lore.add(MenuIcons.kv("Required Level", String.valueOf(emblem.requiredLevel()),
                        unlocked ? ChatFormatting.GREEN : ChatFormatting.RED));
                lore.add(Component.empty());
            }
            if (isSelected) {
                lore.add(MenuIcons.bold("SELECTED", ChatFormatting.GREEN));
            } else if (unlocked) {
                lore.add(MenuIcons.plain("Click to select!", ChatFormatting.YELLOW));
            } else {
                lore.add(MenuIcons.bold("LOCKED", ChatFormatting.RED));
            }

            String title = emblem.symbol().isEmpty()
                    ? emblem.displayName()
                    : emblem.displayName() + " " + emblem.symbol();
            ChatFormatting titleColor = isSelected
                    ? ChatFormatting.GREEN
                    : (unlocked ? ChatFormatting.AQUA : ChatFormatting.RED);

            gui.setSlot(19 + i, MenuIcons.button(
                    emblem.icon(),
                    MenuIcons.text(title, titleColor),
                    lore,
                    isSelected
            ), (p, slot, action) -> {
                if (!emblem.isUnlocked(currentLevel)) {
                    MenuIcons.playErrorSound(p);
                    return;
                }
                MenuIcons.playClickSound(p);
                profile.setSelectedEmblem(emblem.id());
                TabListManager.updatePlayer(p);
                openPrefixEmblems(p);
            });
        }

        MenuIcons.addNavigationRow(gui, 5, "SkyBlock Leveling", p -> open(p, true));
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }
}
