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
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;

/**
 * Alpha Hypixel Network "Centauri" NPC Sandbox GUI (6x9): Featured Items, The Hex,
 * Loadouts, Skill/Slayer XP, Coin/Soulflow Generators, and Sandbox utilities.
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

        ServerGui gui = new ServerGui(6, Component.literal("Centauri"));

        gui.setSlot(4, MenuIcons.button(
                Items.NETHER_STAR,
                "Centauri",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain("Alpha Sandbox Assistant", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Spawn featured items, grant Coins", ChatFormatting.GRAY),
                        MenuIcons.plain("or Soulflow, max Skills & Slayers,", ChatFormatting.GRAY),
                        MenuIcons.plain("and open testing utilities.", ChatFormatting.GRAY)
                )
        ));

        // Row 1: Gear & Loadouts
        gui.setSlot(11, MenuIcons.button(
                Items.CHEST,
                "Featured Items",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain("Browse and spawn any registered", ChatFormatting.GRAY),
                        MenuIcons.plain("SkyBlock weapon, armor set, or", ChatFormatting.GRAY),
                        MenuIcons.plain("utility item.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> SandboxCatalogGui.open(p));

        gui.setSlot(13, MenuIcons.button(
                Items.ENCHANTING_TABLE,
                "The Hex",
                ChatFormatting.DARK_PURPLE,
                List.of(
                        MenuIcons.plain("Reforge, enchant, potato book,", ChatFormatting.GRAY),
                        MenuIcons.plain("recombobulate, and socket gemstones.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> HexGui.openEmpty(p));

        gui.setSlot(15, MenuIcons.button(
                Items.BARREL,
                "Loadouts",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain("Save and swap full combat loadouts.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> LoadoutGui.open(p));

        // Row 2: Levels & Coin / Soulflow Generators
        gui.setSlot(19, MenuIcons.button(
                Items.DIAMOND_SWORD,
                "Max Combat Skill",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.kv("Current Level", combatLevel + "/" + CombatXpManager.MAX_LEVEL, ChatFormatting.AQUA),
                        MenuIcons.kv("Combat XP", String.format(Locale.ROOT, "%,.0f", profile.getCombatXp()), ChatFormatting.YELLOW),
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
                "Enderman Slayer XP",
                ChatFormatting.DARK_PURPLE,
                List.of(
                        MenuIcons.kv("Slayer Level", endLvl + "/9", ChatFormatting.AQUA),
                        MenuIcons.kv("Slayer XP", String.format(Locale.ROOT, "%,d", profile.getSlayerXp(SlayerType.ENDERMAN)), ChatFormatting.LIGHT_PURPLE),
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
                "Blaze Slayer XP",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.kv("Slayer Level", blazeLvl + "/9", ChatFormatting.AQUA),
                        MenuIcons.kv("Slayer XP", String.format(Locale.ROOT, "%,d", profile.getSlayerXp(SlayerType.BLAZE)), ChatFormatting.YELLOW),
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
                "Coin Generator",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.kv("Purse", String.format(Locale.ROOT, "%,.0f Coins", profile.getPurse()), ChatFormatting.GOLD),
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
                "Soulflow Generator",
                ChatFormatting.DARK_AQUA,
                List.of(
                        MenuIcons.kv("Soulflow", String.format(Locale.ROOT, "%,d", profile.getSoulflow()), ChatFormatting.DARK_AQUA),
                        Component.empty(),
                        MenuIcons.plain("Left-Click: +1,000 Soulflow", ChatFormatting.AQUA),
                        MenuIcons.plain("Right-Click: +10,000 Soulflow", ChatFormatting.LIGHT_PURPLE)
                )
        ), (p, s, action) -> {
            int delta = action == ServerGui.ClickAction.RIGHT ? 10_000 : 1_000;
            profile.setSoulflow(profile.getSoulflow() + delta);
            open(p);
        });

        // Row 3: Toy Box Utilities
        gui.setSlot(29, MenuIcons.texturedHead(
                MenuIcons.TEX_BAGS,
                "Magical Power",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.kv("Current MP", String.format(Locale.ROOT, "%,d MP", mp), ChatFormatting.GOLD),
                        Component.empty(),
                        MenuIcons.plain("Left-Click: Open Maxwell", ChatFormatting.YELLOW),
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
                List.of(
                        MenuIcons.plain("Summon or swap sandbox pets.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> PetsGui.open(p));

        gui.setSlot(31, MenuIcons.button(
                Items.GOLDEN_APPLE,
                "Refill Health & Mana",
                ChatFormatting.RED,
                List.of(
                        MenuIcons.plain("Restores Health and Mana to 100%.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to heal!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            PlayerVitals.getOrCreate(p, stats).resetToFull(stats);
            open(p);
        });

        gui.setSlot(32, MenuIcons.button(
                Items.WITHER_SKELETON_SKULL,
                "Maddox the Slayer",
                ChatFormatting.DARK_PURPLE,
                List.of(
                        MenuIcons.plain("Open Slayer menu.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> MaddoxGui.open(p));

        gui.setSlot(33, MenuIcons.button(
                Items.ARMOR_STAND,
                "Wardrobe",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain("Open 18-slot Wardrobe.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> WardrobeGui.open(p, 0));

        // Row 4: Toggles
        boolean freeHex = profile.isFreeHexMode();
        gui.setSlot(39, MenuIcons.button(
                freeHex ? Items.NETHER_STAR : Items.COAL,
                MenuIcons.text("Free-Hex Mode", ChatFormatting.LIGHT_PURPLE),
                List.of(
                        MenuIcons.plain("Bypass coin & material costs in /hex.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Status",
                                freeHex ? SkyblockIcons.CHECK + " Enabled" : SkyblockIcons.CROSS + " Disabled",
                                freeHex ? ChatFormatting.GREEN : ChatFormatting.RED)
                ),
                freeHex
        ), (p, s, a) -> {
            profile.setFreeHexMode(!freeHex);
            open(p);
        });

        boolean verbose = profile.isVerboseCombat();
        gui.setSlot(41, MenuIcons.button(
                verbose ? Items.LIME_DYE : Items.GRAY_DYE,
                MenuIcons.text("Verbose Combat", verbose ? ChatFormatting.GREEN : ChatFormatting.RED),
                List.of(
                        MenuIcons.plain("Toggle damage math breakdown in chat.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Status",
                                verbose ? SkyblockIcons.CHECK + " Enabled" : SkyblockIcons.CROSS + " Disabled",
                                verbose ? ChatFormatting.GREEN : ChatFormatting.RED)
                ),
                verbose
        ), (p, s, a) -> {
            profile.setVerboseCombat(!verbose);
            open(p);
        });

        MenuIcons.addNavigationRow(gui, 5, false);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }
}
