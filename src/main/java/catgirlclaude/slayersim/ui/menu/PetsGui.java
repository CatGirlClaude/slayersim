package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.InventoryHelper;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.pets.PetEntityManager;
import catgirlclaude.slayersim.pets.PetInteractionHandler;
import catgirlclaude.slayersim.pets.PetItemRegistry;
import catgirlclaude.slayersim.pets.PetItemStackHelper;
import catgirlclaude.slayersim.pets.PetLeveling;
import catgirlclaude.slayersim.pets.PetLoreBuilder;
import catgirlclaude.slayersim.pets.PetRegistry;
import catgirlclaude.slayersim.pets.PetScore;
import catgirlclaude.slayersim.pets.PetStatCalculator;
import catgirlclaude.slayersim.pets.PetType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.ServerSignInput;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 1:1 Hypixel SkyBlock "(1/N) Pets" menu (6x9) matching {@code reference/guis/225_1_3_pets.md}.
 */
public final class PetsGui {

    private static final int[] PET_GRID_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private static final String[] SORT_LABELS = {"Rarity", "A to Z", "Z to A", "Pet Exp", "Skill"};
    private static final Map<UUID, Integer> SORT_MODE = new ConcurrentHashMap<>();
    private static final Map<UUID, String> SEARCH_QUERY = new ConcurrentHashMap<>();
    private static final Set<UUID> INTERNAL_REOPEN = ConcurrentHashMap.newKeySet();

    private PetsGui() {
    }

    public static void clearSearchQuery(UUID playerId) {
        if (playerId != null) {
            SEARCH_QUERY.remove(playerId);
        }
    }

    public static String getSearchQuery(UUID playerId) {
        return playerId == null ? "" : SEARCH_QUERY.getOrDefault(playerId, "");
    }

    public static void setSearchQuery(UUID playerId, String query) {
        if (playerId == null) {
            return;
        }
        if (query == null || query.isBlank()) {
            SEARCH_QUERY.remove(playerId);
        } else {
            SEARCH_QUERY.put(playerId, query.trim());
        }
    }

    public static void onMenuClosed(UUID playerId) {
        if (playerId != null && !INTERNAL_REOPEN.contains(playerId)) {
            SEARCH_QUERY.remove(playerId);
        }
    }

    private static void reopenPreservingSearch(ServerPlayer player, int pageIndex) {
        UUID playerId = player.getUUID();
        INTERNAL_REOPEN.add(playerId);
        try {
            open(player, pageIndex);
        } finally {
            INTERNAL_REOPEN.remove(playerId);
        }
    }

    private static boolean matchesQuery(PetStorage.PetRecord pet, String lowerQuery) {
        if (lowerQuery == null || lowerQuery.isEmpty()) {
            return true;
        }
        return displayName(pet.petTypeId()).toLowerCase(Locale.ROOT).contains(lowerQuery)
                || pet.petTypeId().toLowerCase(Locale.ROOT).contains(lowerQuery);
    }

    public static String displayName(String petId) {
        if (petId == null || petId.isEmpty()) {
            return "None";
        }
        PetType type = PetRegistry.get(petId);
        return type != null ? type.displayName() : petId;
    }

    public static String textureHash(String petId) {
        PetType type = PetRegistry.get(petId);
        return type != null ? type.textureHash() : MenuIcons.TEX_PET_ENDERMAN;
    }

    public static String textureHash(PetStorage.PetRecord record) {
        if (record == null) {
            return MenuIcons.TEX_PET_ENDERMAN;
        }
        PetType type = PetRegistry.get(record.petTypeId());
        return type != null ? type.textureHashFor(record) : MenuIcons.TEX_PET_ENDERMAN;
    }

    public static int maxLevel(String petId) {
        PetType type = PetRegistry.get(petId);
        return type != null ? type.maxLevel() : 100;
    }

    public static int currentLevel(PetStorage.PetRecord record) {
        if (record == null) {
            return 1;
        }
        PetType type = PetRegistry.getOrDefault(record.petTypeId());
        Rarity base = Optional.ofNullable(Rarity.fromName(record.rarity())).orElse(type.lowestRarity());
        return PetLeveling.getLevelForXp(type, base, record.xp());
    }

