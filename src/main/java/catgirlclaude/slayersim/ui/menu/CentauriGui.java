package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.combat.CombatXpManager;
import catgirlclaude.slayersim.data.AccessoryBag;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.stats.MagicalPower;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;

/**
 * Alpha-inspired Centauri Sandbox GUI (6x9) consolidating all sandbox controls
 * (item spawning, Hex upgrades, skill/slayer XP, coins, MP presets, toggles) so the
 * main SkyBlock menus remain 1:1 with live Hypixel SkyBlock.
 */
public final class CentauriGui {

    private CentauriGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        StatBlock stats = StatPipeline.getStats(player);
        AccessoryBag bag = profile.getAccessoryBag();

        int combatLevel = CombatXpManager.getLevelForXp(profile.getCombatXp());
        int endLvl = profile.getSlayerLevel(SlayerType.ENDERMAN);
        int blazeLvl = profile.getSlayerLevel(SlayerType.BLAZE);
        int mp = MagicalPower.computeEffectiveMp(bag);

        ServerGui gui = new ServerGui(6, Component.literal("Centauri — Alpha Sandbox"));

        // Row 1: Gear & Loadouts
        gui.setSlot(11, MenuIcons.button(
                Items.CHEST,
                "Item Catalog",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain("Spawn any registered SkyBlock weapon,", ChatFormatting.GRAY),
                        MenuIcons.plain("armor set, or utility item.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> SandboxCatalogGui.open(p));

        gui.setSlot(13, MenuIcons.button(
                Items.ENCHANTING_TABLE,
                "The Hex (Item Upgrades)",
                ChatFormatting.DARK_PURPLE,
                List.of(
                        MenuIcons.plain("Reforge, enchant, potato book,", ChatFormatting.GRAY),
                        MenuIcons.plain("recombobulate, and socket gemstones.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> HexGui.openHeld(p));

        gui.setSlot(15, MenuIcons.button(
                Items.BARREL,
                "Sandbox Loadouts",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain("Save and swap full combat loadouts.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> LoadoutGui.open(p));

        // Row 2: Levels & Currencies
        gui.setSlot(19, MenuIcons.button(
                Items.DIAMOND_SWORD,
                "Combat Skill (" + combatLevel + "/60)",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain(String.format(Locale.ROOT, "XP: %,.0f", profile.getCombatXp()), ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Left-Click: +5 Levels", ChatFormatting.YELLOW),
                        MenuIcons.plain("Right-Click: Set Combat 60", ChatFormatting.GOLD),
                        MenuIcons.plain("Shift-Right: Reset to 0", ChatFormatting.RED)
                )
        ), (p, s, action) -> {
            if (action == ServerGui.ClickAction.SHIFT_RIGHT) {
                profile.setCombatXp(0.0);
            } else if (action == ServerGui.ClickAction.RIGHT) {
                profile.setCombatXp(CombatXpManager.getXpForLevel(CombatXpManager.MAX_LEVEL));
            } else {
                int next = Math.min(CombatXpManager.MAX_LEVEL, combatLevel + 5);
                profile.setCombatXp(CombatXpManager.getXpForLevel(next));
            }
            StatPipeline.invalidate(p.getUUID());
            open(p);
        });

        gui.setSlot(21, MenuIcons.button(
                Items.ENDER_PEARL,
                "Enderman Slayer (" + endLvl + "/9)",
                ChatFormatting.DARK_PURPLE,
                List.of(
                        MenuIcons.plain(String.format(Locale.ROOT, "XP: %,d", profile.getSlayerXp(SlayerType.ENDERMAN)), ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Left-Click: +10,000 XP", ChatFormatting.YELLOW),
                        MenuIcons.plain("Right-Click: Set Level 9", ChatFormatting.GOLD),
                        MenuIcons.plain("Shift-Right: Reset to 0", ChatFormatting.RED)
                )
        ), (p, s, action) -> {
            if (action == ServerGui.ClickAction.SHIFT_RIGHT) {
                profile.setSlayerXp(SlayerType.ENDERMAN, 0L);
            } else if (action == ServerGui.ClickAction.RIGHT) {
                profile.setSlayerXp(SlayerType.ENDERMAN, SlayerType.ENDERMAN.getXpForLevel(9));
            } else {
                profile.addSlayerXp(SlayerType.ENDERMAN, 10_000L);
            }
            open(p);
        });

        gui.setSlot(22, MenuIcons.button(
                Items.BLAZE_POWDER,
                "Blaze Slayer (" + blazeLvl + "/9)",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain(String.format(Locale.ROOT, "XP: %,d", profile.getSlayerXp(SlayerType.BLAZE)), ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Left-Click: +10,000 XP", ChatFormatting.YELLOW),
                        MenuIcons.plain("Right-Click: Set Level 9", ChatFormatting.GOLD),
                        MenuIcons.plain("Shift-Right: Reset to 0", ChatFormatting.RED)
                )
        ), (p, s, action) -> {
            if (action == ServerGui.ClickAction.SHIFT_RIGHT) {
                profile.setSlayerXp(SlayerType.BLAZE, 0L);
            } else if (action == ServerGui.ClickAction.RIGHT) {
                profile.setSlayerXp(SlayerType.BLAZE, SlayerType.BLAZE.getXpForLevel(9));
            } else {
                profile.addSlayerXp(SlayerType.BLAZE, 10_000L);
            }
            open(p);
        });

        gui.setSlot(24, MenuIcons.button(
                Items.GOLD_INGOT,
                "Purse Coins",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain(String.format(Locale.ROOT, "Current Purse: %,.0f", profile.getPurse()), ChatFormatting.YELLOW),
                        Component.empty(),
                        MenuIcons.plain("Left-Click: +10,000,000 Coins", ChatFormatting.GREEN),
                        MenuIcons.plain("Right-Click: +1,000,000,000 Coins", ChatFormatting.GOLD),
                        MenuIcons.plain("Shift-Right: Reset Purse to 0", ChatFormatting.RED)
                )
        ), (p, s, action) -> {
            if (action == ServerGui.ClickAction.SHIFT_RIGHT) {
                profile.setPurse(0.0);
            } else if (action == ServerGui.ClickAction.RIGHT) {
                profile.addPurse(1_000_000_000.0);
            } else {
                profile.addPurse(10_000_000.0);
            }
            open(p);
        });

        gui.setSlot(25, MenuIcons.button(
                Items.ENDER_EYE,
                "Soulflow (" + String.format(Locale.ROOT, "%,d", profile.getSoulflow()) + ")",
                ChatFormatting.DARK_AQUA,
                List.of(
                        MenuIcons.plain("Left-Click: +1,000 Soulflow", ChatFormatting.AQUA),
                        MenuIcons.plain("Right-Click: +10,000 Soulflow", ChatFormatting.LIGHT_PURPLE)
                )
        ), (p, s, action) -> {
            int delta = action == ServerGui.ClickAction.RIGHT ? 10_000 : 1_000;
            profile.setSoulflow(profile.getSoulflow() + delta);
            open(p);
        });

        // Row 3: Combat Setup & Vitals
        gui.setSlot(29, MenuIcons.texturedHead(
                MenuIcons.TEX_BAGS,
                String.format(Locale.ROOT, "Magical Power (%,d MP)", mp),
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain("Left-Click: Open Maxwell Thaumaturgy", ChatFormatting.YELLOW),
                        MenuIcons.plain("Right-Click: Quick-set 1,300 MP", ChatFormatting.AQUA)
                )
        ), (p, s, action) -> {
            if (action == ServerGui.ClickAction.RIGHT) {
                bag.setSandboxMagicalPowerOverride(1_300);
                profile.markDirty();
                StatPipeline.invalidate(p.getUUID());
                open(p);
            } else {
                AccessoryBagGui.open(p);
            }
        });

        gui.setSlot(30, MenuIcons.button(
                Items.BONE,
                "Pets",
                ChatFormatting.GREEN,
                List.of(MenuIcons.plain("Summon or swap sandbox pets", ChatFormatting.GRAY))
        ), (p, s, a) -> PetsGui.open(p));

        gui.setSlot(31, MenuIcons.button(
                Items.GOLDEN_APPLE,
                "Heal & Refill Vitals",
                ChatFormatting.RED,
                List.of(MenuIcons.plain("Restores Health and Mana to 100%", ChatFormatting.GRAY))
        ), (p, s, a) -> {
            PlayerVitals.getOrCreate(p, stats).resetToFull(stats);
            open(p);
        });

        gui.setSlot(32, MenuIcons.button(
                Items.WITHER_SKELETON_SKULL,
                "Slayer (Maddox)",
                ChatFormatting.DARK_PURPLE,
                List.of(MenuIcons.plain("Open Maddox Slayer menu", ChatFormatting.GRAY))
        ), (p, s, a) -> MaddoxGui.open(p));

        gui.setSlot(33, MenuIcons.button(
                Items.ARMOR_STAND,
                "Wardrobe",
                ChatFormatting.LIGHT_PURPLE,
                List.of(MenuIcons.plain("Open 18-slot Wardrobe", ChatFormatting.GRAY))
        ), (p, s, a) -> WardrobeGui.open(p, 0));

        // Row 4: Toggles
        boolean freeHex = profile.isFreeHexMode();
        gui.setSlot(39, MenuIcons.button(
                freeHex ? Items.NETHER_STAR : Items.COAL,
                "Free-Hex Mode: " + (freeHex ? "ON" : "OFF"),
                freeHex ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY,
                List.of(MenuIcons.plain("Bypass coin/material requirements in /hex", ChatFormatting.GRAY))
        ), (p, s, a) -> {
            profile.setFreeHexMode(!freeHex);
            open(p);
        });

        boolean verbose = profile.isVerboseCombat();
        gui.setSlot(41, MenuIcons.button(
                verbose ? Items.LIME_DYE : Items.GRAY_DYE,
                "Verbose Combat: " + (verbose ? "ON" : "OFF"),
                verbose ? ChatFormatting.GREEN : ChatFormatting.RED,
                List.of(MenuIcons.plain("Toggle damage math breakdown in chat", ChatFormatting.GRAY))
        ), (p, s, a) -> {
            profile.setVerboseCombat(!verbose);
            open(p);
        });

        MenuIcons.addNavigationRow(gui, 5, false);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }
}
