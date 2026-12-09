package catgirlclaude.slayersim.world;

import catgirlclaude.slayersim.Slayersim;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorStandItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.BottleItem;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.EndCrystalItem;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.GlowInkSacItem;
import net.minecraft.world.item.HangingEntityItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.item.InkSacItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SolidBucketItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.AbstractChestBlock;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BeaconBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.CartographyTableBlock;
import net.minecraft.world.level.block.CaveVinesBlock;
import net.minecraft.world.level.block.CaveVinesPlantBlock;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.DaylightDetectorBlock;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DragonEggBlock;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.LoomBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.SmithingTableBlock;
import net.minecraft.world.level.block.StonecutterBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Enforces per-island {@link IslandTag} rules: random tick suppression, farmland decay
 * prevention, and Survival block-edit protection without Adventure mode.
 */
public final class IslandProtectionManager {

    public static final Identifier BLOCK_PROTECTION_MODIFIER_ID = Slayersim.id("island_block_protection");

    private IslandProtectionManager() {
    }

    public static boolean allowsRandomTicks(IslandId island) {
        return island == null || island.hasTag(IslandTag.ALLOW_RANDOM_TICKS);
    }

    public static boolean allowsFarmlandDecay(IslandId island) {
        return island == null || island.hasTag(IslandTag.ALLOW_FARMLAND_DECAY);
    }

    public static boolean allowsBlockEditing(IslandId island) {
        return island == null || island.hasTag(IslandTag.ALLOW_BLOCK_EDITING);
    }

    public static boolean usesOptimisticBlockBreaking(IslandId island) {
        return island != null && !allowsBlockEditing(island) && island.hasTag(IslandTag.OPTIMISTIC_BLOCK_BREAKING);
    }

    public static boolean shouldFreezeBlockBreakSpeed(IslandId island) {
        return island != null && !allowsBlockEditing(island) && !usesOptimisticBlockBreaking(island);
    }

    public static boolean shouldCancelRandomTicks(ServerLevel level) {
        if (!SkyblockWorldScope.isActive() || level == null) {
            return false;
        }
        IslandId island = IslandId.fromDimension(level.dimension());
        return island != null && !allowsRandomTicks(island);
    }

    public static boolean shouldPreventFarmlandDecay(Level level) {
        if (!SkyblockWorldScope.isActive() || level == null) {
            return false;
        }
        IslandId island = IslandId.fromDimension(level.dimension());
        return island != null && !allowsFarmlandDecay(island);
    }

    public static boolean shouldRestrictBlockEditing(ServerPlayer player) {
        if (!SkyblockWorldScope.isActive() || player == null) {
            return false;
        }
        if (player.isCreative() || player.isSpectator()) {
            return false;
        }
        IslandId island = IslandId.fromDimension(player.level().dimension());
        return island != null && !allowsBlockEditing(island);
    }

    public static boolean usesOptimisticBlockBreaking(ServerPlayer player) {
        if (!SkyblockWorldScope.isActive() || player == null || player.isCreative() || player.isSpectator()) {
            return false;
        }
        return usesOptimisticBlockBreaking(IslandId.fromDimension(player.level().dimension()));
    }

    public static boolean shouldFreezeBlockBreakSpeed(ServerPlayer player) {
        return shouldRestrictBlockEditing(player) && !usesOptimisticBlockBreaking(player);
    }

    /**
     * Keeps Survival players on protected islands without {@link IslandTag#OPTIMISTIC_BLOCK_BREAKING}
     * unable to break blocks (including instant-break plants and crops) via
     * {@link Attributes#BLOCK_BREAK_SPEED} = 0 without slowing combat swings.
     */
    public static void syncPlayer(ServerPlayer player) {
        if (player == null) {
            return;
        }
        AttributeInstance attr = player.getAttribute(Attributes.BLOCK_BREAK_SPEED);
        if (attr == null) {
            return;
        }
        if (shouldFreezeBlockBreakSpeed(player)) {
            if (!attr.hasModifier(BLOCK_PROTECTION_MODIFIER_ID)) {
                attr.addOrUpdateTransientModifier(new AttributeModifier(
                        BLOCK_PROTECTION_MODIFIER_ID,
                        -1.0,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                ));
            }
        } else if (attr.hasModifier(BLOCK_PROTECTION_MODIFIER_ID)) {
            attr.removeModifier(BLOCK_PROTECTION_MODIFIER_ID);
        }
    }

    public static void clearPlayer(ServerPlayer player) {
        if (player == null) {
            return;
        }
        AttributeInstance attr = player.getAttribute(Attributes.BLOCK_BREAK_SPEED);
        if (attr != null && attr.hasModifier(BLOCK_PROTECTION_MODIFIER_ID)) {
            attr.removeModifier(BLOCK_PROTECTION_MODIFIER_ID);
        }
    }

    public static boolean isAllowedProtectedBlockInteraction(Level level, BlockPos pos, BlockState state) {
        if (level == null || pos == null || state == null) {
            return false;
        }
        Block block = state.getBlock();
        if (isMutatingInteractiveBlock(block)) {
            return false;
        }
        if (isSafeInteractiveBlock(block)) {
            return true;
        }
        return state.getMenuProvider(level, pos) != null;
    }

