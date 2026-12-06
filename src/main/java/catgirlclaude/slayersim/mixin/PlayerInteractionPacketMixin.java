package catgirlclaude.slayersim.mixin;

import catgirlclaude.slayersim.combat.ShortbowManager;
import catgirlclaude.slayersim.ui.ServerSignInput;
import catgirlclaude.slayersim.world.SkyblockWorldScope;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Routes main-hand air swings to {@link ShortbowManager} and suppresses swing-triggered
 * shots on the same tick as item drops or right-click interactions.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class PlayerInteractionPacketMixin {

    private static final String ENSURE_SAME_THREAD =
            "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V";

    @Shadow
    public ServerPlayer player;

    @Inject(
            method = "handlePlayerAction",
            at = @At(value = "INVOKE", target = ENSURE_SAME_THREAD, shift = At.Shift.AFTER)
    )
    private void slayersim$suppressSwingOnDrop(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
        if (!SkyblockWorldScope.isActive()) {
            return;
        }
        ServerboundPlayerActionPacket.Action action = packet.getAction();
        if (action == ServerboundPlayerActionPacket.Action.DROP_ITEM
                || action == ServerboundPlayerActionPacket.Action.DROP_ALL_ITEMS) {
            ShortbowManager.suppressSwingThisTick(player);
        }
    }

    @Inject(
            method = "handleUseItemOn",
            at = @At(value = "INVOKE", target = ENSURE_SAME_THREAD, shift = At.Shift.AFTER)
    )
    private void slayersim$suppressSwingOnUseItemOn(ServerboundUseItemOnPacket packet, CallbackInfo ci) {
        if (SkyblockWorldScope.isActive() && packet.getHand() == InteractionHand.MAIN_HAND) {
            ShortbowManager.suppressSwingThisTick(player);
        }
    }

    @Inject(
            method = "handleUseItem",
            at = @At(value = "INVOKE", target = ENSURE_SAME_THREAD, shift = At.Shift.AFTER)
    )
    private void slayersim$suppressSwingOnUseItem(ServerboundUseItemPacket packet, CallbackInfo ci) {
        if (SkyblockWorldScope.isActive() && packet.getHand() == InteractionHand.MAIN_HAND) {
            ShortbowManager.suppressSwingThisTick(player);
        }
    }

    @Inject(
            method = "handleInteract",
            at = @At(value = "INVOKE", target = ENSURE_SAME_THREAD, shift = At.Shift.AFTER)
    )
    private void slayersim$suppressSwingOnInteract(ServerboundInteractPacket packet, CallbackInfo ci) {
        if (SkyblockWorldScope.isActive() && packet.hand() == InteractionHand.MAIN_HAND) {
            ShortbowManager.suppressSwingThisTick(player);
        }
    }

    @Inject(
            method = "handleAnimate",
            at = @At(value = "INVOKE", target = ENSURE_SAME_THREAD, shift = At.Shift.AFTER)
    )
    private void slayersim$onMainHandSwing(ServerboundSwingPacket packet, CallbackInfo ci) {
        if (SkyblockWorldScope.isActive()
                && packet.getHand() == InteractionHand.MAIN_HAND
                && !player.isSpectator()) {
            ShortbowManager.onPlayerSwing(player);
        }
    }

    @Inject(method = "handleSignUpdate", at = @At("HEAD"), cancellable = true)
    private void slayersim$onVirtualSignUpdate(ServerboundSignUpdatePacket packet, CallbackInfo ci) {
        if (ServerSignInput.hasPending(player.getUUID())) {
            ci.cancel();
            player.level().getServer().execute(() -> ServerSignInput.complete(player, packet));
        }
    }
}
