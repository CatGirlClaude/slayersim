package catgirlclaude.slayersim.mixin;

import catgirlclaude.slayersim.world.DropDelivery;
import catgirlclaude.slayersim.world.SkyblockWorldScope;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Credits SkyBlock Collections when a player picks up tracked ground drops and preserves
 * collection tracking across vanilla {@link ItemEntity} stack merges.
 */
@Mixin(ItemEntity.class)
public abstract class ItemEntityDropMixin {

    @Unique
    private int slayersim$preTouchCount;

    @Unique
    private static final ThreadLocal<Integer> SLAYERSIM_MERGE_PRE_COUNT = new ThreadLocal<>();

    @Inject(
            method = "playerTouch(Lnet/minecraft/world/entity/player/Player;)V",
            at = @At("HEAD")
    )
    private void slayersim$capturePreTouchCount(Player player, CallbackInfo ci) {
        ItemEntity self = (ItemEntity) (Object) this;
        if (SkyblockWorldScope.isActive() && !self.level().isClientSide() && player instanceof ServerPlayer) {
            this.slayersim$preTouchCount = self.getItem().getCount();
        } else {
            this.slayersim$preTouchCount = 0;
        }
    }

    @Inject(
            method = "playerTouch(Lnet/minecraft/world/entity/player/Player;)V",
            at = @At("RETURN")
    )
    private void slayersim$creditPickedUpCollection(Player player, CallbackInfo ci) {
        int before = this.slayersim$preTouchCount;
        this.slayersim$preTouchCount = 0;
        if (before <= 0 || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        ItemEntity self = (ItemEntity) (Object) this;
        int after = self.isRemoved() ? 0 : self.getItem().getCount();
        int pickedUp = before - after;
        if (pickedUp > 0) {
            DropDelivery.onGroundItemPickedUp(serverPlayer, self, pickedUp);
        }
    }

    @Inject(
            method = "merge(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("HEAD")
    )
    private static void slayersim$capturePreMergeCount(
            ItemEntity target,
            ItemStack targetStack,
            ItemEntity source,
            ItemStack sourceStack,
            CallbackInfo ci
    ) {
        if (SkyblockWorldScope.isActive() && sourceStack != null) {
            SLAYERSIM_MERGE_PRE_COUNT.set(sourceStack.getCount());
        } else {
            SLAYERSIM_MERGE_PRE_COUNT.remove();
        }
    }

    @Inject(
            method = "merge(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("RETURN")
    )
    private static void slayersim$transferMergedCollection(
            ItemEntity target,
            ItemStack targetStack,
            ItemEntity source,
            ItemStack sourceStack,
            CallbackInfo ci
    ) {
        Integer before = SLAYERSIM_MERGE_PRE_COUNT.get();
        SLAYERSIM_MERGE_PRE_COUNT.remove();
        if (before == null || sourceStack == null || !SkyblockWorldScope.isActive()) {
            return;
        }
        int transferred = before - sourceStack.getCount();
        if (transferred > 0) {
            DropDelivery.onGroundItemMerged(source, target, transferred);
        }
    }
}
