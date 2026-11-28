package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;

/**
 * Hypixel SkyBlock Maddox "Slayer" menu (4x9) listing all 6 Slayer bosses,
 * with Voidgloom Seraph &amp; Inferno Demonlord live progression and Phase 6–7 boss placeholders.
 */
public final class MaddoxGui {

    private MaddoxGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ServerGui gui = new ServerGui(4, Component.literal("Slayer"));

        // Row 1: All 6 Slayer bosses in authentic wiki order (slots 10..15)
        setDisabledSlayer(gui, 10, Items.ROTTEN_FLESH, "Revenant Horror", "Abhorrent Zombie stuck between", "life and death by an ancient spell.");
        setDisabledSlayer(gui, 11, Items.COBWEB, "Tarantula Broodfather", "Monstrous Spider who poisons and", "devours its victims.");
        setDisabledSlayer(gui, 12, Items.MUTTON, "Sven Packmaster", "Rabid Wolf summoned by killing", "innocent wolves.");

        setActiveSlayer(
                gui, 13, Items.ENDER_PEARL,
                SlayerType.ENDERMAN, profile,
                "\"If Necron is the right-hand of the",
                "Wither King, this dark demigod is the",
                "left-hand.\" — Maddox the Slayer",
                ChatFormatting.DARK_PURPLE,
                player
        );

        setDisabledSlayer(gui, 14, Items.REDSTONE, "Riftstalker Bloodfiend", "Vampiric nightmare stalking", "the Rift's Chateau.");

        setActiveSlayer(
                gui, 15, Items.BLAZE_POWDER,
                SlayerType.BLAZE, profile,
                "Supreme ruler of the Nether's fiery",
                "abominations inside the Smoldering",
                "Tomb.",
                ChatFormatting.GOLD,
                player
        );

        // Row 3: Authentic Maddox bottom bar (slots 28..33)
        int endLvl = profile.getSlayerLevel(SlayerType.ENDERMAN);
        int blazeLvl = profile.getSlayerLevel(SlayerType.BLAZE);
        gui.setSlot(28, MenuIcons.button(
                Items.PAPER,
                "Slayer Bonus Rewards",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View permanent stats unlocked", ChatFormatting.GRAY),
                        MenuIcons.plain("from leveling each Slayer boss.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Enderman Slayer", "Level " + endLvl + "/9", ChatFormatting.DARK_PURPLE),
                        MenuIcons.kv("Blaze Slayer", "Level " + blazeLvl + "/9", ChatFormatting.GOLD)
                )
        ));

        gui.setSlot(29, MenuIcons.button(
                Items.PAINTING,
                "RNG Meter",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain("Select a rare Slayer drop to build", ChatFormatting.GRAY),
                        MenuIcons.plain("guaranteed drop progress.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Wired in Phases 6–7!", ChatFormatting.DARK_GRAY)
                )
        ));

        MenuIcons.addNavigationRow(gui, 3, true);

        gui.setSlot(32, MenuIcons.button(
                Items.WITHER_SKELETON_SKULL,
                MenuIcons.line(
                        MenuIcons.text("Quick-Spawn Boss ", ChatFormatting.RED),
                        MenuIcons.text("(Sandbox)", ChatFormatting.DARK_GRAY)
                ),
                List.of(
                        MenuIcons.plain("Instantly summons the selected", ChatFormatting.GRAY),
                        MenuIcons.plain("Slayer boss.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Boss fight state machines arrive", ChatFormatting.DARK_GRAY),
                        MenuIcons.plain("in Phases 6–7.", ChatFormatting.DARK_GRAY)
                )
        ), (p, slot, action) -> {
            p.closeContainer();
            p.sendSystemMessage(MenuIcons.plain(
                    "Slayer boss AI controllers will be wired here in Phases 6 (Voidgloom) and 7 (Inferno).",
                    ChatFormatting.YELLOW
            ));
        });

        gui.setSlot(33, MenuIcons.button(
                Items.REDSTONE_TORCH,
                "Auto-Slayer",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Automatically restarts your Slayer", ChatFormatting.GRAY),
                        MenuIcons.plain("quest upon completing the boss.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Wired in Phases 6–7!", ChatFormatting.DARK_GRAY)
                )
        ));

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static void setDisabledSlayer(
            ServerGui gui,
            int slot,
            Item icon,
            String bossName,
            String desc1,
            String desc2
    ) {
        gui.setSlot(slot, MenuIcons.button(
                icon,
                MenuIcons.line(
                        MenuIcons.text(SkyblockIcons.SKULL + " ", ChatFormatting.RED),
                        MenuIcons.text(bossName, ChatFormatting.YELLOW)
                ),
                List.of(
                        MenuIcons.plain(desc1, ChatFormatting.GRAY),
                        MenuIcons.plain(desc2, ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Not enabled in SlayerSim.", ChatFormatting.DARK_GRAY)
                )
        ));
    }

    private static void setActiveSlayer(
            ServerGui gui,
            int slot,
            Item icon,
            SlayerType type,
            SkyblockProfile profile,
            String quote1,
            String quote2,
            String quote3,
            ChatFormatting accent,
            ServerPlayer player
    ) {
        int lvl = profile.getSlayerLevel(type);
        long xp = profile.getSlayerXp(type);

        Component progressLine;
        if (lvl >= 9) {
            progressLine = MenuIcons.progressBar(100.0,
                    MenuIcons.text(String.format(Locale.ROOT, "%,d XP (MAX)", xp), ChatFormatting.LIGHT_PURPLE));
        } else {
            long floor = type.getXpForLevel(lvl);
            long next = type.getXpForLevel(lvl + 1);
            long delta = Math.max(1L, next - floor);
            long into = Math.max(0L, xp - floor);
            double pct = Math.min(100.0, (into / (double) delta) * 100.0);
            progressLine = MenuIcons.progressBar(pct, MenuIcons.line(
                    MenuIcons.text(String.format(Locale.ROOT, "%,d", xp), accent),
                    MenuIcons.text("/", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(String.format(Locale.ROOT, "%,d XP", next), accent)
            ));
        }

        gui.setSlot(slot, MenuIcons.button(
                icon,
                MenuIcons.line(
                        MenuIcons.text(SkyblockIcons.SKULL + " ", ChatFormatting.RED),
                        MenuIcons.text(type.getBossName(), ChatFormatting.YELLOW)
                ),
                List.of(
                        MenuIcons.plain(quote1, ChatFormatting.GRAY),
                        MenuIcons.plain(quote2, ChatFormatting.GRAY),
                        MenuIcons.plain(quote3, ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv(type.getDisplayName() + " LVL", lvl + "/9", accent),
                        progressLine,
                        Component.empty(),
                        MenuIcons.plain("Left-Click: +1,000 Slayer XP (Sandbox)", ChatFormatting.YELLOW),
                        MenuIcons.plain("Right-Click: Set Level 9 (1,000,000 XP)", ChatFormatting.GOLD)
                )
        ), (p, s, action) -> {
            if (action == ServerGui.ClickAction.RIGHT) {
                profile.setSlayerXp(type, type.getXpForLevel(9));
            } else {
                profile.addSlayerXp(type, 1_000L);
            }
            open(p);
        });
    }
}
