package catgirlclaude.slayersim.world;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IslandRegistryTest {

    @AfterEach
    void restoreDefaults() {
        IslandRegistry.resetDefaults();
    }

    @Test
    void resolvesDefaultPlaceholderWarpsAndAliases() {
        WarpPoint sepulture = IslandRegistry.getWarp("sepulture");
        assertNotNull(sepulture);
        assertTrue(sepulture.placeholder());
        assertEquals(IslandId.THE_END, sepulture.island());
        assertEquals(sepulture, IslandRegistry.getWarp("void"));

        WarpPoint smoldering = IslandRegistry.getWarp("tomb");
        assertNotNull(smoldering);
        assertEquals(IslandId.CRIMSON_ISLE, smoldering.island());
    }

    @Test
    void resolvesSubAreasAndFallbackDisplayName() {
        assertEquals("Dragon's Nest", IslandRegistry.getDisplayLocation(IslandId.THE_END, 64.0, 70.0, 0.0));
        assertEquals("Void Sepulture", IslandRegistry.getDisplayLocation(IslandId.THE_END, 128.0, 70.0, 0.0));
        assertEquals("The End", IslandRegistry.getDisplayLocation(IslandId.THE_END, 500.0, 70.0, 500.0));
    }

    @Test
    void savesAndReloadsWarpOverrides(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("warps.json");
        WarpPoint sepulture = IslandRegistry.getWarp("sepulture")
                .withPosition(IslandId.THE_END, -580.5, 25.0, -290.5, 90.0f, 0.0f, false);
        IslandRegistry.updateWarp(sepulture);
        IslandRegistry.saveOverrides(file);

        IslandRegistry.resetDefaults();
        assertTrue(IslandRegistry.getWarp("sepulture").placeholder());

        IslandRegistry.loadOverrides(file);
        WarpPoint reloaded = IslandRegistry.getWarp("sepulture");
        assertFalse(reloaded.placeholder());
        assertEquals(-580.5, reloaded.x(), 1e-6);
        assertEquals(25.0, reloaded.y(), 1e-6);
        assertEquals(-290.5, reloaded.z(), 1e-6);
    }
}
