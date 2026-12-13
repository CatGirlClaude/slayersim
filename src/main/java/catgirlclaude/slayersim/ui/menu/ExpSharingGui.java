package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.pets.PetItemRegistry;
import catgirlclaude.slayersim.pets.PetItemType;
import catgirlclaude.slayersim.pets.PetLeveling;
import catgirlclaude.slayersim.pets.PetLoreBuilder;
import catgirlclaude.slayersim.pets.PetRegistry;
import catgirlclaude.slayersim.pets.PetType;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Hypixel SkyBlock "Exp Sharing" menu (6x9) with 3 Exp Share slots and clickable pet assignment.
 */
public final class ExpSharingGui {

    private static final int[] SHARE_SLOTS = {11, 13, 15};
    private static final int[] GRID_SLOTS = {
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private ExpSharingGui() {
    }

    public static void open(ServerPlayer player) {
        open(player, 0);
    }

    public static void open(ServerPlayer player, int pageIndex) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();
        int tamingLevel = profile.getSkillLevel(SkillType.TAMING);
        double baseRatePct = PetLeveling.computeExpShareRate(tamingLevel, false) * 100.0;

        List<String> sharedIds = storage.getExpSharePetIds();
        List<PetStorage.PetRecord> available = storage.getOwnedPets().stream()
                .filter(p -> !storage.isInExpShare(p.id()))
                .toList();

        int totalPages = Math.max(1, (int) Math.ceil(available.size() / (double) GRID_SLOTS.length));
        int page = Math.clamp(pageIndex, 0, totalPages - 1);

        ServerGui gui = new ServerGui(6, Component.literal("Exp Sharing"));
        gui.fillBorder(ServerGui.glassPaneFiller());
        for (int s = 18; s <= 26; s++) {
            gui.setSlot(s, ServerGui.glassPaneFiller());
        }

        gui.setSlot(4, MenuIcons.button(
                Items.DYE.yellow(),
                "Exp Sharing",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.line(MenuIcons.text("Share ", ChatFormatting.GRAY), MenuIcons.text("Pet Exp", ChatFormatting.GREEN), MenuIcons.text(" with up to 3 pets!", ChatFormatting.GRAY)),
                        Component.empty(),
                        MenuIcons.kv("Base Share Rate", String.format(Locale.ROOT, "%.1f%%", baseRatePct), ChatFormatting.GREEN),
                        MenuIcons.line(MenuIcons.text("Exp Share Pet Item: ", ChatFormatting.GRAY), MenuIcons.text("+15%", ChatFormatting.LIGHT_PURPLE)),
                        Component.empty(),
                        MenuIcons.plain("Click a pet below to add it!", ChatFormatting.YELLOW)
                )
        ));

        for (int i = 0; i < SHARE_SLOTS.length; i++) {
            int slot = SHARE_SLOTS[i];
            if (i < sharedIds.size()) {
                String petId = sharedIds.get(i);
                Optional<PetStorage.PetRecord> recOpt = storage.findPet(petId);
                if (recOpt.isPresent()) {
                    PetStorage.PetRecord pet = recOpt.get();
                    PetType type = PetRegistry.getOrDefault(pet.petTypeId());
                    boolean hasExpShareItem = pet.heldItemId()
                            .map(PetItemRegistry::get)
                            .map(PetItemType::isExpShareBonus)
                            .orElse(false);
                    double effectiveRate = PetLeveling.computeExpShareRate(tamingLevel, hasExpShareItem) * 100.0;
                    List<Component> lore = new ArrayList<>(PetLoreBuilder.buildMenuLore(pet, profile, false, true, false));
                    lore.add(Component.empty());
                    lore.add(MenuIcons.kv("Effective Rate", String.format(Locale.ROOT, "%.1f%%", effectiveRate), ChatFormatting.GREEN));
                    lore.add(MenuIcons.plain("Click to remove from Exp Share!", ChatFormatting.RED));
                    gui.setSlot(slot, MenuIcons.texturedHead(
                            type.textureHashFor(pet),
                            1,
                            PetLoreBuilder.buildDisplayName(pet, true),
                            lore,
                            true
                    ), (p, s, a) -> {
                        storage.removeFromExpShare(pet.id());
                        profile.markDirty();
                        MenuIcons.playClickSound(p);
                        open(p, page);
                    });
                    continue;
                }
            }
            gui.setSlot(slot, MenuIcons.button(
                    Items.STAINED_GLASS_PANE.lightGray(),
                    "Empty Exp Share Slot #" + (i + 1),
                    ChatFormatting.GRAY,
                    List.of(
                            MenuIcons.plain("Click a pet below to assign it", ChatFormatting.GRAY),
                            MenuIcons.plain("to this Exp Share slot!", ChatFormatting.GRAY)
                    )
            ));
        }

        int start = page * GRID_SLOTS.length;
        for (int i = 0; i < GRID_SLOTS.length; i++) {
            int idx = start + i;
            if (idx >= available.size()) {
                break;
            }
            PetStorage.PetRecord pet = available.get(idx);
            PetType type = PetRegistry.getOrDefault(pet.petTypeId());
            List<Component> lore = new ArrayList<>(PetLoreBuilder.buildMenuLore(pet, profile, false, false, false));
            lore.add(Component.empty());
            lore.add(sharedIds.size() < PetStorage.MAX_EXP_SHARE_SLOTS
                    ? MenuIcons.plain("Click to assign to Exp Share!", ChatFormatting.YELLOW)
                    : MenuIcons.plain("All 3 Exp Share slots are full!", ChatFormatting.RED));

            gui.setSlot(GRID_SLOTS[i], MenuIcons.texturedHead(
                    type.textureHashFor(pet),
                    1,
                    PetLoreBuilder.buildDisplayName(pet, true),
                    lore,
                    false
            ), (p, s, a) -> {
                if (storage.toggleExpShare(pet.id())) {
                    profile.markDirty();
                    MenuIcons.playClickSound(p);
                    open(p, page);
                } else {
                    MenuIcons.playErrorSound(p);
                    p.sendSystemMessage(Component.literal("All 3 Exp Share slots are already full!")
                            .withStyle(ChatFormatting.RED));
                }
            });
        }

        MenuIcons.addNavigationRow(gui, 5, "Pets", PetsGui::open);
        if (page > 0) {
            gui.setSlot(45, MenuIcons.button(Items.ARROW, "Previous Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + page, ChatFormatting.YELLOW))), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                open(p, page - 1);
            });
        }
        if (page + 1 < totalPages) {
            gui.setSlot(53, MenuIcons.button(Items.ARROW, "Next Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (page + 2), ChatFormatting.YELLOW))), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                open(p, page + 1);
            });
        }

        gui.open(player);
    }
}
