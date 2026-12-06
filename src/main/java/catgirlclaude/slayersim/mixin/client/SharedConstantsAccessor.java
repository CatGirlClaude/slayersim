package catgirlclaude.slayersim.mixin.client;

import net.minecraft.SharedConstants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes {@link SharedConstants#DEBUG_FAKE_LATENCY_MS} for client-configured ping spoofing.
 */
@Mixin(SharedConstants.class)
public interface SharedConstantsAccessor {

    @Mutable
    @Accessor("DEBUG_FAKE_LATENCY_MS")
    static void slayersim$setDebugFakeLatencyMs(int value) {
        throw new AssertionError();
    }
}
