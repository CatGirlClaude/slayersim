package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.combat.CombatXpManager;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;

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

    // 25-step serpentine track across rows 1..4 inside the 6x9 Combat Skill GUI (044_combat_skill.md)
    private static final int[] TRACK_SLOTS = {
            9, 18, 27, 28, 29, 20, 11, 2, 3, 4,
            13, 22, 31, 32, 33, 24, 15, 6, 7, 8,
            17, 26, 35, 44, 52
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
        Component combatProgressHeader;
        Component combatProgressBar;
        if (combatLevel >= CombatXpManager.MAX_LEVEL) {
            combatProgressHeader = MenuIcons.plain("Max Skill level reached!", ChatFormatting.GRAY);
            combatProgressBar = MenuIcons.skyblockBar(100.0, 20, ChatFormatting.YELLOW, ChatFormatting.WHITE,
                    MenuIcons.text(String.format(Locale.ROOT, "%,.0f", combatXp), ChatFormatting.GOLD));
        } else {
            double floorXp = CombatXpManager.getXpForLevel(combatLevel);
            double nextXp = CombatXpManager.getXpForLevel(combatLevel + 1);
            double delta = Math.max(1.0, nextXp - floorXp);
            double into = Math.max(0.0, combatXp - floorXp);
            double pct = Math.min(100.0, (into / delta) * 100.0);
            combatProgressHeader = MenuIcons.line(
                    MenuIcons.text("Progress to Level " + (combatLevel + 1) + ": ", ChatFormatting.GRAY),
                    MenuIcons.text(String.format(Locale.ROOT, "%.1f%%", pct), ChatFormatting.YELLOW)
            );
            combatProgressBar = MenuIcons.skyblockBar(pct, 20, ChatFormatting.DARK_GREEN, ChatFormatting.WHITE,
                    MenuIcons.line(
                            MenuIcons.text(String.format(Locale.ROOT, "%,.0f", into), ChatFormatting.YELLOW),
                            MenuIcons.text("/", ChatFormatting.GOLD),
                            MenuIcons.text(String.format(Locale.ROOT, "%,.0f", delta), ChatFormatting.YELLOW)
                    ));
        }

        String rewardLabel = combatLevel > 0 ? "Warrior " + Enchant.toRoman(combatLevel) : "Warrior 0";
        gui.setSlot(19, MenuIcons.button(
                Items.STONE_SWORD,
                combatTitle,
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Fight mobs and special bosses to", ChatFormatting.GRAY),
                        MenuIcons.plain("earn Combat XP!", ChatFormatting.GRAY),
                        Component.empty(),
                        combatProgressHeader,
                        combatProgressBar,
                        Component.empty(),
                        MenuIcons.plain("Level " + combatLevel + " Rewards:", ChatFormatting.GRAY),
                        MenuIcons.plain("  " + rewardLabel, ChatFormatting.YELLOW),
                        MenuIcons.line(
                                MenuIcons.text("    Deal ", ChatFormatting.WHITE),
                                MenuIcons.text(String.format(Locale.ROOT, "+%.0f%%", dmgBonus), ChatFormatting.GREEN),
                                MenuIcons.text(" more damage to mobs.", ChatFormatting.WHITE)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("    Grants ", ChatFormatting.WHITE),
                                MenuIcons.text(String.format(Locale.ROOT, "+%.1f%% %s Crit Chance", critBonus, Stat.CRIT_CHANCE.getIcon()),
                                        Stat.CRIT_CHANCE.getColor()),
                                MenuIcons.text(".", ChatFormatting.WHITE)
                        ),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> openCombatSkill(p, 0));

        setSkillButton(gui, profile, SkillType.FARMING, 20, Items.GOLDEN_HOE,
                "Harvest crops and shear sheep to", "earn Farming XP!");
        setSkillButton(gui, profile, SkillType.FISHING, 21, Items.FISHING_ROD,
                "Visit your local pond to fish", "and earn Fishing XP!");
        setSkillButton(gui, profile, SkillType.MINING, 22, Items.STONE_PICKAXE,
                "Spelunk in caves and islands to", "earn Mining XP!");
        setSkillButton(gui, profile, SkillType.FORAGING, 23, Items.JUNGLE_SAPLING,
                "Cut trees and forage for other", "plants to earn Foraging XP!");
        setSkillButton(gui, profile, SkillType.ENCHANTING, 24, Items.ENCHANTING_TABLE,
                "Enchant items to earn", "Enchanting XP!");
        setSkillButton(gui, profile, SkillType.ALCHEMY, 25, Items.BREWING_STAND,
                "Brew potions to earn Alchemy", "XP!");

        // Row 3 (slots 28..34): Carpentry, Runecrafting, Taming, [pane at 31], Social, Hunting, Dungeoneering
        setSkillButton(gui, profile, SkillType.CARPENTRY, 28, Items.CRAFTING_TABLE,
                "Craft items to earn Carpentry", "XP!");
        setSkillButton(gui, profile, SkillType.RUNECRAFTING, 29, Items.MAGMA_CREAM,
                "Slay bosses and fuse runes to", "earn Runecrafting XP!");
        setSkillButton(gui, profile, SkillType.TAMING, 30, Items.POLAR_BEAR_SPAWN_EGG,
                "Level up your pets to earn", "Taming XP!");
        // Slot 31 intentionally left as black glass pane per 042_your_skills.md
        setSkillButton(gui, profile, SkillType.SOCIAL, 32, Items.EMERALD,
                "Make friends and visit islands", "to earn Social XP!");
        setSkillButton(gui, profile, SkillType.HUNTING, 33, Items.LEAD,
                "Trap and lasso creatures to", "earn Hunting XP!");

        double dungeonXp = profile.getSkillXp(SkillType.DUNGEONEERING);
        int dungeonLvl = profile.getSkillLevel(SkillType.DUNGEONEERING);
        List<Component> dungeonLore = buildSkillProgressLore(
                SkillType.DUNGEONEERING, dungeonXp, dungeonLvl,
                "Advance deeper into the Catacombs", "to earn Dungeoneering XP!"
        );
        String dungeonTitle = dungeonLvl > 0
                ? "Dungeoneering " + Enchant.toRoman(dungeonLvl)
                : "Dungeoneering 0";
        gui.setSlot(34, MenuIcons.texturedHead(
                MenuIcons.TEX_DUNGEONEERING,
                dungeonTitle,
                ChatFormatting.GREEN,
                dungeonLore
        ));

        MenuIcons.addNavigationRow(gui, 5, "SkyBlock Menu", SkyblockMenuGui::open);
        gui.setSlot(53, MenuIcons.button(
                Items.OAK_SIGN,
                "Show Skill Rankings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Click to view your Skill", ChatFormatting.GRAY),
                        MenuIcons.plain("leaderboard rankings.", ChatFormatting.GRAY)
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

        gui.setSlot(0, MenuIcons.button(
                Items.STONE_SWORD,
                "Combat Skill",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Fight mobs and special bosses to", ChatFormatting.GRAY),
                        MenuIcons.plain("earn Combat XP!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Current Level", Integer.toString(combatLevel), ChatFormatting.YELLOW),
                        MenuIcons.kv("Total Combat XP", String.format(Locale.ROOT, "%,.0f", combatXp), ChatFormatting.GOLD)
                )
        ));

        int startLevel = page * 25 + 1;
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
                    : (unlocked ? Items.LIME_STAINED_GLASS_PANE : (inProgress ? Items.YELLOW_STAINED_GLASS_PANE : Items.RED_STAINED_GLASS_PANE));
            ChatFormatting nameColor = unlocked ? ChatFormatting.GREEN : (inProgress ? ChatFormatting.YELLOW : ChatFormatting.RED);
            double dmg = CombatXpManager.getCombatDamageBonusPercent(lvl);
            double cc = CombatXpManager.getCombatCritChanceBonus(lvl);

            gui.setSlot(slot, MenuIcons.button(
                    icon,
                    lvl,
                    MenuIcons.text("Combat Level " + Enchant.toRoman(lvl), nameColor),
                    List.of(
                            MenuIcons.plain("Rewards:", ChatFormatting.GRAY),
                            MenuIcons.plain("  Warrior " + Enchant.toRoman(lvl), ChatFormatting.YELLOW),
                            MenuIcons.line(
                                    MenuIcons.text("    Deal ", ChatFormatting.WHITE),
                                    MenuIcons.text(String.format(Locale.ROOT, "+%.0f%%", dmg), ChatFormatting.GREEN),
                                    MenuIcons.text(" more damage to mobs.", ChatFormatting.WHITE)
                            ),
                            MenuIcons.line(
                                    MenuIcons.text("    Grants ", ChatFormatting.WHITE),
                                    MenuIcons.text(String.format(Locale.ROOT, "+%.1f%% %s Crit Chance", cc, Stat.CRIT_CHANCE.getIcon()),
                                            Stat.CRIT_CHANCE.getColor()),
                                    MenuIcons.text(".", ChatFormatting.WHITE)
                            ),
                            Component.empty(),
                            unlocked
                                    ? MenuIcons.plain("UNLOCKED", ChatFormatting.GREEN)
                                    : MenuIcons.kv("XP Required", String.format(Locale.ROOT, "%,.0f", CombatXpManager.getXpForLevel(lvl)), ChatFormatting.YELLOW)
                    ),
                    false
            ));
        }

        // Bottom shortcuts matching 044_combat_skill.md (slots 39 Bestiary, 41 Slayer)
        gui.setSlot(39, MenuIcons.button(
                Items.WRITABLE_BOOK,
                "Bestiary",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Unlock mob drops and earn", ChatFormatting.GRAY),
                        MenuIcons.plain("Combat XP milestones.", ChatFormatting.GRAY)
                )
        ));

        gui.setSlot(41, MenuIcons.texturedHead(
                MenuIcons.TEX_SLAYER_ICON,
                "Slayer",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Slay bosses across SkyBlock to", ChatFormatting.GRAY),
                        MenuIcons.plain("unlock powerful items!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> MaddoxGui.open(p, true));

        if (page > 0) {
            gui.setSlot(45, MenuIcons.button(
                    Items.ARROW,
                    MenuIcons.text("Levels " + Math.max(1, startLevel - 25) + " - " + (startLevel - 1), ChatFormatting.GREEN),
                    List.of(MenuIcons.plain("Click to view!", ChatFormatting.YELLOW))
            ), (p, s, a) -> openCombatSkill(p, page - 1));
        }

        MenuIcons.addNavigationRow(gui, 5, "Your Skills", SkillsGui::open);

        if (page < 2) {
            int nextStart = startLevel + 25;
            int nextEnd = Math.min(CombatXpManager.MAX_LEVEL, nextStart + 24);
            gui.setSlot(53, MenuIcons.button(
                    Items.ARROW,
                    MenuIcons.text("Levels " + nextStart + " - " + nextEnd, ChatFormatting.GREEN),
                    List.of(MenuIcons.plain("Click to view!", ChatFormatting.YELLOW))
            ), (p, s, a) -> openCombatSkill(p, page + 1));
        }

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static void setSkillButton(
            ServerGui gui,
            SkyblockProfile profile,
            SkillType skill,
            int slot,
            Item icon,
            String descLine1,
            String descLine2
    ) {
        double xp = profile.getSkillXp(skill);
        int level = profile.getSkillLevel(skill);
        String title = level > 0
                ? skill.getDisplayName() + " " + Enchant.toRoman(level)
                : skill.getDisplayName() + " 0";
        gui.setSlot(slot, MenuIcons.button(
                icon,
                title,
                ChatFormatting.GREEN,
                buildSkillProgressLore(skill, xp, level, descLine1, descLine2)
        ));
    }

    private static List<Component> buildSkillProgressLore(
            SkillType skill,
            double xp,
            int level,
            String descLine1,
            String descLine2
    ) {
        List<Component> lore = new java.util.ArrayList<>();
        if (skill.isCosmetic()) {
            lore.add(MenuIcons.plain("Cosmetic Skill", ChatFormatting.DARK_GRAY));
        }
        lore.add(MenuIcons.plain(descLine1, ChatFormatting.GRAY));
        lore.add(MenuIcons.plain(descLine2, ChatFormatting.GRAY));
        lore.add(Component.empty());
        if (level >= skill.getMaxLevel()) {
            lore.add(MenuIcons.plain("Max Skill level reached!", ChatFormatting.GRAY));
            lore.add(MenuIcons.skyblockBar(100.0, 20, ChatFormatting.YELLOW, ChatFormatting.WHITE,
                    MenuIcons.text(String.format(Locale.ROOT, "%,.0f", xp), ChatFormatting.GOLD)));
        } else {
            double floorXp = skill.getXpForLevel(level);
            double nextXp = skill.getXpForLevel(level + 1);
            double delta = Math.max(1.0, nextXp - floorXp);
            double into = Math.max(0.0, xp - floorXp);
            double pct = Math.min(100.0, (into / delta) * 100.0);
            lore.add(MenuIcons.line(
                    MenuIcons.text("Progress to Level " + (level + 1) + ": ", ChatFormatting.GRAY),
                    MenuIcons.text(String.format(Locale.ROOT, "%.1f%%", pct), ChatFormatting.YELLOW)
            ));
            lore.add(MenuIcons.skyblockBar(pct, 20, ChatFormatting.DARK_GREEN, ChatFormatting.WHITE,
                    MenuIcons.line(
                            MenuIcons.text(String.format(Locale.ROOT, "%,.0f", into), ChatFormatting.YELLOW),
                            MenuIcons.text("/", ChatFormatting.GOLD),
                            MenuIcons.text(String.format(Locale.ROOT, "%,.0f", delta), ChatFormatting.YELLOW)
                    )));
        }
        lore.add(Component.empty());
        lore.add(MenuIcons.plain("Edit in /centauri -> Skills!", ChatFormatting.DARK_GRAY));
        return lore;
    }
}
