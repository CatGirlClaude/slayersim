package catgirlclaude.slayersim.mixin;

import catgirlclaude.slayersim.world.DropDelivery;
import catgirlclaude.slayersim.world.SkyblockWorldScope;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

/**
 * Intercepts vanilla {@link Block#popResource} during active player block breaks on
 * editable islands (e.g. Private Island) so Auto-Pickup (SkyBlock Level 6+) delivers
 * drops into the player's inventory first and drops only overflow on the ground.
 */
@Mixin(Block.class)
public abstract class BlockDropMixin {

    @Inject(
            method = "popResource(Lnet/minecraft/world/level/Level;Ljava/util/function/Supplier;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void slayersim$autoPickupPrivateIslandBlockDrop(
            Level level,
            Supplier<ItemEntity> entityFactory,
            ItemStack stack,
            CallbackInfo ci
    ) {
        if (!SkyblockWorldScope.isActive()
                || !(level instanceof ServerLevel serverLevel)
                || stack == null
                || stack.isEmpty()
                || !serverLevel.getGameRules().get(GameRules.BLOCK_DROPS)) {
            return;
        }
        ServerPlayer breaker = DropDelivery.getActiveBlockBreakPlayer();
        if (breaker != null && DropDelivery.shouldAutoPickup(breaker)) {
            DropDelivery.BlockBreakContext ctx = DropDelivery.getActiveBlockBreakContext();
            if (ctx != null && ctx.isPrivateIslandChestBreak()) {
                DropDelivery.deliverPrivateIslandChestDrop(breaker, stack.copy(), ctx.chestSummary());
                stack.setCount(0);
                ci.cancel();
                return;
            }
            breaker.getInventory().add(stack);
            if (stack.isEmpty()) {
                ci.cancel();
            }
        }
    }
}
