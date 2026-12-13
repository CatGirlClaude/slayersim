package catgirlclaude.slayersim.mixin;

import catgirlclaude.slayersim.combat.DamageEngine;
import catgirlclaude.slayersim.combat.PlayerDeathHandler;
import catgirlclaude.slayersim.npc.NpcManager;
import catgirlclaude.slayersim.world.DropDelivery;
import catgirlclaude.slayersim.world.SkyblockWorldScope;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Intercepts vanilla {@link LivingEntity#hurtServer} and routes combat through
 * {@link DamageEngine} so SkyBlock stats, Defense, True Defense, Attack Speed i-frames,
 * and Ferocity govern all damage.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityCombatMixin {

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void slayersim$interceptHurtServer(
            ServerLevel level,
            DamageSource source,
            float amount,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (!SkyblockWorldScope.isActive() || DamageEngine.isBypassingMixin() || source.is(DamageTypes.GENERIC_KILL)) {
            return;
        }

        LivingEntity self = (LivingEntity) (Object) this;
        if (self.isDeadOrDying() || !self.isAlive()) {
            cir.setReturnValue(false);
            return;
        }
        if (NpcManager.isNpc(self)) {
            cir.setReturnValue(false);
            return;
        }
        if (self instanceof ServerPlayer targetPlayer) {
            if (source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
                PlayerDeathHandler.handleDeath(targetPlayer, null);
                cir.setReturnValue(true);
                return;
            }
            if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return;
            }
            boolean trueDamage = DamageEngine.isEnvironmentalTrueDamage(source);
            boolean applied = DamageEngine.handleIncomingPlayerDamage(targetPlayer, source, amount, trueDamage);
            cir.setReturnValue(applied);
            return;
        }

        if (source.getEntity() instanceof ServerPlayer attacker) {
            boolean hitLanded = DamageEngine.handleVanillaMeleeAttack(attacker, self, amount);
            cir.setReturnValue(hitLanded);
        }
    }

    @Inject(
            method = "dropAllDeathLoot(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void slayersim$suppressSkyblockVanillaDrops(
            ServerLevel level,
            DamageSource source,
            CallbackInfo ci
    ) {
        if (SkyblockWorldScope.isActive() && DropDelivery.shouldSuppressVanillaMobDrops((LivingEntity) (Object) this)) {
            ci.cancel();
        }
    }
}
