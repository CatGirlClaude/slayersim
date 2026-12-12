package catgirlclaude.slayersim.mixin;

import catgirlclaude.slayersim.combat.DamageEngine;
import catgirlclaude.slayersim.world.SkyblockWorldScope;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Disables vanilla sword sweep attacks, disables vanilla jump-critical attacks so
 * SkyBlock's {@code Stat.CRIT_CHANCE} / {@code Stat.CRIT_DAMAGE} in {@link DamageEngine}
 * is the sole authority for melee crits, suppresses duplicate vanilla extra melee
 * knockback, and prevents players from attacking dead or dying entities in active
 * SkyBlock worlds.
 */
@Mixin(Player.class)
public abstract class PlayerCombatMixin {

    @Inject(method = "canCriticalAttack(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
    private void slayersim$disableVanillaJumpCrit(
            Entity target,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (SkyblockWorldScope.isActive()) {
            cir.setReturnValue(false);
        }
    }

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

    @Inject(
            method = "causeExtraKnockback(Lnet/minecraft/world/entity/Entity;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/damagesource/DamageSource;FZ)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void slayersim$suppressVanillaExtraKnockback(
            Entity target,
            float knockback,
            Vec3 oldTargetMovement,
            DamageSource source,
            float damage,
            boolean isExtra,
            CallbackInfo ci
    ) {
        if (!SkyblockWorldScope.isActive() || !(target instanceof LivingEntity)) {
            return;
        }
        Player self = (Player) (Object) this;
        if (knockback > 0.0F) {
            self.setDeltaMovement(self.getDeltaMovement().multiply(0.6, 1.0, 0.6));
            self.setSprinting(false);
        }
        if (target instanceof ServerPlayer serverPlayer && target.hurtMarked) {
            serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(target));
            target.hurtMarked = false;
            target.setDeltaMovement(oldTargetMovement);
        }
        ci.cancel();
    }
}
