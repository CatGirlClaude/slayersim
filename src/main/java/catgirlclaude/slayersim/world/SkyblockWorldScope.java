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
    public static final String DEDICATED_WORLD_NAME = "SkyBlock";
    public static final String MARKER_FILE = "slayersim_skyblock.marker";

    private static final String IMPORTED_TOKEN = "islands_imported=true";
    private static volatile boolean active = false;

    private SkyblockWorldScope() {
    }

    public static boolean isActive() {
        return active;
    }

    public static void reset() {
        active = false;
    }

    /**
     * Normalizes a save root path so trailing segments like {@code .} (returned by
     * {@code server.getWorldPath(LevelResource.ROOT)}) resolve to the actual world folder name.
     */
    public static Path normalizeSaveRoot(Path saveRoot) {
        if (saveRoot == null) {
            return null;
        }
        return saveRoot.toAbsolutePath().normalize();
    }

    public static boolean isSkyblockSaveDir(Path saveRoot) {
        Path normalized = normalizeSaveRoot(saveRoot);
        if (normalized == null) {
            return false;
        }
        Path fileName = normalized.getFileName();
        if (fileName != null && DEDICATED_WORLD_FOLDER.equalsIgnoreCase(fileName.toString())) {
            return true;
        }
        return Files.exists(normalized.resolve(MARKER_FILE));
    }

    public static boolean evaluateForServer(MinecraftServer server) {
        if (server == null) {
            active = false;
            return false;
        }
        Path saveRoot = normalizeSaveRoot(server.getWorldPath(LevelResource.ROOT));
        String folderName = saveRoot != null && saveRoot.getFileName() != null
                ? saveRoot.getFileName().toString()
                : "unknown";
        boolean matched = isSkyblockSaveDir(saveRoot);
        active = matched;
        if (matched) {
            ensureMarkerFile(saveRoot, false);
            SlayerSimLogger.info(SlayerSimLogger.Category.WORLD,
                    "Dedicated SkyBlock world active at '" + folderName + "'");
        } else {
            SlayerSimLogger.info(SlayerSimLogger.Category.WORLD,
                    "Vanilla world '" + folderName + "' detected — SlayerSim gameplay disabled (use /slayersim enableworld to opt in).");
        }
        return matched;
    }

    public static boolean enableForServer(MinecraftServer server) {
        if (server == null) {
            return false;
        }
        Path saveRoot = normalizeSaveRoot(server.getWorldPath(LevelResource.ROOT));
        ensureMarkerFile(saveRoot, false);
        active = true;
        String folderName = saveRoot != null && saveRoot.getFileName() != null
                ? saveRoot.getFileName().toString()
                : "unknown";
        SlayerSimLogger.info(SlayerSimLogger.Category.WORLD,
                "Enabled SlayerSim SkyBlock mode on world '" + folderName + "'");
        return true;
    }

    public static boolean needsIslandImport(MinecraftServer server) {
        if (server == null) {
            return false;
        }
        return needsIslandImport(server.getWorldPath(LevelResource.ROOT));
    }

    public static boolean needsIslandImport(Path saveRoot) {
        Path normalized = normalizeSaveRoot(saveRoot);
        if (normalized == null) {
            return false;
        }
        Path marker = normalized.resolve(MARKER_FILE);
        if (!Files.exists(marker)) {
            return true;
        }
        try {
            String contents = Files.readString(marker);
            return !contents.contains(IMPORTED_TOKEN);
        } catch (IOException e) {
            return true;
        }
    }

    public static void markIslandsImported(MinecraftServer server) {
        if (server == null) {
            return;
        }
        markIslandsImported(server.getWorldPath(LevelResource.ROOT));
    }

    public static void markIslandsImported(Path saveRoot) {
        ensureMarkerFile(normalizeSaveRoot(saveRoot), true);
    }

    private static void ensureMarkerFile(Path saveRoot, boolean markImported) {
        if (saveRoot == null) {
            return;
        }
        Path marker = saveRoot.resolve(MARKER_FILE);
        try {
            if (!Files.exists(marker)) {
                Files.createDirectories(saveRoot);
                Files.writeString(marker, markImported
                        ? "slayersim=true\n" + IMPORTED_TOKEN + "\n"
                        : "slayersim=true\nislands_imported=false\n");
            } else if (markImported) {
                String current = Files.readString(marker);
                if (!current.contains(IMPORTED_TOKEN)) {
                    Files.writeString(marker, "slayersim=true\n" + IMPORTED_TOKEN + "\n");
                }
            }
        } catch (IOException e) {
            SlayerSimLogger.warn(SlayerSimLogger.Category.WORLD,
                    "Could not write SkyBlock marker file: " + e.getMessage());
        }
    }
}
