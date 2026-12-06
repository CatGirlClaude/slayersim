package catgirlclaude.slayersim.mixin.client;

import catgirlclaude.slayersim.client.SlayersimOptionsScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

/**
 * Adds a "SlayerSim Options..." button to the vanilla Options screen.
 */
@Mixin(OptionsScreen.class)
public abstract class OptionsScreenMixin extends Screen {

    protected OptionsScreenMixin(Component title) {
        super(title);
    }

    @Inject(
            method = "init",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/layouts/HeaderAndFooterLayout;addToContents(Lnet/minecraft/client/gui/layouts/LayoutElement;)Lnet/minecraft/client/gui/layouts/LayoutElement;"
            ),
            locals = LocalCapture.CAPTURE_FAILHARD
    )
    private void slayersim$addOptionsButton(
            CallbackInfo ci,
            LinearLayout header,
            LinearLayout subHeader,
            GridLayout gridLayout,
            GridLayout.RowHelper helper,
            Button telemetryButton
    ) {
        Button slayersimOptionsButton = Button.builder(
                        Component.literal("SlayerSim Options..."),
                        button -> {
                            if (this.minecraft != null) {
                                this.minecraft.gui.setScreen(new SlayersimOptionsScreen(this));
                            }
                        }
                )
                .width(308)
                .build();
        helper.addChild(slayersimOptionsButton, 2);
    }
}
