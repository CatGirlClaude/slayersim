package catgirlclaude.slayersim.mixin.client;

import catgirlclaude.slayersim.client.MenuThemeManager;
import catgirlclaude.slayersim.client.MenuThemeWidgetRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies the active custom menu background and themed progress bar to {@link LevelLoadingScreen}
 * when loading a world from the main menu, without affecting in-game portal/warp screens.
 */
@Mixin(LevelLoadingScreen.class)
public abstract class ThemedLevelLoadingScreenMixin extends Screen {

    @Shadow
    private LevelLoadingScreen.Reason reason;

    @Unique
    private boolean slayersim$enteredFromMenu;

    protected ThemedLevelLoadingScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void slayersim$captureMenuEntryOnInit(
            LevelLoadTracker loadTracker,
            LevelLoadingScreen.Reason reason,
            CallbackInfo ci
    ) {
        this.slayersim$enteredFromMenu = Minecraft.getInstance().level == null;
    }

    @Inject(method = "update", at = @At("HEAD"))
    private void slayersim$captureMenuEntryOnUpdate(
            LevelLoadTracker loadTracker,
            LevelLoadingScreen.Reason reason,
            CallbackInfo ci
    ) {
        if (Minecraft.getInstance().level == null) {
            this.slayersim$enteredFromMenu = true;
        }
    }

    @Unique
    private boolean slayersim$shouldTheme() {
        return this.reason == LevelLoadingScreen.Reason.OTHER
                && this.slayersim$enteredFromMenu
                && MenuThemeManager.isCustomThemeActive();
    }

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void slayersim$renderThemedLoadingBackground(
            GuiGraphicsExtractor guiGraphics,
            int mouseX,
            int mouseY,
            float partialTick,
            CallbackInfo ci
    ) {
        if (this.slayersim$shouldTheme()) {
            MenuThemeManager.renderSharedBackground(guiGraphics, this.width, this.height, mouseX, mouseY, true);
            ci.cancel();
        }
    }

    @Inject(method = "drawProgressBar", at = @At("HEAD"), cancellable = true)
    private void slayersim$renderThemedProgressBar(
            GuiGraphicsExtractor guiGraphics,
            int x,
            int y,
            int width,
            int height,
            float progress,
            CallbackInfo ci
    ) {
        if (this.slayersim$shouldTheme()) {
            MenuThemeWidgetRenderer.renderLoadingProgressBar(
                    guiGraphics,
                    x,
                    y,
                    width,
                    height,
                    progress,
                    MenuThemeManager.getCurrentTheme()
            );
            ci.cancel();
        }
    }
}
