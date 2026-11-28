package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.EquipmentStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Equipment (Necklace, Cloak, Belt, Gloves) and Wardrobe selector menu.
 */
public final class EquipmentGui {

    private EquipmentGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        EquipmentStorage eq = profile.getEquipmentStorage();
        ServerGui gui = new ServerGui(4, Component.literal("Equipment & Wardrobe"));

        gui.setSlot(1, 1, MenuIcons.button(
                Items.GOLD_NUGGET,
                "Necklace Slot",
                ChatFormatting.GOLD,
                List.of(MenuIcons.plain("Equipped: " + eq.getNecklaceId().orElse("None"), ChatFormatting.GRAY))
        ));
        gui.setSlot(1, 3, MenuIcons.button(
                Items.PHANTOM_MEMBRANE,
                "Cloak Slot",
                ChatFormatting.AQUA,
                List.of(MenuIcons.plain("Equipped: " + eq.getCloakId().orElse("None"), ChatFormatting.GRAY))
        ));
        gui.setSlot(1, 5, MenuIcons.button(
                Items.LEATHER,
                "Belt Slot",
                ChatFormatting.YELLOW,
                List.of(MenuIcons.plain("Equipped: " + eq.getBeltId().orElse("None"), ChatFormatting.GRAY))
        ));
        gui.setSlot(1, 7, MenuIcons.button(
                Items.IRON_INGOT,
                "Gloves Slot",
                ChatFormatting.GREEN,
                List.of(MenuIcons.plain("Equipped: " + eq.getGlovesId().orElse("None"), ChatFormatting.GRAY))
        ));

        int wardrobe = eq.getSelectedWardrobeSlot() + 1;
        gui.setSlot(2, 4, MenuIcons.button(
                Items.ARMOR_STAND,
                "Wardrobe Preset #" + wardrobe,
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain("Click to cycle wardrobe slot (1–4)", ChatFormatting.GRAY)
                )
        ), (p, slot, action) -> {
            eq.setSelectedWardrobeSlot((eq.getSelectedWardrobeSlot() + 1) % 4);
            profile.markDirty();
            open(p);
        });

        MenuIcons.addNavigationRow(gui, 3, true);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }
}
