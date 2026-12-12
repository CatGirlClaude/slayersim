package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.npc.NpcManager;
import catgirlclaude.slayersim.stats.StatPipeline;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/**
 * Handles right-clicking converted Pet Items (adds to Pets Menu) and Pet Items
 * (equips onto the currently active pet).
 */
public final class PetInteractionHandler {

    private PetInteractionHandler() {
    }

    public static void register() {
        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.PASS;
            }
            if (NpcManager.wasInteractedThisTick(sp) || sp.containerMenu != sp.inventoryMenu) {
                return InteractionResult.PASS;
            }
            return handleRightClick(sp, sp.getItemInHand(hand)) ? InteractionResult.CONSUME : InteractionResult.PASS;
        });

        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.PASS;
            }
            if (NpcManager.wasInteractedThisTick(sp) || sp.containerMenu != sp.inventoryMenu) {
                return InteractionResult.PASS;
            }
            return handleRightClick(sp, sp.getItemInHand(hand)) ? InteractionResult.CONSUME : InteractionResult.PASS;
        });
    }

    public static boolean handleRightClick(ServerPlayer player, ItemStack stack) {
        if (player == null || stack == null || stack.isEmpty()) {
            return false;
        }
        // 1. Converted Pet Item -> Add to PetStorage
        PetStorage.PetRecord petRecord = PetItemStackHelper.fromItemStack(stack);
        if (petRecord != null) {
            SkyblockProfile profile = ProfileManager.getProfile(player);
            PetStorage storage = profile.getPetStorage();
            if (!storage.hasSpace()) {
                player.sendSystemMessage(Component.literal("Your Pets menu is full! (" + storage.getMaxPetSlots() + " max)")
                        .withStyle(ChatFormatting.RED));
                return true;
            }
            PetType type = PetRegistry.getOrDefault(petRecord.petTypeId());
            Rarity effective = PetStatCalculator.computeEffectiveRarity(petRecord);
            int level = PetLeveling.getLevelForXp(type,
                    Optional.ofNullable(Rarity.fromName(petRecord.rarity())).orElse(type.lowestRarity()),
                    petRecord.xp());

            storage.addPet(petRecord);
            profile.markDirty();
            stack.shrink(1);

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

        // 2. Pet Item -> Equip onto active pet
        String itemId = ItemRegistry.resolveItemId(stack);
        PetItemType petItem = PetItemRegistry.get(itemId);
        if (petItem != null) {
            return applyPetItemToActivePet(player, stack, petItem);
        }
        return false;
    }

    public static boolean applyPetItemToActivePet(ServerPlayer player, ItemStack stack, PetItemType petItem) {
        if (player == null || stack == null || stack.isEmpty() || petItem == null) {
            return false;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();
        Optional<PetStorage.PetRecord> activeOpt = storage.getActivePet();
        if (activeOpt.isEmpty()) {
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
