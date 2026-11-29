package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.QuiverStorage;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ArrowType;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 1:1 Hypixel SkyBlock "Quiver" GUI (6x9) matching {@code reference/guis/211_quiver.md}:
 * rows 0–4 hold up to 45 stacks of stored arrows (unused slots remain empty), and row 5
 * contains Go Back (48), Close (49), and Clear Quiver (50).
 */
public final class QuiverGui {

    private static final int STORAGE_SLOTS = 45;

    private QuiverGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        QuiverStorage quiver = profile.getQuiverStorage();

        ServerGui gui = new ServerGui(6, Component.literal("Quiver"));

        int slotIdx = 0;
        for (ArrowType type : ArrowType.values()) {
            int remaining = quiver.getCount(type);
            if (remaining <= 0) {
                continue;
            }
            boolean isSelected = type == quiver.resolveActiveArrow();
            while (remaining > 0 && slotIdx < STORAGE_SLOTS) {
                int stackSize = Math.min(64, remaining);
                remaining -= stackSize;

                List<Component> lore = new ArrayList<>();
                appendArrowStatAndPassiveLore(lore, type);
                lore.add(Component.empty());
                if (isSelected) {
                    lore.add(MenuIcons.plain(SkyblockIcons.CHECK + " Selected Arrow", ChatFormatting.GREEN));
                } else {
                    lore.add(MenuIcons.plain("Click to select arrow!", ChatFormatting.YELLOW));
                }

                Item arrowItem = type == ArrowType.MAGMA ? Items.SPECTRAL_ARROW : Items.ARROW;
                ItemStack arrowButton = MenuIcons.button(
                        arrowItem,
                        stackSize,
                        MenuIcons.text(type.getDisplayName(), type.getRarity().getColor()),
                        lore,
                        isSelected
                );
                arrowButton.set(DataComponents.ITEM_MODEL, type.getItemModelId());
                arrowButton.set(DataComponents.TOOLTIP_STYLE, type.getRarity().getTooltipStyleId());
                gui.setSlot(slotIdx++, arrowButton, (p, s, a) -> {
                    quiver.setSelectedArrow(type);
                    profile.markDirty();
                    open(p);
                });
            }
        }

        // Row 5 (slots 45..53): black panes with Go Back (48), Close (49), Clear Quiver (50)
        for (int col = 0; col < 9; col++) {
            gui.setSlot(5, col, ServerGui.glassPaneFiller());
        }
        MenuIcons.addNavigationRow(gui, 5, "Your Bags", BagsGui::open);
        gui.setSlot(50, MenuIcons.button(
                Items.LAVA_BUCKET,
                "Clear Quiver",
                ChatFormatting.RED,
                List.of(MenuIcons.plain("Deletes all arrows from your quiver.", ChatFormatting.GRAY))
        ), (p, s, a) -> {
            quiver.clearAll();
            profile.markDirty();
            open(p);
        });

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
        if (!type.getPrePassiveLoreLines().isEmpty()) {
            lore.add(Component.empty());
            lore.addAll(type.getPrePassiveLoreLines());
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
        return cycleOwnedArrow(quiver, 1);
    }

    public static ArrowType cyclePreviousOwnedArrow(QuiverStorage quiver) {
        return cycleOwnedArrow(quiver, -1);
    }

    private static ArrowType cycleOwnedArrow(QuiverStorage quiver, int step) {
        ArrowType[] types = ArrowType.values();
        ArrowType current = quiver.getSelectedArrow();
        int baseIdx = current == null ? (step >= 0 ? 0 : types.length - 1) : Math.floorMod(current.ordinal() + step, types.length);
        for (int offset = 0; offset < types.length; offset++) {
            int idx = Math.floorMod(baseIdx + offset * step, types.length);
            ArrowType candidate = types[idx];
            if (quiver.getCount(candidate) > 0) {
                quiver.setSelectedArrow(candidate);
                return candidate;
            }
        }
        ArrowType fallback = types[baseIdx];
        quiver.setSelectedArrow(fallback);
        return fallback;
    }
}
