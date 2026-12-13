package catgirlclaude.slayersim.mixin;

import catgirlclaude.slayersim.items.SkyblockItemUseGuard;
import catgirlclaude.slayersim.ui.menu.CraftingGui;
import catgirlclaude.slayersim.world.BreakableBlockManager;
import catgirlclaude.slayersim.world.DropDelivery;
import catgirlclaude.slayersim.world.IslandProtectionManager;
import catgirlclaude.slayersim.world.RegionFlag;
import catgirlclaude.slayersim.world.SkyblockWorldScope;
import catgirlclaude.slayersim.world.WorldGuardManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Enforces Survival block-break and block-place protection on islands without
 * {@link catgirlclaude.slayersim.world.IslandTag#ALLOW_BLOCK_EDITING} while keeping
 * players in Survival mode (not Adventure) and preserving item abilities / Shortbows.
 */
@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {

    @Shadow
    protected ServerLevel level;

    @Shadow
    @Final
    protected ServerPlayer player;

    @Unique
    private boolean slayersim$pushedBlockBreakDropContext;

    @Inject(method = "handleBlockBreakAction", at = @At("HEAD"), cancellable = true)
    private void slayersim$handleBreakAbortOrStop(
            BlockPos pos,
            ServerboundPlayerActionPacket.Action action,
            Direction direction,
            int maxBuildHeight,
            int sequence,
            CallbackInfo ci
    ) {
        if (action == ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK) {
            BreakableBlockManager.onAbortDestroyBlock(this.player);
            if (IslandProtectionManager.shouldRestrictBlockEditing(this.player)) {
                ci.cancel();
            }
            return;
        }
        if (action == ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK) {
            if (IslandProtectionManager.shouldRestrictBlockEditing(this.player)) {
                if (!this.player.isWithinBlockInteractionRange(pos, 1.0) || pos.getY() > maxBuildHeight) {
                    BreakableBlockManager.onAbortDestroyBlock(this.player);
                    IslandProtectionManager.resyncProtectedBreak(this.player, this.level, pos, direction);
                    ci.cancel();
                    return;
                }
                if (IslandProtectionManager.usesOptimisticBlockBreaking(this.player)) {
                    BreakableBlockManager.onOptimisticStopDestroyBlock(this.player, this.level, pos, direction);
                } else {
                    BreakableBlockManager.onAbortDestroyBlock(this.player);
                    IslandProtectionManager.resyncProtectedBreak(this.player, this.level, pos, direction);
                }
                ci.cancel();
                return;
            }
            BreakableBlockManager.onAbortDestroyBlock(this.player);
        }
    }

    @Inject(
            method = "handleBlockBreakAction",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerPlayer;blockActionRestricted(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/GameType;)Z"
            ),
            cancellable = true
    )
    private void slayersim$cancelProtectedBlockBreakAction(
            BlockPos pos,
            ServerboundPlayerActionPacket.Action action,
            Direction direction,
            int maxBuildHeight,
            int sequence,
            CallbackInfo ci
    ) {
        if (IslandProtectionManager.shouldRestrictBlockEditing(this.player)) {
            if (IslandProtectionManager.usesOptimisticBlockBreaking(this.player)) {
                BreakableBlockManager.onOptimisticStartDestroyBlock(this.player, this.level, pos, direction);
                ci.cancel();
                return;
            }
            if (BreakableBlockManager.onStartDestroyBlock(this.player, this.level, pos)) {
                ci.cancel();
                return;
            }
            IslandProtectionManager.resyncProtectedBreak(this.player, this.level, pos, direction);
            ci.cancel();
        }
    }

    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
    private void slayersim$cancelProtectedDestroyBlock(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (IslandProtectionManager.shouldRestrictBlockEditing(this.player)) {
            IslandProtectionManager.resyncProtectedBreak(this.player, this.level, pos, null);
            cir.setReturnValue(false);
            return;
        }
        if (SkyblockWorldScope.isActive() && !this.player.isCreative()) {
            DropDelivery.pushBlockBreakContext(this.player, this.level, pos, this.level.getBlockState(pos));
            this.slayersim$pushedBlockBreakDropContext = true;
        }
    }

    @Inject(method = "destroyBlock", at = @At("RETURN"))
    private void slayersim$popBlockBreakDropContext(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (this.slayersim$pushedBlockBreakDropContext) {
            this.slayersim$pushedBlockBreakDropContext = false;
            DropDelivery.popBlockBreakContext();
        }
    }

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void slayersim$openCustomCraftingTable(
            ServerPlayer player,
            Level level,
            ItemStack stack,
            InteractionHand hand,
            BlockHitResult hitResult,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        if (SkyblockWorldScope.isActive()
                && hand == InteractionHand.MAIN_HAND
                && !player.isShiftKeyDown()
                && level.getBlockState(hitResult.getBlockPos()).getBlock() instanceof CraftingTableBlock
                && WorldGuardManager.canInteractBlock(player, level, hitResult.getBlockPos(), level.getBlockState(hitResult.getBlockPos()))) {
            CraftingGui.open(player);
            cir.setReturnValue(InteractionResult.SUCCESS);
        }
    }

    @Inject(
            method = "useItemOn",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/state/BlockState;useItemOn(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"
            ),
            cancellable = true
    )
    private void slayersim$guardMutatingBlockInteraction(
            ServerPlayer player,
            Level level,
            ItemStack stack,
            InteractionHand hand,
            BlockHitResult hitResult,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        BlockPos pos = hitResult.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (SkyblockWorldScope.isActive()
                && SkyblockItemUseGuard.blocksBlockMutationWithItem(stack)
                && IslandProtectionManager.isMutatingInteractiveBlock(state.getBlock())) {
            IslandProtectionManager.resyncProtectedPlace(player, level, pos, hitResult.getDirection());
            cir.setReturnValue(InteractionResult.FAIL);
            return;
        }
        if (!WorldGuardManager.canInteractBlock(player, level, pos, state)) {
            if (IslandProtectionManager.isWorldModifyingUseOnItem(stack)) {
                IslandProtectionManager.resyncProtectedPlace(player, level, pos, hitResult.getDirection());
            } else {
                player.connection.send(new ClientboundBlockUpdatePacket(pos, state));
            }
            cir.setReturnValue(InteractionResult.FAIL);
            return;
        }
        if (!IslandProtectionManager.shouldRestrictBlockEditing(player)) {
            return;
        }
        if (IslandProtectionManager.isWorldModifyingUseOnItem(stack)) {
            IslandProtectionManager.resyncProtectedPlace(player, level, pos, hitResult.getDirection());
            cir.setReturnValue(InteractionResult.FAIL);
        } else {
            player.connection.send(new ClientboundBlockUpdatePacket(pos, state));
            cir.setReturnValue(InteractionResult.PASS);
        }
    }

    @Inject(
            method = "useItemOn",
            at = @At(value = "NEW", target = "net/minecraft/world/item/context/UseOnContext"),
            cancellable = true
    )
    private void slayersim$guardWorldModifyingUseOn(
            ServerPlayer player,
            Level level,
            ItemStack stack,
            InteractionHand hand,
            BlockHitResult hitResult,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        if (SkyblockWorldScope.isActive()) {
            if (SkyblockItemUseGuard.shouldEquipArmorOnBlockClick(stack)) {
                IslandProtectionManager.resyncProtectedPlace(player, level, hitResult.getBlockPos(), hitResult.getDirection());
                SkyblockItemUseGuard.tryEquipArmor(player, hand, stack);
                cir.setReturnValue(InteractionResult.CONSUME);
                return;
            }
            if (SkyblockItemUseGuard.blocksVanillaUseOn(stack)) {
                IslandProtectionManager.resyncProtectedPlace(player, level, hitResult.getBlockPos(), hitResult.getDirection());
                cir.setReturnValue(InteractionResult.FAIL);
                return;
            }
        }
        BlockPos placePos = hitResult.getBlockPos().relative(hitResult.getDirection());
        boolean placeDeniedByRegion = !WorldGuardManager.isAllowed(player, level, placePos, RegionFlag.BLOCK_PLACE);
        if (!IslandProtectionManager.shouldRestrictBlockEditing(player) && !placeDeniedByRegion) {
            return;
        }
        if (IslandProtectionManager.isWorldModifyingUseOnItem(stack)) {
            IslandProtectionManager.resyncProtectedPlace(player, level, hitResult.getBlockPos(), hitResult.getDirection());
            cir.setReturnValue(InteractionResult.FAIL);
        } else {
            cir.setReturnValue(InteractionResult.PASS);
        }
    }

    @Inject(
            method = "useItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;"
            ),
            cancellable = true
    )
    private void slayersim$guardWorldModifyingUseItem(
            ServerPlayer player,
            Level level,
            ItemStack stack,
            InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        if (SkyblockWorldScope.isActive() && SkyblockItemUseGuard.blocksVanillaUse(stack)) {
            player.inventoryMenu.sendAllDataToRemote();
            cir.setReturnValue(InteractionResult.FAIL);
            return;
        }
        if (IslandProtectionManager.shouldRestrictBlockEditing(player)
                && IslandProtectionManager.isWorldModifyingUseItem(stack)) {
            player.inventoryMenu.sendAllDataToRemote();
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }
}