    public static ChatFormatting rarityColor(String rarity) {
        Rarity parsed = Rarity.fromName(rarity);
        return parsed != null ? parsed.getColor() : ChatFormatting.WHITE;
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
        String query = SEARCH_QUERY.getOrDefault(player.getUUID(), "").trim().toLowerCase(Locale.ROOT);

        List<PetStorage.PetRecord> filtered = new ArrayList<>();
        for (PetStorage.PetRecord pet : storage.getOwnedPets()) {
            if (matchesQuery(pet, query)) {
                filtered.add(pet);
            }
        }

        Comparator<PetStorage.PetRecord> favFirst = Comparator.comparing(PetStorage.PetRecord::favorite).reversed();
        Comparator<PetStorage.PetRecord> byChoice = switch (sortIdx) {
            case 0 -> Comparator.<PetStorage.PetRecord>comparingInt(p -> rarityRank(p.rarity()))
                    .reversed()
                    .thenComparing(Comparator.comparingDouble(PetStorage.PetRecord::xp).reversed())
                    .thenComparing(p -> displayName(p.petTypeId()));
            case 1 -> Comparator.comparing(p -> displayName(p.petTypeId()));
            case 2 -> Comparator.<PetStorage.PetRecord, String>comparing(p -> displayName(p.petTypeId())).reversed();
            case 3 -> Comparator.comparingDouble(PetStorage.PetRecord::xp).reversed()
                    .thenComparing(p -> displayName(p.petTypeId()));
            case 4 -> Comparator.<PetStorage.PetRecord, String>comparing(
                    p -> PetRegistry.getOrDefault(p.petTypeId()).favoriteSkill().getDisplayName())
                    .thenComparing(p -> displayName(p.petTypeId()));
            default -> Comparator.comparing(p -> displayName(p.petTypeId()));
        };
        filtered.sort(favFirst.thenComparing(byChoice));

        int totalPages = Math.max(1, (int) Math.ceil(filtered.size() / (double) PET_GRID_SLOTS.length));
        int page = Math.clamp(pageIndex, 0, totalPages - 1);

        ServerGui gui = new ServerGui(6, Component.literal("(" + (page + 1) + "/" + totalPages + ") Pets"));
        gui.setCloseHandler(p -> onMenuClosed(p.getUUID()));
        gui.fillBorder(ServerGui.glassPaneFiller());

        double playerPetGrowth = StatPipeline.getStats(player).get(Stat.PET_GROWTH);

        // Slot 4: Pets overview
        List<Component> headerLore = new ArrayList<>();
        headerLore.add(MenuIcons.plain("View and manage all of your Pets.", ChatFormatting.GRAY));
        headerLore.add(Component.empty());
        headerLore.add(MenuIcons.plain("Level up your pets faster by gaining", ChatFormatting.GRAY));
        headerLore.add(MenuIcons.plain("XP in their favorite skill!", ChatFormatting.GRAY));
        headerLore.add(Component.empty());
        headerLore.add(MenuIcons.line(
                MenuIcons.text("Pet Growth: ", ChatFormatting.GRAY),
                MenuIcons.text("+" + MenuIcons.formatStatNumber(playerPetGrowth) + SkyblockIcons.PET_GROWTH, ChatFormatting.LIGHT_PURPLE)
        ));
        headerLore.add(Component.empty());
        if (activePet.isPresent()) {
            PetStorage.PetRecord pet = activePet.get();
            PetType type = PetRegistry.getOrDefault(pet.petTypeId());
            Rarity effRarity = PetStatCalculator.computeEffectiveRarity(pet);
            headerLore.add(MenuIcons.kv("Selected pet", type.displayName(), effRarity.getColor()));
            headerLore.add(Component.empty());
            PetLoreBuilder.appendProgressLines(headerLore, pet);
        } else {
            headerLore.add(MenuIcons.kv("Selected pet", "None", ChatFormatting.RED));
        }
        headerLore.add(Component.empty());
        headerLore.add(MenuIcons.plain("Also accessible via /pets.", ChatFormatting.DARK_GRAY));

        gui.setSlot(4, MenuIcons.button(Items.BONE, "Pets", ChatFormatting.GREEN, headerLore));

        // Slot 7: Exp Sharing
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
                        MenuIcons.kv("Assigned", storage.getExpSharePetIds().size() + "/" + PetStorage.MAX_EXP_SHARE_SLOTS, ChatFormatting.GREEN),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            ExpSharingGui.open(p);
        });

        // Slot 8: +28 Pet Slots
        boolean canExpand = storage.canExpandPetSlots();
        gui.setSlot(8, MenuIcons.button(
                Items.DIAMOND,
                MenuIcons.text("+28 Pet Slots", ChatFormatting.GREEN),
                List.of(
                        MenuIcons.plain("Unlock a new page of pets.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Stored Pets", storage.getOwnedPets().size() + "/" + storage.getMaxPetSlots(), ChatFormatting.GREEN),
                        Component.empty(),
                        MenuIcons.plain("Cost", ChatFormatting.GRAY),
                        MenuIcons.plain(profile.isSandboxMode() ? "FREE (Sandbox)" : "5,000 Bits", ChatFormatting.AQUA),
                        Component.empty(),
                        canExpand
                                ? MenuIcons.plain("Click to purchase!", ChatFormatting.YELLOW)
                                : MenuIcons.plain("Maximum Pet Slots reached!", ChatFormatting.RED)
                ),
                canExpand
        ), (p, s, a) -> {
            if (storage.expandPetSlots()) {
                profile.markDirty();
                p.level().playSound(null, p.getX(), p.getY(), p.getZ(),
                        SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.4f);
                reopenPreservingSearch(p, page);
            } else {
                MenuIcons.playErrorSound(p);
            }
        });

        // Interior 28 Pet Grid
        int start = page * PET_GRID_SLOTS.length;
        for (int i = 0; i < PET_GRID_SLOTS.length; i++) {
            int idx = start + i;
            if (idx >= filtered.size()) {
                break;
            }
            PetStorage.PetRecord pet = filtered.get(idx);
            PetType type = PetRegistry.getOrDefault(pet.petTypeId());
            boolean active = pet.id().equals(activeId);
            boolean inExpShare = storage.isInExpShare(pet.id());

            gui.setSlot(PET_GRID_SLOTS[i], MenuIcons.texturedHead(
                    type.textureHashFor(pet),
                    1,
                    PetLoreBuilder.buildDisplayName(pet, true),
                    PetLoreBuilder.buildMenuLore(pet, profile, active, inExpShare, true),
                    active
            ), (p, slot, action) -> {
                if (action == ServerGui.ClickAction.SHIFT_LEFT) {
                    storage.toggleFavorite(pet.id());
                    profile.markDirty();
                    MenuIcons.playClickSound(p);
                    reopenPreservingSearch(p, page);
                    return;
                }
                if (action == ServerGui.ClickAction.RIGHT) {
                    ItemStack petItem = PetItemStackHelper.toItemStack(pet, profile);
                    if (!InventoryHelper.tryGive(p, petItem)) {
                        return;
                    }
                    storage.removePet(pet.id());
                    profile.markDirty();
                    StatPipeline.invalidate(p.getUUID());
                    PetEntityManager.syncPlayer(p);
                    p.level().playSound(null, p.getX(), p.getY(), p.getZ(),
                            SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.1f);
                    reopenPreservingSearch(p, page);
                    return;
                }
                Rarity effRarity = PetStatCalculator.computeEffectiveRarity(pet);
                if (active) {
                    storage.setActivePetId(null);
                    p.sendSystemMessage(Component.literal("You despawned your ")
                            .withStyle(ChatFormatting.GREEN)
                            .append(Component.literal(type.displayName()).withStyle(effRarity.getColor()))
                            .append(Component.literal("!").withStyle(ChatFormatting.GREEN)));
                } else {
                    storage.setActivePetId(pet.id());
                    p.sendSystemMessage(Component.literal("You summoned your ")
                            .withStyle(ChatFormatting.GREEN)
                            .append(Component.literal(type.displayName()).withStyle(effRarity.getColor()))
                            .append(Component.literal("!").withStyle(ChatFormatting.GREEN)));
                }
                profile.markDirty();
                StatPipeline.invalidate(p.getUUID());
                PetEntityManager.syncPlayer(p);
                MenuIcons.playClickSound(p);
                p.closeContainer();
            });
        }

        // Slot 46: Autopet (skipped per user request)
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
                        MenuIcons.plain("Autopet is currently disabled.", ChatFormatting.DARK_GRAY)
                )
        ), (p, s, a) -> MenuIcons.playClickSound(p));

        // Slot 47: Pet Score Rewards
        int petScore = PetScore.compute(storage);
        int activeMilestone = PetScore.activeMilestoneIndex(petScore);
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
        for (int i = 0; i < PetScore.THRESHOLDS.length; i++) {
            int mf = i + 1;
            var line = MenuIcons.line(
                    MenuIcons.text(PetScore.THRESHOLDS[i] + " Score", ChatFormatting.GOLD),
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
        gui.setSlot(47, MenuIcons.button(Items.DIAMOND, "Pet Score Rewards", ChatFormatting.LIGHT_PURPLE, scoreLore));

        MenuIcons.addNavigationRow(gui, 5, "SkyBlock Menu", SkyblockMenuGui::open);

        // Slot 50: Search
        List<Component> searchLore = new ArrayList<>();
        searchLore.add(MenuIcons.plain("Find pets by name!", ChatFormatting.GRAY));
        if (!query.isEmpty()) {
            searchLore.add(Component.empty());
            searchLore.add(MenuIcons.kv("Filter", "\"" + SEARCH_QUERY.get(player.getUUID()) + "\"", ChatFormatting.AQUA));
            searchLore.add(MenuIcons.plain("Right-click to clear!", ChatFormatting.AQUA));
        }
        searchLore.add(Component.empty());
        searchLore.add(MenuIcons.plain("Click to search!", ChatFormatting.YELLOW));
        gui.setSlot(50, MenuIcons.button(Items.OAK_SIGN, "Search", ChatFormatting.GREEN, searchLore), (p, s, action) -> {
            if (action == ServerGui.ClickAction.RIGHT) {
                SEARCH_QUERY.remove(p.getUUID());
                MenuIcons.playClickSound(p);
                reopenPreservingSearch(p, 0);
                return;
            }
            MenuIcons.playClickSound(p);
            ServerSignInput.open(p, "", "^^^^^^^^^^^^^^^", "Enter pet name", "to search", input -> {
                if (input == null || input.isBlank()) {
                    SEARCH_QUERY.remove(p.getUUID());
                } else {
                    SEARCH_QUERY.put(p.getUUID(), input.trim());
                }
                MenuIcons.playClickSound(p);
                open(p, 0);
            });
        });

        // Slot 51: Pet visibility
        PetStorage.PetVisibilityMode vis = storage.getVisibilityMode();
        boolean showTags = storage.isShowNametags();
        List<Component> visLore = new ArrayList<>();
        visLore.add(Component.empty());
        for (PetStorage.PetVisibilityMode mode : PetStorage.PetVisibilityMode.values()) {
            visLore.add(mode == vis
                    ? MenuIcons.plain(SkyblockIcons.PLAY_TRIANGLE + " " + mode.displayName(), ChatFormatting.DARK_AQUA)
                    : MenuIcons.plain("  " + mode.displayName(), ChatFormatting.GRAY));
        }
        visLore.add(Component.empty());
        visLore.add(MenuIcons.kv("Pet name tags", showTags ? "Enabled" : "Disabled",
                showTags ? ChatFormatting.GREEN : ChatFormatting.RED));
        visLore.add(Component.empty());
        visLore.add(MenuIcons.plain("Right-click to toggle name tags!", ChatFormatting.AQUA));
        visLore.add(MenuIcons.plain("Left-click to switch visibility!", ChatFormatting.YELLOW));
        gui.setSlot(51, MenuIcons.button(Items.STONE_BUTTON, "Pet visibility", ChatFormatting.GREEN, visLore), (p, s, action) -> {
            if (action == ServerGui.ClickAction.RIGHT) {
                storage.setShowNametags(!storage.isShowNametags());
            } else {
                storage.setVisibilityMode(storage.getVisibilityMode().next());
            }
            profile.markDirty();
            PetEntityManager.syncPlayer(p);
            MenuIcons.playClickSound(p);
            reopenPreservingSearch(p, page);
        });

        // Slot 52: Sort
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
        gui.setSlot(52, MenuIcons.button(Items.HOPPER, "Sort", ChatFormatting.GREEN, sortLore), (p, s, action) -> {
            int step = action == ServerGui.ClickAction.RIGHT ? -1 : 1;
            int next = Math.floorMod(sortIdx + step, SORT_LABELS.length);
            SORT_MODE.put(p.getUUID(), next);
            MenuIcons.playClickSound(p);
            reopenPreservingSearch(p, page);
        });

        if (page > 0) {
            gui.setSlot(45, MenuIcons.button(Items.ARROW, "Previous Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + page, ChatFormatting.YELLOW))), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                reopenPreservingSearch(p, page - 1);
            });
        }
        if (page + 1 < totalPages) {
            gui.setSlot(53, MenuIcons.button(Items.ARROW, "Next Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (page + 2), ChatFormatting.YELLOW))), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                reopenPreservingSearch(p, page + 1);
            });
        }

        // Allow clicking a converted Pet in player inventory while PetsGui is open
        gui.setPlayerInventoryClickHandler((p, invIndex, clickedStack, action) -> {
            PetStorage.PetRecord clickedPet = PetItemStackHelper.fromItemStack(clickedStack);
            if (clickedPet != null) {
                ItemStack realStack = p.getInventory().getItem(invIndex);
                if (PetInteractionHandler.addConvertedPetToMenu(p, realStack, clickedPet)) {
                    if (!matchesQuery(clickedPet, query)) {
                        clearSearchQuery(p.getUUID());
                    }
                    reopenPreservingSearch(p, page);
                }
                return;
            }
            String itemId = ItemRegistry.resolveItemId(clickedStack);
            if (PetItemRegistry.get(itemId) != null) {
                MenuIcons.playErrorSound(p);
                p.sendSystemMessage(Component.literal("Right-click directly on your summoned pet to give it this Pet Item!")
                        .withStyle(ChatFormatting.YELLOW));
            }
        });

        gui.open(player);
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
            case "SPECIAL" -> 6;
            case "VERY_SPECIAL" -> 7;
            default -> 0;
        };
    }
}
