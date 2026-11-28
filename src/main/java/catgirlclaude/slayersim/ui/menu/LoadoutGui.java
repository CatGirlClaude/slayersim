package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.combat.CombatXpManager;
import catgirlclaude.slayersim.data.LoadoutPreset;
import catgirlclaude.slayersim.data.LoadoutStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.PowerStone;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;

/**
 * Sandbox Loadout Preset manager GUI: saves and restores complete setups
 * (armor, equipment, hotbar, Magical Power, Power Stone, Tunings, Combat Level, active Pet).
 */
public final class LoadoutGui {

    private static final int[] PRESET_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31
    };

    private LoadoutGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        LoadoutStorage storage = profile.getLoadoutStorage();
        ServerGui gui = new ServerGui(5, Component.literal("Sandbox Loadouts"));

        int idx = 0;
        for (LoadoutPreset preset : storage.all()) {
            if (idx >= PRESET_SLOTS.length) {
                break;
            }
            int combatLvl = CombatXpManager.getLevelForXp(preset.combatXp());
            String stoneName = PowerStone.fromId(preset.powerStone()).getDisplayName();
            String petName = preset.activePetId().orElse("None");

            gui.setSlot(PRESET_SLOTS[idx++], MenuIcons.button(
                    Items.CHEST,
                    preset.name(),
                    ChatFormatting.GOLD,
                    List.of(
                            MenuIcons.plain(String.format(Locale.ROOT, "MP: %,d (%s)", preset.magicalPower(), stoneName), ChatFormatting.YELLOW),
                            MenuIcons.plain("Combat Level: " + combatLvl + "  |  Pet: " + petName, ChatFormatting.AQUA),
                            MenuIcons.plain(String.format(
                                    Locale.ROOT,
                                    "Gear: %d Armor, %d Equipment, %d Hotbar",
                                    preset.countNonEmptyArmor(),
                                    preset.countNonEmptyEquipment(),
                                    preset.countNonEmptyHotbar()
                            ), ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.plain("Left-Click: Apply Loadout", ChatFormatting.GREEN),
                            MenuIcons.plain("Shift-Right-Click: Delete", ChatFormatting.RED)
                    )
            ), (p, slot, action) -> {
                if (action == ServerGui.ClickAction.SHIFT_RIGHT) {
                    storage.delete(preset.name());
                    profile.markDirty();
                    open(p);
                    return;
                }
                preset.apply(p, profile);
                p.closeContainer();
                p.sendSystemMessage(MenuIcons.plain("Applied loadout '" + preset.name() + "'!", ChatFormatting.GREEN));
            });
        }

        gui.setSlot(3, 4, MenuIcons.button(
                Items.EMERALD,
                "Save Current Loadout",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Snapshots armor, equipment, hotbar (0–7),", ChatFormatting.GRAY),
                        MenuIcons.plain("MP, Power Stone, Tunings, Combat XP & Pet.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Saved Loadouts: " + storage.size() + "/" + LoadoutStorage.MAX_LOADOUTS, ChatFormatting.AQUA),
                        MenuIcons.plain("Tip: Use /loadout save <name> for custom names!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> {
            String nextName = findNextAvailableName(storage);
            LoadoutPreset captured = LoadoutPreset.capture(nextName, p, profile);
            if (!storage.save(captured)) {
                p.sendSystemMessage(MenuIcons.plain("Loadout storage is full (" + LoadoutStorage.MAX_LOADOUTS + " max).", ChatFormatting.RED));
                return;
            }
            profile.markDirty();
            p.sendSystemMessage(MenuIcons.plain("Saved loadout '" + nextName + "'!", ChatFormatting.GREEN));
            open(p);
        });

        MenuIcons.addNavigationRow(gui, 4, true);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static String findNextAvailableName(LoadoutStorage storage) {
        for (int i = 1; i <= LoadoutStorage.MAX_LOADOUTS; i++) {
            String candidate = "Loadout_" + i;
            if (storage.get(candidate) == null) {
                return candidate;
            }
        }
        return "Loadout_1";
    }
}
