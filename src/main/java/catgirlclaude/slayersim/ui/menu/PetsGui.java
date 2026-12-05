package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 1:1 Hypixel SkyBlock "(1/N) Pets" menu (6x9) matching {@code reference/guis/225_1_3_pets.md}.
 */
public final class PetsGui {

    private record PetMetadata(String id, String name, int maxLevel, String textureHash) {
    }

    private static final List<PetMetadata> PET_METADATA = List.of(
            new PetMetadata("enderman", "Enderman", 100, MenuIcons.TEX_PET_ENDERMAN),
            new PetMetadata("ender_dragon", "Ender Dragon", 100, MenuIcons.TEX_PET_ENDER_DRAGON),
            new PetMetadata("golden_dragon", "Golden Dragon", 200, MenuIcons.TEX_PET_GOLDEN_DRAGON),
            new PetMetadata("blaze", "Blaze", 100, MenuIcons.TEX_PET_BLAZE),
            new PetMetadata("wisp", "Subzero Wisp", 100, MenuIcons.TEX_PET_SUBZERO_WISP),
            new PetMetadata("black_cat", "Black Cat", 100, MenuIcons.TEX_PET_BLACK_CAT)
    );

    private static final int[] PET_GRID_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private static final String[] SORT_LABELS = {"Rarity", "A to Z", "Z to A", "Pet Exp", "Skill"};
    private static final Map<UUID, Integer> SORT_MODE = new ConcurrentHashMap<>();

    private static final int[] PET_SCORE_THRESHOLDS = {10, 25, 50, 75, 100, 130, 175, 225, 275, 325, 375, 450, 500};

    private PetsGui() {
    }

    public static String displayName(String petId) {
        if (petId == null || petId.isEmpty()) {
            return "None";
        }
        for (PetMetadata meta : PET_METADATA) {
            if (meta.id().equalsIgnoreCase(petId)) {
                return meta.name();
            }
        }
        return petId;
    }

    public static String textureHash(String petId) {
        if (petId != null) {
            for (PetMetadata meta : PET_METADATA) {
                if (meta.id().equalsIgnoreCase(petId)) {
                    return meta.textureHash();
                }
            }
        }
        return MenuIcons.TEX_PET_ENDERMAN;
    }

    public static int maxLevel(String petId) {
        if (petId != null) {
            for (PetMetadata meta : PET_METADATA) {
                if (meta.id().equalsIgnoreCase(petId)) {
                    return meta.maxLevel();
                }
            }
        }
        return 100;
    }

    private static int rarityRank(String rarity) {
        if (rarity == null) {
            return 0;
        }
        return switch (rarity.toUpperCase(Locale.ROOT)) {
            case "UNCOMMON" -> 1;
            case "RARE" -> 2;
            case "EPIC" -> 3;
            case "LEGENDARY" -> 4;
            case "MYTHIC" -> 5;
            default -> 0;
        };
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
        open(player, 0);
    }

    public static void open(ServerPlayer player, int pageIndex) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();
        String activeId = storage.getActivePetId().orElse("");
        Optional<PetStorage.PetRecord> activePet = storage.getActivePet();

        int sortIdx = SORT_MODE.getOrDefault(player.getUUID(), 0);
        List<PetStorage.PetRecord> sorted = new ArrayList<>(storage.getOwnedPets());
        switch (sortIdx) {
            case 0 -> sorted.sort(Comparator.<PetStorage.PetRecord>comparingInt(p -> rarityRank(p.rarity()))
                    .reversed()
                    .thenComparing(p -> displayName(p.petTypeId())));
            case 1 -> sorted.sort(Comparator.comparing(p -> displayName(p.petTypeId())));
            case 2 -> sorted.sort(Comparator.<PetStorage.PetRecord, String>comparing(p -> displayName(p.petTypeId())).reversed());
            case 3 -> sorted.sort(Comparator.comparingDouble(PetStorage.PetRecord::xp).reversed()
                    .thenComparing(p -> displayName(p.petTypeId())));
            case 4 -> sorted.sort(Comparator.comparing(p -> displayName(p.petTypeId())));
            default -> {
            }
        }

