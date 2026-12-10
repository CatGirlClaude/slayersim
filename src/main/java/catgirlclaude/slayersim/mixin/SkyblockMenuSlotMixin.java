package catgirlclaude.slayersim.mixin;

import catgirlclaude.slayersim.ui.menu.SkyblockMenuGui;
import catgirlclaude.slayersim.ui.menu.SkyblockMenuItem;
import catgirlclaude.slayersim.world.SkyblockWorldScope;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Protects the locked 9th hotbar slot ({@link SkyblockMenuItem#HOTBAR_SLOT}) from being
 * dropped, swapped, or moved, and opens {@link SkyblockMenuGui} when clicked in either
 * the player's inventory or any open container.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class SkyblockMenuSlotMixin {

    @Shadow
    public ServerPlayer player;

    @Inject(
            method = "handlePlayerAction",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V",
                    shift = At.Shift.AFTER
            ),
            cancellable = true
    )
    private void slayersim$protectMenuStarAction(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
        if (!SkyblockWorldScope.isActive()) {
            return;
        }
        ServerboundPlayerActionPacket.Action action = packet.getAction();
        boolean isDropOrSwap = action == ServerboundPlayerActionPacket.Action.DROP_ITEM
                || action == ServerboundPlayerActionPacket.Action.DROP_ALL_ITEMS
                || action == ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND;
        if (isDropOrSwap && player.getInventory().getSelectedSlot() == SkyblockMenuItem.HOTBAR_SLOT) {
            player.containerMenu.sendAllDataToRemote();
            ci.cancel();
        }
    }

    @Inject(
            method = "handleContainerClick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V",
                    shift = At.Shift.AFTER
            ),
            cancellable = true
    )
    private void slayersim$protectMenuStarContainerClick(ServerboundContainerClickPacket packet, CallbackInfo ci) {
        if (!SkyblockWorldScope.isActive()) {
            return;
        }
        if (player.containerMenu.containerId != packet.containerId()
                || player.isSpectator()
                || player.isDeadOrDying()) {
            return;
        }
        if (packet.containerInput() == ContainerInput.SWAP && packet.buttonNum() == SkyblockMenuItem.HOTBAR_SLOT) {
            player.containerMenu.sendAllDataToRemote();
            ci.cancel();
            return;
        }

        int slot = packet.slotNum();
        if (slot >= 0 && slot < player.containerMenu.slots.size()) {
            Slot targetSlot = player.containerMenu.getSlot(slot);
            if (SkyblockMenuItem.isMenuStarSlot(targetSlot, player.getInventory())) {
                if (SkyblockMenuItem.shouldOpenMenuOnClick(packet.containerInput())) {
                    if (player.containerMenu == player.inventoryMenu
                            && !player.inventoryMenu.getCarried().isEmpty()) {
                        ItemStack carried = player.inventoryMenu.getCarried();
                        player.inventoryMenu.setCarried(ItemStack.EMPTY);
                        player.getInventory().placeItemBackInInventory(carried);
                    }
                    player.containerMenu.sendAllDataToRemote();
                    SkyblockMenuGui.open(player);
                } else {
                    player.containerMenu.sendAllDataToRemote();
                }
                ci.cancel();
            }
        }
    }
}
