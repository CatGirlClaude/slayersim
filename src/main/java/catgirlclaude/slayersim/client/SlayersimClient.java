package catgirlclaude.slayersim.client;

import catgirlclaude.slayersim.Slayersim;
import net.fabricmc.api.ClientModInitializer;

/**
 * Optional, non-vital client entrypoint for UX polish (revamped title screen and
 * dedicated SkyBlock world launch flow). Never required by core server-side gameplay.
 */
public final class SlayersimClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        MenuThemeManager.loadSavedTheme();
        SlayersimOptionsManager.loadSavedOptions();
        Slayersim.LOGGER.info("SlayerSim optional client layer initialized.");
    }
}
