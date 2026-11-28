package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.combat.CombatXpManager;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Enchant;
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
 * Hypixel SkyBlock "Your Skills" menu (6x9) with authentic Skill Average header,
 * live Combat progression bar and Warrior rewards, and standard skill placeholders.
 */
public final class SkillsGui {

    /**
     * Farming, Mining, Combat, Foraging, Fishing, Enchanting, Alchemy, Carpentry, Taming
     * (excludes cosmetic Runecrafting & Social, and dungeon-specific Dungeoneering).
     */
    public static final int NON_COSMETIC_SKILL_COUNT = 9;

    private SkillsGui() {
    }

    public static double computeSkillAverage(int combatLevel) {
        return Math.max(0, combatLevel) / (double) NON_COSMETIC_SKILL_COUNT;
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        double combatXp = profile.getCombatXp();
        int combatLevel = CombatXpManager.getLevelForXp(combatXp);
        double dmgBonus = CombatXpManager.getCombatDamageBonusPercent(combatLevel);
        double critBonus = CombatXpManager.getCombatCritChanceBonus(combatLevel);
        double skillAvg = computeSkillAverage(combatLevel);

        ServerGui gui = new ServerGui(6, Component.literal("Your Skills"));

        // Slot 4: Overview Header
        gui.setSlot(4, MenuIcons.button(
                Items.DIAMOND_SWORD,
                "Your Skills",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View your Skill progression and", ChatFormatting.GRAY),
                        MenuIcons.plain("rewards.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text(String.format(Locale.ROOT, "%.2f Skill Avg. ", skillAvg), ChatFormatting.GOLD),
                                MenuIcons.text("(non-cosmetic)", ChatFormatting.DARK_GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.kv("Combat", combatLevel + "/" + CombatXpManager.MAX_LEVEL, ChatFormatting.GREEN),
                        MenuIcons.line(
                                MenuIcons.text("  Deal ", ChatFormatting.GRAY),
                                MenuIcons.text(String.format(Locale.ROOT, "+%.0f%%", dmgBonus), ChatFormatting.GREEN),
                                MenuIcons.text(" more damage to mobs.", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("  Grants ", ChatFormatting.GRAY),
                                MenuIcons.text(String.format(Locale.ROOT, "+%.1f%% %s Crit Chance", critBonus, Stat.CRIT_CHANCE.getIcon()),
                                        Stat.CRIT_CHANCE.getColor()),
                                MenuIcons.text(".", ChatFormatting.GRAY)
                        )
                )
        ));

        // Row 2: Primary Skills (slots 19..25)
        setPlaceholderSkill(gui, 19, Items.GOLDEN_HOE, "Farming", false,
                "Harvest crops and shear sheep to", "earn Farming XP!");
        setPlaceholderSkill(gui, 20, Items.STONE_PICKAXE, "Mining", false,
                "Spelunk in caves and islands to", "earn Mining XP!");

        String combatTitle = combatLevel > 0 ? "Combat " + Enchant.toRoman(combatLevel) : "Combat 0";
        Component combatProgressHeader;
        Component combatProgressBar;
        if (combatLevel >= CombatXpManager.MAX_LEVEL) {
            combatProgressHeader = MenuIcons.plain("Max Skill level reached!", ChatFormatting.YELLOW);
            combatProgressBar = MenuIcons.progressBar(100.0,
                    MenuIcons.text(String.format(Locale.ROOT, "%,.0f XP", combatXp), ChatFormatting.GOLD));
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
            combatProgressBar = MenuIcons.progressBar(pct, MenuIcons.line(
                    MenuIcons.text(String.format(Locale.ROOT, "%,.0f", into), ChatFormatting.YELLOW),
                    MenuIcons.text("/", ChatFormatting.GOLD),
                    MenuIcons.text(String.format(Locale.ROOT, "%,.0f", delta), ChatFormatting.YELLOW)
            ));
        }

        String rewardLabel = combatLevel > 0 ? "Warrior " + Enchant.toRoman(combatLevel) : "Warrior 0";
        gui.setSlot(21, MenuIcons.button(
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
                        MenuIcons.plain("Adjust Combat XP via Centauri (/centauri).", ChatFormatting.DARK_GRAY)
                )
        ));

        setPlaceholderSkill(gui, 22, Items.JUNGLE_SAPLING, "Foraging", false,
                "Cut trees and forage for other", "plants to earn Foraging XP!");
        setPlaceholderSkill(gui, 23, Items.FISHING_ROD, "Fishing", false,
                "Visit your local pond to fish", "and earn Fishing XP!");
        setPlaceholderSkill(gui, 24, Items.ENCHANTING_TABLE, "Enchanting", false,
                "Enchant items to earn", "Enchanting XP!");
        setPlaceholderSkill(gui, 25, Items.BREWING_STAND, "Alchemy", false,
                "Brew potions to earn Alchemy", "XP!");

        // Row 3: Secondary Skills (slots 29..33)
        setPlaceholderSkill(gui, 29, Items.CRAFTING_TABLE, "Carpentry", false,
                "Craft items to earn Carpentry", "XP!");
        setPlaceholderSkill(gui, 30, Items.MAGMA_CREAM, "Runecrafting", true,
                "Slay bosses and fuse runes to", "earn Runecrafting XP!");
        setPlaceholderSkill(gui, 31, Items.EMERALD, "Social", true,
                "Make friends and visit islands", "to earn Social XP!");
        setPlaceholderSkill(gui, 32, Items.BONE, "Taming", false,
                "Level up your pets to earn", "Taming XP!");
        setPlaceholderSkill(gui, 33, Items.WITHER_SKELETON_SKULL, "Dungeoneering", false,
                "Complete Catacombs floors to", "earn Catacombs XP!");

        MenuIcons.addNavigationRow(gui, 5, true);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static void setPlaceholderSkill(
            ServerGui gui,
            int slot,
            Item icon,
            String name,
            boolean cosmetic,
            String descLine1,
            String descLine2
    ) {
        List<Component> lore = cosmetic
                ? List.of(
                        MenuIcons.plain("Cosmetic Skill", ChatFormatting.DARK_GRAY),
                        MenuIcons.plain(descLine1, ChatFormatting.GRAY),
                        MenuIcons.plain(descLine2, ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Progress to Level 1: ", ChatFormatting.GRAY),
                                MenuIcons.text("0%", ChatFormatting.YELLOW)
                        ),
                        MenuIcons.progressBar(0.0, MenuIcons.line(
                                MenuIcons.text("0", ChatFormatting.YELLOW),
                                MenuIcons.text("/", ChatFormatting.GOLD),
                                MenuIcons.text("50", ChatFormatting.YELLOW)
                        )),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
                : List.of(
                        MenuIcons.plain(descLine1, ChatFormatting.GRAY),
                        MenuIcons.plain(descLine2, ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Progress to Level 1: ", ChatFormatting.GRAY),
                                MenuIcons.text("0%", ChatFormatting.YELLOW)
                        ),
                        MenuIcons.progressBar(0.0, MenuIcons.line(
                                MenuIcons.text("0", ChatFormatting.YELLOW),
                                MenuIcons.text("/", ChatFormatting.GOLD),
                                MenuIcons.text("50", ChatFormatting.YELLOW)
                        )),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                );

        gui.setSlot(slot, MenuIcons.button(icon, name + " 0", ChatFormatting.GREEN, lore));
    }
}
