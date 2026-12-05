package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.combat.CombatXpManager;
import catgirlclaude.slayersim.crafting.CarpentryManager;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * 1:1 Hypixel SkyBlock "Your Skills" menu (6x9, {@code reference/guis/042_your_skills.md})
 * and "Combat Skill" serpentine track sub-GUI ({@code reference/guis/044_combat_skill.md}).
 */
public final class SkillsGui {

    /**
     * 10 non-cosmetic skills in live SkyBlock:
     * Combat, Farming, Fishing, Mining, Foraging, Enchanting, Alchemy, Carpentry, Taming, Hunting.
     */
    public static final int NON_COSMETIC_SKILL_COUNT = 10;

    // 24-step serpentine track across rows 0..3 inside the 6x9 Combat Skill GUI (044_combat_skill.md)
    public static final int[] TRACK_SLOTS = {
            0, 9, 18, 27, 28, 29, 20, 11,
            2, 3, 4, 13, 22, 31, 32, 33,
            24, 15, 6, 7, 8, 17, 26, 35
    };

    private SkillsGui() {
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

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        double combatXp = profile.getCombatXp();
        int combatLevel = CombatXpManager.getLevelForXp(combatXp);
        double dmgBonus = CombatXpManager.getCombatDamageBonusPercent(combatLevel);
        double critBonus = CombatXpManager.getCombatCritChanceBonus(combatLevel);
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
        String combatTitle = combatLevel > 0 ? "Combat " + Enchant.toRoman(combatLevel) : "Combat 0";
        List<Component> combatLore = new java.util.ArrayList<>();
        combatLore.add(MenuIcons.plain("Fight mobs and special bosses to", ChatFormatting.GRAY));
        combatLore.add(MenuIcons.plain("earn Combat EXP!", ChatFormatting.GRAY));
        combatLore.add(Component.empty());
        if (combatLevel >= CombatXpManager.MAX_LEVEL) {
            combatLore.add(MenuIcons.plain("Max Skill level reached!", ChatFormatting.DARK_GRAY));
            combatLore.add(MenuIcons.skyblockBar(100.0, 20, ChatFormatting.YELLOW, ChatFormatting.WHITE,
                    MenuIcons.text(MenuIcons.formatStatNumber(combatXp), ChatFormatting.GOLD)));
        } else {
            double floorXp = CombatXpManager.getXpForLevel(combatLevel);
            double nextXp = CombatXpManager.getXpForLevel(combatLevel + 1);
            double delta = Math.max(1.0, nextXp - floorXp);
            double into = Math.max(0.0, combatXp - floorXp);
            double pct = Math.min(100.0, (into / delta) * 100.0);
            int nextLvl = combatLevel + 1;
            combatLore.add(MenuIcons.line(
                    MenuIcons.text("Progress to Level " + Enchant.toRoman(nextLvl) + ": ", ChatFormatting.GRAY),
                    MenuIcons.text(String.format(Locale.ROOT, "%.1f%%", pct), ChatFormatting.YELLOW)
            ));
            combatLore.add(MenuIcons.skyblockBar(pct, 25, ChatFormatting.DARK_GREEN, ChatFormatting.WHITE,
                    MenuIcons.line(
                            MenuIcons.text(MenuIcons.formatStatNumber(into), ChatFormatting.YELLOW),
                            MenuIcons.text("/", ChatFormatting.GOLD),
                            MenuIcons.text(MenuIcons.formatCompactNumber(delta), ChatFormatting.YELLOW)
                    )));
            combatLore.add(Component.empty());
            combatLore.add(MenuIcons.plain("Level " + Enchant.toRoman(nextLvl) + " Rewards:", ChatFormatting.GRAY));
            combatLore.add(MenuIcons.plain("  Warrior " + Enchant.toRoman(nextLvl), ChatFormatting.YELLOW));
            combatLore.add(combatDamageRewardLine(nextLvl));
            combatLore.add(MenuIcons.line(
                    MenuIcons.text("  +", ChatFormatting.DARK_GRAY),
                    MenuIcons.text("0.5%" + Stat.CRIT_CHANCE.getIcon() + " Crit Chance", Stat.CRIT_CHANCE.getColor())
            ));
            combatLore.add(MenuIcons.line(
                    MenuIcons.text("  +", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(combatSkyblockXpReward(nextLvl) + " SkyBlock XP", ChatFormatting.AQUA)
            ));
        }
        combatLore.add(Component.empty());
        combatLore.add(MenuIcons.plain("Click to view!", ChatFormatting.YELLOW));

        gui.setSlot(19, MenuIcons.button(
                Items.STONE_SWORD,
                combatTitle,
                ChatFormatting.GREEN,
                combatLore
        ), (p, s, a) -> openCombatSkill(p, 0));

        setSkillButton(gui, profile, SkillType.FARMING, 20, Items.GOLDEN_HOE,
                List.of("Harvest crops and shear sheep to", "earn Farming EXP!"), List.of());
        setSkillButton(gui, profile, SkillType.FISHING, 21, Items.FISHING_ROD,
                List.of("Visit your local pond to fish and", "earn Fishing EXP!"), List.of());
        setSkillButton(gui, profile, SkillType.MINING, 22, Items.STONE_PICKAXE,
                List.of("Dive into deep caves and find rare", "ores and valuable materials to earn", "Mining EXP!"), List.of());
        setSkillButton(gui, profile, SkillType.FORAGING, 23, Items.JUNGLE_SAPLING,
                List.of("Cut trees and forage for other", "plants to earn Foraging EXP!"), List.of());
        setSkillButton(gui, profile, SkillType.ENCHANTING, 24, Items.ENCHANTING_TABLE,
                List.of("Enchant items to earn Enchanting EXP!"), List.of());
        setSkillButton(gui, profile, SkillType.ALCHEMY, 25, Items.BREWING_STAND,
                List.of("Brew potions to earn Alchemy EXP!"), List.of());

        // Row 3 (slots 28..34): Carpentry, Runecrafting, Taming, [pane at 31], Social, Hunting, Dungeoneering
        setSkillButton(gui, profile, SkillType.CARPENTRY, 28, Items.CRAFTING_TABLE,
                List.of("Craft items to earn Carpentry EXP!"), List.of(), p -> openCarpentrySkill(p, 0));
        setSkillButton(gui, profile, SkillType.RUNECRAFTING, 29, Items.MAGMA_CREAM,
                List.of("Slay bosses and runic mobs, and", "fuse runes to earn Runecrafting EXP!"),
                List.of(
                        MenuIcons.plain("Level up Runecrafting to activate", ChatFormatting.LIGHT_PURPLE),
                        MenuIcons.plain("the effects of rune-bearing items!", ChatFormatting.LIGHT_PURPLE)
                ));
        setSkillButton(gui, profile, SkillType.TAMING, 30, Items.POLAR_BEAR_SPAWN_EGG,
                List.of("Level up pets to earn Taming EXP!"), List.of());
        // Slot 31 intentionally left as black glass pane per 042_your_skills.md
        setSkillButton(gui, profile, SkillType.SOCIAL, 32, Items.EMERALD,
                List.of("Gain Social EXP for every new unique", "guest, hosting guests, and visiting", "islands!"), List.of());
        setSkillButton(gui, profile, SkillType.HUNTING, 33, Items.LEAD,
                List.of("Hunt various monsters to earn", "Hunting EXP!"), List.of());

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
                                MenuIcons.text("Combat Level 15 ", ChatFormatting.AQUA),
                                MenuIcons.text("to enter a", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("Dungeon.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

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

    /**
     * 1:1 "Combat Skill" progression menu matching {@code reference/guis/044_combat_skill.md}.
     */
    public static void openCombatSkill(ServerPlayer player, int pageIndex) {
        int page = Math.clamp(pageIndex, 0, 2);
        SkyblockProfile profile = ProfileManager.getProfile(player);
        double combatXp = profile.getCombatXp();
        int combatLevel = CombatXpManager.getLevelForXp(combatXp);

        ServerGui gui = new ServerGui(6, Component.literal("Combat Skill"));

        int startLevel = page == 0 ? 1 : (page == 1 ? 25 : 37);
        for (int i = 0; i < TRACK_SLOTS.length; i++) {
            int lvl = startLevel + i;
            if (lvl > CombatXpManager.MAX_LEVEL) {
                break;
            }
            int slot = TRACK_SLOTS[i];
            boolean unlocked = combatLevel >= lvl;
            boolean inProgress = !unlocked && combatLevel + 1 == lvl;
            boolean milestone = (lvl % 5) == 0;

            Item icon = milestone
                    ? Items.DIAMOND_HELMET
                    : (unlocked ? Items.STAINED_GLASS_PANE.lime() : (inProgress ? Items.STAINED_GLASS_PANE.yellow() : Items.STAINED_GLASS_PANE.red()));
            int stackCount = milestone ? 1 : lvl;
            ChatFormatting nameColor = unlocked ? ChatFormatting.GREEN : (inProgress ? ChatFormatting.YELLOW : ChatFormatting.RED);

            List<Component> levelLore = new java.util.ArrayList<>();
            levelLore.add(MenuIcons.plain("Rewards:", ChatFormatting.GRAY));
            levelLore.add(MenuIcons.plain("  Warrior " + Enchant.toRoman(lvl), ChatFormatting.YELLOW));
            levelLore.add(combatDamageRewardLine(lvl));
            levelLore.add(MenuIcons.line(
                    MenuIcons.text("  +", ChatFormatting.DARK_GRAY),
                    MenuIcons.text("0.5%" + Stat.CRIT_CHANCE.getIcon() + " Crit Chance", Stat.CRIT_CHANCE.getColor())
            ));
            levelLore.add(MenuIcons.line(
                    MenuIcons.text("  +", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(combatMagicFindReward(lvl) + Stat.MAGIC_FIND.getIcon() + " Magic Find", Stat.MAGIC_FIND.getColor())
            ));
            levelLore.add(MenuIcons.line(
                    MenuIcons.text("  +", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(MenuIcons.formatStatNumber(combatCoinsReward(lvl)) + " Coins", ChatFormatting.GOLD)
            ));
            levelLore.add(MenuIcons.line(
                    MenuIcons.text("  +", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(combatSkyblockXpReward(lvl) + " SkyBlock XP", ChatFormatting.AQUA)
            ));
            levelLore.add(Component.empty());
            if (unlocked) {
                levelLore.add(MenuIcons.bold("UNLOCKED", ChatFormatting.GREEN));
            } else {
                levelLore.add(MenuIcons.kv("XP Required", String.format(Locale.ROOT, "%,.0f", CombatXpManager.getXpForLevel(lvl)), ChatFormatting.YELLOW));
            }

            gui.setSlot(slot, MenuIcons.button(
                    icon,
                    stackCount,
                    MenuIcons.text("Combat Level " + Enchant.toRoman(lvl), nameColor),
                    levelLore,
                    false
            ));
        }

        // Bottom shortcuts matching 044_combat_skill.md (slots 39 Bestiary, 41 Slayer)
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
                        MenuIcons.plain("Family.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Families Found", "0%", ChatFormatting.YELLOW),
                        MenuIcons.skyblockBar(0.0, 25, ChatFormatting.DARK_AQUA, ChatFormatting.WHITE,
                                MenuIcons.line(
                                        MenuIcons.text("0", ChatFormatting.AQUA),
                                        MenuIcons.text("/", ChatFormatting.DARK_AQUA),
                                        MenuIcons.text("359", ChatFormatting.AQUA)
                                )),
                        Component.empty(),
                        MenuIcons.kv("Families Completed", "0%", ChatFormatting.YELLOW),
                        MenuIcons.skyblockBar(0.0, 25, ChatFormatting.DARK_AQUA, ChatFormatting.WHITE,
                                MenuIcons.line(
                                        MenuIcons.text("0", ChatFormatting.AQUA),
                                        MenuIcons.text("/", ChatFormatting.DARK_AQUA),
                                        MenuIcons.text("359", ChatFormatting.AQUA)
                                )),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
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

        if (page > 0) {
            gui.setSlot(45, MenuIcons.button(
                    Items.ARROW,
                    MenuIcons.text("Scroll Left", ChatFormatting.GREEN),
                    List.of(
                            MenuIcons.plain("Left-click to scroll!", ChatFormatting.YELLOW),
                            MenuIcons.plain("Right-click to scroll fast!", ChatFormatting.YELLOW)
                    )
            ), (p, s, a) -> openCombatSkill(p, a == ServerGui.ClickAction.RIGHT ? 0 : page - 1));
        }

        MenuIcons.addNavigationRow(gui, 5, "Your Skills", SkillsGui::open);

        if (page < 2) {
            gui.setSlot(53, MenuIcons.button(
                    Items.ARROW,
                    MenuIcons.text("Scroll Right", ChatFormatting.GREEN),
                    List.of(
                            MenuIcons.plain("Left-click to scroll!", ChatFormatting.YELLOW),
                            MenuIcons.plain("Right-click to scroll fast!", ChatFormatting.YELLOW)
                    )
            ), (p, s, a) -> openCombatSkill(p, a == ServerGui.ClickAction.RIGHT ? 2 : page + 1));
        }

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    /**
     * 1:1 "Carpentry Skill" progression menu matching {@code reference/guis/074_carpentry_skill.md}.
     */
    public static void openCarpentrySkill(ServerPlayer player, int pageIndex) {
        int page = Math.clamp(pageIndex, 0, 1);
        SkyblockProfile profile = ProfileManager.getProfile(player);
        int carpentryLevel = profile.getSkillLevel(SkillType.CARPENTRY);

        ServerGui gui = new ServerGui(6, Component.literal("Carpentry Skill"));

        int startLevel = page == 0 ? 1 : 26;
        for (int i = 0; i < TRACK_SLOTS.length; i++) {
            int lvl = startLevel + i;
            if (lvl > SkillType.CARPENTRY.getMaxLevel()) {
                break;
            }
            int slot = TRACK_SLOTS[i];
            boolean unlocked = carpentryLevel >= lvl;
            boolean inProgress = !unlocked && carpentryLevel + 1 == lvl;
            boolean milestone = (lvl % 5) == 0;

            Item icon = milestone
                    ? Items.ARMOR_STAND
                    : (unlocked ? Items.STAINED_GLASS_PANE.lime() : (inProgress ? Items.STAINED_GLASS_PANE.yellow() : Items.STAINED_GLASS_PANE.red()));
            int stackCount = milestone ? 16 : lvl;
            ChatFormatting nameColor = unlocked ? ChatFormatting.GREEN : (inProgress ? ChatFormatting.YELLOW : ChatFormatting.RED);

            List<Component> levelLore = new java.util.ArrayList<>();
            levelLore.add(MenuIcons.plain("Rewards:", ChatFormatting.GRAY));
            levelLore.add(MenuIcons.plain("  Carpenter " + Enchant.toRoman(lvl), ChatFormatting.YELLOW));
            levelLore.add(MenuIcons.line(
                    MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                    MenuIcons.text("1" + Stat.HEALTH.getIcon() + " Health", Stat.HEALTH.getColor())
            ));
            if (lvl == 3) {
                levelLore.add(MenuIcons.plain("    Quick Crafting", ChatFormatting.GREEN));
            }
            levelLore.add(MenuIcons.plain("    Furniture Recipe (COMING SOON)", ChatFormatting.GRAY));
            double coins = CarpentryManager.getCoinsRewardForLevel(lvl);
            if (coins > 0) {
                levelLore.add(MenuIcons.line(
                        MenuIcons.text("  +", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(MenuIcons.formatStatNumber(coins) + " Coins", ChatFormatting.GOLD)
                ));
            }
            int sbXp = CarpentryManager.getSkyblockXpRewardForLevel(lvl);
            if (sbXp > 0) {
                levelLore.add(MenuIcons.line(
                        MenuIcons.text("  +", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(sbXp + " SkyBlock XP", ChatFormatting.AQUA)
                ));
            }
            levelLore.add(Component.empty());
            if (unlocked) {
                levelLore.add(MenuIcons.bold("UNLOCKED", ChatFormatting.GREEN));
            } else {
                levelLore.add(MenuIcons.kv("XP Required",
                        String.format(Locale.ROOT, "%,.0f", SkillType.CARPENTRY.getXpForLevel(lvl)),
                        ChatFormatting.YELLOW));
            }

            gui.setSlot(slot, MenuIcons.button(
                    icon,
                    stackCount,
                    MenuIcons.text("Carpentry Level " + Enchant.toRoman(lvl), nameColor),
                    levelLore,
                    false
            ));
        }

        if (page > 0) {
            gui.setSlot(45, MenuIcons.button(
                    Items.ARROW,
                    MenuIcons.text("Scroll Left", ChatFormatting.GREEN),
                    List.of(MenuIcons.plain("Click to scroll!", ChatFormatting.YELLOW))
            ), (p, s, a) -> openCarpentrySkill(p, 0));
        }

        MenuIcons.addNavigationRow(gui, 5, "Your Skills", SkillsGui::open);

        if (page < 1) {
            gui.setSlot(53, MenuIcons.button(
                    Items.ARROW,
                    MenuIcons.text("Scroll Right", ChatFormatting.GREEN),
                    List.of(MenuIcons.plain("Click to scroll!", ChatFormatting.YELLOW))
            ), (p, s, a) -> openCarpentrySkill(p, 1));
        }

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static Component combatDamageRewardLine(int level) {
        double prev = CombatXpManager.getCombatDamageBonusPercent(Math.max(0, level - 1));
        double next = CombatXpManager.getCombatDamageBonusPercent(level);
        return MenuIcons.line(
                MenuIcons.text("    Deal ", ChatFormatting.WHITE),
                MenuIcons.text(MenuIcons.formatStatNumber(prev) + SkyblockIcons.ARROW_RIGHT, ChatFormatting.DARK_GRAY),
                MenuIcons.text(MenuIcons.formatStatNumber(next) + "%", ChatFormatting.GREEN),
                MenuIcons.text(" more damage to mobs.", ChatFormatting.WHITE)
        );
    }

    private static String combatMagicFindReward(int level) {
        return level >= 41 ? "0.5" : (level >= 26 ? "0.4" : (level >= 11 ? "0.2" : "0.1"));
    }

    private static int combatCoinsReward(int level) {
        if (level >= 45) return 1_000_000;
        if (level >= 25) return Math.min(900_000, (level - 25) * 50_000 + 250_000);
        return level * 5_000;
    }

    private static int combatSkyblockXpReward(int level) {
        if (level <= 10) return 5;
        if (level <= 25) return 10;
        if (level <= 50) return 20;
        return 30;
    }

    private static void setSkillButton(
            ServerGui gui,
            SkyblockProfile profile,
            SkillType skill,
            int slot,
            Item icon,
            List<String> description,
            List<Component> trailingNotes
    ) {
        setSkillButton(gui, profile, skill, slot, icon, description, trailingNotes, null);
    }

    private static void setSkillButton(
            ServerGui gui,
            SkyblockProfile profile,
            SkillType skill,
            int slot,
            Item icon,
            List<String> description,
            List<Component> trailingNotes,
            Consumer<ServerPlayer> onClick
    ) {
        double xp = profile.getSkillXp(skill);
        int level = profile.getSkillLevel(skill);
        String title = level > 0
                ? skill.getDisplayName() + " " + Enchant.toRoman(level)
                : skill.getDisplayName() + " 0";
        net.minecraft.world.item.ItemStack stack = MenuIcons.button(
                icon,
                title,
                ChatFormatting.GREEN,
                buildSkillProgressLore(skill, xp, level, description, trailingNotes)
        );
        if (onClick != null) {
            gui.setSlot(slot, stack, (p, s, a) -> onClick.accept(p));
        } else {
            gui.setSlot(slot, stack);
        }
    }

    private static List<Component> buildSkillProgressLore(
            SkillType skill,
            double xp,
            int level,
            List<String> description,
            List<Component> trailingNotes
    ) {
        List<Component> lore = new java.util.ArrayList<>();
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
            lore.add(MenuIcons.line(
                    MenuIcons.text("Progress to Level " + Enchant.toRoman(level + 1) + ": ", ChatFormatting.GRAY),
                    MenuIcons.text(String.format(Locale.ROOT, "%.1f%%", pct), ChatFormatting.YELLOW)
            ));
            lore.add(MenuIcons.skyblockBar(pct, 25, ChatFormatting.DARK_GREEN, ChatFormatting.WHITE,
                    MenuIcons.line(
                            MenuIcons.text(MenuIcons.formatStatNumber(into), ChatFormatting.YELLOW),
                            MenuIcons.text("/", ChatFormatting.GOLD),
                            MenuIcons.text(MenuIcons.formatCompactNumber(delta), ChatFormatting.YELLOW)
                    )));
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