        int totalPages = Math.max(1, (int) Math.ceil(sorted.size() / (double) PET_GRID_SLOTS.length));
        int page = Math.clamp(pageIndex, 0, totalPages - 1);

        ServerGui gui = new ServerGui(6, Component.literal("(" + (page + 1) + "/" + totalPages + ") Pets"));

        // Border frame first, keeping the 28 interior pet slots empty '.' when unoccupied (matching 225_1_3_pets.md)
        gui.fillBorder(ServerGui.glassPaneFiller());

        // Row 0: Slot 4 Pets, Slot 7 Exp Sharing, Slot 8 +28 Pet Slots
        List<Component> headerLore = new ArrayList<>();
        headerLore.add(MenuIcons.plain("View and manage all of your Pets.", ChatFormatting.GRAY));
        headerLore.add(Component.empty());
        headerLore.add(MenuIcons.plain("Level up your pets faster by gaining", ChatFormatting.GRAY));
        headerLore.add(MenuIcons.plain("XP in their favorite skill!", ChatFormatting.GRAY));
        headerLore.add(Component.empty());
        if (activePet.isPresent()) {
            PetStorage.PetRecord pet = activePet.get();
            headerLore.add(MenuIcons.kv("Selected pet", displayName(pet.petTypeId()), rarityColor(pet.rarity())));
            headerLore.add(Component.empty());
            headerLore.add(MenuIcons.bold("MAX LEVEL", ChatFormatting.AQUA));
        } else {
            headerLore.add(MenuIcons.kv("Selected pet", "None", ChatFormatting.RED));
        }
        headerLore.add(Component.empty());
        headerLore.add(MenuIcons.plain("Also accessible via /pets.", ChatFormatting.DARK_GRAY));

        gui.setSlot(4, MenuIcons.button(
                Items.BONE,
                "Pets",
                ChatFormatting.GREEN,
                headerLore
        ));

