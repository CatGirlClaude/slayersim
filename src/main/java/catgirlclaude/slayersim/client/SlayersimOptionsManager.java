package catgirlclaude.slayersim.client;

import catgirlclaude.slayersim.Slayersim;
import catgirlclaude.slayersim.mixin.client.SharedConstantsAccessor;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Central client-side manager for persisted {@link SlayersimOptions} and applying them
 * to Minecraft {@link net.minecraft.SharedConstants}.
 */
public final class SlayersimOptionsManager {

    private static final String OPTIONS_FILE_NAME = "slayersim_options.properties";

    private static SlayersimOptions currentOptions = SlayersimOptions.defaults();
    private static boolean loaded = false;

    private SlayersimOptionsManager() {}

    public static void loadSavedOptions() {
        currentOptions = SlayersimOptions.readFromPath(getConfigPath());
        loaded = true;
        applyToSharedConstants();
    }

    public static SlayersimOptions getOptions() {
        if (!loaded) {
            loadSavedOptions();
        }
        return currentOptions;
    }

    public static boolean isSpoofedPingEnabled() {
        return getOptions().spoofedPingEnabled();
    }

    public static int getSpoofedPingMs() {
        return getOptions().spoofedPingMs();
    }

    public static int getEffectiveSpoofedPingMs() {
        return getOptions().effectivePingMs();
    }

    public static void setSpoofedPingEnabled(boolean enabled) {
        updateOptions(getOptions().withSpoofedPingEnabled(enabled));
    }

    public static void setSpoofedPingMs(int pingMs) {
        updateOptions(getOptions().withSpoofedPingMs(pingMs));
    }

    public static void applyToSharedConstants() {
        SharedConstantsAccessor.slayersim$setDebugFakeLatencyMs(getOptions().effectivePingMs());
    }

    private static void updateOptions(SlayersimOptions updated) {
        currentOptions = updated;
        loaded = true;
        applyToSharedConstants();
        try {
            SlayersimOptions.writeToPath(getConfigPath(), currentOptions);
        } catch (IOException e) {
            Slayersim.LOGGER.warn("Failed to save SlayerSim options", e);
        }
    }

    private static Path getConfigPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(OPTIONS_FILE_NAME);
    }
}
