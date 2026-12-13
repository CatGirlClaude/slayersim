package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.combat.ShortbowManager;
import catgirlclaude.slayersim.npc.NpcManager;
import catgirlclaude.slayersim.pets.PetEntityManager;
import catgirlclaude.slayersim.pets.PetItemStackHelper;
import catgirlclaude.slayersim.ui.menu.SkyblockMenuItem;
import catgirlclaude.slayersim.world.IslandProtectionManager;
import catgirlclaude.slayersim.world.SkyblockWorldScope;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Locale;
import java.util.Set;

/**
 * Prevents accidental placement, consumption, or vanilla world/entity use of enchanted,
 * custom, and non-placeable SkyBlock items while ensuring custom helmets equip cleanly.
 */
public final class SkyblockItemUseGuard {

    private static final Set<String> CUSTOM_COMMON_NON_VANILLA_IDS = Set.of(
            "AUTO_SMELTER",
            "CADUCOUS_STEM",
            "CARPENTRY_BENCH",
            "GLACITE",
            "HALF_EATEN_CARROT",
            "HARD_GLASS",
            "HARD_STONE",
            "MIRRORED_STICK",
            "MIRRORED_STRING",
            "MIRRORED_WOOD",
            "MOONFLOWER",
            "SMALL_ENCHANTED_CHEST",
            "STONE_BRIDGE",
            "WILD_ROSE",
            "WILTED_BERBERIS"
    );

    private static final Set<String> ALLOWED_HOE_USE_ON_IDS = Set.of(
            "WOOD_HOE",
            "ROOKIE_HOE"
    );

    private static Equippable customHelmetEquippable;

    private SkyblockItemUseGuard() {
    }

    /**
     * Returns the shared {@link Equippable} component applied to custom block/skull helmets
     * (initialized lazily so unit tests can load policy predicates before MC bootstrap).
     */
    public static Equippable customHelmetEquippable() {
        if (customHelmetEquippable == null) {
            customHelmetEquippable = Equippable.builder(EquipmentSlot.HEAD)
                    .setEquipSound(SoundEvents.ARMOR_EQUIP_GENERIC)
                    .setSwappable(true)
                    .setDispensable(false)
                    .setDamageOnHurt(false)
                    .build();
        }
        return customHelmetEquippable;
    }

    public static boolean hasCustomUpgrades(ItemData data) {
        return data != null && (data.recombobulated()
                || data.reforge() != null
                || !data.enchants().isEmpty()
                || data.potatoBooks() > 0
                || data.artOfWar()
                || !data.gemstones().isEmpty());
    }

    public static boolean isPlainVanillaEquivalent(ItemStack stack) {
        ItemDef def = resolveDef(stack);
        return def != null && isPlainVanillaEquivalent(def);
    }

    public static boolean isPlainVanillaEquivalent(ItemDef def) {
        if (def == null || def.item() == null) {
            return false;
        }
        SkyblockItem item = def.item();
        ItemCategory cat = item.getCategory();
        if (cat != ItemCategory.MATERIAL && cat != ItemCategory.MISC) {
            return false;
        }
        if (item instanceof AbilityItem
                || item instanceof WearableItem
                || item instanceof WeaponItem
                || item instanceof BowItem
                || item instanceof DeployableItem) {
            return false;
        }
        if (item.hasGlint()) {
            return false;
        }
        String id = item.getSkyblockId().toUpperCase(Locale.ROOT);
        if (id.startsWith("ENCHANTED_")) {
            return false;
        }
        if (item.getBaseRarity() != Rarity.COMMON) {
            return false;
        }
        if (item.getVanillaItem() == Items.PLAYER_HEAD || item.getSkullTextureHash() != null) {
            return false;
        }
        if (item.getItemModelId() != null) {
            return false;
        }
        if (CUSTOM_COMMON_NON_VANILLA_IDS.contains(id)) {
            return false;
        }
        return !hasCustomUpgrades(def.data());
    }

    public static boolean shouldEquipArmorOnBlockClick(ItemStack stack) {
        ItemDef def = resolveDef(stack);
        return def != null && shouldEquipArmorOnBlockClick(def);
    }

