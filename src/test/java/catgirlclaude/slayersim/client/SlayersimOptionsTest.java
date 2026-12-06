package catgirlclaude.slayersim.client;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SlayersimOptionsTest {

    @Test
    void defaultsAreDisabledAndZeroMs() {
        SlayersimOptions defaults = SlayersimOptions.defaults();
        assertFalse(defaults.spoofedPingEnabled());
        assertEquals(0, defaults.spoofedPingMs());
        assertEquals(0, defaults.effectivePingMs());
    }

    @Test
    void normalizePingMsClampsAndRoundsToTenMsSteps() {
        assertEquals(0, SlayersimOptions.normalizePingMs(-50));
        assertEquals(0, SlayersimOptions.normalizePingMs(0));
        assertEquals(0, SlayersimOptions.normalizePingMs(4));
        assertEquals(10, SlayersimOptions.normalizePingMs(5));
        assertEquals(10, SlayersimOptions.normalizePingMs(14));
        assertEquals(20, SlayersimOptions.normalizePingMs(15));
        assertEquals(150, SlayersimOptions.normalizePingMs(150));
        assertEquals(1000, SlayersimOptions.normalizePingMs(995));
        assertEquals(1000, SlayersimOptions.normalizePingMs(1000));
        assertEquals(1000, SlayersimOptions.normalizePingMs(2500));
    }

    @Test
    void sliderConversionHandlesBoundariesAndRoundTripsAllSteps() {
        assertEquals(0, SlayersimOptions.pingMsFromSliderValue(0.0));
        assertEquals(10, SlayersimOptions.pingMsFromSliderValue(0.01));
        assertEquals(150, SlayersimOptions.pingMsFromSliderValue(0.15));
        assertEquals(500, SlayersimOptions.pingMsFromSliderValue(0.5));
        assertEquals(1000, SlayersimOptions.pingMsFromSliderValue(1.0));
        assertEquals(0, SlayersimOptions.pingMsFromSliderValue(-0.5));
        assertEquals(1000, SlayersimOptions.pingMsFromSliderValue(1.5));
        assertEquals(0, SlayersimOptions.pingMsFromSliderValue(Double.NaN));

        for (int pingMs = SlayersimOptions.MIN_SPOOFED_PING_MS;
             pingMs <= SlayersimOptions.MAX_SPOOFED_PING_MS;
             pingMs += SlayersimOptions.SPOOFED_PING_STEP_MS) {
            double sliderValue = SlayersimOptions.sliderValueFromPingMs(pingMs);
            assertTrue(sliderValue >= 0.0 && sliderValue <= 1.0);
            assertEquals(pingMs, SlayersimOptions.pingMsFromSliderValue(sliderValue));
        }
    }

    @Test
    void toggleOffPreservesConfiguredPingAndReturnsZeroEffectivePing() {
        SlayersimOptions configured = SlayersimOptions.defaults()
                .withSpoofedPingMs(240)
                .withSpoofedPingEnabled(true);
        assertEquals(240, configured.spoofedPingMs());
        assertEquals(240, configured.effectivePingMs());

        SlayersimOptions toggledOff = configured.withSpoofedPingEnabled(false);
        assertFalse(toggledOff.spoofedPingEnabled());
        assertEquals(240, toggledOff.spoofedPingMs());
        assertEquals(0, toggledOff.effectivePingMs());

        SlayersimOptions toggledOnAgain = toggledOff.withSpoofedPingEnabled(true);
        assertTrue(toggledOnAgain.spoofedPingEnabled());
        assertEquals(240, toggledOnAgain.spoofedPingMs());
        assertEquals(240, toggledOnAgain.effectivePingMs());
    }

    @Test
    void persistenceRoundTripsAndNormalizesInvalidOrMissingFiles(@TempDir Path tempDir) throws IOException {
        Path missingFile = tempDir.resolve("missing_options.properties");
        assertEquals(SlayersimOptions.defaults(), SlayersimOptions.readFromPath(missingFile));

        Path nestedFile = tempDir.resolve("nested/slayersim_options.properties");
        SlayersimOptions saved = new SlayersimOptions(true, 180);
        SlayersimOptions.writeToPath(nestedFile, saved);
        assertTrue(Files.isRegularFile(nestedFile));
        assertEquals(saved, SlayersimOptions.readFromPath(nestedFile));

        SlayersimOptions savedDisabled = saved.withSpoofedPingEnabled(false);
        SlayersimOptions.writeToPath(nestedFile, savedDisabled);
        assertEquals(savedDisabled, SlayersimOptions.readFromPath(nestedFile));

        Files.writeString(nestedFile, """
                # comment
                spoofed_ping_enabled=true
                spoofed_ping_ms=327
                """);
        SlayersimOptions normalizedFromDisk = SlayersimOptions.readFromPath(nestedFile);
        assertTrue(normalizedFromDisk.spoofedPingEnabled());
        assertEquals(330, normalizedFromDisk.spoofedPingMs());

        Files.writeString(nestedFile, """
                spoofed_ping_enabled=not_a_boolean
                spoofed_ping_ms=not_a_number
                """);
        assertEquals(SlayersimOptions.defaults(), SlayersimOptions.readFromPath(nestedFile));
    }
}
