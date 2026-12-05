package catgirlclaude.slayersim.mixin.client;

import catgirlclaude.slayersim.client.MenuThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Persists the active custom menu background across out-of-game menu screens
 * (Options, Singleplayer, Resource Packs, etc.) while leaving in-game GUIs untouched.
 */
@Mixin(Screen.class)
public abstract class ThemedScreenBackgroundMixin {

    @Shadow
    protected Minecraft minecraft;

    @Shadow
    public int width;

    @Shadow
    public int height;

    @Shadow
    public abstract boolean isInGameUi();

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void slayersim$renderThemedBackground(
            GuiGraphicsExtractor guiGraphics,
            int mouseX,
            int mouseY,
            float partialTick,
            CallbackInfo ci
    ) {
        if (!this.isInGameUi() && MenuThemeManager.shouldApplyCustomTheme(this.minecraft)) {
            MenuThemeManager.renderSharedBackground(guiGraphics, this.width, this.height, mouseX, mouseY, true);
            this.minecraft.gui.hud.extractDeferredSubtitles();
            ci.cancel();
        }
    }
}
