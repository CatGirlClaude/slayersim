package catgirlclaude.slayersim.client;

import catgirlclaude.slayersim.Slayersim;
import catgirlclaude.slayersim.client.MenuTheme.Palette;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Central client-side manager holding the shared animated background state and
 * persisted {@link MenuTheme} across the title screen and out-of-game menu screens.
 */
public final class MenuThemeManager {

    private static final String THEME_FILE_NAME = "slayersim_theme.txt";
    private static final CalamityBackgroundState SHARED_STATE = new CalamityBackgroundState();
    private static final CalamityBackgroundRenderer SHARED_RENDERER = new CalamityBackgroundRenderer(SHARED_STATE);

    private static MenuTheme currentTheme = MenuTheme.CRIMSON;
    private static boolean loaded = false;

    private MenuThemeManager() {}

    public static void loadSavedTheme() {
        currentTheme = MenuTheme.readFromPath(getConfigPath());
        loaded = true;
    }

    public static MenuTheme getCurrentTheme() {
        if (!loaded) {
            loadSavedTheme();
        }
        return currentTheme;
    }

    public static boolean isCustomThemeActive() {
        return getCurrentTheme().isCustom();
    }

    public static boolean shouldApplyCustomTheme(Minecraft minecraft) {
        return minecraft != null && minecraft.level == null && isCustomThemeActive();
    }

    public static MenuTheme cycleTheme() {
        return cycleTheme(false);
    }

    public static MenuTheme cycleTheme(boolean reverse) {
        currentTheme = reverse ? getCurrentTheme().previous() : getCurrentTheme().next();
        loaded = true;
        try {
            MenuTheme.writeToPath(getConfigPath(), currentTheme);
        } catch (IOException e) {
            Slayersim.LOGGER.warn("Failed to save SlayerSim menu theme preference", e);
        }
        return currentTheme;
    }

    public static CalamityBackgroundState getSharedState() {
        return SHARED_STATE;
    }

    public static void renderSharedBackground(
            GuiGraphicsExtractor guiGraphics,
            int width,
            int height,
            int mouseX,
            int mouseY,
            boolean withSubScreenVeil
    ) {
        MenuTheme theme = getCurrentTheme();
        SHARED_RENDERER.render(guiGraphics, width, height, mouseX, mouseY, theme);
        if (withSubScreenVeil) {
            Palette p = theme.palette();
            guiGraphics.fillGradient(0, 0, width, height, p.subScreenVeilTop(), p.subScreenVeilBottom());
        }
    }

    private static Path getConfigPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(THEME_FILE_NAME);
    }
}
