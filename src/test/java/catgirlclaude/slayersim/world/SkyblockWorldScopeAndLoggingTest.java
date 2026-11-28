package catgirlclaude.slayersim.world;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.logging.SlayerSimLogger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkyblockWorldScopeAndLoggingTest {

    @AfterEach
    void cleanup() {
        SlayerSimLogger.resetDefaults();
        SkyblockWorldScope.reset();
        IslandRegistry.resetDefaults();
    }

    @Test
    void skyblockWorldScopeDetectsDedicatedFolderTrailingDotAndImportState(@TempDir Path tempDir) throws IOException {
        Path dedicated = tempDir.resolve(SkyblockWorldScope.DEDICATED_WORLD_FOLDER);
        Files.createDirectories(dedicated);
        assertTrue(SkyblockWorldScope.isSkyblockSaveDir(dedicated));
        // Regression test: Minecraft's server.getWorldPath(LevelResource.ROOT) appends "."
        assertTrue(SkyblockWorldScope.isSkyblockSaveDir(dedicated.resolve(".")));

        assertTrue(SkyblockWorldScope.needsIslandImport(dedicated.resolve(".")));
        SkyblockWorldScope.markIslandsImported(dedicated.resolve("."));
        assertFalse(SkyblockWorldScope.needsIslandImport(dedicated));

        Path vanilla = tempDir.resolve("New World");
        Files.createDirectories(vanilla);
        assertFalse(SkyblockWorldScope.isSkyblockSaveDir(vanilla));
        assertFalse(SkyblockWorldScope.isSkyblockSaveDir(vanilla.resolve(".")));

        Files.writeString(vanilla.resolve(SkyblockWorldScope.MARKER_FILE), "slayersim=true\n");
        assertTrue(SkyblockWorldScope.isSkyblockSaveDir(vanilla));
        assertTrue(SkyblockWorldScope.needsIslandImport(vanilla));
    }

    @Test
    void profileTracksFirstJoinAndLastIslandAndHubSpawnMatchesUserCoords() {
        SkyblockProfile profile = SkyblockProfile.createDefault();
        assertFalse(profile.hasJoinedSkyblock());
        assertEquals(IslandId.PRIVATE_ISLAND.getId(), profile.getLastIslandId());

        profile.setHasJoinedSkyblock(true);
        profile.setLastIslandId(IslandId.THE_END.getId());
        assertTrue(profile.hasJoinedSkyblock());
        assertEquals(IslandId.THE_END.getId(), profile.getLastIslandId());

        WarpPoint hub = IslandRegistry.getWarp("hub");
        assertNotNull(hub);
        assertEquals(0.0, hub.x(), 1e-6);
        assertEquals(77.0, hub.y(), 1e-6);
        assertEquals(-2.0, hub.z(), 1e-6);
        assertEquals(-180.0f, hub.yaw(), 1e-6);
    }

    @Test
    void loggerFiltersByVerbosityAndCategoryAndFormatsMessages() {
        assertEquals("[SlayerSim][WARP] Warped to Hub",
                SlayerSimLogger.format(SlayerSimLogger.Category.WARP, "Warped to Hub"));

        assertTrue(SlayerSimLogger.isEnabled(SlayerSimLogger.Category.WARP, false));
        assertFalse(SlayerSimLogger.isEnabled(SlayerSimLogger.Category.WARP, true));

        SlayerSimLogger.setVerbosity(SlayerSimLogger.Verbosity.VERBOSE);
        assertTrue(SlayerSimLogger.isEnabled(SlayerSimLogger.Category.WARP, true));

        assertFalse(SlayerSimLogger.toggleCategory(SlayerSimLogger.Category.WARP));
        assertFalse(SlayerSimLogger.isEnabled(SlayerSimLogger.Category.WARP, false));
        assertTrue(SlayerSimLogger.isEnabled(SlayerSimLogger.Category.COMBAT, false));

        SlayerSimLogger.setVerbosity(SlayerSimLogger.Verbosity.OFF);
        assertFalse(SlayerSimLogger.isEnabled(SlayerSimLogger.Category.COMBAT, false));
    }
}