        gui.setSlot(7, MenuIcons.button(
                Items.DYE.yellow(),
                "Exp Sharing",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Let your pets gain ", ChatFormatting.GRAY),
                                MenuIcons.text("Pet Exp ", ChatFormatting.GREEN),
                                MenuIcons.text("without", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("them being actively deployed!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

        gui.setSlot(8, MenuIcons.button(
                Items.DIAMOND,
                MenuIcons.text("+28 Pet Slots", ChatFormatting.GREEN),
                List.of(
                        MenuIcons.plain("Unlock a new page of pets.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Current Max Pets", Integer.toString(Math.max(28, sorted.size())), ChatFormatting.GREEN),
                        Component.empty(),
                        MenuIcons.plain("Cost", ChatFormatting.GRAY),
                        MenuIcons.plain("5,000 Bits", ChatFormatting.AQUA),
                        Component.empty(),
                        MenuIcons.plain("Click to purchase!", ChatFormatting.YELLOW)
                ),
                true
        ));

        int start = page * PET_GRID_SLOTS.length;
        for (int i = 0; i < PET_GRID_SLOTS.length; i++) {
            int idx = start + i;
            if (idx >= sorted.size()) {
                break;
            }
            PetStorage.PetRecord pet = sorted.get(idx);
            String name = displayName(pet.petTypeId());
            int level = maxLevel(pet.petTypeId());
            String rarity = pet.rarity() == null ? "COMMON" : pet.rarity().toUpperCase(Locale.ROOT);
            boolean active = pet.id().equals(activeId);
            ChatFormatting color = rarityColor(rarity);
            Component title = MenuIcons.line(
                    MenuIcons.text("[Lvl " + level + "] ", ChatFormatting.GRAY),
                    MenuIcons.text(name, color)
            );
            gui.setSlot(PET_GRID_SLOTS[i], MenuIcons.texturedHead(
                    textureHash(pet.petTypeId()),
                    1,
                    title,
                    List.of(
                            MenuIcons.plain("Combat Pet", ChatFormatting.DARK_GRAY),
                            Component.empty(),
                            MenuIcons.bold("MAX LEVEL", ChatFormatting.AQUA),
                            Component.empty(),
                            active
                                    ? MenuIcons.plain("Click to despawn!", ChatFormatting.RED)
                                    : MenuIcons.plain("Left-click to summon!", ChatFormatting.YELLOW),
                            MenuIcons.plain("Shift Left-click to toggle as favorite!", ChatFormatting.YELLOW),
                            MenuIcons.plain("Right-click to convert to an item!", ChatFormatting.YELLOW)
                    ),
                    active
            ), (p, slot, action) -> {
                if (active) {
                    storage.setActivePetId(null);
                } else {
                    storage.setActivePetId(pet.id());
                }
                profile.markDirty();
                StatPipeline.invalidate(p.getUUID());
                open(p, page);
            });
        }

        // Row 5 (slots 46..53)
        gui.setSlot(46, MenuIcons.texturedHead(
                MenuIcons.TEX_AUTOPET,
                "Autopet",
                ChatFormatting.RED,
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Define custom ", ChatFormatting.GRAY),
                                MenuIcons.text("rules ", ChatFormatting.RED),
                                MenuIcons.text("to automatically", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("equip your pets.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Rules used", "0/8", ChatFormatting.RED),
                        Component.empty(),
                        MenuIcons.plain("Click to setup autopet!", ChatFormatting.YELLOW)
                )
        ));

        int petScore = computePetScore(storage);
        List<Component> scoreLore = new ArrayList<>();
        scoreLore.add(MenuIcons.line(
                MenuIcons.text("Pet Score ", ChatFormatting.LIGHT_PURPLE),
                MenuIcons.text("is calculated based on", ChatFormatting.GRAY)
        ));
        scoreLore.add(MenuIcons.line(
                MenuIcons.text("how many ", ChatFormatting.GRAY),
                MenuIcons.text("unique ", ChatFormatting.GREEN),
                MenuIcons.text("pets you have and", ChatFormatting.GRAY)
        ));
        scoreLore.add(MenuIcons.line(
                MenuIcons.text("their ", ChatFormatting.GRAY),
                MenuIcons.text("rarity", ChatFormatting.GOLD),
                MenuIcons.text(".", ChatFormatting.GRAY)
        ));
        scoreLore.add(Component.empty());
        scoreLore.add(MenuIcons.plain("SPECIAL and VERY SPECIAL Pets do", ChatFormatting.DARK_GRAY));
        scoreLore.add(MenuIcons.plain("not contribute towards your Pet", ChatFormatting.DARK_GRAY));
        scoreLore.add(MenuIcons.plain("Score.", ChatFormatting.DARK_GRAY));
        scoreLore.add(Component.empty());
        scoreLore.add(MenuIcons.plain("You gain an additional score for", ChatFormatting.GRAY));
        scoreLore.add(MenuIcons.plain("each max level pet you have!", ChatFormatting.GRAY));
        scoreLore.add(Component.empty());
        int activeMilestone = -1;
        for (int i = 0; i < PET_SCORE_THRESHOLDS.length; i++) {
            if (petScore >= PET_SCORE_THRESHOLDS[i]) {
                activeMilestone = i;
            }
        }
        for (int i = 0; i < PET_SCORE_THRESHOLDS.length; i++) {
            int mf = i + 1;
            var line = MenuIcons.line(
                    MenuIcons.text(PET_SCORE_THRESHOLDS[i] + " Score", ChatFormatting.GOLD),
                    MenuIcons.text(": +", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(mf + " Magic Find", ChatFormatting.AQUA)
            );
            if (i == activeMilestone) {
                line.append(MenuIcons.text(" «", ChatFormatting.DARK_PURPLE));
            }
            scoreLore.add(line);
        }
        scoreLore.add(Component.empty());
        scoreLore.add(MenuIcons.line(
                MenuIcons.text("Your Pet Score: ", ChatFormatting.BLUE),
                MenuIcons.text(Integer.toString(petScore), ChatFormatting.WHITE)
        ));
        gui.setSlot(47, MenuIcons.button(
                Items.DIAMOND,
                "Pet Score Rewards",
                ChatFormatting.LIGHT_PURPLE,
                scoreLore
        ));

        MenuIcons.addNavigationRow(gui, 5, "SkyBlock Menu", SkyblockMenuGui::open);

        gui.setSlot(50, MenuIcons.button(
                Items.OAK_SIGN,
                "Search",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Find pets by name!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to search!", ChatFormatting.YELLOW)
                )
        ));

        gui.setSlot(51, MenuIcons.button(
                Items.STONE_BUTTON,
                "Pet visibility",
                ChatFormatting.GREEN,
                List.of(
                        Component.empty(),
                        MenuIcons.plain(SkyblockIcons.PLAY_TRIANGLE + " Show all pets", ChatFormatting.DARK_AQUA),
                        MenuIcons.plain("  Hide all pets", ChatFormatting.GRAY),
                        MenuIcons.plain("  Only your pet", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Pet name tags", "Disabled", ChatFormatting.RED),
                        Component.empty(),
                        MenuIcons.plain("Right-click to toggle name tags!", ChatFormatting.AQUA),
                        MenuIcons.plain("Left-click to switch visibility!", ChatFormatting.YELLOW)
                )
        ));

        List<Component> sortLore = new ArrayList<>();
        sortLore.add(Component.empty());
        for (int i = 0; i < SORT_LABELS.length; i++) {
            sortLore.add(i == sortIdx
                    ? MenuIcons.plain(SkyblockIcons.PLAY_TRIANGLE + " " + SORT_LABELS[i], ChatFormatting.AQUA)
                    : MenuIcons.plain("  " + SORT_LABELS[i], ChatFormatting.GRAY));
        }
        sortLore.add(Component.empty());
        sortLore.add(MenuIcons.plain("Click to switch sort!", ChatFormatting.YELLOW));
        sortLore.add(MenuIcons.plain("Right-Click to go backwards!", ChatFormatting.AQUA));
        gui.setSlot(52, MenuIcons.button(
                Items.HOPPER,
                "Sort",
                ChatFormatting.GREEN,
                sortLore
        ), (p, s, action) -> {
            int step = action == ServerGui.ClickAction.RIGHT ? -1 : 1;
            int next = Math.floorMod(sortIdx + step, SORT_LABELS.length);
            SORT_MODE.put(p.getUUID(), next);
            open(p, page);
        });

        if (page > 0) {
            gui.setSlot(45, MenuIcons.button(Items.ARROW, "Previous Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + page, ChatFormatting.YELLOW))), (p, s, a) -> open(p, page - 1));
        }
        if (page + 1 < totalPages) {
            gui.setSlot(53, MenuIcons.button(Items.ARROW, "Next Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (page + 2), ChatFormatting.YELLOW))), (p, s, a) -> open(p, page + 1));
        }

        gui.open(player);
    }

    private static int computePetScore(PetStorage storage) {
        int score = 0;
        for (PetStorage.PetRecord pet : storage.getOwnedPets()) {
            score += switch (pet.rarity().toUpperCase(Locale.ROOT)) {
                case "UNCOMMON" -> 2;
                case "RARE" -> 3;
                case "EPIC" -> 4;
                case "LEGENDARY" -> 5;
                case "MYTHIC" -> 6;
                default -> 1;
            };
        }
        return score;
    }
}
