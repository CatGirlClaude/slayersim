package catgirlclaude.slayersim.client;

import catgirlclaude.slayersim.world.SkyblockWorldScope;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * Revamped SlayerSim title screen featuring a direct one-click "Play SkyBlock" button
 * that creates or opens the dedicated persistent {@code SlayerSim_SkyBlock} world.
 */
public final class SlayersimTitleScreen extends Screen {

    public SlayersimTitleScreen() {
        super(Component.literal("SlayerSim"));
    }

    @Override
    protected void init() {
        super.init();
        int centerX = this.width / 2;
        int topY = Math.max(92, this.height / 2 - 42);
        int fullWidth = 220;
        int halfWidth = 107;
        int btnHeight = 20;

        boolean hasWorld = this.minecraft != null
                && this.minecraft.getLevelSource().levelExists(SkyblockWorldScope.DEDICATED_WORLD_FOLDER);

        Component playLabel = Component.literal(hasWorld ? "Play SkyBlock" : "Play SkyBlock (New Profile)")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);

        this.addRenderableWidget(Button.builder(playLabel, button -> launchDedicatedSkyblockWorld())
                .bounds(centerX - fullWidth / 2, topY, fullWidth, 24)
                .build());

        this.addRenderableWidget(Button.builder(Component.literal("Singleplayer"),
                        button -> this.minecraft.setScreen(new SelectWorldScreen(this)))
                .bounds(centerX - fullWidth / 2, topY + 32, halfWidth, btnHeight)
                .build());

        this.addRenderableWidget(Button.builder(Component.literal("Multiplayer"),
                        button -> this.minecraft.setScreen(new JoinMultiplayerScreen(this)))
                .bounds(centerX + 3, topY + 32, halfWidth, btnHeight)
                .build());

        this.addRenderableWidget(Button.builder(Component.literal("Options..."),
                        button -> this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options, false)))
                .bounds(centerX - fullWidth / 2, topY + 58, halfWidth, btnHeight)
                .build());

        this.addRenderableWidget(Button.builder(Component.literal("Quit Game"),
                        button -> this.minecraft.stop())
                .bounds(centerX + 3, topY + 58, halfWidth, btnHeight)
                .build());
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
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fillGradient(0, 0, this.width, this.height, 0xFF0D0819, 0xFF1B0F33);
        int centerX = this.width / 2;
        int bannerY = Math.max(28, this.height / 2 - 102);

        guiGraphics.fill(centerX - 135, bannerY + 38, centerX + 135, bannerY + 40, 0xFFAA44FF);
        guiGraphics.centeredText(this.font,
                Component.literal("SLAYERSIM").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                centerX, bannerY, 0xFFFFFFFF);
        guiGraphics.centeredText(this.font,
                Component.literal("Hypixel SkyBlock Combat & Slayer Sandbox").withStyle(ChatFormatting.LIGHT_PURPLE),
                centerX, bannerY + 16, 0xFFD8B4FE);
        guiGraphics.centeredText(this.font,
                Component.literal("Voidgloom Seraph  •  Inferno Demonlord  •  Minecraft 26.1").withStyle(ChatFormatting.GRAY),
                centerX, bannerY + 46, 0xFF9CA3AF);

        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);

        guiGraphics.centeredText(this.font,
                Component.literal("Dedicated World: " + SkyblockWorldScope.DEDICATED_WORLD_FOLDER).withStyle(ChatFormatting.DARK_GRAY),
                centerX, this.height - 18, 0xFF6B7280);
    }
}
