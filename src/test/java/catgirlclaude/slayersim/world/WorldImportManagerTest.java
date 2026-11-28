package catgirlclaude.slayersim.world;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldImportManagerTest {

    @Test
    void copiesOnlyMcaFilesAndIgnoresBobbyMetadata(@TempDir Path tempDir) throws IOException {
        Path source = tempDir.resolve("source");
        Path target = tempDir.resolve("target/region");
        Files.createDirectories(source);

        Files.writeString(source.resolve("r.0.0.mca"), "region00");
        Files.writeString(source.resolve("r.-1.2.mca"), "region-12");
        Files.writeString(source.resolve("r.0.0.mca.meta"), "metadata");
        Files.writeString(source.resolve("last_access"), "12345");
        Files.createDirectories(source.resolve("subdir"));

        WorldImportManager.ImportReport report = WorldImportManager.importRegionFiles(source, target);

        assertFalse(report.targetAlreadyPopulated());
        assertEquals(2, report.copiedCount());
        assertEquals(3, report.skippedCount());
        assertTrue(Files.exists(target.resolve("r.0.0.mca")));
        assertTrue(Files.exists(target.resolve("r.-1.2.mca")));
        assertFalse(Files.exists(target.resolve("r.0.0.mca.meta")));
        assertFalse(Files.exists(target.resolve("last_access")));

        // Source directory remains untouched
        assertTrue(Files.exists(source.resolve("r.0.0.mca.meta")));
        assertTrue(Files.exists(source.resolve("last_access")));
    }

    @Test
    void doesNotOverwriteAlreadyPopulatedTargetRegion(@TempDir Path tempDir) throws IOException {
        Path source = tempDir.resolve("source");
        Path target = tempDir.resolve("target/region");
        Files.createDirectories(source);
        Files.createDirectories(target);

        Files.writeString(source.resolve("r.0.0.mca"), "new-data");
        Files.writeString(target.resolve("r.0.0.mca"), "existing-data");

        WorldImportManager.ImportReport report = WorldImportManager.importRegionFiles(source, target);

        assertTrue(report.targetAlreadyPopulated());
        assertEquals(0, report.copiedCount());
        assertEquals("existing-data", Files.readString(target.resolve("r.0.0.mca")));

        Files.writeString(target.resolve("r.99.99.mca"), "stale-empty-void");
        WorldImportManager.ImportReport forced = WorldImportManager.importRegionFiles(source, target, true);
        assertFalse(forced.targetAlreadyPopulated());
        assertEquals(1, forced.copiedCount());
        assertEquals("new-data", Files.readString(target.resolve("r.0.0.mca")));
        assertFalse(Files.exists(target.resolve("r.99.99.mca")));
    }

    @Test
    void discoversStillmapSaveRegionDirAndIgnoresPoi(@TempDir Path tempDir) throws IOException {
        Path configWorlds = tempDir.resolve("config/slayersim/worlds");
        Path savesDir = tempDir.resolve("saves");
        Path netherPoi = savesDir.resolve("Stillmap - crimson island/dimensions/minecraft/the_nether/poi");
        Path netherRegion = savesDir.resolve("Stillmap - crimson island/dimensions/minecraft/the_nether/region");
        Files.createDirectories(configWorlds);
        Files.createDirectories(netherPoi);
        Files.createDirectories(netherRegion);

        Files.writeString(netherPoi.resolve("r.-1.-2.mca"), "poi-ignored");
        Files.writeString(netherRegion.resolve("r.-1.-2.mca"), "real-region");

        Path resolved = WorldImportManager.resolveRegionSourceDir(configWorlds, savesDir, IslandId.CRIMSON_ISLE);
        assertNotNull(resolved);
        assertEquals(netherRegion, resolved);
    }

    @Test
    void fallsBackToBundledWorldDirWhenConfigAndSavesAreEmpty(@TempDir Path tempDir) throws IOException {
        Path configWorlds = tempDir.resolve("config/slayersim/worlds");
        Path savesDir = tempDir.resolve("saves");
        Path bundledHub = tempDir.resolve("jar/worlds/hub");
        Files.createDirectories(configWorlds);
        Files.createDirectories(savesDir);
        Files.createDirectories(bundledHub);
        Files.writeString(bundledHub.resolve("r.0.0.mca"), "bundled-hub");

        Path resolved = WorldImportManager.resolveRegionSourceDir(configWorlds, savesDir, bundledHub, IslandId.HUB);
        assertNotNull(resolved);
        assertEquals(bundledHub, resolved);
    }
}
