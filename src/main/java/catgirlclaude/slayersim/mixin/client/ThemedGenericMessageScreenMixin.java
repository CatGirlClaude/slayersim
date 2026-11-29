package catgirlclaude.slayersim.mixin.client;

import catgirlclaude.slayersim.client.MenuThemeManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Renders the active custom menu theme on {@link GenericMessageScreen} (such as
 * "Reading world data..." and "Preparing for world creation...") when entering from the main menu.
 */
@Mixin(GenericMessageScreen.class)
public abstract class ThemedGenericMessageScreenMixin extends Screen {

    protected ThemedGenericMessageScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void slayersim$renderThemedMessageBackground(
            GuiGraphicsExtractor guiGraphics,
            int mouseX,
            int mouseY,
            float partialTick,
            CallbackInfo ci
    ) {
        if (MenuThemeManager.shouldApplyCustomTheme(this.minecraft)) {
            MenuThemeManager.renderSharedBackground(guiGraphics, this.width, this.height, mouseX, mouseY, true);
            ci.cancel();
        }
    }
}
