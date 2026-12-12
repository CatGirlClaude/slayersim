package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.pets.KatUpgradeRegistry;
import catgirlclaude.slayersim.pets.PetEntityManager;
import catgirlclaude.slayersim.pets.PetItemStackHelper;
import catgirlclaude.slayersim.pets.PetLeveling;
import catgirlclaude.slayersim.pets.PetLoreBuilder;
import catgirlclaude.slayersim.pets.PetRegistry;
import catgirlclaude.slayersim.pets.PetStatCalculator;
import catgirlclaude.slayersim.pets.PetType;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.world.DropDelivery;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hypixel SkyBlock "Pet Sitter" (Kat) GUI (6x9) supporting Pet Menu selection,
 * inventory Pet Item staging, level-discounted rarity upgrades, real-time waiting,
 * and Kat Flower (-1 day) / Kat Bouquet (-5 days) time skipping.
 */
public final class KatGui {

    private record Selection(String storagePetId, int invSlotIndex) {
    }

    private static final int[] PICKER_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private static final Map<UUID, Selection> SELECTIONS = new ConcurrentHashMap<>();

    private KatGui() {
    }

    public static void onInteractNpc(ServerPlayer player) {
        if (player == null) {
            return;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();
        Optional<PetStorage.KatUpgrade> upgradeOpt = storage.getActiveKatUpgrade();
        if (upgradeOpt.isPresent()) {
            long now = System.currentTimeMillis();
            PetStorage.KatUpgrade upgrade = upgradeOpt.get();
            if (!upgrade.isComplete(now)) {
                ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
                String heldId = ItemRegistry.resolveItemId(held);
                if ("KAT_FLOWER".equals(heldId) || "KAT_BOUQUET".equals(heldId)) {
                    applySkipConsumable(player, profile, storage, upgrade, held, heldId);
                }
            }
        }
        open(player);
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();
        long now = System.currentTimeMillis();

        Optional<PetStorage.KatUpgrade> activeUpgradeOpt = storage.getActiveKatUpgrade();
        if (activeUpgradeOpt.isPresent()) {
            PetStorage.KatUpgrade upgrade = activeUpgradeOpt.get();
            if (upgrade.isComplete(now)) {
                openReadyToClaim(player, profile, storage, upgrade);
            } else {
                openInProgress(player, profile, storage, upgrade, now);
            }
            return;
        }

        openSelectAndUpgrade(player, profile, storage);
    }

    private static void openSelectAndUpgrade(ServerPlayer player, SkyblockProfile profile, PetStorage storage) {
        ServerGui gui = new ServerGui(6, Component.literal("Pet Sitter"));
        gui.fillEmpty(ServerGui.glassPaneFiller());

        Selection sel = SELECTIONS.get(player.getUUID());
        PetStorage.PetRecord selectedRecord = resolveSelectedRecord(player, storage, sel);
        if (selectedRecord == null && sel != null) {
            SELECTIONS.remove(player.getUUID());
            sel = null;
        }

        gui.setSlot(4, MenuIcons.button(
                Items.BONE,
                "Kat - Pet Sitter",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.plain("Upgrade your pet's rarity using", ChatFormatting.GRAY),
                        MenuIcons.plain("coins, materials, and time!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Higher level pets receive up to a", ChatFormatting.GRAY),
                        MenuIcons.line(MenuIcons.text("30%", ChatFormatting.GREEN), MenuIcons.text(" coin cost discount!", ChatFormatting.GRAY))
                )
        ));

        gui.setSlot(29, MenuIcons.button(
                Items.BOOK,
                "Select from Pet Menu",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Pick an upgradeable pet directly", ChatFormatting.GRAY),
                        MenuIcons.plain("from your Pets menu.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to browse!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            openPetMenuPicker(p);
        });

        if (selectedRecord == null) {
            gui.setSlot(13, MenuIcons.button(
                    Items.STAINED_GLASS_PANE.lightGray(),
                    "No Pet Selected",
                    ChatFormatting.YELLOW,
                    List.of(
                            MenuIcons.plain("Click a Pet Item in your inventory", ChatFormatting.GRAY),
                            MenuIcons.plain("or click \"Select from Pet Menu\"!", ChatFormatting.GRAY)
                    )
            ));
            gui.setSlot(15, MenuIcons.button(
                    Items.DYE.gray(),
                    "Upgraded Preview",
                    ChatFormatting.GRAY,
                    List.of(MenuIcons.plain("Select a pet to preview its upgrade.", ChatFormatting.GRAY))
            ));
            gui.setSlot(31, MenuIcons.button(
                    Items.ANVIL,
                    "Upgrade Pet",
                    ChatFormatting.RED,
                    List.of(MenuIcons.plain("Select a pet first!", ChatFormatting.GRAY))
            ));
        } else {
            PetType type = PetRegistry.getOrDefault(selectedRecord.petTypeId());
            Rarity fromRarity = Optional.ofNullable(Rarity.fromName(selectedRecord.rarity())).orElse(type.lowestRarity());
            int currentLevel = PetLeveling.getLevelForXp(type, fromRarity, selectedRecord.xp());
            KatUpgradeRegistry.KatUpgradeSpec spec = KatUpgradeRegistry.getUpgrade(type.id(), fromRarity);

            List<Component> currentLore = new ArrayList<>(PetLoreBuilder.buildMenuLore(
                    selectedRecord, profile, false, false, false));
            currentLore.add(Component.empty());
            currentLore.add(MenuIcons.plain("Click to clear selection!", ChatFormatting.RED));
            gui.setSlot(13, MenuIcons.texturedHead(
                    type.textureHash(),
                    1,
                    PetLoreBuilder.buildDisplayName(selectedRecord, false),
                    currentLore,
                    false
            ), (p, s, a) -> {
                SELECTIONS.remove(p.getUUID());
                MenuIcons.playClickSound(p);
                open(p);
            });

            if (spec == null) {
                gui.setSlot(15, MenuIcons.button(
                        Items.BARRIER,
                        "Max Rarity Reached",
                        ChatFormatting.RED,
                        List.of(MenuIcons.plain("This pet cannot be upgraded further at Kat!", ChatFormatting.GRAY))
                ));
                gui.setSlot(31, MenuIcons.button(
                        Items.ANVIL,
                        "Cannot Upgrade",
                        ChatFormatting.RED,
                        List.of(MenuIcons.plain("Already at maximum Kat rarity.", ChatFormatting.GRAY))
                ));
            } else {
                PetStorage.PetRecord previewRecord = selectedRecord.withRarity(spec.toRarity().name());
                gui.setSlot(15, MenuIcons.texturedHead(
                        type.textureHash(),
                        1,
                        PetLoreBuilder.buildDisplayName(previewRecord, false),
                        PetLoreBuilder.buildMenuLore(previewRecord, profile, false, false, false),
                        true
                ));

                long coinsCost = spec.discountedCoins(currentLevel);
                boolean hasCoins = profile.getPurse() >= coinsCost;
                boolean hasMats = hasAllMaterials(player, spec.materials());
                boolean canStart = hasCoins && hasMats;

                List<Component> btnLore = new ArrayList<>();
                btnLore.add(MenuIcons.line(
                        MenuIcons.text("Upgrade: ", ChatFormatting.GRAY),
                        MenuIcons.text(fromRarity.getDisplayName(), fromRarity.getColor()),
                        MenuIcons.text(" " + SkyblockIcons.ARROW_RIGHT + " ", ChatFormatting.GRAY),
                        MenuIcons.text(spec.toRarity().getDisplayName(), spec.toRarity().getColor())
                ));
                btnLore.add(MenuIcons.kv("Duration", KatUpgradeRegistry.formatDuration(spec.durationMs()), ChatFormatting.AQUA));
                btnLore.add(Component.empty());
                btnLore.add(MenuIcons.plain("Cost:", ChatFormatting.GRAY));
                btnLore.add(MenuIcons.line(
                        MenuIcons.text(hasCoins ? SkyblockIcons.CHECK + " " : SkyblockIcons.CROSS + " ",
                                hasCoins ? ChatFormatting.GREEN : ChatFormatting.RED),
                        MenuIcons.text(String.format(Locale.ROOT, "%,d Coins", coinsCost), ChatFormatting.GOLD),
                        MenuIcons.text(" (-" + String.format(Locale.ROOT, "%.1f%%", 0.3 * Math.clamp(currentLevel, 1, 100)) + " lvl discount)", ChatFormatting.DARK_GRAY)
                ));
                for (KatUpgradeRegistry.Ingredient ing : spec.materials()) {
                    int owned = countInventoryItem(player, ing.itemId());
                    boolean ok = owned >= ing.count();
                    SkyblockItem itemDef = ItemRegistry.get(ing.itemId());
                    String itemName = itemDef != null ? itemDef.getDisplayName() : ing.itemId();
                    ChatFormatting itemColor = itemDef != null ? itemDef.getBaseRarity().getColor() : ChatFormatting.WHITE;
                    btnLore.add(MenuIcons.line(
                            MenuIcons.text(ok ? SkyblockIcons.CHECK + " " : SkyblockIcons.CROSS + " ",
                                    ok ? ChatFormatting.GREEN : ChatFormatting.RED),
                            MenuIcons.text(ing.count() + "x ", ChatFormatting.GRAY),
                            MenuIcons.text(itemName, itemColor),
                            MenuIcons.text(" (" + owned + "/" + ing.count() + ")", ok ? ChatFormatting.GREEN : ChatFormatting.RED)
                    ));
                }
                btnLore.add(Component.empty());
                btnLore.add(canStart
                        ? MenuIcons.plain("Click to start upgrade!", ChatFormatting.YELLOW)
                        : MenuIcons.plain("Missing coins or materials!", ChatFormatting.RED));

                Selection finalSel = sel;
                gui.setSlot(31, MenuIcons.button(
                        canStart ? Items.EMERALD_BLOCK : Items.REDSTONE_BLOCK,
                        MenuIcons.text("Start Pet Upgrade", canStart ? ChatFormatting.GREEN : ChatFormatting.RED),
                        btnLore,
                        canStart
                ), (p, s, a) -> startUpgrade(p, finalSel, spec, coinsCost));
            }
        }

        MenuIcons.addNavigationRow(gui, 5, false);
        gui.setPlayerInventoryClickHandler((p, invIndex, clickedStack, action) -> {
            PetStorage.PetRecord rec = PetItemStackHelper.fromItemStack(clickedStack);
            if (rec != null) {
                SELECTIONS.put(p.getUUID(), new Selection(null, invIndex));
                MenuIcons.playClickSound(p);
                open(p);
            }
        });
        gui.open(player);
    }

    private static void openPetMenuPicker(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();

        List<PetStorage.PetRecord> upgradeable = storage.getOwnedPets().stream()
                .filter(p -> {
                    PetType t = PetRegistry.get(p.petTypeId());
                    Rarity r = Rarity.fromName(p.rarity());
                    return t != null && r != null && KatUpgradeRegistry.hasUpgrade(t, r);
                })
                .toList();

        ServerGui gui = new ServerGui(6, Component.literal("Kat - Select Pet"));
        gui.fillBorder(ServerGui.glassPaneFiller());

        gui.setSlot(4, MenuIcons.button(
                Items.BONE,
                "Select a Pet",
                ChatFormatting.GREEN,
                List.of(MenuIcons.plain("Click any upgradeable pet below.", ChatFormatting.GRAY))
        ));

        if (upgradeable.isEmpty()) {
            gui.setSlot(22, MenuIcons.button(
                    Items.BARRIER,
                    "No Upgradeable Pets",
                    ChatFormatting.RED,
                    List.of(MenuIcons.plain("None of your stored pets can be upgraded at Kat.", ChatFormatting.GRAY))
            ));
        } else {
            for (int i = 0; i < Math.min(upgradeable.size(), PICKER_SLOTS.length); i++) {
                PetStorage.PetRecord pet = upgradeable.get(i);
                PetType type = PetRegistry.getOrDefault(pet.petTypeId());
                List<Component> lore = new ArrayList<>(PetLoreBuilder.buildMenuLore(pet, profile, false, false, false));
                lore.add(Component.empty());
                lore.add(MenuIcons.plain("Click to select for Kat!", ChatFormatting.YELLOW));
                gui.setSlot(PICKER_SLOTS[i], MenuIcons.texturedHead(
                        type.textureHash(),
                        1,
                        PetLoreBuilder.buildDisplayName(pet, true),
                        lore,
                        false
                ), (p, s, a) -> {
                    SELECTIONS.put(p.getUUID(), new Selection(pet.id(), -1));
                    MenuIcons.playClickSound(p);
                    open(p);
                });
            }
        }

        MenuIcons.addNavigationRow(gui, 5, "Pet Sitter", KatGui::open);
        gui.open(player);
    }

    private static void openInProgress(
            ServerPlayer player,
            SkyblockProfile profile,
            PetStorage storage,
            PetStorage.KatUpgrade upgrade,
            long now
    ) {
        ServerGui gui = new ServerGui(6, Component.literal("Pet Sitter"));
        gui.fillEmpty(ServerGui.glassPaneFiller());

        PetType type = PetRegistry.getOrDefault(upgrade.pet().petTypeId());
        Rarity fromRarity = Optional.ofNullable(Rarity.fromName(upgrade.pet().rarity())).orElse(type.lowestRarity());
        Rarity targetRarity = Optional.ofNullable(Rarity.fromName(upgrade.targetRarity())).orElse(type.highestRarity());
        long remainingMs = upgrade.remainingMs(now);

        gui.setSlot(4, MenuIcons.button(
                Items.BONE,
                "Kat - Pet Sitter",
                ChatFormatting.AQUA,
                List.of(MenuIcons.plain("Your pet is currently being upgraded!", ChatFormatting.GRAY))
        ));

        gui.setSlot(13, MenuIcons.texturedHead(
                type.textureHash(),
                1,
                PetLoreBuilder.buildDisplayName(upgrade.pet(), false),
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Upgrading: ", ChatFormatting.GRAY),
                                MenuIcons.text(fromRarity.getDisplayName(), fromRarity.getColor()),
                                MenuIcons.text(" " + SkyblockIcons.ARROW_RIGHT + " ", ChatFormatting.GRAY),
                                MenuIcons.text(targetRarity.getDisplayName(), targetRarity.getColor())
                        ),
                        Component.empty(),
                        MenuIcons.kv("Time Remaining", KatUpgradeRegistry.formatDuration(remainingMs), ChatFormatting.AQUA)
                ),
                true
        ));

