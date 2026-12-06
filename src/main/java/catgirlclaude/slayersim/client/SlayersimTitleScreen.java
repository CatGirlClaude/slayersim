package catgirlclaude.slayersim.client;

import catgirlclaude.slayersim.client.MenuTheme.Palette;
import catgirlclaude.slayersim.world.SkyblockWorldScope;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * Revamped SlayerSim title screen featuring a Terraria Calamity-inspired
 * animated background, a clean player-focused menu, and a theme switcher.
 */
public final class SlayersimTitleScreen extends Screen {

    public SlayersimTitleScreen() {
        super(Component.literal("SlayerSim"));
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    protected void init() {
        super.init();
        int centerX = this.width / 2;
        int buttonWidth = Math.min(196, Math.max(140, this.width - 32));
        int leftX = centerX - buttonWidth / 2;
        int topY = Math.max(92, Math.min(this.height - 110, this.height / 2 - 22));

        this.addRenderableWidget(new ThemedMenuButton(
                leftX, topY, buttonWidth, 24,
                Component.literal("Play SkyBlock").withStyle(ChatFormatting.BOLD),
                button -> launchDedicatedSkyblockWorld(),
                true
        ));

        this.addRenderableWidget(new ThemedMenuButton(
                leftX, topY + 30, buttonWidth, 20,
                Component.literal("Singleplayer"),
                button -> this.minecraft.gui.setScreen(new SelectWorldScreen(this)),
                false
        ));

        this.addRenderableWidget(new ThemedMenuButton(
                leftX, topY + 56, buttonWidth, 20,
                Component.literal("Options"),
                button -> this.minecraft.gui.setScreen(new OptionsScreen(this, this.minecraft.options, false)),
                false
        ));

        this.addRenderableWidget(new ThemedMenuButton(
                leftX, topY + 82, buttonWidth, 20,
                Component.literal("Quit"),
                button -> this.minecraft.stop(),
                false
        ));

        int toggleW = 122;
        int toggleH = 20;
        int toggleX = Math.max(8, this.width - toggleW - 10);
        int toggleY = Math.max(8, this.height - toggleH - 10);
        this.addRenderableWidget(new ThemeToggleButton(toggleX, toggleY, toggleW, toggleH));
    }

    private void launchDedicatedSkyblockWorld() {
        if (this.minecraft == null) {
            return;
        }
        String folder = SkyblockWorldScope.DEDICATED_WORLD_FOLDER;
        if (this.minecraft.getLevelSource().levelExists(folder)) {
            this.minecraft.createWorldOpenFlows().openWorld(folder, () -> this.minecraft.gui.setScreen(this));
            return;
        }
        LevelSettings settings = new LevelSettings(
                SkyblockWorldScope.DEDICATED_WORLD_NAME,
                GameType.SURVIVAL,
                LevelSettings.DifficultySettings.DEFAULT,
                true,
                WorldDataConfiguration.DEFAULT
        );
        WorldOptions worldOptions = new WorldOptions(0L, false, false);
        this.minecraft.createWorldOpenFlows().createFreshLevel(
                folder,
                settings,
                worldOptions,
                registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                this
        );
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (MenuThemeManager.isCustomThemeActive()) {
            MenuThemeManager.renderSharedBackground(guiGraphics, this.width, this.height, mouseX, mouseY, false);
        } else {
            this.extractPanorama(guiGraphics, partialTick);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        MenuTheme theme = MenuThemeManager.getCurrentTheme();
        int centerX = this.width / 2;
        int topY = Math.max(92, Math.min(this.height - 110, this.height / 2 - 22));
        float bob = (float) Math.sin(MenuThemeManager.getSharedState().getTimeSeconds() * 1.15f) * 2.0f;
        float scale = this.width < 320 ? 2.2f : 3.0f;
        float titleY = Math.max(24.0f, topY - 62.0f);

        Component titleText = Component.literal("SLAYERSIM").withStyle(ChatFormatting.BOLD);

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate((float) centerX, titleY + bob);
        guiGraphics.pose().scale(scale);
        if (theme.isCustom()) {
            Palette p = theme.palette();
            guiGraphics.centeredText(this.font, titleText, 1, 2, p.titleShadowDark());
            guiGraphics.centeredText(this.font, titleText, 0, 1, p.titleShadowGlow());
            guiGraphics.centeredText(this.font, titleText, 0, 0, p.titleColor());
        } else {
            guiGraphics.centeredText(this.font, titleText, 1, 2, 0xDD1A1408);
            guiGraphics.centeredText(this.font, titleText, 0, 0, 0xFFFFD859);
        }
        guiGraphics.pose().popMatrix();

        if (theme.isCustom()) {
            Palette p = theme.palette();
            int dividerY = (int) (titleY + 30.0f + bob);
            int halfSpan = this.width < 320 ? 78 : 112;
            guiGraphics.fill(centerX - halfSpan, dividerY, centerX - 36, dividerY + 1, p.dividerOuter());
            guiGraphics.fill(centerX + 36, dividerY, centerX + halfSpan, dividerY + 1, p.dividerOuter());
            guiGraphics.fill(centerX - 36, dividerY, centerX + 36, dividerY + 1, p.dividerMid());
            guiGraphics.fill(centerX - 16, dividerY, centerX + 16, dividerY + 1, p.dividerCenter());
            guiGraphics.fill(centerX - 1, dividerY - 1, centerX + 2, dividerY + 2, p.dividerPip());
        }

        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
    }

    private static final class ThemedMenuButton extends Button {

        private final boolean primary;

        private ThemedMenuButton(
                int x,
                int y,
                int width,
                int height,
                Component message,
                OnPress onPress,
                boolean primary
        ) {
            super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
            this.primary = primary;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
            MenuTheme theme = MenuThemeManager.getCurrentTheme();
            if (!theme.isCustom()) {
                this.extractDefaultSprite(g);
                this.extractDefaultLabel(g.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE));
                return;
            }

            boolean highlighted = this.isHoveredOrFocused();
            MenuThemeWidgetRenderer.renderButtonFrame(
                    g,
                    this.getX(),
                    this.getY(),
                    this.getWidth(),
                    this.getHeight(),
                    this.active,
                    highlighted,
                    this.primary,
                    this.alpha,
                    theme
            );

            Palette p = theme.palette();
            int labelColor;
            if (!this.active) {
                labelColor = p.disabledLabel();
            } else if (highlighted) {
                labelColor = this.primary ? p.primaryHoverLabel() : p.btnHoverLabel();
            } else {
                labelColor = this.primary ? p.primaryLabel() : p.btnLabel();
            }

            Font font = Minecraft.getInstance().font;
            int textY = this.getY() + (this.getHeight() - 8) / 2;
            g.centeredText(font, this.getMessage(), this.getX() + this.getWidth() / 2, textY, labelColor);
        }
    }

    private static final class ThemeToggleButton extends Button {

        private ThemeToggleButton(int x, int y, int width, int height) {
            super(x, y, width, height, createLabel(MenuThemeManager.getCurrentTheme()), button -> {}, DEFAULT_NARRATION);
        }

        @Override
        public void onPress(InputWithModifiers input) {
            boolean reverse = input != null && input.hasShiftDown();
            MenuTheme next = MenuThemeManager.cycleTheme(reverse);
            this.setMessage(createLabel(next));
        }

        private static Component createLabel(MenuTheme theme) {
            return Component.literal("Theme: " + theme.displayName());
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
            MenuTheme theme = MenuThemeManager.getCurrentTheme();
            int x = this.getX();
            int y = this.getY();
            int w = this.getWidth();
            int h = this.getHeight();
            boolean highlighted = this.isHoveredOrFocused();

            int labelColor;
            if (theme.isCustom()) {
                MenuThemeWidgetRenderer.renderButtonFrame(g, x, y, w, h, this.active, highlighted, false, this.alpha, theme);
                Palette p = theme.palette();
                labelColor = highlighted ? p.btnHoverLabel() : p.btnLabel();
            } else {
                this.extractDefaultSprite(g);
                labelColor = 0xFFFFFFFF;
            }

            int swatchX = x + 7;
            int swatchY = y + (h - 8) / 2;
            g.fill(swatchX - 1, swatchY - 1, swatchX + 9, swatchY + 9, 0xCC000000);
            g.fill(swatchX, swatchY, swatchX + 8, swatchY + 8, theme.swatchColor());
            g.fill(swatchX, swatchY, swatchX + 8, swatchY + 1, 0x44FFFFFF);

            Font font = Minecraft.getInstance().font;
            int textY = y + (h - 8) / 2;
            g.text(font, this.getMessage(), x + 20, textY, labelColor);
        }
    }
}
