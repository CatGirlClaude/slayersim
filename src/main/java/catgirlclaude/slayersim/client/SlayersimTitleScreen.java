package catgirlclaude.slayersim.client;

import catgirlclaude.slayersim.world.SkyblockWorldScope;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * Revamped SlayerSim title screen featuring a Terraria Calamity-inspired
 * animated background and a clean player-focused menu.
 */
public final class SlayersimTitleScreen extends Screen {

    private final CalamityBackgroundState backgroundState = new CalamityBackgroundState();
    private final CalamityBackgroundRenderer backgroundRenderer = new CalamityBackgroundRenderer(this.backgroundState);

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

        this.addRenderableWidget(new CalamityMenuButton(
                leftX, topY, buttonWidth, 24,
                Component.literal("Play SkyBlock").withStyle(ChatFormatting.BOLD),
                button -> launchDedicatedSkyblockWorld(),
                true
        ));

        this.addRenderableWidget(new CalamityMenuButton(
                leftX, topY + 30, buttonWidth, 20,
                Component.literal("Singleplayer"),
                button -> this.minecraft.setScreen(new SelectWorldScreen(this)),
                false
        ));

        this.addRenderableWidget(new CalamityMenuButton(
                leftX, topY + 56, buttonWidth, 20,
                Component.literal("Options"),
                button -> this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options, false)),
                false
        ));

        this.addRenderableWidget(new CalamityMenuButton(
                leftX, topY + 82, buttonWidth, 20,
                Component.literal("Quit"),
                button -> this.minecraft.stop(),
                false
        ));
    }

    private void launchDedicatedSkyblockWorld() {
        if (this.minecraft == null) {
            return;
        }
        String folder = SkyblockWorldScope.DEDICATED_WORLD_FOLDER;
        if (this.minecraft.getLevelSource().levelExists(folder)) {
            this.minecraft.createWorldOpenFlows().openWorld(folder, () -> this.minecraft.setScreen(this));
            return;
        }
        LevelSettings settings = new LevelSettings(
                "SlayerSim SkyBlock",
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
                WorldPresets::createFlatWorldDimensions,
                this
        );
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.backgroundRenderer.render(guiGraphics, this.width, this.height, mouseX, mouseY);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        int centerX = this.width / 2;
        int topY = Math.max(92, Math.min(this.height - 110, this.height / 2 - 22));
        float bob = (float) Math.sin(this.backgroundState.getTimeSeconds() * 1.15f) * 2.0f;
        float scale = this.width < 320 ? 2.2f : 3.0f;
        float titleY = Math.max(24.0f, topY - 62.0f);

        Component titleText = Component.literal("SLAYERSIM").withStyle(ChatFormatting.BOLD);

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate((float) centerX, titleY + bob);
        guiGraphics.pose().scale(scale);
        guiGraphics.centeredText(this.font, titleText, 1, 2, 0xDD1A0408);
        guiGraphics.centeredText(this.font, titleText, 0, 1, 0x88A82414);
        guiGraphics.centeredText(this.font, titleText, 0, 0, 0xFFF7C95C);
        guiGraphics.pose().popMatrix();

        int dividerY = (int) (titleY + 30.0f + bob);
        int halfSpan = this.width < 320 ? 78 : 112;
        guiGraphics.fill(centerX - halfSpan, dividerY, centerX - 36, dividerY + 1, 0x667A1A1E);
        guiGraphics.fill(centerX + 36, dividerY, centerX + halfSpan, dividerY + 1, 0x667A1A1E);
        guiGraphics.fill(centerX - 36, dividerY, centerX + 36, dividerY + 1, 0xCCBA381E);
        guiGraphics.fill(centerX - 16, dividerY, centerX + 16, dividerY + 1, 0xFFF5B841);
        guiGraphics.fill(centerX - 1, dividerY - 1, centerX + 2, dividerY + 2, 0xFFFFE082);

        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
    }

    private static final class CalamityMenuButton extends Button {

        private final boolean primary;

        private CalamityMenuButton(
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
            int x = this.getX();
            int y = this.getY();
            int w = this.getWidth();
            int h = this.getHeight();
            boolean highlighted = this.isHoveredOrFocused();

            int topFill;
            int bottomFill;
            int borderColor;
            int labelColor;

            if (highlighted) {
                topFill = this.primary ? 0xDD4A1415 : 0xD43D1017;
                bottomFill = this.primary ? 0xEE6E2219 : 0xE85E1B1A;
                borderColor = this.primary ? 0xFFFFD066 : 0xFFFF9A36;
                labelColor = this.primary ? 0xFFFFE58F : 0xFFFFFFFF;
            } else {
                topFill = this.primary ? 0xCC210A0E : 0xB811050A;
                bottomFill = this.primary ? 0xE0361114 : 0xD41D0810;
                borderColor = this.primary ? 0xCC9E3C1E : 0xAA5E1C24;
                labelColor = this.primary ? 0xFFFFCA5C : 0xFFE8D8C8;
            }

            g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, topFill, bottomFill);
            g.outline(x, y, w, h, borderColor);
            g.fill(x + 2, y + 1, x + w - 2, y + 2, highlighted ? 0x55FFD080 : 0x28FF8844);

            if (highlighted) {
                int midY = y + h / 2;
                int pipColor = this.primary ? 0xFFFFE082 : 0xFFFF9A36;
                g.fill(x + 6, midY - 1, x + 9, midY + 2, pipColor);
                g.fill(x + w - 9, midY - 1, x + w - 6, midY + 2, pipColor);
            }

            Font font = Minecraft.getInstance().font;
            int textY = y + (h - 8) / 2;
            g.centeredText(font, this.getMessage(), x + w / 2, textY, labelColor);
        }
    }
}
