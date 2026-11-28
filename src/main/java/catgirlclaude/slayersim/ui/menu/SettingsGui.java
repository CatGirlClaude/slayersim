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
 * Hypixel SkyBlock "Settings" menu (4x9) mirroring authentic categories alongside
 * SlayerSim's interactive Verbose Combat & Free-Hex toggles.
 */
public final class SettingsGui {

    private SettingsGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        boolean verbose = profile.isVerboseCombat();
        boolean freeHex = profile.isFreeHexMode();

        ServerGui gui = new ServerGui(4, Component.literal("Settings"));

        gui.setSlot(10, MenuIcons.playerHead(
                player,
                "Personal",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("General settings related to your", ChatFormatting.GRAY),
                        MenuIcons.plain("gameplay experience.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Verbose Combat", verbose ? "ON" : "OFF",
                                verbose ? ChatFormatting.GREEN : ChatFormatting.RED),
                        MenuIcons.kv("Free-Hex Mode", freeHex ? "ON" : "OFF",
                                freeHex ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY)
                )
        ));

        gui.setSlot(11, MenuIcons.button(
                Items.OAK_SIGN,
                "Comms",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Tweak notifications and invites", ChatFormatting.GRAY),
                        MenuIcons.plain("you get from other players.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
        ));

        gui.setSlot(12, MenuIcons.button(
                Items.REPEATER,
                "Island Settings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Edit SkyBlock settings regarding", ChatFormatting.GRAY),
                        MenuIcons.plain("your island.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
        ));

        gui.setSlot(13, MenuIcons.button(
                Items.COMPARATOR,
                "API Settings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Configure external API access", ChatFormatting.GRAY),
                        MenuIcons.plain("for your SkyBlock profile.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
        ));

        gui.setSlot(15, MenuIcons.button(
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
            open(p);
        });

        gui.setSlot(16, MenuIcons.button(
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
            open(p);
        });

        MenuIcons.addNavigationRow(gui, 3, true);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }
}
