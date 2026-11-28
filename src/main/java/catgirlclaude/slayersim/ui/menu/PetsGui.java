package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Hypixel SkyBlock "Pets" menu (6x9) with authentic NEU-REPO pet skulls, multi-colored
 * pet tooltips, Pet Score, Convert Pet to an Item, Hide Pets, and Sort controls.
 */
public final class PetsGui {

    private record PetPreset(String id, String name, String rarity, int maxLevel, String textureHash) {
    }

    private static final List<PetPreset> PRESETS = List.of(
            new PetPreset("enderman", "Enderman", "MYTHIC", 100, MenuIcons.TEX_PET_ENDERMAN),
            new PetPreset("ender_dragon", "Ender Dragon", "LEGENDARY", 100, MenuIcons.TEX_PET_ENDER_DRAGON),
            new PetPreset("golden_dragon", "Golden Dragon", "LEGENDARY", 200, MenuIcons.TEX_PET_GOLDEN_DRAGON),
            new PetPreset("blaze", "Blaze", "LEGENDARY", 100, MenuIcons.TEX_PET_BLAZE),
            new PetPreset("wisp", "Subzero Wisp", "LEGENDARY", 100, MenuIcons.TEX_PET_SUBZERO_WISP),
            new PetPreset("black_cat", "Black Cat", "MYTHIC", 100, MenuIcons.TEX_PET_BLACK_CAT)
    );

    private PetsGui() {
    }

    public static String displayName(String petId) {
        if (petId == null || petId.isEmpty()) {
            return "None";
        }
        for (PetPreset preset : PRESETS) {
            if (preset.id().equalsIgnoreCase(petId)) {
                return preset.name();
            }
        }
        return petId;
    }

    public static ChatFormatting rarityColor(String rarity) {
        if (rarity == null) {
            return ChatFormatting.WHITE;
        }
        return switch (rarity.toUpperCase(Locale.ROOT)) {
            case "UNCOMMON" -> ChatFormatting.GREEN;
            case "RARE" -> ChatFormatting.BLUE;
            case "EPIC" -> ChatFormatting.DARK_PURPLE;
            case "LEGENDARY" -> ChatFormatting.GOLD;
            case "MYTHIC" -> ChatFormatting.LIGHT_PURPLE;
            default -> ChatFormatting.WHITE;
        };
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();
        String activeId = storage.getActivePetId().orElse("");
        Optional<PetStorage.PetRecord> activePet = storage.getActivePet();

        ServerGui gui = new ServerGui(6, Component.literal("Pets"));

        // Slot 4: Pets Overview
        Component selectedLine = activePet
                .map(pet -> MenuIcons.kv("Selected pet", displayName(pet.petTypeId()), rarityColor(pet.rarity())))
                .orElseGet(() -> MenuIcons.kv("Selected pet", "None", ChatFormatting.RED));
        gui.setSlot(4, MenuIcons.button(
                Items.BONE,
                "Pets",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View and manage all of your", ChatFormatting.GRAY),
                        MenuIcons.plain("Pets.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Level up your pets faster by", ChatFormatting.GRAY),
                        MenuIcons.plain("gaining xp in their favorite", ChatFormatting.GRAY),
                        MenuIcons.plain("skill!", ChatFormatting.GRAY),
                        Component.empty(),
                        selectedLine
                )
        ));

        int[] petSlots = {10, 11, 12, 13, 14, 15};
        for (int i = 0; i < PRESETS.size() && i < petSlots.length; i++) {
            PetPreset preset = PRESETS.get(i);
            boolean active = preset.id().equals(activeId);
            ChatFormatting color = rarityColor(preset.rarity());
            Component title = MenuIcons.line(
                    MenuIcons.text("[Lvl " + preset.maxLevel() + "] ", ChatFormatting.GRAY),
                    MenuIcons.text(preset.name(), color)
            );
            gui.setSlot(petSlots[i], MenuIcons.texturedHead(
                    preset.textureHash(),
                    1,
                    title,
                    List.of(
                            MenuIcons.plain("Combat Pet", ChatFormatting.DARK_GRAY),
                            Component.empty(),
                            MenuIcons.plain("Pet perks, stats & leveling activate", ChatFormatting.GRAY),
                            MenuIcons.plain("in Phase 5 (Sandbox Preset).", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.bold("MAX LEVEL", ChatFormatting.AQUA),
                            Component.empty(),
                            MenuIcons.kv("Rarity", preset.rarity(), color),
                            Component.empty(),
                            active
                                    ? MenuIcons.plain("Click to despawn!", ChatFormatting.RED)
                                    : MenuIcons.plain("Click to summon!", ChatFormatting.YELLOW)
                    ),
                    active
            ), (p, slot, action) -> {
                if (active) {
                    storage.setActivePetId(null);
                } else {
                    storage.addOrReplacePet(new PetStorage.PetRecord(
                            preset.id(),
                            preset.id(),
                            preset.rarity(),
                            0.0,
                            Optional.empty()
                    ));
                    storage.setActivePetId(preset.id());
                }
                profile.markDirty();
                StatPipeline.invalidate(p.getUUID());
                open(p);
            });
        }

        // Row 5: Authentic Hypixel Pets bottom controls
        int petScore = PRESETS.size() * 6;
        gui.setSlot(47, MenuIcons.button(
                Items.DIAMOND,
                "Pet Score",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Each unique Pet you own grants", ChatFormatting.GRAY),
                        MenuIcons.plain("Pet Score based on rarity.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Sandbox Pet Score", Integer.toString(petScore), ChatFormatting.AQUA),
                        Component.empty(),
                        MenuIcons.plain("Full Pet Score bonuses activate", ChatFormatting.DARK_GRAY),
                        MenuIcons.plain("in Phase 5.", ChatFormatting.DARK_GRAY)
                )
        ));

        MenuIcons.addNavigationRow(gui, 5, true);

        gui.setSlot(50, MenuIcons.button(
                Items.GRAY_DYE,
                "Convert Pet to an Item",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Turn a pet into an item inside", ChatFormatting.GRAY),
                        MenuIcons.plain("your inventory.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
        ));

        gui.setSlot(51, MenuIcons.button(
                Items.STONE_BUTTON,
                "Hide Pets",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Toggle visibility of summoned", ChatFormatting.GRAY),
                        MenuIcons.plain("pets around you.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
        ));

        gui.setSlot(52, MenuIcons.button(
                Items.HOPPER,
                "Sort",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Change how your pets are", ChatFormatting.GRAY),
                        MenuIcons.plain("sorted in this menu.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("▶ Default", ChatFormatting.AQUA),
                        MenuIcons.plain("  Highest Level", ChatFormatting.GRAY),
                        MenuIcons.plain("  Alphabetical", ChatFormatting.GRAY)
                )
        ));

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }
}
