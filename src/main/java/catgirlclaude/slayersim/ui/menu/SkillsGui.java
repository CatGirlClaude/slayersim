package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.combat.CombatXpManager;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.stats.SkillLevelUpNotifier;
import catgirlclaude.slayersim.stats.SkillRewards;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 1:1 Hypixel SkyBlock "Your Skills" menu (6x9, {@code reference/guis/042_your_skills.md}),
 * serpentine progression tracks for all skills ({@code 044–087}), and the Dungeoneering +
 * Catacombs Rewards menus ({@code 089_dungeoneering.md}, {@code 091_catacombs_rewards.md}).
 */
public final class SkillsGui {

    /**
     * 10 non-cosmetic skills in live SkyBlock:
     * Combat, Farming, Fishing, Mining, Foraging, Enchanting, Alchemy, Carpentry, Taming, Hunting.
     */
    public static final int NON_COSMETIC_SKILL_COUNT = 10;

    public static final int SCROLL_STEP = 2;
    public static final int FAST_SCROLL_STEP = 8;

    private SkillsGui() {
    }

    public static int trackRow(int level) {
        if (level < 0) {
            throw new IllegalArgumentException("Skill level must be non-negative: " + level);
        }
        return switch (level % 10) {
            case 0, 1, 2 -> 3;
            case 3, 9 -> 2;
            case 4, 8 -> 1;
            case 5, 6, 7 -> 0;
            default -> 3;
        };
    }

    public static int trackWorldCol(int level) {
        if (level < 0) {
            throw new IllegalArgumentException("Skill level must be non-negative: " + level);
        }
        int q = level / 10;
        return switch (level % 10) {
            case 0 -> q * 4;
            case 1 -> q * 4 + 1;
            case 2, 3, 4, 5 -> q * 4 + 2;
            case 6 -> q * 4 + 3;
            case 7, 8, 9 -> q * 4 + 4;
            default -> q * 4;
        };
    }

    public static int trackSlotFor(int level, int scrollCol) {
        if (level < 0) {
            return -1;
        }
        int screenCol = trackWorldCol(level) - scrollCol;
        if (screenCol < 0 || screenCol >= ServerGui.COLUMNS) {
            return -1;
        }
        return trackRow(level) * ServerGui.COLUMNS + screenCol;
    }

    public static int maxScrollCol(SkillType skill) {
        if (skill == null) {
            return 0;
        }
        return Math.max(0, trackWorldCol(skill.getMaxLevel()) - (ServerGui.COLUMNS - 1));
    }

    public static int defaultScrollCol(SkillType skill, int currentLevel) {
        if (skill == null) {
            return 0;
        }
        int targetLevel = Math.clamp(currentLevel + 1, 1, skill.getMaxLevel());
        return Math.clamp(trackWorldCol(targetLevel) - 4, 0, maxScrollCol(skill));
    }

    public static double computeSkillAverage(int combatLevel) {
        return Math.max(0, combatLevel) / (double) NON_COSMETIC_SKILL_COUNT;
    }

    public static double computeSkillAverage(SkyblockProfile profile) {
        if (profile == null) {
            return 0.0;
        }
        int sum = 0;
        int count = 0;
        for (SkillType skill : SkillType.values()) {
            if (skill.countsForSkillAverage()) {
                sum += profile.getSkillLevel(skill);
                count++;
            }
        }
        return count == 0 ? 0.0 : sum / (double) count;
    }

