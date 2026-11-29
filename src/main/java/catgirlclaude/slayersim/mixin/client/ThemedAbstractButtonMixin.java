package catgirlclaude.slayersim.mixin.client;

import catgirlclaude.slayersim.client.MenuThemeManager;
import catgirlclaude.slayersim.client.MenuThemeWidgetRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

/**
 * Applies the active menu theme button frame to buttons in out-of-game menu screens
 * while leaving in-game GUIs untouched.
 */
@Mixin(AbstractButton.class)
public abstract class ThemedAbstractButtonMixin extends AbstractWidget {

    @Shadow
    private Supplier<Boolean> overrideRenderHighlightedSprite;

    protected ThemedAbstractButtonMixin(int x, int y, int width, int height, Component message) {
        super(x, y, width, height, message);
    }

    @Inject(method = "extractDefaultSprite", at = @At("HEAD"), cancellable = true)
    private void slayersim$renderThemedButtonSprite(GuiGraphicsExtractor guiGraphics, CallbackInfo ci) {
        if (MenuThemeManager.shouldApplyCustomTheme(Minecraft.getInstance())) {
            boolean highlighted = this.overrideRenderHighlightedSprite != null
                    ? this.overrideRenderHighlightedSprite.get()
                    : this.isHoveredOrFocused();
            MenuThemeWidgetRenderer.renderButtonFrame(
                    guiGraphics,
                    this.getX(),
                    this.getY(),
                    this.getWidth(),
                    this.getHeight(),
                    this.active,
                    highlighted,
                    false,
                    this.alpha,
                    MenuThemeManager.getCurrentTheme()
            );
            ci.cancel();
        }
    }
}
