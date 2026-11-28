package catgirlclaude.slayersim.mixin;

import catgirlclaude.slayersim.combat.ShortbowManager;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Intercepts SkyBlock arrow hits so shortbows route through {@link ShortbowManager}
 * and {@link catgirlclaude.slayersim.combat.DamageEngine}, enabling Enderman hits,
 * AOE impacts, and arrow passives.
 */
@Mixin(AbstractArrow.class)
public abstract class SkyblockArrowMixin {

    @Inject(method = "onHitEntity", at = @At("HEAD"), cancellable = true)
    private void slayersim$onHitEntity(EntityHitResult result, CallbackInfo ci) {
        if (ShortbowManager.handleArrowHit((AbstractArrow) (Object) this, result)) {
            ci.cancel();
        }
    }

    @Inject(method = "onHitBlock", at = @At("HEAD"))
    private void slayersim$onHitBlock(BlockHitResult result, CallbackInfo ci) {
        ShortbowManager.handleArrowHitBlock((AbstractArrow) (Object) this);
    }
}
