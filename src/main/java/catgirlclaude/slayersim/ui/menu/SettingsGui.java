package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * SkyBlock Settings menu (4x9) hosting authentic per-profile preferences.
 */
public final class SettingsGui {

    private SettingsGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ServerGui gui = new ServerGui(4, Component.literal("Settings"));

        boolean verbose = profile.isVerboseCombat();
        gui.setSlot(1, 3, MenuIcons.button(
                verbose ? Items.LIME_DYE : Items.GRAY_DYE,
                "Verbose Combat: " + (verbose ? "ON" : "OFF"),
                verbose ? ChatFormatting.GREEN : ChatFormatting.RED,
                List.of(
                        MenuIcons.plain("Prints detailed damage formula", ChatFormatting.GRAY),
                        MenuIcons.plain("breakdowns in chat on hit.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to toggle!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> {
            profile.setVerboseCombat(!verbose);
            open(p);
        });

        boolean freeHex = profile.isFreeHexMode();
        gui.setSlot(1, 5, MenuIcons.button(
                freeHex ? Items.NETHER_STAR : Items.COAL,
                "Free-Hex Mode: " + (freeHex ? "ON" : "OFF"),
                freeHex ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY,
                List.of(
                        MenuIcons.plain("Bypass coin & material costs in", ChatFormatting.GRAY),
                        MenuIcons.plain("The Hex (/hex).", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to toggle!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> {
            profile.setFreeHexMode(!freeHex);
            open(p);
        });

        MenuIcons.addNavigationRow(gui, 3, true);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }
}
