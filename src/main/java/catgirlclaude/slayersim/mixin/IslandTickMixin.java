package catgirlclaude.slayersim.mixin;

import catgirlclaude.slayersim.world.IslandProtectionManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cancels vanilla chunk random ticks (vine growth, grass spread, leaf decay, crop ticks)
 * on islands without {@link catgirlclaude.slayersim.world.IslandTag#ALLOW_RANDOM_TICKS}.
 */
@Mixin(ServerLevel.class)
public abstract class IslandTickMixin {

    @Inject(method = "tickChunk", at = @At("HEAD"), cancellable = true)
    private void slayersim$cancelProtectedRandomTicks(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci) {
        if (IslandProtectionManager.shouldCancelRandomTicks((ServerLevel) (Object) this)) {
            ci.cancel();
        }
    }
}
