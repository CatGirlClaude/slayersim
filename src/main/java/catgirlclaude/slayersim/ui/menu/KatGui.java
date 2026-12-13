package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.InventoryHelper;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.PlayerMaterials;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.pets.KatUpgradeRegistry;
import catgirlclaude.slayersim.pets.PetItemStackHelper;
import catgirlclaude.slayersim.pets.PetLeveling;
import catgirlclaude.slayersim.pets.PetLoreBuilder;
import catgirlclaude.slayersim.pets.PetRegistry;
import catgirlclaude.slayersim.pets.PetType;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hypixel SkyBlock "Pet Sitter" (Kat) GUI matching {@code reference/guis/kat petsitter/}:
 * <ul>
 *     <li>Main menu ({@code Pet Sitter}, 5x9): black stained glass pane background,
 *     slot 13 empty/staged/active pet slot, slot 22 status/action button
 *     ({@code Pet Sitter} / {@code Hire Kat} / {@code Error!} / progress / claim),
 *     slot 40 {@code Close}.</li>
 *     <li>Confirmation menu ({@code Confirm Hiring Kat}, 3x9): empty background,
 *     slot 11 {@code Confirm} (green terracotta) with warning lore, slot 15 {@code Cancel} (red terracotta).</li>
 * </ul>
 * Uses {@link PlayerMaterials} for Sack-aware material verification &amp; consumption,
 * and {@link InventoryHelper} so claimed/returned pets never drop on full inventory.
 */
public final class KatGui {

    public static final int ROWS = 5;
    public static final int SLOT_PET = 13;
    public static final int SLOT_ACTION = 22;
    public static final int SLOT_CLOSE = 40;

    public static final int CONFIRM_ROWS = 3;
    public static final int SLOT_CONFIRM = 11;
    public static final int SLOT_CANCEL = 15;

    private static final int HIRE_KAT_WRAP_WIDTH = 38;

    private static final Map<UUID, ItemStack> STAGED_PETS = new ConcurrentHashMap<>();
    private static final Set<UUID> TRANSITIONING_TO_CONFIRM = ConcurrentHashMap.newKeySet();

    private record StyledWord(String word, ChatFormatting color) {
    }

    private KatGui() {
    }

    public static void returnStagedPet(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ItemStack staged = STAGED_PETS.remove(player.getUUID());
        if (staged != null && !staged.isEmpty()) {
            // Player closing GUI expects staged pet back in inventory (if full, avoid dropping)
            if (!InventoryHelper.tryGive(player, staged)) {
                SkyblockProfile profile = ProfileManager.getProfile(player);
                PetStorage.PetRecord rec = PetItemStackHelper.fromItemStack(staged);
                if (rec != null && profile.getPetStorage().addPet(rec)) {
                    profile.markDirty();
                    player.sendSystemMessage(Component.literal("Returned your staged pet to /pets!")
                            .withStyle(ChatFormatting.YELLOW));
                }
            }
        }
    }

