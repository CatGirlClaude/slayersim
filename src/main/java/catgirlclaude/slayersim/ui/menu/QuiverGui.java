package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.QuiverStorage;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ArrowType;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Hypixel SkyBlock Quiver GUI (6x9) showing stored arrows with authentic NEU-REPO tooltips,
 * active arrow selection, and an interactive Arrow Swapper button.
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

        ServerGui gui = new ServerGui(6, Component.literal("Quiver"));

        gui.setSlot(4, MenuIcons.texturedHead(
                MenuIcons.TEX_QUIVER,
                "Quiver",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("A masterfully crafted quiver", ChatFormatting.GRAY),
                        MenuIcons.plain("which holds any kind of arrow.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Capacity: ", ChatFormatting.GRAY),
                                MenuIcons.text(String.format(Locale.ROOT, "%,d", quiver.getTotalArrows()), ChatFormatting.YELLOW),
                                MenuIcons.text("/", ChatFormatting.GOLD),
                                MenuIcons.text(String.format(Locale.ROOT, "%,d", QuiverStorage.MAX_CAPACITY), ChatFormatting.YELLOW)
                        ),
                        MenuIcons.kv("Selected Arrow", active == null ? "Empty" : active.getDisplayName(),
                                active == null ? ChatFormatting.RED : active.getRarity().getColor()),
                        Component.empty(),
                        MenuIcons.plain("Buy special arrows from Jax (/jax).", ChatFormatting.DARK_GRAY)
                )
        ));

        ArrowType[] types = ArrowType.values();
        for (int i = 0; i < types.length && i < ARROW_SLOTS.length; i++) {
            ArrowType type = types[i];
            int count = quiver.getCount(type);
            boolean isSelected = type == quiver.getSelectedArrow();

            List<Component> lore = new ArrayList<>();
            appendArrowStatAndPassiveLore(lore, type);
            lore.add(Component.empty());
            lore.add(MenuIcons.kv("In Quiver", String.format(Locale.ROOT, "%,d", count),
                    count > 0 ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY));
            if (isSelected) {
                lore.add(MenuIcons.plain(SkyblockIcons.CHECK + " Selected Arrow", ChatFormatting.GREEN));
            } else {
                lore.add(MenuIcons.plain("Left-Click to select!", ChatFormatting.YELLOW));
            }
            if (count > 0) {
                lore.add(MenuIcons.plain("Shift-Right-Click to empty stack", ChatFormatting.RED));
            }

            gui.setSlot(ARROW_SLOTS[i], MenuIcons.button(
                    type == ArrowType.MAGMA ? Items.SPECTRAL_ARROW : (count > 0 ? Items.ARROW : Items.GRAY_STAINED_GLASS_PANE),
                    MenuIcons.text(type.getDisplayName(), type.getRarity().getColor()),
                    lore,
                    isSelected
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

        // Slot 40: Arrow Swapper
        gui.setSlot(40, MenuIcons.button(
                Items.PAPER,
                "Arrow Swapper",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Cycles your active Quiver arrow", ChatFormatting.GRAY),
                        MenuIcons.plain("through owned arrow types.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Current", active == null ? "None" : active.getDisplayName(),
                                active == null ? ChatFormatting.RED : active.getRarity().getColor()),
                        Component.empty(),
                        MenuIcons.plain("Click to cycle arrow!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            cycleNextOwnedArrow(quiver);
            profile.markDirty();
            open(p);
        });

        MenuIcons.addNavigationRow(gui, 5, "Your Bags", BagsGui::open);
        gui.setSlot(50, MenuIcons.button(
                Items.BOW,
                "Jax's Arrow Shop",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Purchase specialty arrows from Jax.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> JaxShopGui.open(p));

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void appendArrowStatAndPassiveLore(List<Component> lore, ArrowType type) {
        lore.add(MenuIcons.line(
                MenuIcons.text("Damage: ", ChatFormatting.GRAY),
                MenuIcons.text(String.format(Locale.ROOT, "+%.0f", type.getBonusDamage()), ChatFormatting.RED)
        ));
        if (type.getBonusCritChance() > 0.0) {
            lore.add(MenuIcons.line(
                    MenuIcons.text("Crit Chance: ", ChatFormatting.GRAY),
                    MenuIcons.text(String.format(Locale.ROOT, "+%.0f%%", type.getBonusCritChance()), ChatFormatting.BLUE)
            ));
        }
        if (type.getPassiveName() != null && !type.getPassiveLoreLines().isEmpty()) {
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Passive: " + type.getPassiveName(), ChatFormatting.GOLD));
            lore.addAll(type.getPassiveLoreLines());
        }
        lore.add(Component.empty());
        lore.add(MenuIcons.plain("Stats added when shot!", ChatFormatting.DARK_GRAY));
        lore.add(MenuIcons.bold(type.getRarity().getDisplayName() + " ARROW", type.getRarity().getColor()));
    }

    public static ArrowType cycleNextOwnedArrow(QuiverStorage quiver) {
        ArrowType[] types = ArrowType.values();
        ArrowType current = quiver.getSelectedArrow();
        int startIdx = current == null ? 0 : (current.ordinal() + 1) % types.length;
        for (int offset = 0; offset < types.length; offset++) {
            ArrowType candidate = types[(startIdx + offset) % types.length];
            if (quiver.getCount(candidate) > 0) {
                quiver.setSelectedArrow(candidate);
                return candidate;
            }
        }
        ArrowType fallback = types[startIdx];
        quiver.setSelectedArrow(fallback);
        return fallback;
    }
}
