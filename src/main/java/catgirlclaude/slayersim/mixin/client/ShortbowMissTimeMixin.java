package catgirlclaude.slayersim.mixin.client;

import catgirlclaude.slayersim.combat.ShortbowManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Optional client UX polish: clears vanilla's 10-tick Survival air-miss cooldown when holding
 * a Shortbow so left-click firing matches right-click Bonus Attack Speed scaling.
 */
@Mixin(Minecraft.class)
public abstract class ShortbowMissTimeMixin {

    @Shadow
    public int missTime;

    @Shadow
    public LocalPlayer player;

    @Inject(method = "startAttack", at = @At("RETURN"))
    private void slayersim$clearShortbowMissTime(CallbackInfoReturnable<Boolean> cir) {
        if (this.player != null && ShortbowManager.isShortbow(this.player.getMainHandItem())) {
            this.missTime = 0;
        }
    }
}
