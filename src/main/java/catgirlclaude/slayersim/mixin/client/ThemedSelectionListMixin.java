package catgirlclaude.slayersim.mixin.client;

import catgirlclaude.slayersim.client.MenuThemeManager;
import catgirlclaude.slayersim.client.MenuThemeWidgetRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces opaque dirt/menu list textures with translucent themed glass and accent separators
 * on out-of-game menu screens while leaving in-game GUIs untouched.
 */
@Mixin(AbstractSelectionList.class)
public abstract class ThemedSelectionListMixin extends AbstractWidget {

    @Shadow
    protected Minecraft minecraft;

    protected ThemedSelectionListMixin(int x, int y, int width, int height, Component message) {
        super(x, y, width, height, message);
    }

    @Inject(method = "extractListBackground", at = @At("HEAD"), cancellable = true)
    private void slayersim$renderThemedListBackground(GuiGraphicsExtractor guiGraphics, CallbackInfo ci) {
        if (MenuThemeManager.shouldApplyCustomTheme(this.minecraft)) {
            MenuThemeWidgetRenderer.renderListBackground(
                    guiGraphics,
                    this.getX(),
                    this.getY(),
                    this.getWidth(),
                    this.getHeight(),
                    MenuThemeManager.getCurrentTheme()
            );
            ci.cancel();
        }
    }

    @Inject(method = "extractListSeparators", at = @At("HEAD"), cancellable = true)
    private void slayersim$renderThemedListSeparators(GuiGraphicsExtractor guiGraphics, CallbackInfo ci) {
        if (MenuThemeManager.shouldApplyCustomTheme(this.minecraft)) {
            MenuThemeWidgetRenderer.renderListSeparators(
                    guiGraphics,
                    this.getX(),
                    this.getY(),
                    this.getWidth(),
                    this.getBottom(),
                    MenuThemeManager.getCurrentTheme()
            );
            ci.cancel();
        }
    }
}
