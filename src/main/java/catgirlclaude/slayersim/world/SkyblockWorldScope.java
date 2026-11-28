package catgirlclaude.slayersim.world;

import catgirlclaude.slayersim.logging.SlayerSimLogger;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Scopes SlayerSim's SkyBlock gameplay, HUD, world imports, and dimension rules
 * strictly to the dedicated SkyBlock world ({@link #DEDICATED_WORLD_FOLDER}) or any world
 * opted in via {@link #MARKER_FILE} / {@code /slayersim enableworld}.
 */
public final class SkyblockWorldScope {

    public static final String DEDICATED_WORLD_FOLDER = "SlayerSim_SkyBlock";
    public static final String MARKER_FILE = "slayersim_skyblock.marker";

    private static volatile boolean active = false;

    private SkyblockWorldScope() {
    }

    public static boolean isActive() {
        return active;
    }

    public static void reset() {
        active = false;
    }

    public static boolean isSkyblockSaveDir(Path saveRoot) {
        if (saveRoot == null) {
            return false;
        }
        Path fileName = saveRoot.getFileName();
        if (fileName != null && DEDICATED_WORLD_FOLDER.equalsIgnoreCase(fileName.toString())) {
            return true;
        }
        return Files.exists(saveRoot.resolve(MARKER_FILE));
    }

    public static boolean evaluateForServer(MinecraftServer server) {
        if (server == null) {
            active = false;
            return false;
        }
        Path saveRoot = server.getWorldPath(LevelResource.ROOT);
        boolean matched = isSkyblockSaveDir(saveRoot);
        active = matched;
        if (matched) {
            ensureMarkerFile(saveRoot);
            SlayerSimLogger.info(SlayerSimLogger.Category.WORLD,
                    "Dedicated SkyBlock world active at '" + saveRoot.getFileName() + "'");
        } else {
            SlayerSimLogger.info(SlayerSimLogger.Category.WORLD,
                    "Vanilla world '" + saveRoot.getFileName() + "' detected — SlayerSim gameplay disabled (use /slayersim enableworld to opt in).");
        }
        return matched;
    }

    public static boolean enableForServer(MinecraftServer server) {
        if (server == null) {
            return false;
        }
        Path saveRoot = server.getWorldPath(LevelResource.ROOT);
        ensureMarkerFile(saveRoot);
        active = true;
        SlayerSimLogger.info(SlayerSimLogger.Category.WORLD,
                "Enabled SlayerSim SkyBlock mode on world '" + saveRoot.getFileName() + "'");
        return true;
    }

    private static void ensureMarkerFile(Path saveRoot) {
        if (saveRoot == null) {
            return;
        }
        Path marker = saveRoot.resolve(MARKER_FILE);
        if (!Files.exists(marker)) {
            try {
                Files.createDirectories(saveRoot);
                Files.writeString(marker, "slayersim=true\n");
            } catch (IOException e) {
                SlayerSimLogger.warn(SlayerSimLogger.Category.WORLD,
                        "Could not write SkyBlock marker file: " + e.getMessage());
            }
        }
    }
}