    public static boolean shouldEquipArmorOnBlockClick(ItemDef def) {
        return def != null
                && def.item() != null
                && def.item().getCategory().isArmor()
                && def.item().getVanillaItem() instanceof BlockItem;
    }

    public static boolean blocksVanillaUseOn(ItemStack stack) {
        if (PetItemStackHelper.isPetItemStack(stack)) {
            return true;
        }
        ItemDef def = resolveDef(stack);
        return def != null && blocksVanillaUseOn(def);
    }

    public static boolean blocksVanillaUseOn(ItemDef def) {
        if (def == null || def.item() == null) {
            return false;
        }
        if (isPlainVanillaEquivalent(def)) {
            return false;
        }
        String id = def.item().getSkyblockId().toUpperCase(Locale.ROOT);
        if (ALLOWED_HOE_USE_ON_IDS.contains(id)) {
            return false;
        }
        if (def.item().getCategory().isArmor() && !(def.item().getVanillaItem() instanceof BlockItem)) {
            return false;
        }
        return true;
    }

    public static boolean blocksBlockMutationWithItem(ItemStack stack) {
        if (PetItemStackHelper.isPetItemStack(stack)) {
            return true;
        }
        ItemDef def = resolveDef(stack);
        return def != null && blocksBlockMutationWithItem(def);
    }

    public static boolean blocksBlockMutationWithItem(ItemDef def) {
        if (def == null || def.item() == null) {
            return false;
        }
        if (isPlainVanillaEquivalent(def)) {
            return false;
        }
        String id = def.item().getSkyblockId().toUpperCase(Locale.ROOT);
        return !ALLOWED_HOE_USE_ON_IDS.contains(id);
    }

    public static boolean blocksVanillaUse(ItemStack stack) {
        ItemDef def = resolveDef(stack);
        return def != null && blocksVanillaUse(def);
    }

    public static boolean blocksVanillaUse(ItemDef def) {
        if (def == null || def.item() == null) {
            return false;
        }
        if (isPlainVanillaEquivalent(def)) {
            return false;
        }
        SkyblockItem item = def.item();
        if (item.getCategory().isArmor()) {
            return false;
        }
        if (item.getCategory() == ItemCategory.BOW) {
            return false;
        }
        if (!item.hasGlint() && item.getVanillaItem() instanceof FishingRodItem) {
            return false;
        }
        return true;
    }

    public static boolean blocksEntityUse(ItemStack stack) {
        ItemDef def = resolveDef(stack);
        return def != null && blocksEntityUse(def);
    }

    public static boolean blocksEntityUse(ItemDef def) {
        if (def == null || def.item() == null) {
            return false;
        }
        return !isPlainVanillaEquivalent(def);
    }

    public static boolean allowsVanillaEquippable(ItemStack stack) {
        ItemDef def = resolveDef(stack);
        return def == null || allowsVanillaEquippable(def);
    }

    public static boolean allowsVanillaEquippable(ItemDef def) {
        return def == null
                || def.item() == null
                || def.item().getCategory().isArmor()
                || isPlainVanillaEquivalent(def);
    }

    public static boolean requiresCustomHelmetEquippable(ItemDef def, Equippable existing) {
        return def != null
                && def.item() != null
                && def.item().getCategory() == ItemCategory.HELMET
                && (existing == null || existing.slot() != EquipmentSlot.HEAD || !existing.swappable());
    }

