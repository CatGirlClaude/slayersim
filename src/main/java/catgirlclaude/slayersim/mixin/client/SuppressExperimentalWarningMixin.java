package catgirlclaude.slayersim.mixin.client;

import com.mojang.serialization.Lifecycle;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.world.level.storage.WorldData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Optional client UX polish: suppresses the "This world uses experimental settings"
 * confirmation dialog caused by SlayerSim's custom dimension definitions.
 */
@Mixin(WorldOpenFlows.class)
public abstract class SuppressExperimentalWarningMixin {

    @Redirect(
            method = "openWorldCheckWorldStemCompatibility",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/storage/WorldData;worldGenSettingsLifecycle()Lcom/mojang/serialization/Lifecycle;"
            )
    )
    private Lifecycle slayersim$treatExperimentalWorldDataAsStable(WorldData data) {
        Lifecycle lifecycle = data.worldGenSettingsLifecycle();
        return lifecycle == Lifecycle.experimental() ? Lifecycle.stable() : lifecycle;
    }

    @ModifyVariable(method = "confirmWorldCreation", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static Lifecycle slayersim$treatExperimentalWorldCreationAsStable(Lifecycle lifecycle) {
        return lifecycle == Lifecycle.experimental() ? Lifecycle.stable() : lifecycle;
    }
}
