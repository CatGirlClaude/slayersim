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
 * Hypixel SkyBlock "Fast Travel" menu (6x9) listing main islands and unlocked combat zones.
 */
public final class WarpGui {

    private static final int[] MAIN_SLOTS = {10, 11, 12, 13, 14, 15, 16};
    private static final int[] SUB_SLOTS = {19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};

    private WarpGui() {
    }

    public static void open(ServerPlayer player) {
        ServerGui gui = new ServerGui(6, Component.literal("Fast Travel"));

        gui.setSlot(4, MenuIcons.texturedHead(
                MenuIcons.TEX_GLOBE,
                "Fast Travel",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.plain("Teleport to islands and zones you", ChatFormatting.GRAY),
                        MenuIcons.plain("have unlocked across SkyBlock.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Or use /warp <name> or /<alias>.", ChatFormatting.DARK_GRAY)
                )
        ));

        int mainIdx = 0;
        int subIdx = 0;
        for (WarpPoint warp : IslandRegistry.getAllWarps()) {
            boolean isMain = isMainIslandWarp(warp.id());
            int targetSlot;
            if (isMain && mainIdx < MAIN_SLOTS.length) {
                targetSlot = MAIN_SLOTS[mainIdx++];
            } else if (subIdx < SUB_SLOTS.length) {
                targetSlot = SUB_SLOTS[subIdx++];
            } else {
                break;
            }

            List<Component> lore = new ArrayList<>();
            lore.add(MenuIcons.plain("/warp " + warp.id(), ChatFormatting.DARK_GRAY));
            lore.add(Component.empty());
            lore.add(MenuIcons.kv("Island", warp.island().getDisplayName(), ChatFormatting.WHITE));
            lore.add(MenuIcons.kv("Coords", String.format(Locale.ROOT, "%.0f, %.0f, %.0f",
                    warp.x(), warp.y(), warp.z()), ChatFormatting.GRAY));
            lore.add(MenuIcons.kv("Aliases", "/" + String.join(", /", warp.aliases()), ChatFormatting.YELLOW));
            if (warp.placeholder()) {
                lore.add(MenuIcons.plain("[Placeholder Coordinates]", ChatFormatting.GOLD));
            }
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Click to warp!", ChatFormatting.YELLOW));

            gui.setSlot(targetSlot, MenuIcons.button(
                    iconForWarp(warp),
                    warp.displayName(),
                    ChatFormatting.AQUA,
                    lore
            ), (p, slot, action) -> {
                p.closeContainer();
                WarpManager.warp(p, warp.id());
            });
        }

        MenuIcons.addNavigationRow(gui, 5, true);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static boolean isMainIslandWarp(String id) {
        return "is".equals(id) || "hub".equals(id) || "end".equals(id) || "crimson".equals(id);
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
