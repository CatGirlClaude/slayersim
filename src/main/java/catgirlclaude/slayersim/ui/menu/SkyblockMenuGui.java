package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.combat.CombatXpManager;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;

/**
 * Main SkyBlock Menu (6x9) opened via the locked 9th hotbar slot or {@code /sb}.
 */
public final class SkyblockMenuGui {

    private SkyblockMenuGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        StatBlock stats = StatPipeline.getStats(player);
        PlayerVitals.State vitals = PlayerVitals.getOrCreate(player, stats);
        int combatLevel = CombatXpManager.getLevelForXp(profile.getCombatXp());

        ServerGui gui = new ServerGui(6, Component.literal("SkyBlock Menu"));

        // Row 1: Player Profile & Live Stats
        gui.setSlot(1, 4, MenuIcons.button(
                Items.PLAYER_HEAD,
                "Your SkyBlock Profile",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain(String.format(Locale.ROOT, "%s Health: %,.0f/%,.0f", SkyblockIcons.HEALTH, vitals.getCurrentHealth(), stats.get(Stat.HEALTH)), ChatFormatting.RED),
                        MenuIcons.plain(String.format(Locale.ROOT, "%s Defense: %,.0f", SkyblockIcons.DEFENSE, stats.get(Stat.DEFENSE)), ChatFormatting.GREEN),
                        MenuIcons.plain(String.format(Locale.ROOT, "%s True Defense: %,.0f", SkyblockIcons.TRUE_DEFENSE, stats.get(Stat.TRUE_DEFENSE)), ChatFormatting.WHITE),
                        MenuIcons.plain(String.format(Locale.ROOT, "%s Strength: %,.0f", SkyblockIcons.STRENGTH, stats.get(Stat.STRENGTH)), ChatFormatting.RED),
                        MenuIcons.plain(String.format(Locale.ROOT, "%s Crit Chance: %.0f%%", SkyblockIcons.CRIT_CHANCE, stats.get(Stat.CRIT_CHANCE)), ChatFormatting.BLUE),
                        MenuIcons.plain(String.format(Locale.ROOT, "%s Crit Damage: %,.0f%%", SkyblockIcons.CRIT_DAMAGE, stats.get(Stat.CRIT_DAMAGE)), ChatFormatting.BLUE),
                        MenuIcons.plain(String.format(Locale.ROOT, "%s Attack Speed: %.0f%%", SkyblockIcons.ATTACK_SPEED, stats.get(Stat.BONUS_ATTACK_SPEED)), ChatFormatting.YELLOW),
                        MenuIcons.plain(String.format(Locale.ROOT, "%s Ferocity: %.0f", SkyblockIcons.FEROCITY, stats.get(Stat.FEROCITY)), ChatFormatting.RED),
                        MenuIcons.plain(String.format(Locale.ROOT, "%s Intelligence: %,.0f", SkyblockIcons.INTELLIGENCE, stats.get(Stat.INTELLIGENCE)), ChatFormatting.AQUA),
                        MenuIcons.plain(String.format(Locale.ROOT, "%s Vitality: %.0f", SkyblockIcons.VITALITY, stats.get(Stat.VITALITY)), ChatFormatting.DARK_RED)
                )
        ));

        // Row 2: Core submenus
        gui.setSlot(2, 1, MenuIcons.button(
                Items.DIAMOND_SWORD,
                "Combat Skill (" + combatLevel + "/60)",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Warrior Bonus: +" + String.format(Locale.ROOT, "%.0f%%", CombatXpManager.getCombatDamageBonusPercent(combatLevel)) + " Mob Damage", ChatFormatting.GRAY),
                        MenuIcons.plain("Crit Chance Bonus: +" + String.format(Locale.ROOT, "%.1f%%", CombatXpManager.getCombatCritChanceBonus(combatLevel)), ChatFormatting.BLUE),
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

        gui.setSlot(2, 2, MenuIcons.button(
                Items.NETHERITE_SWORD,
                "Slayer (Maddox)",
                ChatFormatting.DARK_PURPLE,
                List.of(MenuIcons.plain("Voidgloom Seraph & Inferno Demonlord", ChatFormatting.GRAY))
        ), (p, slot, action) -> MaddoxGui.open(p));

        gui.setSlot(2, 3, MenuIcons.button(
                Items.BONE,
                "Pets",
                ChatFormatting.GREEN,
                List.of(MenuIcons.plain("Manage active Pet & Sandbox presets", ChatFormatting.GRAY))
        ), (p, slot, action) -> PetsGui.open(p));

        gui.setSlot(2, 4, MenuIcons.button(
                Items.LEATHER_CHESTPLATE,
                "Equipment & Wardrobe",
                ChatFormatting.AQUA,
                List.of(MenuIcons.plain("Necklace, Cloak, Belt, Gloves & Wardrobe", ChatFormatting.GRAY))
        ), (p, slot, action) -> EquipmentGui.open(p));

        gui.setSlot(2, 5, MenuIcons.button(
                Items.REDSTONE,
                "Accessory Bag & Maxwell",
                ChatFormatting.GOLD,
                List.of(MenuIcons.plain("Configure Magical Power & Power Stones", ChatFormatting.GRAY))
        ), (p, slot, action) -> AccessoryBagGui.open(p));

        gui.setSlot(2, 6, MenuIcons.button(
                Items.FILLED_MAP,
                "Fast Travel",
                ChatFormatting.BLUE,
                List.of(MenuIcons.plain("Warp across Hub, The End & Crimson Isle", ChatFormatting.GRAY))
        ), (p, slot, action) -> WarpGui.open(p));

        gui.setSlot(2, 7, MenuIcons.button(
                Items.ANVIL,
                "Sandbox Catalog & Upgrades",
                ChatFormatting.LIGHT_PURPLE,
                List.of(MenuIcons.plain("Spawn SkyBlock gear & max out held items", ChatFormatting.GRAY))
        ), (p, slot, action) -> SandboxCatalogGui.open(p));

        // Row 3: Wardrobe & Sandbox Loadouts
        gui.setSlot(3, 3, MenuIcons.button(
                Items.ARMOR_STAND,
                "Wardrobe",
                ChatFormatting.LIGHT_PURPLE,
                List.of(MenuIcons.plain("18-slot SkyBlock Armor Wardrobe", ChatFormatting.GRAY))
        ), (p, slot, action) -> WardrobeGui.open(p, 0));

        gui.setSlot(3, 5, MenuIcons.button(
                Items.CHEST,
                "Sandbox Loadouts",
                ChatFormatting.GOLD,
                List.of(MenuIcons.plain("Save and swap complete Sandbox loadouts", ChatFormatting.GRAY))
        ), (p, slot, action) -> LoadoutGui.open(p));

        // Row 4: Sandbox quick utilities
        gui.setSlot(4, 2, MenuIcons.button(
                Items.GOLDEN_APPLE,
                "Heal & Refill Vitals",
                ChatFormatting.RED,
                List.of(MenuIcons.plain("Restores Health and Mana to 100%", ChatFormatting.GRAY))
        ), (p, slot, action) -> {
            PlayerVitals.getOrCreate(p, stats).resetToFull(stats);
            open(p);
        });

        gui.setSlot(4, 4, MenuIcons.button(
                Items.ENDER_EYE,
                "Refill Soulflow (+1,000)",
                ChatFormatting.DARK_AQUA,
                List.of(MenuIcons.plain("Current Soulflow: " + profile.getSoulflow(), ChatFormatting.GRAY))
        ), (p, slot, action) -> {
            profile.setSoulflow(profile.getSoulflow() + 1_000);
            open(p);
        });

        boolean verbose = profile.isVerboseCombat();
        gui.setSlot(4, 6, MenuIcons.button(
                Items.REDSTONE_TORCH,
                "Verbose Combat: " + (verbose ? "ON" : "OFF"),
                verbose ? ChatFormatting.GREEN : ChatFormatting.RED,
                List.of(MenuIcons.plain("Toggle damage math breakdown in chat", ChatFormatting.GRAY))
        ), (p, slot, action) -> {
            profile.setVerboseCombat(!verbose);
            open(p);
        });

        MenuIcons.addNavigationRow(gui, 5, false);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }
}
