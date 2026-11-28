package catgirlclaude.slayersim.mixin.client;

import catgirlclaude.slayersim.client.SlayersimTitleScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Optional client mixin redirecting the vanilla {@link TitleScreen} to
 * {@link SlayersimTitleScreen} with the one-click "Play SkyBlock" entry flow.
 */
@Mixin(Minecraft.class)
public abstract class TitleScreenRedirectMixin {

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void slayersim$redirectTitleScreen(Screen screen, CallbackInfo ci) {
        if (screen instanceof TitleScreen) {
            ((Minecraft) (Object) this).setScreen(new SlayersimTitleScreen());
            ci.cancel();
        }
    }
}