    public static void clearAllSessions(MinecraftServer server) {
        if (server != null) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                returnStagedPet(player);
            }
        }
        STAGED_PETS.clear();
        TRANSITIONING_TO_CONFIRM.clear();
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
            returnStagedPet(player);
            PetStorage.KatUpgrade upgrade = activeUpgradeOpt.get();
            if (upgrade.isComplete(now)) {
                openReadyToClaim(player, profile, storage, upgrade);
            } else {
                openInProgress(player, profile, storage, upgrade, now);
            }
            return;
        }

        openIdleOrStaged(player, profile);
    }

    private static void openIdleOrStaged(ServerPlayer player, SkyblockProfile profile) {
        ServerGui gui = new ServerGui(ROWS, Component.literal("Pet Sitter"));
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.setCloseHandler(p -> {
            if (!TRANSITIONING_TO_CONFIRM.remove(p.getUUID())) {
                returnStagedPet(p);
            }
        });

        ItemStack staged = STAGED_PETS.get(player.getUUID());
        PetStorage.PetRecord stagedRecord = staged == null ? null : PetItemStackHelper.fromItemStack(staged);
        if (staged != null && stagedRecord == null) {
            STAGED_PETS.remove(player.getUUID());
            staged = null;
        }

        if (stagedRecord == null) {
            // Slot 13 open empty pet slot matching Pet Sitter GUI
            gui.setSlot(SLOT_PET, ItemStack.EMPTY, (p, s, a) -> MenuIcons.playClickSound(p));

            gui.setSlot(SLOT_ACTION, MenuIcons.button(
                    Items.DYED_TERRACOTTA.red(),
                    "Pet Sitter",
                    ChatFormatting.YELLOW,
                    List.of(
                            MenuIcons.plain("Place a pet above for Kat to take", ChatFormatting.GRAY),
                            MenuIcons.plain("care of!", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.line(
                                    MenuIcons.text("After some time, your pet ", ChatFormatting.GRAY),
                                    MenuIcons.text("Rarity ", ChatFormatting.BLUE),
                                    MenuIcons.text("will", ChatFormatting.GRAY)
                            ),
                            MenuIcons.plain("be upgraded!", ChatFormatting.GRAY)
                    )
            ), (p, s, a) -> MenuIcons.playErrorSound(p));
        } else {
            PetType type = PetRegistry.getOrDefault(stagedRecord.petTypeId());
            Rarity fromRarity = Optional.ofNullable(Rarity.fromName(stagedRecord.rarity())).orElse(type.lowestRarity());
            int currentLevel = PetLeveling.getLevelForXp(type, fromRarity, stagedRecord.xp());
            KatUpgradeRegistry.KatUpgradeSpec spec = KatUpgradeRegistry.getUpgrade(type.id(), fromRarity);

            ItemStack preview = PetItemStackHelper.toItemStack(stagedRecord, profile);
            gui.setSlot(SLOT_PET, preview, (p, s, a) -> {
                ItemStack removed = STAGED_PETS.remove(p.getUUID());
                if (removed != null && !removed.isEmpty() && !InventoryHelper.tryGive(p, removed)) {
                    // Put back in staging if inventory couldn't accept it
                    STAGED_PETS.put(p.getUUID(), removed);
                    MenuIcons.playErrorSound(p);
                    return;
                }
                MenuIcons.playClickSound(p);
                open(p);
            });

            if (spec == null) {
                gui.setSlot(SLOT_ACTION, MenuIcons.button(
                        Items.BARRIER,
                        "Error!",
                        ChatFormatting.RED,
                        List.of(
                                MenuIcons.plain("The rarity of this pet cannot be", ChatFormatting.RED),
                                MenuIcons.plain("upgraded any further!", ChatFormatting.RED)
                        )
                ), (p, s, a) -> MenuIcons.playErrorSound(p));
            } else {
                long coinsCost = spec.discountedCoins(currentLevel);
                List<PlayerMaterials.Ingredient> ingredients = spec.materials().stream()
                        .map(ing -> new PlayerMaterials.Ingredient(ing.itemId(), ing.count()))
                        .toList();
                boolean hasCoins = profile.getPurse() >= coinsCost;
                boolean hasMats = PlayerMaterials.hasAll(player, profile, ingredients);
                boolean canStart = hasCoins && hasMats;

                Item buttonItem = canStart ? Items.DYED_TERRACOTTA.green() : Items.DYED_TERRACOTTA.red();
                List<Component> lore = buildHireKatLore(
                        type.displayName(),
                        fromRarity.getColor(),
                        spec,
                        coinsCost,
                        hasMats,
                        hasCoins
                );

                gui.setSlot(SLOT_ACTION, MenuIcons.button(
                        buttonItem,
                        MenuIcons.plain("Hire Kat", ChatFormatting.GREEN),
                        lore,
                        false
                ), (p, s, a) -> {
                    if (canStart) {
                        MenuIcons.playClickSound(p);
                        openConfirmHiring(p, type, fromRarity, spec, coinsCost, ingredients);
                    } else {
                        MenuIcons.playErrorSound(p);
                        p.sendSystemMessage(Component.literal(
                                !hasMats ? "You don't have the required items!" : "You don't have enough coins!"
                        ).withStyle(ChatFormatting.RED));
                    }
                });
            }
        }

        gui.setSlot(SLOT_CLOSE, MenuIcons.closeButton(), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            p.closeContainer();
        });

        gui.setPlayerInventoryClickHandler((p, invIndex, clickedStack, action) -> {
            PetStorage.PetRecord rec = PetItemStackHelper.fromItemStack(clickedStack);
            if (rec == null) {
                MenuIcons.playErrorSound(p);
                p.sendSystemMessage(Component.literal("Click a converted Pet Item from your inventory!").withStyle(ChatFormatting.RED));
                return;
            }
            ItemStack realStack = p.getInventory().getItem(invIndex);
            if (realStack.isEmpty() || PetItemStackHelper.fromItemStack(realStack) == null) {
                return;
            }
            ItemStack singlePet = realStack.copy();
            singlePet.setCount(1);
            realStack.shrink(1);

            ItemStack previousStaged = STAGED_PETS.put(p.getUUID(), singlePet);
            if (previousStaged != null && !previousStaged.isEmpty() && !InventoryHelper.tryGive(p, previousStaged)) {
                // realStack just shrunk in invIndex, so if invIndex is now empty restore it cleanly; otherwise restore staging
                if (p.getInventory().getItem(invIndex).isEmpty()) {
                    p.getInventory().setItem(invIndex, previousStaged);
                } else {
                    STAGED_PETS.put(p.getUUID(), previousStaged);
                    p.getInventory().setItem(invIndex, singlePet);
                    MenuIcons.playErrorSound(p);
                    return;
                }
            }
            p.getInventory().setChanged();
            p.inventoryMenu.sendAllDataToRemote();
            MenuIcons.playClickSound(p);
            open(p);
        });

        gui.open(player);
    }

    private static void openConfirmHiring(
            ServerPlayer player,
            PetType type,
            Rarity fromRarity,
            KatUpgradeRegistry.KatUpgradeSpec spec,
            long coinsCost,
            List<PlayerMaterials.Ingredient> ingredients
    ) {
        String durationText = KatUpgradeRegistry.formatNaturalDuration(spec.durationMs());
        ServerGui confirmGui = new ServerGui(CONFIRM_ROWS, Component.literal("Confirm Hiring Kat"));
        confirmGui.setCloseHandler(KatGui::returnStagedPet);

        confirmGui.setSlot(SLOT_CONFIRM, MenuIcons.button(
                Items.DYED_TERRACOTTA.green(),
                "Confirm",
                ChatFormatting.GREEN,
                buildConfirmWarningLines(durationText)
        ), (p, s, a) -> startStagedUpgrade(p, type, fromRarity, spec, coinsCost, ingredients));

        confirmGui.setSlot(SLOT_CANCEL, MenuIcons.button(
                Items.DYED_TERRACOTTA.red(),
                "Cancel",
                ChatFormatting.RED,
                List.of()
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            p.closeContainer();
        });

        TRANSITIONING_TO_CONFIRM.add(player.getUUID());
        try {
            confirmGui.open(player);
        } finally {
            TRANSITIONING_TO_CONFIRM.remove(player.getUUID());
        }
    }

    private static void openInProgress(
            ServerPlayer player,
            SkyblockProfile profile,
            PetStorage storage,
            PetStorage.KatUpgrade upgrade,
            long now
    ) {
        ServerGui gui = new ServerGui(ROWS, Component.literal("Pet Sitter"));
        gui.fillEmpty(ServerGui.glassPaneFiller());

        PetType type = PetRegistry.getOrDefault(upgrade.pet().petTypeId());
        Rarity fromRarity = Optional.ofNullable(Rarity.fromName(upgrade.pet().rarity())).orElse(type.lowestRarity());
        Rarity targetRarity = Optional.ofNullable(Rarity.fromName(upgrade.targetRarity())).orElse(type.highestRarity());
        long remainingMs = upgrade.remainingMs(now);
        String remainingText = KatUpgradeRegistry.formatNaturalDuration(remainingMs);

        gui.setSlot(SLOT_PET, MenuIcons.texturedHead(
                type.textureHashFor(upgrade.pet()),
                1,
                PetLoreBuilder.buildDisplayName(upgrade.pet(), false),
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Upgrading: ", ChatFormatting.GRAY),
                                MenuIcons.text(fromRarity.getDisplayName(), fromRarity.getColor()),
                                MenuIcons.text(" \u279c ", ChatFormatting.GRAY),
                                MenuIcons.text(targetRarity.getDisplayName(), targetRarity.getColor())
                        ),
                        Component.empty(),
                        MenuIcons.kv("Time Remaining", remainingText, ChatFormatting.BLUE)
                ),
                true
        ));

        gui.setSlot(SLOT_ACTION, MenuIcons.button(
                Items.CLOCK,
                "Kat is Taking Care of Your Pet!",
                ChatFormatting.YELLOW,
                List.of(
                        MenuIcons.kv("Time Remaining", remainingText, ChatFormatting.BLUE),
                        Component.empty(),
                        MenuIcons.plain("Give Kat a Kat Flower (-1d) or", ChatFormatting.GRAY),
                        MenuIcons.plain("Kat Bouquet (-5d) to skip wait time!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to refresh timer!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            open(p);
        });

        gui.setSlot(SLOT_CLOSE, MenuIcons.closeButton(), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            p.closeContainer();
        });

        gui.setPlayerInventoryClickHandler((p, invIndex, clickedStack, action) -> {
            ItemStack realStack = p.getInventory().getItem(invIndex);
            String id = ItemRegistry.resolveItemId(realStack);
            if ("KAT_FLOWER".equals(id) || "KAT_BOUQUET".equals(id)) {
                applySkipConsumable(p, profile, storage, upgrade, realStack, id);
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
        ServerGui gui = new ServerGui(ROWS, Component.literal("Pet Sitter"));
        gui.fillEmpty(ServerGui.glassPaneFiller());

        PetStorage.PetRecord upgraded = upgrade.pet().withRarity(upgrade.targetRarity());
        PetType type = PetRegistry.getOrDefault(upgraded.petTypeId());
        Rarity targetRarity = Optional.ofNullable(Rarity.fromName(upgraded.rarity())).orElse(type.highestRarity());

        List<Component> claimLore = new ArrayList<>(PetLoreBuilder.buildMenuLore(upgraded, profile, false, false, false));
        claimLore.add(Component.empty());
        claimLore.add(MenuIcons.plain("Click to claim!", ChatFormatting.YELLOW));

        ServerGui.ClickHandler claimHandler = (p, s, a) -> {
            ItemStack asItem = PetItemStackHelper.toItemStack(upgraded, profile);
            if (!InventoryHelper.tryGive(p, asItem)) {
                return;
            }
            storage.clearKatUpgrade();
            profile.markDirty();
            StatPipeline.invalidate(p.getUUID());
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(),
                    SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.3f);
            p.sendSystemMessage(MenuIcons.line(
                    MenuIcons.text("[NPC] Kat", ChatFormatting.YELLOW),
                    MenuIcons.text(": Oh, hey! I was able to upgrade your pet ", ChatFormatting.WHITE),
                    MenuIcons.text(type.displayName(), targetRarity.getColor()),
                    MenuIcons.text(" to ", ChatFormatting.WHITE),
                    MenuIcons.text(targetRarity.getDisplayName(), targetRarity.getColor()),
                    MenuIcons.text(".", ChatFormatting.WHITE)
            ));
            p.closeContainer();
        };

        gui.setSlot(SLOT_PET, MenuIcons.texturedHead(
                type.textureHashFor(upgraded),
                1,
                PetLoreBuilder.buildDisplayName(upgraded, false),
                claimLore,
                true
        ), claimHandler);

        gui.setSlot(SLOT_ACTION, MenuIcons.button(
                Items.DYED_TERRACOTTA.green(),
                MenuIcons.plain("Claim Upgraded Pet!", ChatFormatting.GREEN),
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Receive ", ChatFormatting.GRAY),
                                MenuIcons.text(type.displayName(), targetRarity.getColor()),
                                MenuIcons.text(" (" + targetRarity.getDisplayName() + ")", targetRarity.getColor())
                        ),
                        Component.empty(),
                        MenuIcons.plain("Click to claim!", ChatFormatting.YELLOW)
                ),
                false
        ), claimHandler);

        gui.setSlot(SLOT_CLOSE, MenuIcons.closeButton(), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            p.closeContainer();
        });
        gui.open(player);
    }

    private static void startStagedUpgrade(
            ServerPlayer player,
            PetType type,
            Rarity fromRarity,
            KatUpgradeRegistry.KatUpgradeSpec spec,
            long coinsCost,
            List<PlayerMaterials.Ingredient> ingredients
    ) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();
        if (storage.getActiveKatUpgrade().isPresent()) {
            MenuIcons.playErrorSound(player);
            open(player);
            return;
        }
        ItemStack staged = STAGED_PETS.get(player.getUUID());
        PetStorage.PetRecord record = staged == null ? null : PetItemStackHelper.fromItemStack(staged);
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
        if (!PlayerMaterials.consumeAll(player, profile, ingredients)) {
            MenuIcons.playErrorSound(player);
            player.sendSystemMessage(Component.literal("You don't have the required items!").withStyle(ChatFormatting.RED));
            return;
        }

        profile.setPurse(profile.getPurse() - coinsCost);
        STAGED_PETS.remove(player.getUUID());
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

        String durationText = KatUpgradeRegistry.formatNaturalDuration(spec.durationMs());
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.2f);
        player.sendSystemMessage(MenuIcons.line(
                MenuIcons.text("[NPC] Kat", ChatFormatting.YELLOW),
                MenuIcons.text(": I'll get your ", ChatFormatting.WHITE),
                MenuIcons.text(type.displayName(), fromRarity.getColor()),
                MenuIcons.text(" upgraded to ", ChatFormatting.WHITE),
                MenuIcons.text(spec.toRarity().getDisplayName(), spec.toRarity().getColor()),
                MenuIcons.text(" in no time!", ChatFormatting.WHITE)
        ));
        player.sendSystemMessage(MenuIcons.line(
                MenuIcons.text("[NPC] Kat", ChatFormatting.YELLOW),
                MenuIcons.text(": Come back in ", ChatFormatting.WHITE),
                MenuIcons.text(durationText, ChatFormatting.BLUE),
                MenuIcons.text(" to pick it up!", ChatFormatting.WHITE)
        ));
        player.closeContainer();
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
        player.inventoryMenu.sendAllDataToRemote();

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

    /**
     * Builds the full lore for the {@code Hire Kat} button matching {@code 003}, {@code 006}, and {@code 014}.
     */
    public static List<Component> buildHireKatLore(
            String petDisplayName,
            ChatFormatting petColor,
            KatUpgradeRegistry.KatUpgradeSpec spec,
            long coinsCost,
            boolean hasMats,
            boolean hasCoins
    ) {
        String durationText = KatUpgradeRegistry.formatNaturalDuration(spec.durationMs());
        List<Component> lore = new ArrayList<>(buildHireKatDescriptionLines(petDisplayName, petColor, durationText));
        lore.add(Component.empty());
        lore.add(MenuIcons.plain("Cost", ChatFormatting.GRAY));

        for (KatUpgradeRegistry.Ingredient ing : spec.materials()) {
            SkyblockItem itemDef = ItemRegistry.get(ing.itemId());
            String itemName = itemDef != null ? itemDef.getDisplayName() : ing.itemId();
            ChatFormatting itemColor = itemDef != null ? itemDef.getBaseRarity().getColor() : ChatFormatting.WHITE;
            if (ing.count() > 1) {
                lore.add(MenuIcons.line(
                        MenuIcons.text(itemName + " ", itemColor),
                        MenuIcons.text("x" + ing.count(), ChatFormatting.DARK_GRAY)
                ));
            } else {
                lore.add(MenuIcons.plain(itemName, itemColor));
            }
        }

        if (coinsCost > 0L) {
            lore.add(MenuIcons.plain(String.format(Locale.ROOT, "%,d Coins", coinsCost), ChatFormatting.GOLD));
        }

        lore.add(Component.empty());
        if (hasMats && hasCoins) {
            lore.add(MenuIcons.plain("Click to hire Kat!", ChatFormatting.YELLOW));
        } else if (!hasMats) {
            lore.add(MenuIcons.plain("You don't have the required items!", ChatFormatting.RED));
        } else {
            lore.add(MenuIcons.plain("You don't have enough coins!", ChatFormatting.RED));
        }
        return lore;
    }

    /**
     * Word-wraps {@code "Kat will take care of your <Pet> for <duration> then its rarity will be upgraded!"}
     * at 38 visible characters per line matching Hypixel Kat's GUI captures ({@code 003}, {@code 006}, {@code 014}).
     */
    public static List<Component> buildHireKatDescriptionLines(
            String petDisplayName,
            ChatFormatting petColor,
            String durationText
    ) {
        List<StyledWord> words = new ArrayList<>();
        appendWords(words, "Kat will take care of your", ChatFormatting.GRAY);
        appendWords(words, petDisplayName, petColor);
        appendWords(words, "for", ChatFormatting.GRAY);
        appendWords(words, durationText, ChatFormatting.BLUE);
        appendWords(words, "then its", ChatFormatting.GRAY);
        appendWords(words, "rarity", ChatFormatting.BLUE);
        appendWords(words, "will be upgraded!", ChatFormatting.GRAY);

        List<List<StyledWord>> wrapped = new ArrayList<>();
        List<StyledWord> currentLine = new ArrayList<>();
        int currentLen = 0;

        for (StyledWord sw : words) {
            int addedLen = currentLine.isEmpty() ? sw.word().length() : 1 + sw.word().length();
            if (!currentLine.isEmpty() && currentLen + addedLen > HIRE_KAT_WRAP_WIDTH) {
                wrapped.add(currentLine);
                currentLine = new ArrayList<>();
                currentLen = 0;
            }
            if (!currentLine.isEmpty()) {
                currentLen += 1;
            }
            currentLine.add(sw);
            currentLen += sw.word().length();
        }
        if (!currentLine.isEmpty()) {
            wrapped.add(currentLine);
        }

        List<Component> lines = new ArrayList<>(wrapped.size());
        for (List<StyledWord> lineWords : wrapped) {
            lines.add(renderStyledWordsLine(lineWords));
        }
        return lines;
    }

    /**
     * Builds the 4 red warning lines on the {@code Confirm} button in {@code Confirm Hiring Kat} ({@code 008}).
     */
    public static List<Component> buildConfirmWarningLines(String durationText) {
        return List.of(
                MenuIcons.plain("WARNING: You will not be able to", ChatFormatting.RED),
                MenuIcons.plain("retrieve your pet for " + durationText, ChatFormatting.RED),
                MenuIcons.plain("and its level will change as a result", ChatFormatting.RED),
                MenuIcons.plain("of the rarity upgrade.", ChatFormatting.RED)
        );
    }

    private static void appendWords(List<StyledWord> out, String text, ChatFormatting color) {
        if (text == null || text.isBlank()) {
            return;
        }
        for (String part : text.trim().split("\\s+")) {
            out.add(new StyledWord(part, color));
        }
    }

    private static Component renderStyledWordsLine(List<StyledWord> words) {
        MutableComponent line = MenuIcons.line();
        StringBuilder runText = new StringBuilder();
        ChatFormatting runColor = null;

        for (int i = 0; i < words.size(); i++) {
            StyledWord sw = words.get(i);
            if (runColor == null) {
                runColor = sw.color();
                runText.append(sw.word());
            } else if (sw.color() == runColor) {
                runText.append(' ').append(sw.word());
            } else {
                // Keep separating space on the outgoing run (matches reference SNBT e.g. "Golem " + "for ")
                runText.append(' ');
                line.append(MenuIcons.text(runText.toString(), runColor));
                runText.setLength(0);
                runColor = sw.color();
                runText.append(sw.word());
            }
        }
        if (runColor != null && !runText.isEmpty()) {
            line.append(MenuIcons.text(runText.toString(), runColor));
        }
        return line;
    }
}
