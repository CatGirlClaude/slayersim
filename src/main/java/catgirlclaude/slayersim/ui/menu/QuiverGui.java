package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.QuiverStorage;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ArrowType;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * SkyBlock Quiver GUI (5x9) showing stored arrows by {@link ArrowType} and allowing
 * selection of the active arrow fired by Shortbows/Bows.
 */
public final class QuiverGui {

    private static final int[] ARROW_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25
    };

    private QuiverGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        QuiverStorage quiver = profile.getQuiverStorage();
        ArrowType active = quiver.resolveActiveArrow();

        ServerGui gui = new ServerGui(5, Component.literal("Quiver"));

        gui.setSlot(4, MenuIcons.texturedHead(
                MenuIcons.TEX_QUIVER,
                "Quiver Overview",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain(String.format(Locale.ROOT, "Stored Arrows: %,d / %,d",
                                quiver.getTotalArrows(), QuiverStorage.MAX_CAPACITY), ChatFormatting.AQUA),
                        MenuIcons.plain("Active Arrow: " + (active == null ? "None (Empty!)" : active.getDisplayName()),
                                active == null ? ChatFormatting.RED : active.getRarity().getColor()),
                        Component.empty(),
                        MenuIcons.plain("Buy arrows from Jax in the Hub (/jax).", ChatFormatting.GRAY)
                )
        ));

        ArrowType[] types = ArrowType.values();
        for (int i = 0; i < types.length && i < ARROW_SLOTS.length; i++) {
            ArrowType type = types[i];
            int count = quiver.getCount(type);
            boolean isSelected = type == quiver.getSelectedArrow();

            List<Component> lore = new ArrayList<>();
            lore.add(MenuIcons.plain(String.format(Locale.ROOT, "Damage: +%.0f", type.getBonusDamage()), ChatFormatting.RED));
            if (type.getBonusCritChance() > 0.0) {
                lore.add(MenuIcons.plain(String.format(Locale.ROOT, "Crit Chance: +%.0f%%", type.getBonusCritChance()), ChatFormatting.BLUE));
            }
            lore.add(MenuIcons.plain(type.getPassiveDescription(), ChatFormatting.GRAY));
            lore.add(Component.empty());
            lore.add(MenuIcons.plain(String.format(Locale.ROOT, "Stored: %,d", count), count > 0 ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY));
            lore.add(MenuIcons.plain(isSelected ? "[ACTIVE ARROW]" : "Left-Click: Set as Active Arrow",
                    isSelected ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
            if (count > 0) {
                lore.add(MenuIcons.plain("Shift-Right-Click: Discard all", ChatFormatting.RED));
            }

            gui.setSlot(ARROW_SLOTS[i], MenuIcons.button(
                    isSelected ? Items.SPECTRAL_ARROW : (count > 0 ? Items.ARROW : Items.GRAY_STAINED_GLASS_PANE),
                    (isSelected ? "[ACTIVE] " : "") + type.getDisplayName(),
                    type.getRarity().getColor(),
                    lore
            ), (p, s, action) -> {
                if (action == ServerGui.ClickAction.SHIFT_RIGHT) {
                    quiver.clearArrow(type);
                    profile.markDirty();
                } else {
                    quiver.setSelectedArrow(type);
                    profile.markDirty();
                }
                open(p);
            });
        }

        gui.setSlot(4, 3, MenuIcons.button(
                Items.ARROW,
                "Go Back",
                ChatFormatting.GREEN,
                List.of(MenuIcons.plain("To Your Bags", ChatFormatting.GRAY))
        ), (p, s, a) -> BagsGui.open(p));
        gui.setSlot(4, 4, MenuIcons.button(
                Items.BARRIER,
                "Close",
                ChatFormatting.RED,
                List.of(MenuIcons.plain("Close this menu", ChatFormatting.GRAY))
        ), (p, s, a) -> p.closeContainer());

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }
}
