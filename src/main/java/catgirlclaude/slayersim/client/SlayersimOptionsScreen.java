package catgirlclaude.slayersim.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Client-side SlayerSim options screen accessible from the vanilla Options menu.
 */
public final class SlayersimOptionsScreen extends Screen {

    private static final int WIDGET_WIDTH = 220;
    private static final int WIDGET_HEIGHT = 20;

    private final Screen lastScreen;
    private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);

    public SlayersimOptionsScreen(Screen lastScreen) {
        super(Component.literal("SlayerSim Options"));
        this.lastScreen = lastScreen;
    }

    @Override
    protected void init() {
        this.layout.addTitleHeader(this.title, this.font);

        LinearLayout content = this.layout.addToContents(LinearLayout.vertical().spacing(8));
        content.defaultCellSetting().alignHorizontallyCenter();

        CycleButton<Boolean> spooferToggle = CycleButton.onOffBuilder(SlayersimOptionsManager.isSpoofedPingEnabled())
                .withTooltip(enabled -> Tooltip.create(
                        Component.literal("Toggle simulated multiplayer ping on or off without changing the slider value.")
                ))
                .create(
                        0,
                        0,
                        WIDGET_WIDTH,
                        WIDGET_HEIGHT,
                        Component.literal("Ping Spoofer"),
                        (button, enabled) -> SlayersimOptionsManager.setSpoofedPingEnabled(enabled)
                );
        content.addChild(spooferToggle);

        SpoofedPingSlider pingSlider = new SpoofedPingSlider(
                0,
                0,
                WIDGET_WIDTH,
                WIDGET_HEIGHT,
                SlayersimOptionsManager.getSpoofedPingMs()
        );
        content.addChild(pingSlider);

        if (this.minecraft != null && this.minecraft.level != null) {
            content.addChild(new StringWidget(
                    Component.literal("Rejoin world for ping changes to take effect").withStyle(ChatFormatting.GRAY),
                    this.font
            ));
        }

        this.layout.addToFooter(
                Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
                        .width(200)
                        .build()
        );

        this.layout.visitWidgets(this::addRenderableWidget);
        this.repositionElements();
    }

    @Override
    protected void repositionElements() {
        this.layout.arrangeElements();
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.lastScreen);
        }
    }

    private static final class SpoofedPingSlider extends AbstractSliderButton {

        private int pingMs;

        private SpoofedPingSlider(int x, int y, int width, int height, int initialPingMs) {
            super(
                    x,
                    y,
                    width,
                    height,
                    CommonComponents.EMPTY,
                    SlayersimOptions.sliderValueFromPingMs(initialPingMs)
            );
            this.pingMs = SlayersimOptions.pingMsFromSliderValue(this.value);
            this.setTooltip(Tooltip.create(
                    Component.literal("Simulated multiplayer latency via SharedConstants (0-1000 ms, 10 ms steps).")
            ));
            this.updateMessage();
        }

        @Override
        protected void setValue(double newValue) {
            int snappedPingMs = SlayersimOptions.pingMsFromSliderValue(newValue);
            double snappedValue = SlayersimOptions.sliderValueFromPingMs(snappedPingMs);
            super.setValue(snappedValue);
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            if (this.canChangeValue && (event.isLeft() || event.isRight())) {
                int delta = event.isLeft() ? -SlayersimOptions.SPOOFED_PING_STEP_MS : SlayersimOptions.SPOOFED_PING_STEP_MS;
                int nextPingMs = SlayersimOptions.normalizePingMs(this.pingMs + delta);
                this.setValue(SlayersimOptions.sliderValueFromPingMs(nextPingMs));
                return true;
            }
            return super.keyPressed(event);
        }

        @Override
        protected void updateMessage() {
            this.pingMs = SlayersimOptions.pingMsFromSliderValue(this.value);
            this.setMessage(Component.literal("Spoofed Ping: " + this.pingMs + " ms"));
        }

        @Override
        protected void applyValue() {
            this.pingMs = SlayersimOptions.pingMsFromSliderValue(this.value);
            SlayersimOptionsManager.setSpoofedPingMs(this.pingMs);
        }
    }
}
