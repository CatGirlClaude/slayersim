package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;

/**
 * Maddox Slayer menu for selecting Voidgloom Seraph / Inferno Demonlord tiers,
 * adjusting sandbox Slayer levels, and quick-spawning bosses (wired in Phases 6–7).
 */
public final class MaddoxGui {

    private MaddoxGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ServerGui gui = new ServerGui(4, Component.literal("Slayer — Maddox"));

        int endLvl = profile.getSlayerLevel(SlayerType.ENDERMAN);
        long endXp = profile.getSlayerXp(SlayerType.ENDERMAN);
        gui.setSlot(1, 2, MenuIcons.button(
                Items.ENDER_PEARL,
                "Voidgloom Seraph (Enderman Slayer)",
                ChatFormatting.DARK_PURPLE,
                List.of(
                        MenuIcons.plain("Slayer Level: " + endLvl + "/9", ChatFormatting.GRAY),
                        MenuIcons.plain(String.format(Locale.ROOT, "Slayer XP: %,d", endXp), ChatFormatting.DARK_PURPLE),
                        Component.empty(),
                        MenuIcons.plain("Left-click: +1,000 Slayer XP (Sandbox)", ChatFormatting.YELLOW),
                        MenuIcons.plain("Right-click: Set Level 9 (1,000,000 XP)", ChatFormatting.GOLD)
                )
        ), (p, slot, action) -> {
            if (action == ServerGui.ClickAction.RIGHT) {
                profile.setSlayerXp(SlayerType.ENDERMAN, SlayerType.ENDERMAN.getXpForLevel(9));
            } else {
                profile.addSlayerXp(SlayerType.ENDERMAN, 1_000L);
            }
            open(p);
        });

        int blazeLvl = profile.getSlayerLevel(SlayerType.BLAZE);
        long blazeXp = profile.getSlayerXp(SlayerType.BLAZE);
        gui.setSlot(1, 4, MenuIcons.button(
                Items.BLAZE_POWDER,
                "Inferno Demonlord (Blaze Slayer)",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain("Slayer Level: " + blazeLvl + "/9", ChatFormatting.GRAY),
                        MenuIcons.plain(String.format(Locale.ROOT, "Slayer XP: %,d", blazeXp), ChatFormatting.YELLOW),
                        Component.empty(),
                        MenuIcons.plain("Left-click: +1,000 Slayer XP (Sandbox)", ChatFormatting.YELLOW),
                        MenuIcons.plain("Right-click: Set Level 9 (1,000,000 XP)", ChatFormatting.GOLD)
                )
        ), (p, slot, action) -> {
            if (action == ServerGui.ClickAction.RIGHT) {
                profile.setSlayerXp(SlayerType.BLAZE, SlayerType.BLAZE.getXpForLevel(9));
            } else {
                profile.addSlayerXp(SlayerType.BLAZE, 1_000L);
            }
            open(p);
        });

        gui.setSlot(1, 6, MenuIcons.button(
                Items.WITHER_SKELETON_SKULL,
                "Spawn Boss Now (Sandbox)",
                ChatFormatting.RED,
                List.of(
                        MenuIcons.plain("Instantly summons the selected Slayer boss.", ChatFormatting.GRAY),
                        MenuIcons.plain("Boss fight state machines arrive in Phases 6–7.", ChatFormatting.DARK_GRAY)
                )
        ), (p, slot, action) -> {
            p.closeContainer();
            p.sendSystemMessage(MenuIcons.plain(
                    "Slayer boss AI controllers will be wired here in Phases 6 (Voidgloom) and 7 (Inferno).",
                    ChatFormatting.YELLOW
            ));
        });

        MenuIcons.addNavigationRow(gui, 3, true);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }
}
