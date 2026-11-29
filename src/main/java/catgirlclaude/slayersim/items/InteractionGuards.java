package catgirlclaude.slayersim.items;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractChestBlock;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.BeaconBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CartographyTableBlock;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DragonEggBlock;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.LoomBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.SmithingTableBlock;
import net.minecraft.world.level.block.StonecutterBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shared server-safe block interaction predicates so item abilities and Shortbows
 * avoid interfering with vanilla interactive blocks while suppressing unwanted terrain interactions.
 */
public final class InteractionGuards {

    private InteractionGuards() {
    }

    /**
     * Returns {@code true} if right-clicking the block at {@code pos} should pass through
     * to vanilla interaction (e.g. chests, workstations, doors, buttons) when not sneaking.
     */
    public static boolean isRightClickInteractiveBlock(Level level, BlockPos pos) {
        if (level == null || pos == null) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (state.getMenuProvider(level, pos) != null) {
            return true;
        }
        return isRightClickInteractiveBlock(state.getBlock());
    }

    /**
     * Returns {@code true} if {@code block} has a meaningful vanilla right-click interaction.
     */
    public static boolean isRightClickInteractiveBlock(Block block) {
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
                || block instanceof HopperBlock
                || block instanceof DispenserBlock
                || block instanceof BeaconBlock
                || block instanceof ButtonBlock
                || block instanceof LeverBlock
                || block instanceof DoorBlock
                || block instanceof TrapDoorBlock
                || block instanceof FenceGateBlock
                || block instanceof BellBlock
                || block instanceof NoteBlock
                || block instanceof SignBlock
                || block instanceof CeilingHangingSignBlock
                || block instanceof WallHangingSignBlock
                || block instanceof BedBlock
                || block instanceof LecternBlock;
    }

    /**
     * Returns {@code true} if left-clicking {@code block} should pass through to vanilla
     * interaction (e.g. ringing a bell, hitting a note block, teleporting a dragon egg, extinguishing fire).
     */
    public static boolean isLeftClickInteractiveBlock(Block block) {
        return block instanceof NoteBlock
                || block instanceof BellBlock
                || block instanceof DragonEggBlock
                || block instanceof BaseFireBlock;
    }
}