        int flowers = countInventoryItem(player, "KAT_FLOWER");
        gui.setSlot(29, MenuIcons.button(
                Items.POPPY,
                MenuIcons.text("Use Kat Flower", ChatFormatting.RED),
                List.of(
                        MenuIcons.line(MenuIcons.text("Skips ", ChatFormatting.GRAY), MenuIcons.text("1 real-life day", ChatFormatting.BLUE), MenuIcons.text(" of wait time.", ChatFormatting.GRAY)),
                        Component.empty(),
                        MenuIcons.kv("In Inventory", Integer.toString(flowers), flowers > 0 ? ChatFormatting.GREEN : ChatFormatting.RED),
                        Component.empty(),
                        flowers > 0
                                ? MenuIcons.plain("Click to skip 1 day!", ChatFormatting.YELLOW)
                                : MenuIcons.plain("Requires a Kat Flower!", ChatFormatting.RED)
                ),
                flowers > 0
        ), (p, s, a) -> {
            ItemStack found = findFirstInventoryItem(p, "KAT_FLOWER");
            if (found.isEmpty()) {
                MenuIcons.playErrorSound(p);
                p.sendSystemMessage(Component.literal("You don't have a Kat Flower!").withStyle(ChatFormatting.RED));
                return;
            }
            applySkipConsumable(p, profile, storage, upgrade, found, "KAT_FLOWER");
            open(p);
        });

