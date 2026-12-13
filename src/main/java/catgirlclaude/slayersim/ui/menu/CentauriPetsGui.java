package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.InventoryHelper;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.pets.PetItemRegistry;
import catgirlclaude.slayersim.pets.PetItemStackHelper;
import catgirlclaude.slayersim.pets.PetItemType;
import catgirlclaude.slayersim.pets.PetLeveling;
import catgirlclaude.slayersim.pets.PetLoreBuilder;
import catgirlclaude.slayersim.pets.PetRegistry;
import catgirlclaude.slayersim.pets.PetType;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Item Catalog Pets category &amp; Pet Baker submenu following {@code docs/CENTAURI_GUI_GUIDELINES.md}.
 *
 * <p>Left-clicking a pet gives its highest rarity at max level directly as an item; right-clicking
 * opens the Pet Baker where rarity, level, XP, held item, favorite status, and presets can be configured.</p>
 */
public final class CentauriPetsGui {

    private static final int[] PET_GRID_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    };

    private CentauriPetsGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);

        ServerGui gui = new ServerGui(6, Component.literal("Catalog - Pets"));

        gui.setSlot(4, MenuIcons.button(
                Items.BONE,
                "Pets",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain("Browse SkyBlock pets and pet items.", ChatFormatting.GRAY)
                )
        ));

        List<PetType> allPets = new ArrayList<>(PetRegistry.all());
        for (int i = 0; i < Math.min(allPets.size(), PET_GRID_SLOTS.length); i++) {
            PetType type = allPets.get(i);
            Rarity highest = type.highestRarity();
            double maxXp = PetLeveling.getTotalXpForLevel(type, highest, type.maxLevel());
            PetStorage.PetRecord preview = new PetStorage.PetRecord(
                    "preview_" + type.id(), type.id(), highest.name(), maxXp, Optional.empty()
            );
            List<Component> lore = new ArrayList<>(PetLoreBuilder.buildMenuLore(preview, profile, false, false, false));
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Left-Click: Give Max Pet (" + highest.getDisplayName() + " Lvl " + type.maxLevel() + ")", ChatFormatting.YELLOW));
            lore.add(MenuIcons.plain("Right-Click: Bake custom pet", ChatFormatting.AQUA));

            gui.setSlot(PET_GRID_SLOTS[i], MenuIcons.texturedHead(
                    type.textureHashForLevel(type.maxLevel()),
                    1,
                    PetLoreBuilder.buildDisplayName(preview, false),
                    lore,
                    false
            ), (p, s, action) -> {
                if (action == ServerGui.ClickAction.RIGHT) {
                    MenuIcons.playClickSound(p);
                    openPetBaker(p, type, highest, type.maxLevel(), 0.0, null, false);
                    return;
                }
                PetStorage.PetRecord granted = new PetStorage.PetRecord(
                        UUID.randomUUID().toString(), type.id(), highest.name(), maxXp, Optional.empty()
                );
                giveBakedPetItem(p, granted, profile);
            });
        }

        gui.setSlot(40, MenuIcons.button(
                Items.NAME_TAG,
                "Pet Items & Kat",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain("Browse Pet Items, Kat Flowers, and", ChatFormatting.GRAY),
                        MenuIcons.plain("Kat Bouquets.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to browse!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            SandboxCatalogGui.openPetItems(p, CatalogModel.CatalogViewState.DEFAULT);
        });

        MenuIcons.addNavigationRow(gui, 5, "Item Catalog", SandboxCatalogGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openPetOptions(ServerPlayer player, PetType type, Rarity selectedRarity, int selectedLevel) {
        openPetBaker(player, type, selectedRarity, selectedLevel, 0.0, null, false);
    }

    public static void openPetBaker(
            ServerPlayer player,
            PetType type,
            Rarity selectedRarity,
            int selectedLevel,
            double extraXp,
            String heldItemId,
            boolean favorite
    ) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        Rarity rarity = type.supportsRarity(selectedRarity) ? selectedRarity : type.highestRarity();
        int level = Math.clamp(selectedLevel, 1, type.maxLevel());

        double levelStartXp = PetLeveling.getTotalXpForLevel(type, rarity, level);
        double clampedExtraXp;
        if (level < type.maxLevel()) {
            double nextLevelXp = PetLeveling.getTotalXpForLevel(type, rarity, level + 1);
            double maxInLevel = Math.max(0.0, (nextLevelXp - levelStartXp) - 1.0);
            clampedExtraXp = Math.clamp(extraXp, 0.0, maxInLevel);
        } else {
            clampedExtraXp = Math.max(0.0, extraXp);
        }
        double totalXp = levelStartXp + clampedExtraXp;

        Optional<String> validHeld = (heldItemId != null && PetItemRegistry.get(heldItemId) != null)
                ? Optional.of(PetItemRegistry.get(heldItemId).id())
                : Optional.empty();

        PetStorage.PetRecord preview = new PetStorage.PetRecord(
                "baker_" + type.id(), type.id(), rarity.name(), totalXp, validHeld, favorite, 0
        );

        ServerGui gui = new ServerGui(6, Component.literal("Catalog - Pet Options"));

        // Slot 4: Live Preview
        gui.setSlot(4, MenuIcons.texturedHead(
                type.textureHashForLevel(level),
                1,
                PetLoreBuilder.buildDisplayName(preview, true),
                PetLoreBuilder.buildMenuLore(preview, profile, false, false, false),
                false
        ));

        // Slot 19: Rarity (single Hopper-style list)
        List<Rarity> rarities = type.validRarities();
        List<Component> rarityLore = new ArrayList<>();
        rarityLore.add(Component.empty());
        for (Rarity r : rarities) {
            if (r == rarity) {
                rarityLore.add(MenuIcons.plain(SkyblockIcons.PLAY_TRIANGLE + " " + r.getDisplayName(), r.getColor()));
            } else {
                rarityLore.add(MenuIcons.plain("  " + r.getDisplayName(), ChatFormatting.GRAY));
            }
        }
        rarityLore.add(Component.empty());
        rarityLore.add(MenuIcons.plain("Left-Click: Next rarity", ChatFormatting.YELLOW));
        rarityLore.add(MenuIcons.plain("Right-Click: Previous rarity", ChatFormatting.AQUA));
        gui.setSlot(19, MenuIcons.button(
                Items.HOPPER,
                "Rarity",
                ChatFormatting.GREEN,
                rarityLore
        ), (p, s, action) -> {
            int idx = Math.max(0, rarities.indexOf(rarity));
            int step = action == ServerGui.ClickAction.RIGHT ? -1 : 1;
            Rarity next = rarities.get(Math.floorMod(idx + step, rarities.size()));
            MenuIcons.playClickSound(p);
            openPetBaker(p, type, next, level, 0.0, validHeld.orElse(null), favorite);
        });

        // Slot 21: Level control + Sign GUI placeholder
        gui.setSlot(21, MenuIcons.button(
                Items.EXPERIENCE_BOTTLE,
                "Level: " + level + "/" + type.maxLevel(),
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.plain("Sign Input (Placeholder):", ChatFormatting.GOLD),
                        MenuIcons.plain("Once Sign GUIs are working, clicking", ChatFormatting.GRAY),
                        MenuIcons.plain("will open a Sign prompt to enter any", ChatFormatting.GRAY),
                        MenuIcons.plain("exact level from 1 to " + type.maxLevel() + ".", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Left-Click: +10 Levels", ChatFormatting.YELLOW),
                        MenuIcons.plain("Right-Click: -10 Levels", ChatFormatting.AQUA),
                        MenuIcons.plain("Shift-Left: +1 Level", ChatFormatting.GREEN),
                        MenuIcons.plain("Shift-Right: -1 Level", ChatFormatting.RED)
                )
        ), (p, s, action) -> {
            int delta = switch (action) {
                case RIGHT -> -10;
                case SHIFT_LEFT -> 1;
                case SHIFT_RIGHT -> -1;
                default -> 10;
            };
            int nextLevel = Math.clamp(level + delta, 1, type.maxLevel());
            MenuIcons.playClickSound(p);
            openPetBaker(p, type, rarity, nextLevel, 0.0, validHeld.orElse(null), favorite);
        });

        // Slot 22: Pet XP control + Sign GUI placeholder
        List<Component> xpLore = new ArrayList<>();
        xpLore.add(MenuIcons.kv("Total XP", String.format(Locale.ROOT, "%,.0f XP", totalXp), ChatFormatting.GREEN));
        xpLore.add(Component.empty());
        xpLore.add(MenuIcons.plain("Sign Input (Placeholder):", ChatFormatting.GOLD));
        xpLore.add(MenuIcons.plain("Once Sign GUIs are working, clicking", ChatFormatting.GRAY));
        xpLore.add(MenuIcons.plain("will open a Sign prompt to enter an", ChatFormatting.GRAY));
        xpLore.add(MenuIcons.plain("exact total Pet XP amount.", ChatFormatting.GRAY));
        xpLore.add(Component.empty());
        if (level < type.maxLevel()) {
            xpLore.add(MenuIcons.plain("Left-Click: +25% toward Level " + (level + 1), ChatFormatting.YELLOW));
            xpLore.add(MenuIcons.plain("Right-Click: Reset level progress to 0%", ChatFormatting.RED));
        } else {
            xpLore.add(MenuIcons.plain("Left-Click: +1,000,000 overflow XP", ChatFormatting.YELLOW));
            xpLore.add(MenuIcons.plain("Shift-Left: +10,000,000 overflow XP", ChatFormatting.GOLD));
            xpLore.add(MenuIcons.plain("Right-Click: Reset overflow XP to 0", ChatFormatting.RED));
        }
        gui.setSlot(22, MenuIcons.button(
                Items.OAK_SIGN,
                "Pet XP",
                ChatFormatting.GREEN,
                xpLore
        ), (p, s, action) -> {
            double nextExtra;
            if (action == ServerGui.ClickAction.RIGHT) {
                nextExtra = 0.0;
            } else if (level < type.maxLevel()) {
                double span = PetLeveling.getTotalXpForLevel(type, rarity, level + 1) - levelStartXp;
                nextExtra = clampedExtraXp + Math.max(1.0, span * 0.25);
            } else {
                double add = action == ServerGui.ClickAction.SHIFT_LEFT ? 10_000_000.0 : 1_000_000.0;
                nextExtra = clampedExtraXp + add;
            }
            MenuIcons.playClickSound(p);
            openPetBaker(p, type, rarity, level, nextExtra, validHeld.orElse(null), favorite);
        });

        // Slot 23: Held Pet Item (single Hopper-style list)
        List<PetItemType> allPetItems = new ArrayList<>(PetItemRegistry.all());
        List<String> heldOptions = new ArrayList<>(1 + allPetItems.size());
        heldOptions.add(null);
        for (PetItemType item : allPetItems) {
            heldOptions.add(item.id());
        }
        String currentHeld = validHeld.orElse(null);
        int heldIdx = Math.max(0, heldOptions.indexOf(currentHeld));
        List<Component> heldLore = new ArrayList<>();
        String currentHeldLabel = currentHeld == null
                ? "None"
                : PetItemRegistry.get(currentHeld).displayName();
        ChatFormatting currentHeldColor = currentHeld == null
                ? ChatFormatting.GRAY
                : PetItemRegistry.get(currentHeld).rarity().getColor();
        heldLore.add(MenuIcons.kv("Selected", currentHeldLabel, currentHeldColor));
        heldLore.add(Component.empty());
        // Window around current selection so lore stays compact and readable
        int totalOpts = heldOptions.size();
        int windowStart = totalOpts <= 10 ? 0 : Math.clamp(heldIdx - 4, 0, totalOpts - 10);
        int windowEnd = Math.min(totalOpts, windowStart + 10);
        for (int i = windowStart; i < windowEnd; i++) {
            String optId = heldOptions.get(i);
            String label = optId == null ? "None" : PetItemRegistry.get(optId).displayName();
            ChatFormatting selColor = optId == null ? ChatFormatting.WHITE : PetItemRegistry.get(optId).rarity().getColor();
            if (i == heldIdx) {
                heldLore.add(MenuIcons.plain(SkyblockIcons.PLAY_TRIANGLE + " " + label, selColor));
            } else {
                heldLore.add(MenuIcons.plain("  " + label, ChatFormatting.GRAY));
            }
        }
        heldLore.add(Component.empty());
        heldLore.add(MenuIcons.plain("Left-Click: Next item", ChatFormatting.YELLOW));
        heldLore.add(MenuIcons.plain("Right-Click: Previous item", ChatFormatting.AQUA));
        heldLore.add(MenuIcons.plain("Shift-Click: Clear (None)", ChatFormatting.RED));
        gui.setSlot(23, MenuIcons.button(
                Items.HOPPER,
                "Held Pet Item",
                ChatFormatting.GOLD,
                heldLore
        ), (p, s, action) -> {
            String nextHeld;
            if (action == ServerGui.ClickAction.SHIFT_LEFT || action == ServerGui.ClickAction.SHIFT_RIGHT) {
                nextHeld = null;
            } else {
                int step = action == ServerGui.ClickAction.RIGHT ? -1 : 1;
                nextHeld = heldOptions.get(Math.floorMod(heldIdx + step, totalOpts));
            }
            MenuIcons.playClickSound(p);
            openPetBaker(p, type, rarity, level, clampedExtraXp, nextHeld, favorite);
        });

        // Slot 25: Favorite Toggle
        gui.setSlot(25, MenuIcons.button(
                favorite ? Items.NETHER_STAR : Items.GOLD_NUGGET,
                MenuIcons.text("Favorite: " + (favorite ? "ON" : "OFF"), favorite ? ChatFormatting.YELLOW : ChatFormatting.GRAY),
                List.of(
                        MenuIcons.plain("Pinned to the top of /pets.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to toggle!", ChatFormatting.YELLOW)
                ),
                favorite
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            openPetBaker(p, type, rarity, level, clampedExtraXp, validHeld.orElse(null), !favorite);
        });

        // Slot 29: Preset - Lowest Rarity & Lowest Level
        Rarity lowest = type.lowestRarity();
        gui.setSlot(29, MenuIcons.button(
                Items.COAL,
                "Preset: Lowest",
                ChatFormatting.GRAY,
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("[Lvl 1] ", ChatFormatting.GRAY),
                                MenuIcons.text(lowest.getDisplayName(), lowest.getColor())
                        ),
                        Component.empty(),
                        MenuIcons.plain("Click to apply preset!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            openPetBaker(p, type, lowest, 1, 0.0, null, false);
        });

        // Slot 31: Bake Pet (Give Pet Item)
        gui.setSlot(31, MenuIcons.button(
                Items.ANVIL,
                MenuIcons.text("Bake Pet", ChatFormatting.GREEN),
                List.of(
                        MenuIcons.plain("Creates this configured pet as a", ChatFormatting.GRAY),
                        MenuIcons.plain("Pet Item in your inventory.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to receive!", ChatFormatting.YELLOW)
                ),
                true
        ), (p, s, a) -> {
            PetStorage.PetRecord rec = new PetStorage.PetRecord(
                    UUID.randomUUID().toString(), type.id(), rarity.name(), totalXp, validHeld, favorite, 0
            );
            giveBakedPetItem(p, rec, profile);
        });

        // Slot 33: Preset - Highest Rarity & Max Level
        Rarity highest = type.highestRarity();
        gui.setSlot(33, MenuIcons.button(
                Items.DIAMOND,
                "Preset: Highest",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("[Lvl " + type.maxLevel() + "] ", ChatFormatting.GRAY),
                                MenuIcons.text(highest.getDisplayName(), highest.getColor())
                        ),
                        Component.empty(),
                        MenuIcons.plain("Click to apply preset!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            openPetBaker(p, type, highest, type.maxLevel(), 0.0, validHeld.orElse(null), favorite);
        });

        // Slot 40: Direct add to /pets (convenience)
        gui.setSlot(40, MenuIcons.button(
                Items.BONE,
                "Add to Pets Menu",
                ChatFormatting.YELLOW,
                List.of(
                        MenuIcons.plain("Adds this configured pet directly", ChatFormatting.GRAY),
                        MenuIcons.plain("into your /pets menu.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to add!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            PetStorage.PetRecord rec = new PetStorage.PetRecord(
                    UUID.randomUUID().toString(), type.id(), rarity.name(), totalXp, validHeld, favorite, 0
            );
            grantPetToStorage(p, rec, type, rarity, level);
        });

        MenuIcons.addNavigationRow(gui, 5, "Catalog - Pets", CentauriPetsGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static void giveBakedPetItem(ServerPlayer player, PetStorage.PetRecord rec, SkyblockProfile profile) {
        ItemStack stack = PetItemStackHelper.toItemStack(rec, profile);
        if (!InventoryHelper.tryGive(player, stack)) {
            return;
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.3f);
        player.sendSystemMessage(Component.literal("Received ")
                .withStyle(ChatFormatting.GREEN)
                .append(PetLoreBuilder.buildDisplayName(rec, false))
                .append(Component.literal("!").withStyle(ChatFormatting.GREEN)));
    }

    private static void grantPetToStorage(
            ServerPlayer player,
            PetStorage.PetRecord rec,
            PetType type,
            Rarity rarity,
            int level
    ) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();
        if (!storage.addPet(rec)) {
            MenuIcons.playErrorSound(player);
            player.sendSystemMessage(Component.literal("Your Pets menu is full!").withStyle(ChatFormatting.RED));
            return;
        }
        profile.markDirty();
        StatPipeline.invalidate(player.getUUID());
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.3f);
        player.sendSystemMessage(Component.literal("Added ")
                .withStyle(ChatFormatting.GREEN)
                .append(Component.literal("[Lvl " + level + "] ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(type.displayName()).withStyle(rarity.getColor()))
                .append(Component.literal(" to your Pets menu!").withStyle(ChatFormatting.GREEN)));
    }
}
