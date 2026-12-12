package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.pets.PetEntityManager;
import catgirlclaude.slayersim.pets.PetItemStackHelper;
import catgirlclaude.slayersim.pets.PetLeveling;
import catgirlclaude.slayersim.pets.PetLoreBuilder;
import catgirlclaude.slayersim.pets.PetRegistry;
import catgirlclaude.slayersim.pets.PetType;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.ServerSignInput;
import catgirlclaude.slayersim.world.DropDelivery;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Alpha Centauri Pet Sandbox menu following {@code docs/CENTAURI_GUI_GUIDELINES.md}:
 * spawn any pet at any valid rarity &amp; level, adjust active pet XP/level, or get Kat items.
 */
public final class CentauriPetsGui {

    private static final int[] PET_GRID_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25
    };

    private CentauriPetsGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();

        ServerGui gui = new ServerGui(6, Component.literal("Centauri - Pets"));

        gui.setSlot(4, MenuIcons.button(
                Items.BONE,
                "Pets Sandbox",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain("Spawn pets and manage Pet XP.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Stored Pets", storage.getOwnedPets().size() + "/" + storage.getMaxPetSlots(), ChatFormatting.GREEN)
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
            lore.add(MenuIcons.plain("Left-Click: Add Lvl 1 (" + highest.getDisplayName() + ")", ChatFormatting.YELLOW));
            lore.add(MenuIcons.plain("Shift-Click: Add Max Lvl (" + type.maxLevel() + ")", ChatFormatting.GREEN));
            lore.add(MenuIcons.plain("Right-Click: Pick rarity & level", ChatFormatting.AQUA));

            gui.setSlot(PET_GRID_SLOTS[i], MenuIcons.texturedHead(
                    type.textureHash(),
                    1,
                    PetLoreBuilder.buildDisplayName(preview, false),
                    lore,
                    false
            ), (p, s, action) -> {
                if (action == ServerGui.ClickAction.RIGHT) {
                    MenuIcons.playClickSound(p);
                    openPetOptions(p, type, highest, type.maxLevel());
                    return;
                }
                int level = action == ServerGui.ClickAction.SHIFT_LEFT ? type.maxLevel() : 1;
                grantPetToStorage(p, type, highest, level);
                open(p);
            });
        }

        // Row 3/4 Sandbox tools
        Optional<PetStorage.PetRecord> activeOpt = storage.getActivePet();
        String activeLabel = activeOpt.map(r -> "[Lvl " + PetsGui.currentLevel(r) + "] " + PetsGui.displayName(r.petTypeId()))
                .orElse("None");

        gui.setSlot(29, MenuIcons.button(
                Items.EXPERIENCE_BOTTLE,
                "Active Pet +1M XP",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.kv("Active Pet", activeLabel, ChatFormatting.AQUA),
                        Component.empty(),
                        MenuIcons.plain("Click to add +1,000,000 Pet XP!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            if (activeOpt.isEmpty()) {
                MenuIcons.playErrorSound(p);
                p.sendSystemMessage(Component.literal("No active pet summoned!").withStyle(ChatFormatting.RED));
                return;
            }
            PetStorage.PetRecord active = activeOpt.get();
            storage.addOrReplacePet(active.withXp(active.xp() + 1_000_000.0));
            profile.markDirty();
            StatPipeline.invalidate(p.getUUID());
            PetEntityManager.syncPlayer(p);
            MenuIcons.playClickSound(p);
            open(p);
        });

        gui.setSlot(30, MenuIcons.button(
                Items.OAK_SIGN,
                "Set Active Pet Level",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.kv("Active Pet", activeLabel, ChatFormatting.AQUA),
                        Component.empty(),
                        MenuIcons.plain("Click to enter exact level!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            if (activeOpt.isEmpty()) {
                MenuIcons.playErrorSound(p);
                p.sendSystemMessage(Component.literal("No active pet summoned!").withStyle(ChatFormatting.RED));
                return;
            }
            PetStorage.PetRecord active = activeOpt.get();
            PetType type = PetRegistry.getOrDefault(active.petTypeId());
            Rarity baseRarity = Optional.ofNullable(Rarity.fromName(active.rarity())).orElse(type.lowestRarity());
            MenuIcons.playClickSound(p);
            ServerSignInput.open(p, "", "^^^^^^^^^^^^^^^", "Enter pet level", "1 - " + type.maxLevel(), input -> {
                if (input != null && !input.isBlank()) {
                    try {
                        int lvl = Math.clamp(Integer.parseInt(input.trim()), 1, type.maxLevel());
                        double targetXp = PetLeveling.getTotalXpForLevel(type, baseRarity, lvl);
                        storage.addOrReplacePet(active.withXp(targetXp));
                        profile.markDirty();
                        StatPipeline.invalidate(p.getUUID());
                        PetEntityManager.syncPlayer(p);
                        MenuIcons.playClickSound(p);
                    } catch (NumberFormatException ex) {
                        MenuIcons.playErrorSound(p);
                        p.sendSystemMessage(Component.literal("Invalid level: " + input).withStyle(ChatFormatting.RED));
                    }
                }
                open(p);
            });
        });

        gui.setSlot(31, MenuIcons.button(
                Items.NETHER_STAR,
                "Max Active Pet",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.kv("Active Pet", activeLabel, ChatFormatting.AQUA),
                        Component.empty(),
                        MenuIcons.plain("Click to set active pet to Max Level!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            if (activeOpt.isEmpty()) {
                MenuIcons.playErrorSound(p);
                p.sendSystemMessage(Component.literal("No active pet summoned!").withStyle(ChatFormatting.RED));
                return;
            }
            PetStorage.PetRecord active = activeOpt.get();
            PetType type = PetRegistry.getOrDefault(active.petTypeId());
            Rarity baseRarity = Optional.ofNullable(Rarity.fromName(active.rarity())).orElse(type.lowestRarity());
            double maxXp = PetLeveling.getTotalXpForLevel(type, baseRarity, type.maxLevel());
            storage.addOrReplacePet(active.withXp(maxXp));
            profile.markDirty();
            StatPipeline.invalidate(p.getUUID());
            PetEntityManager.syncPlayer(p);
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(),
                    SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.4f);
            open(p);
        });

        gui.setSlot(32, MenuIcons.button(
                Items.POPPY,
                "Give Kat Flowers & Bouquet",
                ChatFormatting.RED,
                List.of(
                        MenuIcons.plain("Grants 5x Kat Flower (-1d) and", ChatFormatting.GRAY),
                        MenuIcons.plain("2x Kat Bouquet (-5d) for Kat.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to receive!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            ItemStack flowers = ItemRegistry.createStack("KAT_FLOWER");
            flowers.setCount(5);
            ItemStack bouquets = ItemRegistry.createStack("KAT_BOUQUET");
            bouquets.setCount(2);
            DropDelivery.giveOrDrop(p, flowers);
            DropDelivery.giveOrDrop(p, bouquets);
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(),
                    SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.3f);
        });

        gui.setSlot(33, MenuIcons.button(
                Items.BONE,
                "Open Pets Menu & Kat",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.plain("Left-Click: Open /pets", ChatFormatting.YELLOW),
                        MenuIcons.plain("Right-Click: Open Kat Pet Sitter", ChatFormatting.AQUA)
                )
        ), (p, s, action) -> {
            MenuIcons.playClickSound(p);
            if (action == ServerGui.ClickAction.RIGHT) {
                KatGui.open(p);
            } else {
                PetsGui.open(p);
            }
        });

        MenuIcons.addNavigationRow(gui, 5, "Centauri", CentauriGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openPetOptions(ServerPlayer player, PetType type, Rarity selectedRarity, int selectedLevel) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        Rarity rarity = type.supportsRarity(selectedRarity) ? selectedRarity : type.highestRarity();
        int level = Math.clamp(selectedLevel, 1, type.maxLevel());
        double xp = PetLeveling.getTotalXpForLevel(type, rarity, level);
        PetStorage.PetRecord preview = new PetStorage.PetRecord("opt_" + type.id(), type.id(), rarity.name(), xp, Optional.empty());

        ServerGui gui = new ServerGui(6, Component.literal("Centauri - Pet Options"));

        gui.setSlot(4, MenuIcons.texturedHead(
                type.textureHash(),
                1,
                PetLoreBuilder.buildDisplayName(preview, false),
                PetLoreBuilder.buildMenuLore(preview, profile, false, false, false),
                false
        ));

        // Rarity selector row
        List<Rarity> rarities = type.validRarities();
        int startCol = Math.max(1, 4 - rarities.size() / 2);
        for (int i = 0; i < rarities.size() && startCol + i < 8; i++) {
            Rarity r = rarities.get(i);
            boolean active = r == rarity;
            gui.setSlot(18 + startCol + i, MenuIcons.button(
                    active ? Items.DYE.lime() : Items.DYE.gray(),
                    MenuIcons.text(r.getDisplayName(), r.getColor()),
                    List.of(active
                            ? MenuIcons.plain("Selected rarity", ChatFormatting.GREEN)
                            : MenuIcons.plain("Click to select", ChatFormatting.YELLOW)),
                    active
            ), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                openPetOptions(p, type, r, level);
            });
        }

        // Level input & Spawn buttons
        gui.setSlot(29, MenuIcons.button(
                Items.OAK_SIGN,
                "Level: " + level,
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.plain("Left-Click: Enter exact level (1-" + type.maxLevel() + ")", ChatFormatting.YELLOW),
                        MenuIcons.plain("Right-Click: Toggle Lvl 1 / " + type.maxLevel(), ChatFormatting.AQUA)
                )
        ), (p, s, action) -> {
            if (action == ServerGui.ClickAction.RIGHT) {
                MenuIcons.playClickSound(p);
                openPetOptions(p, type, rarity, level == type.maxLevel() ? 1 : type.maxLevel());
                return;
            }
            MenuIcons.playClickSound(p);
            ServerSignInput.open(p, "", "^^^^^^^^^^^^^^^", "Enter pet level", "1 - " + type.maxLevel(), input -> {
                int nextLvl = level;
                if (input != null && !input.isBlank()) {
                    try {
                        nextLvl = Math.clamp(Integer.parseInt(input.trim()), 1, type.maxLevel());
                    } catch (NumberFormatException ex) {
                        MenuIcons.playErrorSound(p);
                    }
                }
                openPetOptions(p, type, rarity, nextLvl);
            });
        });

        gui.setSlot(31, MenuIcons.button(
                Items.BONE,
                "Add to Pet Menu",
                ChatFormatting.GREEN,
                List.of(MenuIcons.plain("Adds directly to your /pets menu.", ChatFormatting.YELLOW))
        ), (p, s, a) -> {
            grantPetToStorage(p, type, rarity, level);
            openPetOptions(p, type, rarity, level);
        });

        gui.setSlot(33, MenuIcons.button(
                Items.CHEST,
                "Give as Pet Item",
                ChatFormatting.GOLD,
                List.of(MenuIcons.plain("Gives the Pet Item to your inventory.", ChatFormatting.YELLOW))
        ), (p, s, a) -> {
            PetStorage.PetRecord rec = new PetStorage.PetRecord(
                    UUID.randomUUID().toString(), type.id(), rarity.name(), xp, Optional.empty()
            );
            DropDelivery.giveOrDrop(p, PetItemStackHelper.toItemStack(rec, profile));
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(),
                    SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.3f);
        });

        MenuIcons.addNavigationRow(gui, 5, "Centauri - Pets", CentauriPetsGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static void grantPetToStorage(ServerPlayer player, PetType type, Rarity rarity, int level) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();
        double xp = PetLeveling.getTotalXpForLevel(type, rarity, level);
        PetStorage.PetRecord rec = new PetStorage.PetRecord(
                UUID.randomUUID().toString(), type.id(), rarity.name(), xp, Optional.empty()
        );
        if (!storage.addPet(rec)) {
            MenuIcons.playErrorSound(player);
            player.sendSystemMessage(Component.literal("Your Pets menu is full! Giving as item instead.")
                    .withStyle(ChatFormatting.YELLOW));
            DropDelivery.giveOrDrop(player, PetItemStackHelper.toItemStack(rec, profile));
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