        gui.setSlot(31, MenuIcons.button(
                Items.CLOCK,
                "Refresh Timer",
                ChatFormatting.YELLOW,
                List.of(
                        MenuIcons.kv("Time Remaining", KatUpgradeRegistry.formatDuration(remainingMs), ChatFormatting.AQUA),
                        Component.empty(),
                        MenuIcons.plain("Click to refresh!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            open(p);
        });

        int bouquets = countInventoryItem(player, "KAT_BOUQUET");
        gui.setSlot(33, MenuIcons.button(
                Items.ROSE_BUSH,
                MenuIcons.text("Use Kat Bouquet", ChatFormatting.RED),
                List.of(
                        MenuIcons.line(MenuIcons.text("Skips ", ChatFormatting.GRAY), MenuIcons.text("5 real-life days", ChatFormatting.BLUE), MenuIcons.text(" of wait time.", ChatFormatting.GRAY)),
                        Component.empty(),
                        MenuIcons.kv("In Inventory", Integer.toString(bouquets), bouquets > 0 ? ChatFormatting.GREEN : ChatFormatting.RED),
                        Component.empty(),
                        bouquets > 0
                                ? MenuIcons.plain("Click to skip 5 days!", ChatFormatting.YELLOW)
                                : MenuIcons.plain("Requires a Kat Bouquet!", ChatFormatting.RED)
                ),
                bouquets > 0
        ), (p, s, a) -> {
            ItemStack found = findFirstInventoryItem(p, "KAT_BOUQUET");
            if (found.isEmpty()) {
                MenuIcons.playErrorSound(p);
                p.sendSystemMessage(Component.literal("You don't have a Kat Bouquet!").withStyle(ChatFormatting.RED));
                return;
            }
            applySkipConsumable(p, profile, storage, upgrade, found, "KAT_BOUQUET");
            open(p);
        });

        MenuIcons.addNavigationRow(gui, 5, false);
        gui.setPlayerInventoryClickHandler((p, invIndex, clickedStack, action) -> {
            String id = ItemRegistry.resolveItemId(clickedStack);
            if ("KAT_FLOWER".equals(id) || "KAT_BOUQUET".equals(id)) {
                applySkipConsumable(p, profile, storage, upgrade, clickedStack, id);
                open(p);
            }
        });
        gui.open(player);
    }

    private static void openReadyToClaim(
            ServerPlayer player,
            SkyblockProfile profile,
            PetStorage storage,
            PetStorage.KatUpgrade upgrade
    ) {
        ServerGui gui = new ServerGui(6, Component.literal("Pet Sitter"));
        gui.fillEmpty(ServerGui.glassPaneFiller());

        PetStorage.PetRecord upgraded = upgrade.pet().withRarity(upgrade.targetRarity());
        PetType type = PetRegistry.getOrDefault(upgraded.petTypeId());
        Rarity targetRarity = Optional.ofNullable(Rarity.fromName(upgraded.rarity())).orElse(type.highestRarity());

        gui.setSlot(4, MenuIcons.button(
                Items.BONE,
                "Kat - Pet Sitter",
                ChatFormatting.AQUA,
                List.of(MenuIcons.plain("Your pet upgrade is complete!", ChatFormatting.GREEN))
        ));

        gui.setSlot(13, MenuIcons.texturedHead(
                type.textureHash(),
                1,
                PetLoreBuilder.buildDisplayName(upgraded, false),
                PetLoreBuilder.buildMenuLore(upgraded, profile, false, false, false),
                true
        ));

        gui.setSlot(31, MenuIcons.button(
                Items.EMERALD_BLOCK,
                MenuIcons.text("Claim Upgraded Pet!", ChatFormatting.GREEN),
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Receive ", ChatFormatting.GRAY),
                                MenuIcons.text(type.displayName(), targetRarity.getColor()),
                                MenuIcons.text(" (" + targetRarity.getDisplayName() + ")", targetRarity.getColor())
                        ),
                        Component.empty(),
                        MenuIcons.plain("Click to claim!", ChatFormatting.YELLOW)
                ),
                true
        ), (p, s, a) -> {
            storage.clearKatUpgrade();
            if (storage.hasSpace()) {
                storage.addPet(upgraded);
            } else {
                ItemStack asItem = PetItemStackHelper.toItemStack(upgraded, profile);
                DropDelivery.giveOrDrop(p, asItem);
            }
            profile.markDirty();
            StatPipeline.invalidate(p.getUUID());
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(),
                    SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.3f);
            p.sendSystemMessage(Component.literal("Kat finished upgrading your ")
                    .withStyle(ChatFormatting.GREEN)
                    .append(Component.literal(type.displayName()).withStyle(targetRarity.getColor()))
                    .append(Component.literal("!").withStyle(ChatFormatting.GREEN)));
            open(p);
        });

        MenuIcons.addNavigationRow(gui, 5, false);
        gui.open(player);
    }

    private static void startUpgrade(
            ServerPlayer player,
            Selection sel,
            KatUpgradeRegistry.KatUpgradeSpec spec,
            long coinsCost
    ) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();
        if (storage.getActiveKatUpgrade().isPresent()) {
            MenuIcons.playErrorSound(player);
            open(player);
            return;
        }
        PetStorage.PetRecord record = resolveSelectedRecord(player, storage, sel);
        if (record == null) {
            MenuIcons.playErrorSound(player);
            open(player);
            return;
        }
        if (profile.getPurse() < coinsCost) {
            MenuIcons.playErrorSound(player);
            player.sendSystemMessage(Component.literal("You don't have enough coins!").withStyle(ChatFormatting.RED));
            return;
        }
        if (!hasAllMaterials(player, spec.materials())) {
            MenuIcons.playErrorSound(player);
            player.sendSystemMessage(Component.literal("You don't have the required materials!").withStyle(ChatFormatting.RED));
            return;
        }

        // Deduct coins & materials
        profile.setPurse(profile.getPurse() - coinsCost);
        for (KatUpgradeRegistry.Ingredient ing : spec.materials()) {
            consumeInventoryItem(player, ing.itemId(), ing.count());
        }

        // Remove pet from source
        if (sel.storagePetId() != null) {
            storage.removePet(sel.storagePetId());
            PetEntityManager.syncPlayer(player);
        } else {
            ItemStack slotStack = player.getInventory().getItem(sel.invSlotIndex());
            slotStack.shrink(1);
            player.getInventory().setChanged();
        }

        SELECTIONS.remove(player.getUUID());
        long now = System.currentTimeMillis();
        storage.setKatUpgrade(new PetStorage.KatUpgrade(
                record,
                spec.toRarity().name(),
                now,
                now + spec.durationMs(),
                spec.durationMs()
        ));
        profile.markDirty();
        StatPipeline.invalidate(player.getUUID());

        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.2f);
        player.sendSystemMessage(Component.literal("Kat started upgrading your ")
                .withStyle(ChatFormatting.GREEN)
                .append(Component.literal(PetRegistry.getOrDefault(record.petTypeId()).displayName())
                        .withStyle(spec.toRarity().getColor()))
                .append(Component.literal("!").withStyle(ChatFormatting.GREEN)));
        open(player);
    }

    private static void applySkipConsumable(
            ServerPlayer player,
            SkyblockProfile profile,
            PetStorage storage,
            PetStorage.KatUpgrade upgrade,
            ItemStack stack,
            String itemId
    ) {
        boolean bouquet = "KAT_BOUQUET".equals(itemId);
        long skipMs = bouquet ? KatUpgradeRegistry.KAT_BOUQUET_SKIP_MS : KatUpgradeRegistry.KAT_FLOWER_SKIP_MS;
        String label = bouquet ? "Kat Bouquet" : "Kat Flower";
        String daysText = bouquet ? "5 days" : "1 day";

        stack.shrink(1);
        player.getInventory().setChanged();

        PetStorage.KatUpgrade next = upgrade.skipMs(skipMs);
        storage.setKatUpgrade(next);
        profile.markDirty();

        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.6f);
        if (next.isComplete(System.currentTimeMillis())) {
            player.sendSystemMessage(Component.literal("Gave Kat a " + label + "! Your pet upgrade is now ready to claim!")
                    .withStyle(ChatFormatting.GREEN));
        } else {
            player.sendSystemMessage(Component.literal("Gave Kat a " + label + "! Skipped " + daysText + " of wait time.")
                    .withStyle(ChatFormatting.GREEN));
        }
    }

    private static PetStorage.PetRecord resolveSelectedRecord(ServerPlayer player, PetStorage storage, Selection sel) {
        if (sel == null) {
            return null;
        }
        if (sel.storagePetId() != null) {
            return storage.findPet(sel.storagePetId()).orElse(null);
        }
        if (sel.invSlotIndex() >= 0 && sel.invSlotIndex() < player.getInventory().getContainerSize()) {
            return PetItemStackHelper.fromItemStack(player.getInventory().getItem(sel.invSlotIndex()));
        }
        return null;
    }

    private static int countInventoryItem(ServerPlayer player, String itemId) {
        Inventory inv = player.getInventory();
        int total = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && itemId.equalsIgnoreCase(ItemRegistry.resolveItemId(stack))) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static ItemStack findFirstInventoryItem(ServerPlayer player, String itemId) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && itemId.equalsIgnoreCase(ItemRegistry.resolveItemId(stack))) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean hasAllMaterials(ServerPlayer player, List<KatUpgradeRegistry.Ingredient> ingredients) {
        for (KatUpgradeRegistry.Ingredient ing : ingredients) {
            if (countInventoryItem(player, ing.itemId()) < ing.count()) {
                return false;
            }
        }
        return true;
    }

    private static void consumeInventoryItem(ServerPlayer player, String itemId, int count) {
        int remaining = count;
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && itemId.equalsIgnoreCase(ItemRegistry.resolveItemId(stack))) {
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
            }
        }
        inv.setChanged();
    }
}
