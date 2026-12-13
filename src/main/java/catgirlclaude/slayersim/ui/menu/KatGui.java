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
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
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
 * Hypixel SkyBlock "Pet Sitter" (Kat) GUI (5x9, 45 slots):
 * <ul>
 *     <li>Slot 13: Empty pet staging slot (or staged/upgrading/claimable Pet Item).</li>
 *     <li>Slot 22: Context-sensitive action button (Upgrade Pet / Clock / Claim Pet!).</li>
 *     <li>Slot 40: Close button.</li>
 * </ul>
 * Uses {@link PlayerMaterials} for Sack-aware material verification &amp; consumption,
 * and {@link InventoryHelper} so claimed/returned pets never drop on full inventory.
 */
public final class KatGui {

    public static final int ROWS = 5;
    public static final int SLOT_PET = 13;
    public static final int SLOT_ACTION = 22;
    public static final int SLOT_CLOSE = 40;

    private static final Map<UUID, ItemStack> STAGED_PETS = new ConcurrentHashMap<>();

    private KatGui() {
    }

    public static void returnStagedPet(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ItemStack staged = STAGED_PETS.remove(player.getUUID());
        if (staged != null && !staged.isEmpty()) {
            // Player closing GUI expects staged pet back in inventory (if somehow full, avoid dropping on disconnect)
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
        gui.setCloseHandler(KatGui::returnStagedPet);

        ItemStack staged = STAGED_PETS.get(player.getUUID());
        PetStorage.PetRecord stagedRecord = staged == null ? null : PetItemStackHelper.fromItemStack(staged);
        if (staged != null && stagedRecord == null) {
            STAGED_PETS.remove(player.getUUID());
            staged = null;
        }

        if (stagedRecord == null) {
            // Slot 13 open empty pet slot matching vanilla Kat GUI
            gui.setSlot(SLOT_PET, ItemStack.EMPTY, (p, s, a) -> MenuIcons.playClickSound(p));

            gui.setSlot(SLOT_ACTION, MenuIcons.button(
                    Items.BONE,
                    "Upgrade Pet",
                    ChatFormatting.GREEN,
                    List.of(
                            MenuIcons.plain("Give Kat a pet to upgrade its rarity!", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.plain("Convert a pet to an item in /pets,", ChatFormatting.GRAY),
                            MenuIcons.plain("then click it in your inventory!", ChatFormatting.YELLOW)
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
                    return;
                }
                MenuIcons.playClickSound(p);
                open(p);
            });

            if (spec == null) {
                gui.setSlot(SLOT_ACTION, MenuIcons.button(
                        Items.BARRIER,
                        "Cannot Upgrade Pet",
                        ChatFormatting.RED,
                        List.of(
                                MenuIcons.plain("This pet is already at its maximum", ChatFormatting.GRAY),
                                MenuIcons.plain("Kat upgrade rarity!", ChatFormatting.GRAY)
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

                List<Component> lore = new ArrayList<>();
                lore.add(MenuIcons.line(
                        MenuIcons.text("Upgrade: ", ChatFormatting.GRAY),
                        MenuIcons.text(fromRarity.getDisplayName(), fromRarity.getColor()),
                        MenuIcons.text(" " + SkyblockIcons.ARROW_RIGHT + " ", ChatFormatting.GRAY),
                        MenuIcons.text(spec.toRarity().getDisplayName(), spec.toRarity().getColor())
                ));
                lore.add(MenuIcons.kv("Duration", KatUpgradeRegistry.formatDuration(spec.durationMs()), ChatFormatting.AQUA));
                lore.add(Component.empty());
                lore.add(MenuIcons.plain("Cost:", ChatFormatting.GRAY));
                lore.add(MenuIcons.line(
                        MenuIcons.text(hasCoins ? SkyblockIcons.CHECK + " " : SkyblockIcons.CROSS + " ",
                                hasCoins ? ChatFormatting.GREEN : ChatFormatting.RED),
                        MenuIcons.text(String.format(Locale.ROOT, "%,d Coins", coinsCost), ChatFormatting.GOLD),
                        MenuIcons.text(" (-" + String.format(Locale.ROOT, "%.1f%%", 0.3 * Math.clamp(currentLevel, 1, 100)) + " lvl discount)", ChatFormatting.DARK_GRAY)
                ));
                for (KatUpgradeRegistry.Ingredient ing : spec.materials()) {
                    PlayerMaterials.MaterialAvailability avail = PlayerMaterials.inspect(player, profile, ing.itemId());
                    boolean ok = avail.total() >= ing.count();
                    SkyblockItem itemDef = ItemRegistry.get(ing.itemId());
                    String itemName = itemDef != null ? itemDef.getDisplayName() : ing.itemId();
                    ChatFormatting itemColor = itemDef != null ? itemDef.getBaseRarity().getColor() : ChatFormatting.WHITE;

                    String sourceNote = avail.inSacks() > 0L
                            ? " (" + MenuIcons.formatCompactNumber(avail.total()) + "/" + ing.count() + ", Sacks: " + MenuIcons.formatCompactNumber(avail.inSacks()) + ")"
                            : " (" + MenuIcons.formatCompactNumber(avail.total()) + "/" + ing.count() + ")";

                    lore.add(MenuIcons.line(
                            MenuIcons.text(ok ? SkyblockIcons.CHECK + " " : SkyblockIcons.CROSS + " ",
                                    ok ? ChatFormatting.GREEN : ChatFormatting.RED),
                            MenuIcons.text(ing.count() + "x ", ChatFormatting.GRAY),
                            MenuIcons.text(itemName, itemColor),
                            MenuIcons.text(sourceNote, ok ? ChatFormatting.GREEN : ChatFormatting.RED)
                    ));
                }
                lore.add(Component.empty());
                lore.add(canStart
                        ? MenuIcons.plain("Click to upgrade!", ChatFormatting.YELLOW)
                        : MenuIcons.plain("Missing coins or materials!", ChatFormatting.RED));

                gui.setSlot(SLOT_ACTION, MenuIcons.button(
                        Items.ANVIL,
                        MenuIcons.text("Upgrade Pet", canStart ? ChatFormatting.GREEN : ChatFormatting.RED),
                        lore,
                        canStart
                ), (p, s, a) -> startStagedUpgrade(p, spec, coinsCost, ingredients));
            }
        }

        gui.setSlot(SLOT_CLOSE, MenuIcons.closeButton(), (p, s, a) -> p.closeContainer());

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
            if (previousStaged != null && !previousStaged.isEmpty()) {
                p.getInventory().add(previousStaged);
            }
            p.getInventory().setChanged();
            p.inventoryMenu.sendAllDataToRemote();
            MenuIcons.playClickSound(p);
            open(p);
        });

        gui.open(player);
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

        gui.setSlot(SLOT_PET, MenuIcons.texturedHead(
                type.textureHashFor(upgrade.pet()),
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

        gui.setSlot(SLOT_ACTION, MenuIcons.button(
                Items.CLOCK,
                "Kat is Taking Care of Your Pet!",
                ChatFormatting.YELLOW,
                List.of(
                        MenuIcons.kv("Time Remaining", KatUpgradeRegistry.formatDuration(remainingMs), ChatFormatting.AQUA),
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

        gui.setSlot(SLOT_CLOSE, MenuIcons.closeButton(), (p, s, a) -> p.closeContainer());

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
            p.sendSystemMessage(Component.literal("Kat finished upgrading your ")
                    .withStyle(ChatFormatting.GREEN)
                    .append(Component.literal(type.displayName()).withStyle(targetRarity.getColor()))
                    .append(Component.literal("!").withStyle(ChatFormatting.GREEN)));
            open(p);
        };

        gui.setSlot(SLOT_PET, MenuIcons.texturedHead(
                type.textureHashFor(upgraded),
                1,
                PetLoreBuilder.buildDisplayName(upgraded, false),
                claimLore,
                true
        ), claimHandler);

        gui.setSlot(SLOT_ACTION, MenuIcons.button(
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
        ), claimHandler);

        gui.setSlot(SLOT_CLOSE, MenuIcons.closeButton(), (p, s, a) -> p.closeContainer());
        gui.open(player);
    }

    private static void startStagedUpgrade(
            ServerPlayer player,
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
            player.sendSystemMessage(Component.literal("You don't have the required materials!").withStyle(ChatFormatting.RED));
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
}
