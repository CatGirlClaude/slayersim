package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * 1:1 Hypixel SkyBlock "Settings" menu (6x9, {@code reference/guis/297_settings.md})
 * plus a "Personal Settings" sub-menu hosting SlayerSim's Verbose Combat & Free-Hex toggles.
 */
public final class SettingsGui {

    private SettingsGui() {
    }

    public static void open(ServerPlayer player) {
        ServerGui gui = new ServerGui(6, Component.literal("Settings"));

        // Row 1 (slots 10, 12, 14, 16)
        gui.setSlot(10, MenuIcons.playerHead(
                player,
                "Personal Settings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("General settings related to your", ChatFormatting.GRAY),
                        MenuIcons.plain("gameplay experience.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> openPersonalSettings(p));

        gui.setSlot(12, MenuIcons.button(
                Items.OAK_SIGN,
                "Comms Settings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Settings related to player", ChatFormatting.GRAY),
                        MenuIcons.plain("communication and invites.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

        gui.setSlot(14, MenuIcons.button(
                Items.GLASS,
                "User Interface Settings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Customize menus and overlays", ChatFormatting.GRAY),
                        MenuIcons.plain("across SkyBlock.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

        gui.setSlot(16, MenuIcons.button(
                Items.FISHING_ROD,
                "Fishing Settings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Configure fishing notifications", ChatFormatting.GRAY),
                        MenuIcons.plain("and Sea Creature settings.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

        // Row 3 (slots 28, 30, 32, 34)
        gui.setSlot(28, MenuIcons.button(
                Items.JUKEBOX,
                "Sounds Settings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Adjust SkyBlock sound effects", ChatFormatting.GRAY),
                        MenuIcons.plain("and chimes.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

        gui.setSlot(30, MenuIcons.button(
                Items.BOOK,
                "Chat Settings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Configure chat messages and", ChatFormatting.GRAY),
                        MenuIcons.plain("ability alerts.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

        gui.setSlot(32, MenuIcons.button(
                Items.COMPARATOR,
                "API Settings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Configure external API access", ChatFormatting.GRAY),
                        MenuIcons.plain("for your SkyBlock profile.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

        gui.setSlot(34, MenuIcons.button(
                Items.REPEATER,
                "Island Settings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Edit SkyBlock settings regarding", ChatFormatting.GRAY),
                        MenuIcons.plain("your island.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

        // Row 4 (slot 43)
        gui.setSlot(43, MenuIcons.button(
                Items.GRASS_BLOCK,
                "Island Management",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Manage visitors, co-op members,", ChatFormatting.GRAY),
                        MenuIcons.plain("and Private Island rules.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

        // Row 5 (slots 48, 49, 50)
        MenuIcons.addNavigationRow(gui, 5, "SkyBlock Menu", SkyblockMenuGui::open);
        gui.setSlot(50, MenuIcons.button(
                Items.BOOKSHELF,
                "Tablist Widgets",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Customize widgets displayed on", ChatFormatting.GRAY),
                        MenuIcons.plain("the 4x20 SkyBlock Tab List.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openPersonalSettings(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        boolean verbose = profile.isVerboseCombat();
        boolean freeHex = profile.isFreeHexMode();

        ServerGui gui = new ServerGui(4, Component.literal("Personal Settings"));

        gui.setSlot(12, MenuIcons.button(
                verbose ? Items.LIME_DYE : Items.GRAY_DYE,
                MenuIcons.text("Verbose Combat", verbose ? ChatFormatting.GREEN : ChatFormatting.RED),
                List.of(
                        MenuIcons.plain("Prints detailed damage formula", ChatFormatting.GRAY),
                        MenuIcons.plain("breakdowns in chat on hit.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Status",
                                verbose ? SkyblockIcons.CHECK + " Enabled" : SkyblockIcons.CROSS + " Disabled",
                                verbose ? ChatFormatting.GREEN : ChatFormatting.RED),
                        Component.empty(),
                        MenuIcons.plain("Click to toggle!", ChatFormatting.YELLOW)
                ),
                verbose
        ), (p, slot, action) -> {
            profile.setVerboseCombat(!verbose);
            openPersonalSettings(p);
        });

        gui.setSlot(14, MenuIcons.button(
                freeHex ? Items.NETHER_STAR : Items.COAL,
                MenuIcons.text("Free-Hex Mode", ChatFormatting.LIGHT_PURPLE),
                List.of(
                        MenuIcons.plain("Bypass coin & material costs in", ChatFormatting.GRAY),
                        MenuIcons.plain("The Hex (/hex).", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Status",
                                freeHex ? SkyblockIcons.CHECK + " Enabled" : SkyblockIcons.CROSS + " Disabled",
                                freeHex ? ChatFormatting.GREEN : ChatFormatting.RED),
                        Component.empty(),
                        MenuIcons.plain("Click to toggle!", ChatFormatting.YELLOW)
                ),
                freeHex
        ), (p, slot, action) -> {
            profile.setFreeHexMode(!freeHex);
            openPersonalSettings(p);
        });

        MenuIcons.addNavigationRow(gui, 3, "Settings", SettingsGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }
}
