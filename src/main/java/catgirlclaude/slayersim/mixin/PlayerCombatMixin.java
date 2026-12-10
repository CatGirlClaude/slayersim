package catgirlclaude.slayersim.mixin;

import catgirlclaude.slayersim.combat.DamageEngine;
import catgirlclaude.slayersim.world.SkyblockWorldScope;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Disables vanilla sword sweep attacks and prevents players from attacking dead or
 * dying entities in active SkyBlock worlds.
 */
@Mixin(Player.class)
public abstract class PlayerCombatMixin {

    @Inject(method = "isSweepAttack(ZZZ)Z", at = @At("HEAD"), cancellable = true)
    private void slayersim$disableVanillaSweep(
            boolean strongAttack,
            boolean critAttack,
            boolean knockbackAttack,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (SkyblockWorldScope.isActive()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "cannotAttack(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
    private void slayersim$blockAttackOnDeadEntity(
            Entity target,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (SkyblockWorldScope.isActive()
                && target instanceof LivingEntity living
                && DamageEngine.isTargetDead(living)) {
            cir.setReturnValue(true);
        }
    }
}
