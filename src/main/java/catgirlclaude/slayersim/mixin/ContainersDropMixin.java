package catgirlclaude.slayersim.mixin;

import catgirlclaude.slayersim.world.DropDelivery;
import catgirlclaude.slayersim.world.SkyblockWorldScope;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Intercepts {@link Containers#dropContents(Level, BlockPos, Container)} when a player with
 * Auto-Pickup unlocked breaks a chest on their Private Island, routing chest contents through
 * Sacks -> Inventory -> Stash instead of spilling them onto the ground.
 */
@Mixin(Containers.class)
public abstract class ContainersDropMixin {

    @Inject(
            method = "dropContents(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/Container;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void slayersim$routePrivateIslandChestContents(
            Level level,
            BlockPos pos,
            Container container,
            CallbackInfo ci
    ) {
        if (!SkyblockWorldScope.isActive()
                || !(level instanceof ServerLevel serverLevel)
                || pos == null
                || container == null) {
            return;
        }
        DropDelivery.BlockBreakContext ctx = DropDelivery.getActiveBlockBreakContext();
        if (ctx != null
                && ctx.isPrivateIslandChestBreak()
                && ctx.level() == serverLevel
                && pos.equals(ctx.pos())
                && DropDelivery.shouldAutoPickup(ctx.player())) {
            int size = container.getContainerSize();
            for (int i = 0; i < size; i++) {
                ItemStack stack = container.getItem(i);
                if (!stack.isEmpty()) {
                    DropDelivery.deliverPrivateIslandChestDrop(ctx.player(), stack.copy(), ctx.chestSummary());
                }
            }
            container.clearContent();
            ci.cancel();
        }
    }
}