    public static List<Component> buildLevelRewardLines(SkillType skill, int level) {
        return SkillLevelUpNotifier.buildRewardLinesForLevel(skill, level).lines();
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        double skillAvg = computeSkillAverage(profile);

        ServerGui gui = new ServerGui(6, Component.literal("Your Skills"));

        // Slot 4: Overview Header (042_your_skills.md)
        gui.setSlot(4, MenuIcons.button(
                Items.DIAMOND_SWORD,
                "Your Skills",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View your Skill progression and", ChatFormatting.GRAY),
                        MenuIcons.plain("rewards.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text(String.format(Locale.ROOT, "%.1f Skill Avg. ", skillAvg), ChatFormatting.GOLD),
                                MenuIcons.text("(non-cosmetic)", ChatFormatting.DARK_GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /skills.", ChatFormatting.DARK_GRAY)
                )
        ));

        // Row 2 (slots 19..25): Combat, Farming, Fishing, Mining, Foraging, Enchanting, Alchemy
        setSkillButton(gui, profile, SkillType.COMBAT, 19, List.of());
        setSkillButton(gui, profile, SkillType.FARMING, 20, List.of());
        setSkillButton(gui, profile, SkillType.FISHING, 21, List.of());
        setSkillButton(gui, profile, SkillType.MINING, 22, List.of());
        setSkillButton(gui, profile, SkillType.FORAGING, 23, List.of());
        setSkillButton(gui, profile, SkillType.ENCHANTING, 24, List.of());
        setSkillButton(gui, profile, SkillType.ALCHEMY, 25, List.of());

        // Row 3 (slots 28..34): Carpentry, Runecrafting, Taming, [pane at 31], Social, Hunting, Dungeoneering
        setSkillButton(gui, profile, SkillType.CARPENTRY, 28, List.of());
        setSkillButton(gui, profile, SkillType.RUNECRAFTING, 29,
                List.of(
                        MenuIcons.plain("Level up Runecrafting to activate", ChatFormatting.LIGHT_PURPLE),
                        MenuIcons.plain("the effects of rune-bearing items!", ChatFormatting.LIGHT_PURPLE)
                ));
        setSkillButton(gui, profile, SkillType.TAMING, 30, List.of());
        // Slot 31 intentionally left as black glass pane per 042_your_skills.md
        setSkillButton(gui, profile, SkillType.SOCIAL, 32, List.of());
        setSkillButton(gui, profile, SkillType.HUNTING, 33, List.of());

        int combatLevel = profile.getSkillLevel(SkillType.COMBAT);
        ChatFormatting reqColor = combatLevel >= 15 ? ChatFormatting.GREEN : ChatFormatting.AQUA;
        gui.setSlot(34, MenuIcons.texturedHead(
                MenuIcons.TEX_DUNGEONEERING,
                "Dungeoneering",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Complete Dungeons to level up your", ChatFormatting.GRAY),
                        MenuIcons.plain("classes! Unlock new gear and class", ChatFormatting.GRAY),
                        MenuIcons.plain("upgrades by completing higher tier", ChatFormatting.GRAY),
                        MenuIcons.plain("dungeons!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Requires ", ChatFormatting.GRAY),
                                MenuIcons.text("Combat Level 15 ", reqColor),
                                MenuIcons.text("to enter a", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("Dungeon.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> openDungeoneering(p));

        MenuIcons.addNavigationRow(gui, 5, "SkyBlock Menu", SkyblockMenuGui::open);
        gui.setSlot(53, MenuIcons.button(
                Items.OAK_SIGN,
                "Show Skill Rankings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Show the rankings display for your", ChatFormatting.GRAY),
                        MenuIcons.plain("Skills.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to show!", ChatFormatting.YELLOW)
                )
        ));

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openCombatSkill(ServerPlayer player, int scrollCol) {
        openSkill(player, SkillType.COMBAT, scrollCol);
    }

    public static void openCarpentrySkill(ServerPlayer player, int scrollCol) {
        openSkill(player, SkillType.CARPENTRY, scrollCol);
    }

    public static void openSkill(ServerPlayer player, SkillType skill) {
        if (skill == null) {
            open(player);
            return;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        int currentLevel = profile.getSkillLevel(skill);
        openSkill(player, skill, defaultScrollCol(skill, currentLevel));
    }

    /**
     * Opens the serpentine 6x9 progression GUI for any of the 13 {@link SkillType}s
     * at the specified horizontal track scroll column.
     */
    public static void openSkill(ServerPlayer player, SkillType skill, int scrollCol) {
        if (skill == null) {
            open(player);
            return;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        double currentXp = profile.getSkillXp(skill);
        int currentLevel = profile.getSkillLevel(skill);
        int maxCol = maxScrollCol(skill);
        int col = Math.clamp(scrollCol, 0, maxCol);
        int centeredCol = defaultScrollCol(skill, currentLevel);

        String title = skill == SkillType.DUNGEONEERING
                ? "Catacombs Rewards"
                : skill.getDisplayName() + " Skill";
        ServerGui gui = new ServerGui(6, Component.literal(title));

        int overviewSlot = trackSlotFor(0, col);
        if (overviewSlot >= 0) {
            gui.setSlot(overviewSlot, buildSkillOverviewNode(skill, currentXp, currentLevel));
        }

        for (int lvl = 1; lvl <= skill.getMaxLevel(); lvl++) {
            int slot = trackSlotFor(lvl, col);
            if (slot < 0) {
                continue;
            }
            boolean unlocked = currentLevel >= lvl;
            boolean inProgress = !unlocked && currentLevel + 1 == lvl;
            boolean milestone = (lvl % 5) == 0;

            ChatFormatting nameColor = unlocked ? ChatFormatting.GREEN : (inProgress ? ChatFormatting.YELLOW : ChatFormatting.RED);
            String nodeTitle = skill == SkillType.DUNGEONEERING
                    ? "Catacombs Mastery " + lvl
                    : skill.getDisplayName() + " Level " + Enchant.toRoman(lvl);

            SkillLevelUpNotifier.RewardLines rewardLines = SkillLevelUpNotifier.buildRewardLinesForLevel(skill, lvl);
            List<Component> levelLore = new ArrayList<>();
            levelLore.add(MenuIcons.plain(rewardLines.topLevelCount() == 1 ? "Reward:" : "Rewards:", ChatFormatting.GRAY));
            levelLore.addAll(rewardLines.lines());
            levelLore.add(Component.empty());
            if (unlocked) {
                levelLore.add(MenuIcons.bold("UNLOCKED", ChatFormatting.GREEN));
            } else if (inProgress) {
                double floorXp = skill.getXpForLevel(currentLevel);
                double nextXp = skill.getXpForLevel(lvl);
                double delta = Math.max(1.0, nextXp - floorXp);
                double into = Math.max(0.0, currentXp - floorXp);
                double pct = Math.min(100.0, (into / delta) * 100.0);
                levelLore.add(MenuIcons.line(
                        MenuIcons.text("Progress: ", ChatFormatting.GRAY),
                        MenuIcons.text(String.format(Locale.ROOT, "%.1f%%", pct), ChatFormatting.YELLOW)
                ));
                levelLore.add(MenuIcons.skyblockBar(pct, 25, ChatFormatting.DARK_GREEN, ChatFormatting.WHITE,
                        MenuIcons.line(
                                MenuIcons.text(MenuIcons.formatStatNumber(into), ChatFormatting.YELLOW),
                                MenuIcons.text("/", ChatFormatting.GOLD),
                                MenuIcons.text(MenuIcons.formatCompactNumber(delta), ChatFormatting.YELLOW)
                        )));
            } else {
                levelLore.add(MenuIcons.kv("XP Required",
                        String.format(Locale.ROOT, "%,.0f", skill.getXpForLevel(lvl)),
                        ChatFormatting.YELLOW));
            }

            ItemStack buttonStack = buildTrackNodeStack(skill, lvl, unlocked, inProgress, milestone, nameColor, nodeTitle, levelLore);
            gui.setSlot(slot, buttonStack);
        }

        addSkillTrackFooter(gui, skill);

        if (col > 0) {
            gui.setSlot(45, MenuIcons.button(
                    Items.ARROW,
                    MenuIcons.text("Scroll Left", ChatFormatting.GREEN),
                    List.of(
                            MenuIcons.plain("Left-click to scroll!", ChatFormatting.YELLOW),
                            MenuIcons.plain("Right-click to scroll fast!", ChatFormatting.YELLOW)
                    )
            ), (p, s, a) -> {
                int step = a == ServerGui.ClickAction.RIGHT ? FAST_SCROLL_STEP : SCROLL_STEP;
                openSkill(p, skill, Math.max(0, col - step));
            });
        }

        if (skill == SkillType.DUNGEONEERING) {
            MenuIcons.addNavigationRow(gui, 5, "Dungeoneering", SkillsGui::openDungeoneering);
        } else {
            MenuIcons.addNavigationRow(gui, 5, "Your Skills", SkillsGui::open);
        }

        if (col != centeredCol) {
            gui.setSlot(50, MenuIcons.button(
                    Items.NETHER_STAR,
                    MenuIcons.text("Re-Center", ChatFormatting.GREEN),
                    List.of(
                            MenuIcons.plain("Centers the menu around your", ChatFormatting.GRAY),
                            MenuIcons.plain("current tier.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.plain("Click to re-center!", ChatFormatting.YELLOW)
                    )
            ), (p, s, a) -> openSkill(p, skill, centeredCol));
        }

        if (col < maxCol) {
            gui.setSlot(53, MenuIcons.button(
                    Items.ARROW,
                    MenuIcons.text("Scroll Right", ChatFormatting.GREEN),
                    List.of(
                            MenuIcons.plain("Left-click to scroll!", ChatFormatting.YELLOW),
                            MenuIcons.plain("Right-click to scroll fast!", ChatFormatting.YELLOW)
                    )
            ), (p, s, a) -> {
                int step = a == ServerGui.ClickAction.RIGHT ? FAST_SCROLL_STEP : SCROLL_STEP;
                openSkill(p, skill, Math.min(maxCol, col + step));
            });
        }

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    /**
     * 1:1 "Dungeoneering" hub menu matching {@code reference/guis/089_dungeoneering.md}.
     */
    public static void openDungeoneering(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        int cataLevel = profile.getSkillLevel(SkillType.DUNGEONEERING);
        double cataXp = profile.getSkillXp(SkillType.DUNGEONEERING);
        int boostPct = SkillRewards.getCatacombsStatBoostPercent(cataLevel);

        ServerGui gui = new ServerGui(6, Component.literal("Dungeoneering"));

        List<Component> cataLore = new ArrayList<>();
        cataLore.add(MenuIcons.plain("Complete this dungeon to", ChatFormatting.GRAY));
        cataLore.add(MenuIcons.plain("demonstrate your mastery, earning", ChatFormatting.GRAY));
        cataLore.add(MenuIcons.plain("experience and unlocking new", ChatFormatting.GRAY));
        cataLore.add(MenuIcons.plain("rewards!", ChatFormatting.GRAY));
        cataLore.add(Component.empty());
        if (cataLevel >= SkillType.DUNGEONEERING.getMaxLevel()) {
            cataLore.add(MenuIcons.plain("Max Mastery reached!", ChatFormatting.DARK_GRAY));
            cataLore.add(MenuIcons.skyblockBar(100.0, 20, ChatFormatting.YELLOW, ChatFormatting.WHITE,
                    MenuIcons.text(MenuIcons.formatStatNumber(cataXp), ChatFormatting.GOLD)));
        } else {
            double floorXp = SkillType.DUNGEONEERING.getXpForLevel(cataLevel);
            double nextXp = SkillType.DUNGEONEERING.getXpForLevel(cataLevel + 1);
            double delta = Math.max(1.0, nextXp - floorXp);
            double into = Math.max(0.0, cataXp - floorXp);
            double pct = Math.min(100.0, (into / delta) * 100.0);
            cataLore.add(MenuIcons.line(
                    MenuIcons.text("Progress to Mastery " + (cataLevel + 1) + ": ", ChatFormatting.GRAY),
                    MenuIcons.text(String.format(Locale.ROOT, "%.1f%%", pct), ChatFormatting.YELLOW)
            ));
            cataLore.add(MenuIcons.skyblockBar(pct, 25, ChatFormatting.DARK_GREEN, ChatFormatting.WHITE,
                    MenuIcons.line(
                            MenuIcons.text(MenuIcons.formatStatNumber(into), ChatFormatting.YELLOW),
                            MenuIcons.text("/", ChatFormatting.GOLD),
                            MenuIcons.text(MenuIcons.formatCompactNumber(delta), ChatFormatting.YELLOW)
                    )));
        }
        cataLore.add(Component.empty());
        cataLore.add(MenuIcons.plain("Current Mastery Reward:", ChatFormatting.GRAY));
        cataLore.add(MenuIcons.plain("Your Dungeon Items' stats are", ChatFormatting.GRAY));
        cataLore.add(MenuIcons.line(
                MenuIcons.text("increased by ", ChatFormatting.GRAY),
                MenuIcons.text(boostPct + "%", ChatFormatting.RED),
                MenuIcons.text(" while in ", ChatFormatting.GRAY),
                MenuIcons.text("The", ChatFormatting.RED)
        ));
        cataLore.add(MenuIcons.line(
                MenuIcons.text("Catacombs", ChatFormatting.RED),
                MenuIcons.text(".", ChatFormatting.GRAY)
        ));
        cataLore.add(Component.empty());
        cataLore.add(MenuIcons.plain("Click to view!", ChatFormatting.YELLOW));

        gui.setSlot(12, MenuIcons.texturedHead(
                MenuIcons.TEX_CATACOMBS,
                1,
                MenuIcons.text("The Catacombs " + cataLevel, ChatFormatting.RED),
                cataLore,
                false
        ), (p, s, a) -> openSkill(p, SkillType.DUNGEONEERING));

        gui.setSlot(13, MenuIcons.button(Items.STAINED_GLASS_PANE.red(), "Not Coming Soon", ChatFormatting.RED, List.of()));
        gui.setSlot(14, MenuIcons.button(Items.STAINED_GLASS_PANE.red(), "Not Coming Soon", ChatFormatting.RED, List.of()));

        gui.setSlot(29, dungeonClassButton(Items.SPLASH_POTION, "Healer",
                List.of("Renew", "Healing Aura", "Revive", "Orbies")));
        gui.setSlot(30, dungeonClassButton(Items.BLAZE_ROD, "Mage",
                List.of("Mage Staff", "Efficient Spells")));
        gui.setSlot(31, dungeonClassButton(Items.IRON_SWORD, "Berserk",
                List.of("Bloodlust", "Lust for Blood")));
        gui.setSlot(32, dungeonClassButton(Items.BOW, "Archer",
                List.of("Doubleshot", "Bone Plating")));
        gui.setSlot(33, dungeonClassButton(Items.LEATHER_CHESTPLATE, "Tank",
                List.of("Protective Barrier", "Taunt")));

        MenuIcons.addNavigationRow(gui, 5, "Your Skills", SkillsGui::open);
        gui.setSlot(50, MenuIcons.texturedHead(
                MenuIcons.TEX_DUNGEONEERING,
                "Your Essence",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Collect Essence in Dungeons which", ChatFormatting.GRAY),
                        MenuIcons.plain("can be used to upgrade gear and", ChatFormatting.GRAY),
                        MenuIcons.plain("purchase perks and upgrades!", ChatFormatting.GRAY)
                )
        ));

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static ItemStack dungeonClassButton(Item icon, String className, List<String> passives) {
        List<Component> lore = new ArrayList<>();
        lore.add(MenuIcons.plain("Class Passives", ChatFormatting.GRAY));
        for (String passive : passives) {
            lore.add(MenuIcons.plain(" ∙ " + passive, ChatFormatting.DARK_GRAY));
        }
        return MenuIcons.button(icon, MenuIcons.text(className, ChatFormatting.GREEN), lore);
    }

    private static ItemStack buildTrackNodeStack(
            SkillType skill,
            int level,
            boolean unlocked,
            boolean inProgress,
            boolean milestone,
            ChatFormatting nameColor,
            String nodeTitle,
            List<Component> lore
    ) {
        if (unlocked && milestone) {
            if (skill == SkillType.DUNGEONEERING) {
                return MenuIcons.texturedHead(
                        MenuIcons.TEX_CATACOMBS,
                        level,
                        MenuIcons.text(nodeTitle, nameColor),
                        lore,
                        false
                );
            }
            Item milestoneIcon = milestoneIconFor(skill);
            int count = (skill == SkillType.COMBAT || skill == SkillType.ENCHANTING)
                    ? 1
                    : (skill == SkillType.CARPENTRY ? Math.min(level, 16) : level);
            return MenuIcons.button(
                    milestoneIcon,
                    count,
                    MenuIcons.text(nodeTitle, nameColor),
                    lore,
                    false
            );
        }
        Item pane = unlocked
                ? Items.STAINED_GLASS_PANE.lime()
                : (inProgress ? Items.STAINED_GLASS_PANE.yellow() : Items.STAINED_GLASS_PANE.red());
        return MenuIcons.button(
                pane,
                level,
                MenuIcons.text(nodeTitle, nameColor),
                lore,
                false
        );
    }

    private static Item milestoneIconFor(SkillType skill) {
        return switch (skill) {
            case COMBAT -> Items.DIAMOND_HELMET;
            case FARMING -> Items.HAY_BLOCK;
            case FISHING -> Items.PRISMARINE;
            case MINING -> Items.IRON_BLOCK;
            case FORAGING -> Items.OAK_LOG;
            case ENCHANTING -> Items.ENCHANTED_BOOK;
            case ALCHEMY -> Items.BLAZE_ROD;
            case CARPENTRY -> Items.ARMOR_STAND;
            case RUNECRAFTING -> Items.END_PORTAL_FRAME;
            case TAMING -> Items.GOLDEN_CARROT;
            case SOCIAL -> Items.BLAZE_POWDER;
            case HUNTING -> Items.PRISMARINE_SHARD;
            case DUNGEONEERING -> Items.PLAYER_HEAD;
        };
    }

    private static void addSkillTrackFooter(ServerGui gui, SkillType skill) {
        switch (skill) {
            case COMBAT -> {
                gui.setSlot(39, MenuIcons.button(
                        Items.WRITABLE_BOOK,
                        "Bestiary",
                        ChatFormatting.DARK_AQUA,
                        List.of(
                                MenuIcons.plain("The Bestiary is a compendium of", ChatFormatting.GRAY),
                                MenuIcons.plain("mobs in SkyBlock. It contains detailed", ChatFormatting.GRAY),
                                MenuIcons.plain("information on loot drops, your mob", ChatFormatting.GRAY),
                                MenuIcons.plain("stats, and more!", ChatFormatting.GRAY),
                                Component.empty(),
                                MenuIcons.line(
                                        MenuIcons.text("Kill mobs within ", ChatFormatting.GRAY),
                                        MenuIcons.text("Families ", ChatFormatting.GREEN),
                                        MenuIcons.text("to progress", ChatFormatting.GRAY)
                                ),
                                MenuIcons.line(
                                        MenuIcons.text("and earn ", ChatFormatting.GRAY),
                                        MenuIcons.text("rewards", ChatFormatting.GREEN),
                                        MenuIcons.text(", including ", ChatFormatting.GRAY),
                                        MenuIcons.text(Stat.MAGIC_FIND.getIcon() + " Magic", ChatFormatting.AQUA)
                                ),
                                MenuIcons.line(
                                        MenuIcons.text("Find ", ChatFormatting.AQUA),
                                        MenuIcons.text("bonuses towards mobs in the", ChatFormatting.GRAY)
                                ),
                                MenuIcons.plain("Family.", ChatFormatting.GRAY)
                        )
                ));
                gui.setSlot(41, MenuIcons.texturedHead(
                        MenuIcons.TEX_SLAYER_ICON,
                        "Slayer",
                        ChatFormatting.DARK_PURPLE,
                        List.of(
                                MenuIcons.line(
                                        MenuIcons.text("Slayer Quests ", ChatFormatting.DARK_PURPLE),
                                        MenuIcons.text("involve killing a large", ChatFormatting.GRAY)
                                ),
                                MenuIcons.plain("number of a certain mob before", ChatFormatting.GRAY),
                                MenuIcons.line(
                                        MenuIcons.text("defeating a powerful ", ChatFormatting.GRAY),
                                        MenuIcons.text("boss", ChatFormatting.RED),
                                        MenuIcons.text(". Each", ChatFormatting.GRAY)
                                ),
                                MenuIcons.line(
                                        MenuIcons.text("type of ", ChatFormatting.GRAY),
                                        MenuIcons.text("boss ", ChatFormatting.RED),
                                        MenuIcons.text("has its own powerful", ChatFormatting.GRAY)
                                ),
                                MenuIcons.plain("abilities and rare drops.", ChatFormatting.GRAY),
                                Component.empty(),
                                MenuIcons.line(
                                        MenuIcons.text("Take on a ", ChatFormatting.GRAY),
                                        MenuIcons.text("Slayer Quest ", ChatFormatting.DARK_PURPLE),
                                        MenuIcons.text("by speaking", ChatFormatting.GRAY)
                                ),
                                MenuIcons.line(
                                        MenuIcons.text("to ", ChatFormatting.GRAY),
                                        MenuIcons.text("Maddox the Slayer ", ChatFormatting.DARK_PURPLE),
                                        MenuIcons.text("in the ", ChatFormatting.GRAY),
                                        MenuIcons.text("Hub", ChatFormatting.AQUA),
                                        MenuIcons.text("!", ChatFormatting.GRAY)
                                )
                        )
                ), (p, s, a) -> MaddoxGui.open(p, true));
            }
            case FARMING -> {
                gui.setSlot(39, MenuIcons.button(
                        Items.SUNFLOWER,
                        "Garden",
                        ChatFormatting.GREEN,
                        List.of(
                                MenuIcons.plain("Earn Garden experience by", ChatFormatting.GRAY),
                                MenuIcons.plain("accepting Visitors' offers and", ChatFormatting.GRAY),
                                MenuIcons.plain("unlocking new milestones!", ChatFormatting.GRAY)
                        )
                ));
                gui.setSlot(41, MenuIcons.button(
                        Items.PAPER,
                        "Manage Chips",
                        ChatFormatting.GREEN,
                        List.of(
                                MenuIcons.plain("Upgrade your Chips to gain powerful", ChatFormatting.GRAY),
                                MenuIcons.plain("buffs!", ChatFormatting.GRAY)
                        )
                ));
            }
            case FISHING -> {
                gui.setSlot(39, MenuIcons.button(
                        Items.PAPER,
                        "Bait Guide",
                        ChatFormatting.GREEN,
                        List.of(
                                MenuIcons.plain("View Baits, their uses, and how to", ChatFormatting.GRAY),
                                MenuIcons.plain("obtain them!", ChatFormatting.GRAY)
                        )
                ));
                gui.setSlot(40, MenuIcons.texturedHead(
                        MenuIcons.TEX_FISHING_BAG,
                        "Sea Creature Guide",
                        ChatFormatting.GREEN,
                        List.of(
                                MenuIcons.plain("Your guide to the creatures of the", ChatFormatting.GRAY),
                                MenuIcons.plain("deep!", ChatFormatting.GRAY)
                        )
                ));
                gui.setSlot(41, MenuIcons.button(
                        Items.PAPER,
                        "Rod Part Guide",
                        ChatFormatting.GREEN,
                        List.of(
                                MenuIcons.plain("View all of the Rod Parts that can be", ChatFormatting.GRAY),
                                MenuIcons.plain("applied to Fishing Rods!", ChatFormatting.GRAY)
                        )
                ));
            }
            case MINING -> {
                gui.setSlot(39, MenuIcons.texturedHead(
                        MenuIcons.TEX_HOTM,
                        "Heart of the Mountain",
                        ChatFormatting.DARK_PURPLE,
                        List.of(
                                MenuIcons.plain("Your Heart of the Mountain contains", ChatFormatting.GRAY),
                                MenuIcons.plain("your progression for the deeper", ChatFormatting.GRAY),
                                MenuIcons.plain("layers of the Deep Caverns.", ChatFormatting.GRAY)
                        )
                ));
                gui.setSlot(41, MenuIcons.button(
                        Items.PAPER,
                        "Handy Block Guide",
                        ChatFormatting.GREEN,
                        List.of(
                                MenuIcons.plain("View a list of important mineable blocks:", ChatFormatting.GRAY),
                                MenuIcons.plain(" - Ores", ChatFormatting.GRAY),
                                MenuIcons.plain(" - Blocks", ChatFormatting.GRAY),
                                MenuIcons.plain(" - Dwarven Metals", ChatFormatting.GRAY),
                                MenuIcons.plain(" - Gemstones", ChatFormatting.GRAY)
                        )
                ));
            }
            case FORAGING -> gui.setSlot(40, MenuIcons.texturedHead(
                    MenuIcons.TEX_HOTF,
                    "Heart of the Forest",
                    ChatFormatting.DARK_GREEN,
                    List.of(
                            MenuIcons.plain("Your Heart of the Forest contains", ChatFormatting.GRAY),
                            MenuIcons.plain("your progression for the Foraging", ChatFormatting.GRAY),
                            MenuIcons.plain("Islands.", ChatFormatting.GRAY)
                    )
            ));
            case ENCHANTING -> gui.setSlot(40, MenuIcons.button(
                    Items.PAPER,
                    "Enchantment Guide",
                    ChatFormatting.GREEN,
                    List.of(
                            MenuIcons.plain("View a complete list of all", ChatFormatting.GRAY),
                            MenuIcons.plain("enchantments and their requirements.", ChatFormatting.GRAY)
                    )
            ));
            case HUNTING -> {
                gui.setSlot(39, MenuIcons.button(
                        Items.CHEST,
                        "Hunting Box",
                        ChatFormatting.GREEN,
                        List.of(
                                MenuIcons.plain("This is where all your Shards are", ChatFormatting.GRAY),
                                MenuIcons.plain("stored!", ChatFormatting.GRAY)
                        )
                ));
                gui.setSlot(41, MenuIcons.button(
                        Items.LEAD,
                        "Attribute Menu",
                        ChatFormatting.GREEN,
                        List.of(
                                MenuIcons.plain("View a complete list of all Attributes!", ChatFormatting.GRAY)
                        )
                ));
            }
            case DUNGEONEERING -> {
                gui.setSlot(39, MenuIcons.texturedHead(
                        MenuIcons.TEX_DUNGEONEERING,
                        "Catacombs RNG Meters",
                        ChatFormatting.GREEN,
                        List.of(
                                MenuIcons.plain("Your Catacombs RNG Meters fill with", ChatFormatting.GRAY),
                                MenuIcons.plain("Dungeon Score each time you", ChatFormatting.GRAY),
                                MenuIcons.plain("complete an S or S+ run.", ChatFormatting.GRAY)
                        )
                ));
                gui.setSlot(41, MenuIcons.button(
                        Items.OAK_SIGN,
                        "Catacombs Profile",
                        ChatFormatting.GREEN,
                        List.of(
                                MenuIcons.plain("View your statistics, best", ChatFormatting.GRAY),
                                MenuIcons.plain("performances, and more for The", ChatFormatting.GRAY),
                                MenuIcons.plain("Catacombs!", ChatFormatting.GRAY)
                        )
                ));
            }
            default -> {
                // Alchemy, Carpentry, Runecrafting, Taming, Social leave row 4 as filler panes.
            }
        }
    }

    private static Item skillIconFor(SkillType skill) {
        return switch (skill) {
            case COMBAT -> Items.STONE_SWORD;
            case FARMING -> Items.GOLDEN_HOE;
            case FISHING -> Items.FISHING_ROD;
            case MINING -> Items.STONE_PICKAXE;
            case FORAGING -> Items.JUNGLE_SAPLING;
            case ENCHANTING -> Items.ENCHANTING_TABLE;
            case ALCHEMY -> Items.BREWING_STAND;
            case CARPENTRY -> Items.CRAFTING_TABLE;
            case RUNECRAFTING -> Items.MAGMA_CREAM;
            case TAMING -> Items.POLAR_BEAR_SPAWN_EGG;
            case SOCIAL -> Items.EMERALD;
            case HUNTING -> Items.LEAD;
            case DUNGEONEERING -> Items.PLAYER_HEAD;
        };
    }

    private static List<String> skillDescriptionFor(SkillType skill) {
        return switch (skill) {
            case COMBAT -> List.of("Fight mobs and special bosses to", "earn Combat EXP!");
            case FARMING -> List.of("Harvest crops and shear sheep to", "earn Farming EXP!");
            case FISHING -> List.of("Visit your local pond to fish and", "earn Fishing EXP!");
            case MINING -> List.of("Dive into deep caves and find rare", "ores and valuable materials to earn", "Mining EXP!");
            case FORAGING -> List.of("Cut trees and forage for other", "plants to earn Foraging EXP!");
            case ENCHANTING -> List.of("Enchant items to earn Enchanting EXP!");
            case ALCHEMY -> List.of("Brew potions to earn Alchemy EXP!");
            case CARPENTRY -> List.of("Craft items to earn Carpentry EXP!");
            case RUNECRAFTING -> List.of("Slay bosses and runic mobs, and", "fuse runes to earn Runecrafting EXP!");
            case TAMING -> List.of("Level up pets to earn Taming EXP!");
            case SOCIAL -> List.of("Gain Social EXP for every new unique", "guest, hosting guests, and visiting", "islands!");
            case HUNTING -> List.of("Hunt various monsters to earn", "Hunting EXP!");
            case DUNGEONEERING -> List.of("Complete this dungeon to", "demonstrate your mastery, earning", "experience and unlocking new", "rewards!");
        };
    }

    private static ItemStack buildSkillOverviewNode(SkillType skill, double xp, int level) {
        String title = skill == SkillType.DUNGEONEERING
                ? "The Catacombs"
                : skill.getDisplayName() + " Skill";
        ChatFormatting titleColor = skill == SkillType.DUNGEONEERING
                ? ChatFormatting.RED
                : ChatFormatting.GREEN;

        List<Component> lore = new ArrayList<>();
        for (String line : skillDescriptionFor(skill)) {
            lore.add(MenuIcons.plain(line, ChatFormatting.GRAY));
        }
        lore.add(Component.empty());
        if (level >= skill.getMaxLevel()) {
            lore.add(MenuIcons.plain(
                    skill == SkillType.DUNGEONEERING ? "Max Mastery reached!" : "Max Skill level reached!",
                    ChatFormatting.DARK_GRAY));
            lore.add(MenuIcons.skyblockBar(100.0, 20, ChatFormatting.YELLOW, ChatFormatting.WHITE,
                    MenuIcons.text(MenuIcons.formatStatNumber(xp), ChatFormatting.GOLD)));
        } else {
            double floorXp = skill.getXpForLevel(level);
            double nextXp = skill.getXpForLevel(level + 1);
            double delta = Math.max(1.0, nextXp - floorXp);
            double into = Math.max(0.0, xp - floorXp);
            double pct = Math.min(100.0, (into / delta) * 100.0);
            int nextLvl = level + 1;
            String label = skill == SkillType.DUNGEONEERING
                    ? "Progress to Mastery " + nextLvl + ": "
                    : "Progress to Level " + Enchant.toRoman(nextLvl) + ": ";
            lore.add(MenuIcons.line(
                    MenuIcons.text(label, ChatFormatting.GRAY),
                    MenuIcons.text(String.format(Locale.ROOT, "%.1f%%", pct), ChatFormatting.YELLOW)
            ));
            lore.add(MenuIcons.skyblockBar(pct, 25, ChatFormatting.DARK_GREEN, ChatFormatting.WHITE,
                    MenuIcons.line(
                            MenuIcons.text(MenuIcons.formatStatNumber(into), ChatFormatting.YELLOW),
                            MenuIcons.text("/", ChatFormatting.GOLD),
                            MenuIcons.text(MenuIcons.formatCompactNumber(delta), ChatFormatting.YELLOW)
                    )));
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Increase your " + skill.getDisplayName() + " Level to unlock", ChatFormatting.DARK_GRAY));
            lore.add(MenuIcons.plain("Perks, statistic bonuses, and more!", ChatFormatting.DARK_GRAY));
        }

        if (skill == SkillType.DUNGEONEERING) {
            return MenuIcons.texturedHead(
                    MenuIcons.TEX_CATACOMBS,
                    1,
                    MenuIcons.text(title, titleColor),
                    lore,
                    false
            );
        }
        return MenuIcons.button(skillIconFor(skill), MenuIcons.text(title, titleColor), lore);
    }

    private static void setSkillButton(
            ServerGui gui,
            SkyblockProfile profile,
            SkillType skill,
            int slot,
            List<Component> trailingNotes
    ) {
        double xp = profile.getSkillXp(skill);
        int level = profile.getSkillLevel(skill);
        String title = level > 0
                ? skill.getDisplayName() + " " + Enchant.toRoman(level)
                : skill.getDisplayName() + " 0";
        ItemStack stack = MenuIcons.button(
                skillIconFor(skill),
                title,
                ChatFormatting.GREEN,
                buildSkillProgressLore(skill, xp, level, skillDescriptionFor(skill), trailingNotes)
        );
        gui.setSlot(slot, stack, (p, s, a) -> openSkill(p, skill));
    }

    private static List<Component> buildSkillProgressLore(
            SkillType skill,
            double xp,
            int level,
            List<String> description,
            List<Component> trailingNotes
    ) {
        List<Component> lore = new ArrayList<>();
        for (String line : description) {
            lore.add(MenuIcons.plain(line, ChatFormatting.GRAY));
        }
        lore.add(Component.empty());
        if (level >= skill.getMaxLevel()) {
            lore.add(MenuIcons.plain("Max Skill level reached!", ChatFormatting.DARK_GRAY));
            lore.add(MenuIcons.skyblockBar(100.0, 20, ChatFormatting.YELLOW, ChatFormatting.WHITE,
                    MenuIcons.text(MenuIcons.formatStatNumber(xp), ChatFormatting.GOLD)));
        } else {
            double floorXp = skill.getXpForLevel(level);
            double nextXp = skill.getXpForLevel(level + 1);
            double delta = Math.max(1.0, nextXp - floorXp);
            double into = Math.max(0.0, xp - floorXp);
            double pct = Math.min(100.0, (into / delta) * 100.0);
            int nextLvl = level + 1;
            String nextRoman = Enchant.toRoman(nextLvl);
            lore.add(MenuIcons.line(
                    MenuIcons.text("Progress to Level " + nextRoman + ": ", ChatFormatting.GRAY),
                    MenuIcons.text(String.format(Locale.ROOT, "%.1f%%", pct), ChatFormatting.YELLOW)
            ));
            lore.add(MenuIcons.skyblockBar(pct, 25, ChatFormatting.DARK_GREEN, ChatFormatting.WHITE,
                    MenuIcons.line(
                            MenuIcons.text(MenuIcons.formatStatNumber(into), ChatFormatting.YELLOW),
                            MenuIcons.text("/", ChatFormatting.GOLD),
                            MenuIcons.text(MenuIcons.formatCompactNumber(delta), ChatFormatting.YELLOW)
                    )));

            SkillLevelUpNotifier.RewardLines rewards = SkillLevelUpNotifier.buildRewardLinesForLevel(skill, nextLvl);
            if (!rewards.lines().isEmpty()) {
                lore.add(Component.empty());
                lore.add(MenuIcons.plain("Level " + nextRoman + (rewards.topLevelCount() == 1 ? " Reward:" : " Rewards:"), ChatFormatting.GRAY));
                lore.addAll(rewards.lines());
            }
        }
        if (trailingNotes != null && !trailingNotes.isEmpty()) {
            lore.add(Component.empty());
            lore.addAll(trailingNotes);
        }
        lore.add(Component.empty());
        lore.add(MenuIcons.plain("Click to view!", ChatFormatting.YELLOW));
        return lore;
    }
}
