package catgirlclaude.slayersim.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Immutable client-side options for SlayerSim with pure helpers and file persistence.
 */
public record SlayersimOptions(boolean spoofedPingEnabled, int spoofedPingMs) {

    public static final int MIN_SPOOFED_PING_MS = 0;
    public static final int MAX_SPOOFED_PING_MS = 1000;
    public static final int SPOOFED_PING_STEP_MS = 10;
    public static final int SPOOFED_PING_STEPS = (MAX_SPOOFED_PING_MS - MIN_SPOOFED_PING_MS) / SPOOFED_PING_STEP_MS;

    private static final String KEY_SPOOFED_PING_ENABLED = "spoofed_ping_enabled";
    private static final String KEY_SPOOFED_PING_MS = "spoofed_ping_ms";

    public SlayersimOptions {
        spoofedPingMs = normalizePingMs(spoofedPingMs);
    }

    public static SlayersimOptions defaults() {
        return new SlayersimOptions(false, MIN_SPOOFED_PING_MS);
    }

    public static int normalizePingMs(int pingMs) {
        int clamped = Math.max(MIN_SPOOFED_PING_MS, Math.min(MAX_SPOOFED_PING_MS, pingMs));
        return Math.round(clamped / (float) SPOOFED_PING_STEP_MS) * SPOOFED_PING_STEP_MS;
    }

    public static int pingMsFromSliderValue(double sliderValue) {
        if (Double.isNaN(sliderValue)) {
            return MIN_SPOOFED_PING_MS;
        }
        double clamped = Math.max(0.0, Math.min(1.0, sliderValue));
        int step = (int) Math.round(clamped * SPOOFED_PING_STEPS);
        return MIN_SPOOFED_PING_MS + step * SPOOFED_PING_STEP_MS;
    }

    public static double sliderValueFromPingMs(int pingMs) {
        int normalized = normalizePingMs(pingMs);
        return (normalized - MIN_SPOOFED_PING_MS) / (double) (MAX_SPOOFED_PING_MS - MIN_SPOOFED_PING_MS);
    }

    public int effectivePingMs() {
        return this.spoofedPingEnabled ? this.spoofedPingMs : 0;
    }

    public SlayersimOptions withSpoofedPingEnabled(boolean enabled) {
        return new SlayersimOptions(enabled, this.spoofedPingMs);
    }

    public SlayersimOptions withSpoofedPingMs(int pingMs) {
        return new SlayersimOptions(this.spoofedPingEnabled, pingMs);
    }

    public static SlayersimOptions readFromPath(Path path) {
        if (path == null || !Files.isRegularFile(path)) {
            return defaults();
        }
        try {
            List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
            boolean enabled = false;
            int pingMs = MIN_SPOOFED_PING_MS;

            for (String rawLine : lines) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int eqIndex = line.indexOf('=');
                if (eqIndex <= 0) {
                    continue;
                }
                String key = line.substring(0, eqIndex).trim();
                String value = line.substring(eqIndex + 1).trim();

                if (KEY_SPOOFED_PING_ENABLED.equals(key)) {
                    enabled = Boolean.parseBoolean(value);
                } else if (KEY_SPOOFED_PING_MS.equals(key)) {
                    try {
                        pingMs = normalizePingMs(Integer.parseInt(value));
                    } catch (NumberFormatException ignored) {
                        pingMs = MIN_SPOOFED_PING_MS;
                    }
                }
            }
            return new SlayersimOptions(enabled, pingMs);
        } catch (IOException e) {
            return defaults();
        }
    }

    public static void writeToPath(Path path, SlayersimOptions options) throws IOException {
        if (path == null || options == null) {
            return;
        }
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        String content = KEY_SPOOFED_PING_ENABLED + "=" + options.spoofedPingEnabled() + System.lineSeparator()
                + KEY_SPOOFED_PING_MS + "=" + options.spoofedPingMs() + System.lineSeparator();
        Files.writeString(path, content, StandardCharsets.UTF_8);
    }
}
