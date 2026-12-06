package catgirlclaude.slayersim.mixin.client;

import catgirlclaude.slayersim.client.MenuThemeManager;
import catgirlclaude.slayersim.client.MenuThemeWidgetRenderer;
import catgirlclaude.slayersim.client.SkyblockWorldDividerEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Predicate;

/**
 * Replaces opaque dirt/menu list textures with translucent themed glass and accent separators
 * on out-of-game menu screens while leaving in-game GUIs untouched, and skips the
 * non-selectable SkyBlock divider during keyboard navigation in {@link WorldSelectionList}.
 */
@Mixin(AbstractSelectionList.class)
public abstract class ThemedSelectionListMixin extends AbstractWidget {

    @Shadow
    protected Minecraft minecraft;

    protected ThemedSelectionListMixin(int x, int y, int width, int height, Component message) {
        super(x, y, width, height, message);
    }

    @ModifyArg(
            method = "nextEntry(Lnet/minecraft/client/gui/navigation/ScreenDirection;)Lnet/minecraft/client/gui/components/AbstractSelectionList$Entry;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/AbstractSelectionList;nextEntry(Lnet/minecraft/client/gui/navigation/ScreenDirection;Ljava/util/function/Predicate;)Lnet/minecraft/client/gui/components/AbstractSelectionList$Entry;"
            ),
            index = 1
    )
    private Predicate<Object> slayersim$skipSkyblockDividerOnNavigate(Predicate<Object> predicate) {
        if ((Object) this instanceof WorldSelectionList) {
            return entry -> !(entry instanceof SkyblockWorldDividerEntry) && predicate.test(entry);
        }
        return predicate;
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
