package catgirlclaude.slayersim.world;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class IslandRegistryTest {

    @AfterEach
    void restoreDefaults() {
        IslandRegistry.resetDefaults();
    }

    @Test
    void resolvesAllFourIslandsWarpsAndAliases() {
        WarpPoint hub = IslandRegistry.getWarp("hub");
        assertNotNull(hub);
        assertFalse(hub.placeholder());
        assertEquals(IslandId.HUB, hub.island());

        WarpPoint priv = IslandRegistry.getWarp("island");
        assertNotNull(priv);
        assertEquals(IslandId.PRIVATE_ISLAND, priv.island());
        assertEquals(priv, IslandRegistry.getDefaultWarp(IslandId.PRIVATE_ISLAND));

        WarpPoint sepulture = IslandRegistry.getWarp("sepulture");
        assertNotNull(sepulture);
        assertFalse(sepulture.placeholder());
        assertEquals(IslandId.THE_END, sepulture.island());
        assertEquals(sepulture, IslandRegistry.getWarp("void"));

        WarpPoint smoldering = IslandRegistry.getWarp("tomb");
        assertNotNull(smoldering);
        assertEquals(IslandId.CRIMSON_ISLE, smoldering.island());
    }

    @Test
    void resolvesSubAreasAndFallbackDisplayName() {
        assertEquals("Dragon's Nest", IslandRegistry.getDisplayLocation(IslandId.THE_END, -671.5, 9.0, -275.5));
        assertEquals("Void Sepulture", IslandRegistry.getDisplayLocation(IslandId.THE_END, -571.5, 7.0, -317.5));
        assertEquals("Zealot Bruiser Hideout", IslandRegistry.getDisplayLocation(IslandId.THE_END, -570.5, 51.0, -239.5));
        assertEquals("Smoldering Tomb", IslandRegistry.getDisplayLocation(IslandId.CRIMSON_ISLE, -355.5, 59.0, -1013.5));
        assertEquals("Your Island", IslandRegistry.getDisplayLocation(IslandId.PRIVATE_ISLAND, 0.5, 13.5, -3.5));
        assertEquals("Village", IslandRegistry.getDisplayLocation(IslandId.HUB, 0.5, 77.0, -2.5));
        assertEquals("Coal Mine", IslandRegistry.getDisplayLocation(IslandId.HUB, -10.5, 70.0, -160.5));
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
        IslandRegistry.loadOverrides(file);
        WarpPoint reloaded = IslandRegistry.getWarp("sepulture");
        assertFalse(reloaded.placeholder());
        assertEquals(-580.5, reloaded.x(), 1e-6);
        assertEquals(25.0, reloaded.y(), 1e-6);
        assertEquals(-290.5, reloaded.z(), 1e-6);
    }
}