    public static boolean isAllowedProtectedBlockInteraction(Block block) {
        if (block == null || isMutatingInteractiveBlock(block)) {
            return false;
        }
        return isSafeInteractiveBlock(block);
    }

    private static boolean isMutatingInteractiveBlock(Block block) {
        return block instanceof SignBlock
                || block instanceof CeilingHangingSignBlock
                || block instanceof WallHangingSignBlock
                || block instanceof BedBlock
                || block instanceof RespawnAnchorBlock
                || block instanceof FlowerPotBlock
                || block instanceof CakeBlock
                || block instanceof CandleBlock
                || block instanceof CandleCakeBlock
                || block instanceof CampfireBlock
                || block instanceof ComposterBlock
                || block instanceof AbstractCauldronBlock
                || block instanceof DragonEggBlock
                || block instanceof SweetBerryBushBlock
                || block instanceof ChiseledBookShelfBlock
                || block instanceof DecoratedPotBlock
                || block instanceof JukeboxBlock
                || block instanceof DiodeBlock
                || block instanceof DaylightDetectorBlock
                || block instanceof LecternBlock
                || block instanceof CaveVinesBlock
                || block instanceof CaveVinesPlantBlock
                || block instanceof BeehiveBlock
                || block instanceof BrushableBlock
                || block instanceof TntBlock;
    }

    private static boolean isSafeInteractiveBlock(Block block) {
        return block instanceof AbstractChestBlock<?>
                || block instanceof ChestBlock
                || block instanceof EnderChestBlock
                || block instanceof BarrelBlock
                || block instanceof ShulkerBoxBlock
                || block instanceof CraftingTableBlock
                || block instanceof AnvilBlock
                || block instanceof EnchantingTableBlock
                || block instanceof AbstractFurnaceBlock
                || block instanceof BrewingStandBlock
                || block instanceof GrindstoneBlock
                || block instanceof StonecutterBlock
                || block instanceof LoomBlock
                || block instanceof SmithingTableBlock
                || block instanceof CartographyTableBlock
                || block instanceof BeaconBlock
                || block instanceof DoorBlock
                || block instanceof TrapDoorBlock
                || block instanceof FenceGateBlock
                || block instanceof ButtonBlock
                || block instanceof LeverBlock
                || block instanceof NoteBlock
                || block instanceof BellBlock;
    }

    public static boolean isWorldModifyingUseOnItem(ItemStack stack) {
        return stack != null && !stack.isEmpty() && isWorldModifyingUseOnItem(stack.getItem());
    }

    public static boolean isWorldModifyingUseOnItem(Item item) {
        return item instanceof BlockItem
                || item instanceof BucketItem
                || item instanceof HoeItem
                || item instanceof ShovelItem
                || item instanceof AxeItem
                || item instanceof FlintAndSteelItem
                || item instanceof FireChargeItem
                || item instanceof BoneMealItem
                || item instanceof HangingEntityItem
                || item instanceof ArmorStandItem
                || item instanceof BoatItem
                || item instanceof MinecartItem
                || item instanceof SpawnEggItem
                || item instanceof EndCrystalItem
                || item instanceof HoneycombItem
                || item instanceof DyeItem
                || item instanceof GlowInkSacItem
                || item instanceof InkSacItem
                || item instanceof BrushItem
                || item instanceof BottleItem
                || item instanceof ShearsItem;
    }

    public static boolean isWorldModifyingUseItem(ItemStack stack) {
        return stack != null && !stack.isEmpty() && isWorldModifyingUseItem(stack.getItem());
    }

    public static boolean isWorldModifyingUseItem(Item item) {
        return item instanceof BucketItem
                || item instanceof SolidBucketItem
                || item instanceof PlaceOnWaterBlockItem
                || item instanceof BoatItem
                || item instanceof SpawnEggItem
                || item instanceof BottleItem;
    }

    public static void resyncProtectedBreak(ServerPlayer player, ServerLevel level, BlockPos pos, Direction direction) {
        if (player == null || level == null || pos == null) {
            return;
        }
        sendBlockUpdate(player, level, pos);
        for (Direction neighbor : Direction.values()) {
            sendBlockUpdate(player, level, pos.relative(neighbor));
        }
    }

    public static void resyncProtectedPlace(ServerPlayer player, Level level, BlockPos pos, Direction direction) {
        if (player == null || level == null || pos == null) {
            return;
        }
        sendBlockUpdate(player, level, pos);
        if (direction != null) {
            BlockPos adjacent = pos.relative(direction);
            sendBlockUpdate(player, level, adjacent);
            sendBlockUpdate(player, level, adjacent.above());
        }
        player.inventoryMenu.sendAllDataToRemote();
    }

    private static void sendBlockUpdate(ServerPlayer player, Level level, BlockPos targetPos) {
        player.connection.send(new ClientboundBlockUpdatePacket(targetPos, level.getBlockState(targetPos)));
    }
}
