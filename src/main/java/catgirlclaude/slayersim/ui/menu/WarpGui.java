package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.world.IslandRegistry;
import catgirlclaude.slayersim.world.WarpManager;
import catgirlclaude.slayersim.world.WarpPoint;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Fast Travel menu listing all registered SkyBlock islands and warps.
 */
public final class WarpGui {

    private WarpGui() {
    }

    public static void open(ServerPlayer player) {
        ServerGui gui = new ServerGui(4, Component.literal("Fast Travel"));

        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};
        int idx = 0;
        for (WarpPoint warp : IslandRegistry.getAllWarps()) {
            if (idx >= slots.length) {
                break;
            }
            List<Component> lore = new ArrayList<>();
            lore.add(MenuIcons.plain("Island: " + warp.island().getDisplayName(), ChatFormatting.GRAY));
            lore.add(MenuIcons.plain(String.format(
                    Locale.ROOT,
                    "Coords: %.1f, %.1f, %.1f",
                    warp.x(), warp.y(), warp.z()
            ), ChatFormatting.DARK_GRAY));
            lore.add(MenuIcons.plain("Aliases: /" + String.join(", /", warp.aliases()), ChatFormatting.YELLOW));
            if (warp.placeholder()) {
                lore.add(MenuIcons.plain("[TBD Placeholder Coordinates]", ChatFormatting.GOLD));
            }
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Click to warp!", ChatFormatting.GREEN));

            gui.setSlot(slots[idx++], MenuIcons.button(
                    iconForWarp(warp),
                    warp.displayName(),
                    ChatFormatting.GREEN,
                    lore
            ), (p, slot, action) -> {
                p.closeContainer();
                WarpManager.warp(p, warp.id());
            });
        }

        MenuIcons.addNavigationRow(gui, 3, true);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static Item iconForWarp(WarpPoint warp) {
        return switch (warp.id()) {
            case "hub" -> Items.GRASS_BLOCK;
            case "is" -> Items.OAK_SAPLING;
            case "end" -> Items.END_STONE;
            case "drag" -> Items.DRAGON_EGG;
            case "sepulture" -> Items.CRYING_OBSIDIAN;
            case "crimson" -> Items.NETHERRACK;
            case "smoldering" -> Items.BLAZE_POWDER;
            case "scarleton" -> Items.RED_NETHER_BRICKS;
            default -> Items.COMPASS;
        };
    }
}
