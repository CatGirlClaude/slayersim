package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.npc.NpcManager;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import catgirlclaude.slayersim.world.IslandProtectionManager;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles right-clicking converted Pet Items (adds to Pets Menu) and right-clicking directly on
 * a player's summoned pet with a Pet Item (equips the Pet Item).
 */
public final class PetInteractionHandler {

    private static final Map<UUID, Long> LAST_ACTION_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_ENTITY_INTERACT_TICK = new ConcurrentHashMap<>();

    private PetInteractionHandler() {
    }

    public static void clearPlayer(UUID playerId) {
        if (playerId != null) {
            LAST_ACTION_TICK.remove(playerId);
            LAST_ENTITY_INTERACT_TICK.remove(playerId);
        }
    }

    public static void register() {
        UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            if (hand != InteractionHand.MAIN_HAND) {
                return InteractionResult.PASS;
            }
            if (level.isClientSide()) {
                return InteractionResult.PASS;
            }
            if (!(player instanceof ServerPlayer sp) || sp.containerMenu != sp.inventoryMenu) {
                return InteractionResult.PASS;
            }
            UUID ownerId = PetEntityManager.getPetOwner(entity);
            if (ownerId == null) {
                return InteractionResult.PASS;
            }
            long tick = currentTick(sp);
            LAST_ENTITY_INTERACT_TICK.put(sp.getUUID(), tick);
            if (!ownerId.equals(sp.getUUID())) {
                return InteractionResult.CONSUME;
            }
            ItemStack held = sp.getItemInHand(hand);
            PetStorage.PetRecord convertedPet = PetItemStackHelper.fromItemStack(held);
            if (convertedPet != null) {
                LAST_ACTION_TICK.put(sp.getUUID(), tick);
                addConvertedPetToMenu(sp, held, convertedPet);
                return InteractionResult.CONSUME;
            }
            String itemId = ItemRegistry.resolveItemId(held);
            PetItemType petItem = PetItemRegistry.get(itemId);
            if (petItem != null) {
                LAST_ACTION_TICK.put(sp.getUUID(), tick);
                applyPetItemToActivePet(sp, held, petItem);
                return InteractionResult.CONSUME;
            }
            return InteractionResult.CONSUME;
        });

        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            if (hand != InteractionHand.MAIN_HAND) {
                return InteractionResult.PASS;
            }
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide()) {
                return isHandledItem(stack) ? InteractionResult.CONSUME : InteractionResult.PASS;
            }
            if (!(player instanceof ServerPlayer sp)
                    || NpcManager.wasInteractedThisTick(sp)
                    || wasPetEntityInteractedThisTick(sp)
                    || sp.containerMenu != sp.inventoryMenu) {
                return InteractionResult.PASS;
            }
            if (isHandledItem(stack)) {
                IslandProtectionManager.resyncProtectedPlace(sp, level, hitResult.getBlockPos(), hitResult.getDirection());
                long tick = currentTick(sp);
                if (!wasActionThisTick(sp, tick)) {
                    LAST_ACTION_TICK.put(sp.getUUID(), tick);
                    handleRightClick(sp, stack);
                }
                sp.inventoryMenu.sendAllDataToRemote();
                return InteractionResult.CONSUME;
            }
            return InteractionResult.PASS;
        });

        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.PASS;
            }
            if (NpcManager.wasInteractedThisTick(sp)
                    || wasPetEntityInteractedThisTick(sp)
                    || sp.containerMenu != sp.inventoryMenu) {
                return InteractionResult.PASS;
            }
            ItemStack stack = sp.getItemInHand(hand);
            if (!isHandledItem(stack)) {
                return InteractionResult.PASS;
            }
            long tick = currentTick(sp);
            if (!wasActionThisTick(sp, tick)) {
                LAST_ACTION_TICK.put(sp.getUUID(), tick);
                handleRightClick(sp, stack);
            }
            sp.inventoryMenu.sendAllDataToRemote();
            return InteractionResult.CONSUME;
        });
    }

    private static boolean isHandledItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return PetItemStackHelper.fromItemStack(stack) != null
                || PetItemRegistry.get(ItemRegistry.resolveItemId(stack)) != null;
    }

    private static long currentTick(ServerPlayer player) {
        return player.level().getServer() != null ? player.level().getServer().getTickCount() : 0L;
    }

    private static boolean wasActionThisTick(ServerPlayer player, long tick) {
        Long prev = LAST_ACTION_TICK.get(player.getUUID());
        return prev != null && prev == tick;
    }

    private static boolean wasPetEntityInteractedThisTick(ServerPlayer player) {
        Long prev = LAST_ENTITY_INTERACT_TICK.get(player.getUUID());
        return prev != null && prev == currentTick(player);
    }

    public static boolean handleRightClick(ServerPlayer player, ItemStack stack) {
        if (player == null || stack == null || stack.isEmpty()) {
            return false;
        }
        // 1. Converted Pet Item -> Add to PetStorage
        PetStorage.PetRecord petRecord = PetItemStackHelper.fromItemStack(stack);
        if (petRecord != null) {
            return addConvertedPetToMenu(player, stack, petRecord);
        }

        // 2. Pet Item -> Must click on the summoned pet entity instead of air/blocks
        String itemId = ItemRegistry.resolveItemId(stack);
        PetItemType petItem = PetItemRegistry.get(itemId);
        if (petItem != null) {
            notifyClickOnPetRequired(player);
            return true;
        }
        return false;
    }

    public static boolean addConvertedPetToMenu(ServerPlayer player, ItemStack stack, PetStorage.PetRecord petRecord) {
        if (player == null || stack == null || stack.isEmpty() || petRecord == null) {
            return false;
        }
        PetType type = PetRegistry.get(petRecord.petTypeId());
        if (type == null) {
            MenuIcons.playErrorSound(player);
            player.sendSystemMessage(Component.literal("Unknown pet type: " + petRecord.petTypeId())
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();
        if (!storage.addPet(petRecord)) {
            MenuIcons.playErrorSound(player);
            player.sendSystemMessage(Component.literal("Your Pets menu is full! (" + storage.getMaxPetSlots() + " max)")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        Rarity effective = PetStatCalculator.computeEffectiveRarity(petRecord);
        int level = PetLeveling.getLevelForXp(type,
                Optional.ofNullable(Rarity.fromName(petRecord.rarity())).orElse(type.lowestRarity()),
                petRecord.xp());

        profile.markDirty();
        stack.shrink(1);
        player.getInventory().setChanged();
        player.inventoryMenu.sendAllDataToRemote();

        player.level().playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS,
                0.7f, 1.3f
        );
        player.sendSystemMessage(Component.literal("Successfully added ")
                .withStyle(ChatFormatting.GREEN)
                .append(Component.literal("[Lvl " + level + "] ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(type.displayName()).withStyle(effective.getColor()))
                .append(Component.literal(" to your pet menu!").withStyle(ChatFormatting.GREEN)));
        return true;
    }

    private static void notifyClickOnPetRequired(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();
        if (storage.getActivePet().isEmpty()) {
            MenuIcons.playErrorSound(player);
            player.sendSystemMessage(Component.literal("You must have a pet summoned to apply a Pet Item!")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        if (storage.getVisibilityMode() == PetStorage.PetVisibilityMode.HIDE_ALL) {
            MenuIcons.playErrorSound(player);
            player.sendSystemMessage(Component.literal("Your pets are hidden! Show your pet in /pets and right-click on it to apply this Pet Item!")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        player.sendSystemMessage(Component.literal("Right-click directly on your summoned pet to give it this Pet Item!")
                .withStyle(ChatFormatting.YELLOW));
    }

    public static boolean applyPetItemToActivePet(ServerPlayer player, ItemStack stack, PetItemType petItem) {
        if (player == null || stack == null || stack.isEmpty() || petItem == null) {
            return false;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();
        Optional<PetStorage.PetRecord> activeOpt = storage.getActivePet();
        if (activeOpt.isEmpty()) {
            MenuIcons.playErrorSound(player);
            player.sendSystemMessage(Component.literal("You must have a pet summoned to apply a Pet Item!")
                    .withStyle(ChatFormatting.RED));
            return true;
        }

        PetStorage.PetRecord active = activeOpt.get();
        PetType type = PetRegistry.getOrDefault(active.petTypeId());
        storage.addOrReplacePet(active.withHeldItem(Optional.of(petItem.id())));
        profile.markDirty();
        StatPipeline.invalidate(player.getUUID());
        PetEntityManager.syncPlayer(player);
        stack.shrink(1);
        player.getInventory().setChanged();
        player.inventoryMenu.sendAllDataToRemote();

        player.level().playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.ANVIL_USE,
                SoundSource.PLAYERS,
                0.6f, 1.4f
        );
        player.sendSystemMessage(Component.literal("Your ")
                .withStyle(ChatFormatting.GREEN)
                .append(Component.literal(type.displayName()).withStyle(PetStatCalculator.computeEffectiveRarity(active).getColor()))
                .append(Component.literal(" is now holding ").withStyle(ChatFormatting.GREEN))
                .append(Component.literal(petItem.displayName()).withStyle(petItem.rarity().getColor()))
                .append(Component.literal("!").withStyle(ChatFormatting.GREEN)));
        return true;
    }
}
