package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Pets menu for selecting and equipping sandbox pets (full perk scaling in Phase 5).
 */
public final class PetsGui {

    private record PetPreset(String id, String name, String rarity, Item icon) {
    }

    private static final List<PetPreset> PRESETS = List.of(
            new PetPreset("enderman", "Enderman", "MYTHIC", Items.ENDER_PEARL),
            new PetPreset("ender_dragon", "Ender Dragon", "LEGENDARY", Items.DRAGON_EGG),
            new PetPreset("golden_dragon", "Golden Dragon", "LEGENDARY", Items.GOLD_BLOCK),
            new PetPreset("blaze", "Blaze", "LEGENDARY", Items.BLAZE_ROD),
            new PetPreset("wisp", "Wisp", "LEGENDARY", Items.SOUL_LANTERN),
            new PetPreset("black_cat", "Black Cat", "MYTHIC", Items.COAL)
    );

    private PetsGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();
        String activeId = storage.getActivePetId().orElse("");

        ServerGui gui = new ServerGui(4, Component.literal("Pets"));

        int col = 1;
        for (PetPreset preset : PRESETS) {
            boolean active = preset.id().equals(activeId);
            gui.setSlot(1, col++, MenuIcons.button(
                    preset.icon(),
                    (active ? "[ACTIVE] " : "") + preset.name() + " Pet",
                    active ? ChatFormatting.GREEN : ChatFormatting.GOLD,
                    List.of(
                            MenuIcons.plain("Rarity: " + preset.rarity(), ChatFormatting.LIGHT_PURPLE),
                            MenuIcons.plain("Pet perks & leveling activate in Phase 5.", ChatFormatting.DARK_GRAY),
                            Component.empty(),
                            MenuIcons.plain(active ? "Click to despawn" : "Click to summon", ChatFormatting.YELLOW)
                    )
            ), (p, slot, action) -> {
                if (active) {
                    storage.setActivePetId(null);
                } else {
                    storage.addOrReplacePet(new PetStorage.PetRecord(
                            preset.id(),
                            preset.id(),
                            preset.rarity(),
                            0.0,
                            java.util.Optional.empty()
                    ));
                    storage.setActivePetId(preset.id());
                }
                profile.markDirty();
                StatPipeline.invalidate(p.getUUID());
                open(p);
            });
        }

        MenuIcons.addNavigationRow(gui, 3, true);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }
}
