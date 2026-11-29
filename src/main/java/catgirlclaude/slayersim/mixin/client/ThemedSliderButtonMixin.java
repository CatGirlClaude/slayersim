package catgirlclaude.slayersim.mixin.client;

import catgirlclaude.slayersim.client.MenuThemeManager;
import catgirlclaude.slayersim.client.MenuThemeWidgetRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies the active menu theme styling to sliders in out-of-game menu screens (such as Options)
 * while leaving in-game GUIs untouched.
 */
@Mixin(AbstractSliderButton.class)
public abstract class ThemedSliderButtonMixin extends AbstractWidget {

    @Shadow
    protected double value;

    protected ThemedSliderButtonMixin(int x, int y, int width, int height, Component message) {
        super(x, y, width, height, message);
    }

    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true)
    private void slayersim$renderThemedSlider(
            GuiGraphicsExtractor guiGraphics,
            int mouseX,
            int mouseY,
            float partialTick,
            CallbackInfo ci
    ) {
        if (MenuThemeManager.shouldApplyCustomTheme(Minecraft.getInstance())) {
            MenuThemeWidgetRenderer.renderSlider(
                    guiGraphics,
                    this.getX(),
                    this.getY(),
                    this.getWidth(),
                    this.getHeight(),
                    this.value,
                    this.active,
                    this.isHoveredOrFocused(),
                    this.alpha,
                    MenuThemeManager.getCurrentTheme()
            );
            this.extractScrollingStringOverContents(
                    guiGraphics.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE),
                    this.getMessage(),
                    2
            );
            this.handleCursor(guiGraphics);
            ci.cancel();
        }
    }
}
