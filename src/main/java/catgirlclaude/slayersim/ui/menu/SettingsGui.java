package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * SkyBlock Settings menu (4x9) hosting combat breakdown and sandbox profile toggles.
 */
public final class SettingsGui {

    private SettingsGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        StatBlock stats = StatPipeline.getStats(player);

        ServerGui gui = new ServerGui(4, Component.literal("Settings"));

        boolean verbose = profile.isVerboseCombat();
        gui.setSlot(1, 2, MenuIcons.button(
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

        boolean sandbox = profile.isSandboxMode();
        gui.setSlot(1, 4, MenuIcons.button(
                sandbox ? Items.NETHER_STAR : Items.REDSTONE_TORCH,
                "Sandbox Mode: " + (sandbox ? "ON" : "OFF"),
                sandbox ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY,
                List.of(
                        MenuIcons.plain("Toggles sandbox simulator shortcuts", ChatFormatting.GRAY),
                        MenuIcons.plain("on your SlayerSim profile.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to toggle!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> {
            profile.setSandboxMode(!sandbox);
            open(p);
        });

        gui.setSlot(1, 6, MenuIcons.button(
                Items.GOLDEN_APPLE,
                "Heal & Refill Vitals",
                ChatFormatting.RED,
                List.of(
                        MenuIcons.plain("Restores Health and Mana to 100%", ChatFormatting.GRAY),
                        MenuIcons.plain("for quick combat testing.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to refill!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> {
            PlayerVitals.getOrCreate(p, stats).resetToFull(stats);
            open(p);
        });

        MenuIcons.addNavigationRow(gui, 3, true);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }
}