    public static boolean tryEquipArmor(ServerPlayer player, InteractionHand hand, ItemStack stack) {
        if (player == null || hand == null || stack == null || stack.isEmpty()) {
            return false;
        }
        ItemLoreBuilder.syncItemUseComponents(stack);
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable == null || !equippable.swappable()) {
            return false;
        }
        InteractionResult result = equippable.swapWithEquipmentSlot(stack, player);
        if (result instanceof InteractionResult.Success success && success.heldItemTransformedTo() != null) {
            player.setItemInHand(hand, success.heldItemTransformedTo());
        }
        player.inventoryMenu.sendAllDataToRemote();
        return result.consumesAction();
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            if (!SkyblockWorldScope.isActive() || player.isSpectator()) {
                return InteractionResult.PASS;
            }
            ItemStack stack = player.getItemInHand(hand);
            if (stack.isEmpty() || SkyblockMenuItem.isMenuStar(stack)) {
                return InteractionResult.PASS;
            }
            if (PetItemStackHelper.isPetItemStack(stack)) {
                if (hand == InteractionHand.MAIN_HAND) {
                    return InteractionResult.PASS;
                }
                if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                    IslandProtectionManager.resyncProtectedPlace(sp, level, hitResult.getBlockPos(), hitResult.getDirection());
                }
                return InteractionResult.FAIL;
            }
            ItemDef def = ItemRegistry.resolve(stack);
            if (def == null) {
                return InteractionResult.PASS;
            }
            if (hand == InteractionHand.MAIN_HAND
                    && (def.item().getCategory() == ItemCategory.PET_ITEM
                    || AbilityDispatcher.hasRightClickAbility(def, player.isShiftKeyDown())
                    || ShortbowManager.isShortbow(def))) {
                return InteractionResult.PASS;
            }
            BlockPos pos = hitResult.getBlockPos();
            BlockState state = level.getBlockState(pos);
            if (!player.isShiftKeyDown() && IslandProtectionManager.isAllowedProtectedBlockInteraction(level, pos, state)) {
                return InteractionResult.PASS;
            }
            boolean mutatingBlock = !player.isShiftKeyDown()
                    && IslandProtectionManager.isMutatingInteractiveBlock(state.getBlock());
            if (shouldEquipArmorOnBlockClick(def)) {
                if (level.isClientSide()) {
                    return InteractionResult.CONSUME;
                }
                if (player instanceof ServerPlayer sp) {
                    if (mutatingBlock) {
                        IslandProtectionManager.resyncProtectedPlace(sp, level, pos, hitResult.getDirection());
                    }
                    tryEquipArmor(sp, hand, stack);
                    return InteractionResult.CONSUME;
                }
                return InteractionResult.PASS;
            }
            if (mutatingBlock && blocksBlockMutationWithItem(def)) {
                if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                    IslandProtectionManager.resyncProtectedPlace(sp, level, pos, hitResult.getDirection());
                }
                return InteractionResult.FAIL;
            }
            if (blocksVanillaUseOn(def)) {
                if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                    IslandProtectionManager.resyncProtectedPlace(sp, level, pos, hitResult.getDirection());
                }
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });

        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (!SkyblockWorldScope.isActive() || player.isSpectator()) {
                return InteractionResult.PASS;
            }
            ItemStack stack = player.getItemInHand(hand);
            if (stack.isEmpty() || SkyblockMenuItem.isMenuStar(stack)) {
                return InteractionResult.PASS;
            }
            if (PetItemStackHelper.isPetItemStack(stack)) {
                if (hand == InteractionHand.MAIN_HAND) {
                    return InteractionResult.PASS;
                }
                if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                    sp.inventoryMenu.sendAllDataToRemote();
                }
                return InteractionResult.FAIL;
            }
            ItemDef def = ItemRegistry.resolve(stack);
            if (def == null) {
                return InteractionResult.PASS;
            }
            if (hand == InteractionHand.MAIN_HAND
                    && (def.item().getCategory() == ItemCategory.PET_ITEM
                    || AbilityDispatcher.hasRightClickAbility(def, player.isShiftKeyDown())
                    || ShortbowManager.isShortbow(def))) {
                return InteractionResult.PASS;
            }
            if (blocksVanillaUse(def)) {
                if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                    sp.inventoryMenu.sendAllDataToRemote();
                }
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });

        UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            if (!SkyblockWorldScope.isActive() || player.isSpectator()) {
                return InteractionResult.PASS;
            }
            if (entity == null
                    || NpcManager.isNpc(entity)
                    || PetEntityManager.getPetOwner(entity) != null
                    || entity instanceof ArmorStand
                    || entity instanceof Mannequin
                    || entity instanceof Player
                    || !(entity instanceof LivingEntity)) {
                return InteractionResult.PASS;
            }
            ItemStack stack = player.getItemInHand(hand);
            ItemDef def = ItemRegistry.resolve(stack);
            if (blocksEntityUse(def)) {
                if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                    sp.inventoryMenu.sendAllDataToRemote();
                }
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });
    }

    private static ItemDef resolveDef(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        return ItemRegistry.resolve(stack);
    }
}
