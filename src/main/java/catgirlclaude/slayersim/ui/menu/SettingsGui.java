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
                        MenuIcons.plain("experience.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Includes:", ChatFormatting.GRAY),
                        includeItem(false, "Double Tap to Drop"),
                        includeItem(true, "Profile Viewer"),
                        includeItem(true, "Player Trading"),
                        includeItem(true, "Weather Visuals & Audio"),
                        includeItem(false, "Inventory Full Notifications"),
                        includeItem(false, "Pickup Arrows with Full Quiver"),
                        includeItem(false, "Confirm breaking ungrown Mutations"),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> openPersonalSettings(p));

        gui.setSlot(12, MenuIcons.button(
                Items.OAK_SIGN,
                "Comms Settings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Tweak notifications and invites you", ChatFormatting.GRAY),
                        MenuIcons.plain("get from other players.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Includes:", ChatFormatting.GRAY),
                        includeItem(true, "Death Messages"),
                        includeItem(true, "Guesting Invites"),
                        includeItem(true, "Guesting Notifications"),
                        includeItem(true, "Co-op Invites"),
                        includeItem(true, "Co-op Travel Notifications"),
                        includeItem(true, "Bid Notifications"),
                        includeItem(true, "Outbid Notifications"),
                        includeItem(true, "Fill Notifications"),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

        SkyblockProfile profile = ProfileManager.getProfile(player);
        boolean advancedSupercraft = profile.isAdvancedSupercraft();
        boolean showLevelsInChat = profile.isShowSkyblockLevelsInChat();
        gui.setSlot(14, MenuIcons.button(
                Items.GLASS,
                "User Interface Settings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Tweak how information is displayed to", ChatFormatting.GRAY),
                        MenuIcons.plain("you.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Includes:", ChatFormatting.GRAY),
                        includeItem(true, "Player List Info"),
                        includeItem(true, "Skill Numerals"),
                        includeItem(true, "Dynamic Slayer Sidebar"),
                        includeItem(showLevelsInChat, "SkyBlock Levels in Chat"),
                        includeItem(false, "Zones in Action Bar"),
                        includeItem(advancedSupercraft, "Advanced Supercraft"),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> openUiSettings(p));

        gui.setSlot(16, MenuIcons.button(
                Items.FISHING_ROD,
                "Fishing Settings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Tweak settings related to fishing.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Includes:", ChatFormatting.GRAY),
                        includeItem(false, "Sea Creature Chat"),
                        includeItem(true, "Fishing Status Holograms"),
                        includeItem(true, "Fishing Timer"),
                        includeItem(false, "Fishing Sound"),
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
                        MenuIcons.plain("Edit details about music and sounds", ChatFormatting.GRAY),
                        MenuIcons.plain("that you hear.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Includes:", ChatFormatting.GRAY),
                        includeItem(false, "Play Music"),
                        includeItem(false, "Ability Cooldown Sounds"),
                        includeItem(true, "Rare Drop Sounds"),
                        includeItem(true, "Menu Sounds"),
                        includeItem(true, "Ferocity Sounds"),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

        gui.setSlot(30, MenuIcons.button(
                Items.BOOK,
                "Chat Settings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Tweak chat feedback messages you", ChatFormatting.GRAY),
                        MenuIcons.plain("get from certain items.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Includes:", ChatFormatting.GRAY),
                        includeItem(false, "Ability Chat"),
                        includeItem(false, "Ability Cooldown Chat"),
                        includeItem(true, "Pristine Chat"),
                        includeItem(true, "Compact Chat"),
                        includeItem(true, "Auto-Recombobulator Chat"),
                        includeItem(true, "Sack Notifications"),
                        includeItem(false, "Fire Sale Notifications"),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

        gui.setSlot(32, MenuIcons.button(
                Items.COMPARATOR,
                "API Settings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Edit settings regarding third-party", ChatFormatting.GRAY),
                        MenuIcons.plain("access to your SkyBlock profile.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("The Hypixel API lets apps and", ChatFormatting.GRAY),
                        MenuIcons.plain("websites display your player info", ChatFormatting.GRAY),
                        MenuIcons.plain("and games progress.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("API settings apply to your current profile only!", ChatFormatting.AQUA),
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
                        MenuIcons.plain("Island settings are shared with your", ChatFormatting.AQUA),
                        MenuIcons.plain("co-op partners!", ChatFormatting.AQUA),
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
                        MenuIcons.plain("View and manage island settings!", ChatFormatting.GRAY),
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
                        MenuIcons.plain("View and manage Tablist Widget", ChatFormatting.GRAY),
                        MenuIcons.plain("settings.", ChatFormatting.GRAY),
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
                verbose ? Items.DYE.lime() : Items.DYE.gray(),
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
                        MenuIcons.plain("The Hex.", ChatFormatting.GRAY),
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

    public static void openUiSettings(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        boolean advancedSupercraft = profile.isAdvancedSupercraft();
        boolean showLevelsInChat = profile.isShowSkyblockLevelsInChat();

        ServerGui gui = new ServerGui(4, Component.literal("User Interface Settings"));

        gui.setSlot(11, MenuIcons.button(
                advancedSupercraft ? Items.GOLDEN_PICKAXE : Items.IRON_PICKAXE,
                MenuIcons.text("Advanced Supercraft", advancedSupercraft ? ChatFormatting.GREEN : ChatFormatting.RED),
                List.of(
                        MenuIcons.plain("Displays exact per-source ingredient", ChatFormatting.GRAY),
                        MenuIcons.plain("usage (Inventory vs Ender Chest)", ChatFormatting.GRAY),
                        MenuIcons.plain("and max craftable count in Supercraft.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Status",
                                advancedSupercraft ? SkyblockIcons.CHECK + " Enabled" : SkyblockIcons.CROSS + " Disabled",
                                advancedSupercraft ? ChatFormatting.GREEN : ChatFormatting.RED),
                        Component.empty(),
                        MenuIcons.plain("Click to toggle!", ChatFormatting.YELLOW)
                ),
                advancedSupercraft
        ), (p, slot, action) -> {
            profile.setAdvancedSupercraft(!advancedSupercraft);
            openUiSettings(p);
        });

        gui.setSlot(15, MenuIcons.button(
                showLevelsInChat ? Items.DYE.lime() : Items.DYE.gray(),
                MenuIcons.text("SkyBlock Levels in Chat", showLevelsInChat ? ChatFormatting.GREEN : ChatFormatting.RED),
                List.of(
                        MenuIcons.plain("View other players' SkyBlock Level", ChatFormatting.GRAY),
                        MenuIcons.plain("and their selected emblem in chat.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Status",
                                showLevelsInChat ? SkyblockIcons.CHECK + " Enabled" : SkyblockIcons.CROSS + " Disabled",
                                showLevelsInChat ? ChatFormatting.GREEN : ChatFormatting.RED),
                        Component.empty(),
                        MenuIcons.plain("Click to toggle!", ChatFormatting.YELLOW)
                ),
                showLevelsInChat
        ), (p, slot, action) -> {
            profile.setShowSkyblockLevelsInChat(!showLevelsInChat);
            openUiSettings(p);
        });

        MenuIcons.addNavigationRow(gui, 3, "Settings", SettingsGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static Component includeItem(boolean enabled, String label) {
        return MenuIcons.line(
                MenuIcons.text((enabled ? SkyblockIcons.CHECK : SkyblockIcons.CROSS) + " ",
                        enabled ? ChatFormatting.GREEN : ChatFormatting.RED),
                MenuIcons.text(label, ChatFormatting.GRAY)
        );
    }
}
