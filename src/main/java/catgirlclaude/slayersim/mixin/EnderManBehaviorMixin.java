package catgirlclaude.slayersim.mixin;

import catgirlclaude.slayersim.world.SkyblockWorldScope;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.EnderMan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents SkyBlock Endermen from teleporting randomly or away from combat/projectiles.
 */
@Mixin(EnderMan.class)
public abstract class EnderManBehaviorMixin {

    @Inject(method = "teleport()Z", at = @At("HEAD"), cancellable = true)
    private void slayersim$cancelRandomTeleport(CallbackInfoReturnable<Boolean> cir) {
        if (SkyblockWorldScope.isActive()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "teleportTowards(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
    private void slayersim$cancelTeleportTowards(Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (SkyblockWorldScope.isActive()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "teleport(DDD)Z", at = @At("HEAD"), cancellable = true)
    private void slayersim$cancelTeleportToCoords(double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (SkyblockWorldScope.isActive()) {
            cir.setReturnValue(false);
        }
    }
}
