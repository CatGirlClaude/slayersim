package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.combat.CombatXpManager;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;

/**
 * Hypixel SkyBlock "Your Skills" menu (6x9) with interactive Combat Skill progression
 * and authentic placeholders for the remaining SkyBlock skills.
 */
public final class SkillsGui {

    private SkillsGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        double combatXp = profile.getCombatXp();
        int combatLevel = CombatXpManager.getLevelForXp(combatXp);
        double dmgBonus = CombatXpManager.getCombatDamageBonusPercent(combatLevel);
        double critBonus = CombatXpManager.getCombatCritChanceBonus(combatLevel);

        ServerGui gui = new ServerGui(6, Component.literal("Your Skills"));

        String progressLine;
        if (combatLevel >= CombatXpManager.MAX_LEVEL) {
            progressLine = "MAX LEVEL (" + String.format(Locale.ROOT, "%,.0f XP", combatXp) + ")";
        } else {
            double floorXp = CombatXpManager.getXpForLevel(combatLevel);
            double nextXp = CombatXpManager.getXpForLevel(combatLevel + 1);
            double delta = Math.max(1.0, nextXp - floorXp);
            double into = Math.max(0.0, combatXp - floorXp);
            double pct = Math.min(100.0, (into / delta) * 100.0);
            progressLine = String.format(Locale.ROOT, "Progress: %.1f%% (%,.0f/%,.0f XP)", pct, into, delta);
        }

        // Row 1, Col 4 (Slot 13): Overview
        gui.setSlot(1, 4, MenuIcons.button(
                Items.DIAMOND_SWORD,
                "Your Skills",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View your Skill progression and", ChatFormatting.GRAY),
                        MenuIcons.plain("rewards.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Combat Level: " + combatLevel + "/" + CombatXpManager.MAX_LEVEL, ChatFormatting.GOLD),
                        MenuIcons.plain(String.format(Locale.ROOT, "Warrior Bonus: +%.0f%% Mob Damage", dmgBonus), ChatFormatting.GRAY),
                        MenuIcons.plain(String.format(Locale.ROOT, "Crit Chance Bonus: +%.1f%%", critBonus), ChatFormatting.BLUE)
                )
        ));

        // Row 2: Primary Skills
        setPlaceholderSkill(gui, 19, Items.GOLDEN_HOE, "Farming", "Harvest crops and shear sheep to earn Farming XP!");
        setPlaceholderSkill(gui, 20, Items.STONE_PICKAXE, "Mining", "Spelunk in caves and islands to earn Mining XP!");

        gui.setSlot(21, MenuIcons.button(
                Items.STONE_SWORD,
                "Combat " + combatLevel,
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Fight mobs and special bosses to", ChatFormatting.GRAY),
                        MenuIcons.plain("earn Combat XP!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain(progressLine, ChatFormatting.YELLOW),
                        MenuIcons.plain(String.format(Locale.ROOT, "Warrior Bonus: +%.0f%% Mob Damage", dmgBonus), ChatFormatting.GRAY),
                        MenuIcons.plain(String.format(Locale.ROOT, "Crit Chance Bonus: +%.1f%%", critBonus), ChatFormatting.BLUE),
                        Component.empty(),
                        MenuIcons.plain("Left-click: +5 Combat Levels (Sandbox)", ChatFormatting.YELLOW),
                        MenuIcons.plain("Right-click: Set Combat 60", ChatFormatting.GOLD)
                )
        ), (p, slot, action) -> {
            int nextLevel = action == ServerGui.ClickAction.RIGHT
                    ? CombatXpManager.MAX_LEVEL
                    : Math.min(CombatXpManager.MAX_LEVEL, combatLevel + 5);
            profile.setCombatXp(CombatXpManager.getXpForLevel(nextLevel));
            StatPipeline.invalidate(p.getUUID());
            open(p);
        });

        setPlaceholderSkill(gui, 22, Items.JUNGLE_SAPLING, "Foraging", "Cut trees and forage for other plants to earn Foraging XP!");
        setPlaceholderSkill(gui, 23, Items.FISHING_ROD, "Fishing", "Visit your local pond to fish and earn Fishing XP!");
        setPlaceholderSkill(gui, 24, Items.ENCHANTING_TABLE, "Enchanting", "Enchant items to earn Enchanting XP!");
        setPlaceholderSkill(gui, 25, Items.BREWING_STAND, "Alchemy", "Brew potions to earn Alchemy XP!");

        // Row 3: Secondary Skills
        setPlaceholderSkill(gui, 29, Items.CRAFTING_TABLE, "Carpentry", "Craft items to earn Carpentry XP!");
        setPlaceholderSkill(gui, 30, Items.MAGMA_CREAM, "Runecrafting", "Slay bosses and fuse runes to earn Runecrafting XP!");
        setPlaceholderSkill(gui, 31, Items.EMERALD, "Social", "Make friends and visit islands to earn Social XP!");
        setPlaceholderSkill(gui, 32, Items.BONE, "Taming", "Level up your pets to earn Taming XP!");
        setPlaceholderSkill(gui, 33, Items.WITHER_SKELETON_SKULL, "Dungeoneering", "Complete Catacombs floors to earn Catacombs XP!");

        MenuIcons.addNavigationRow(gui, 5, true);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static void setPlaceholderSkill(ServerGui gui, int slot, Item icon, String name, String description) {
        gui.setSlot(slot, MenuIcons.button(
                icon,
                name + " 0",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain(description, ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
        ));
    }
}
