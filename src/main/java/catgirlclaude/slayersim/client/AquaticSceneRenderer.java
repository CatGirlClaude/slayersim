package catgirlclaude.slayersim.client;

import catgirlclaude.slayersim.client.CalamityBackgroundState.ParticleKind;
import catgirlclaude.slayersim.client.MenuTheme.Palette;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Renders the peaceful Aquatic moonlit sea scene: midnight-indigo sky, luminous Pearl Moon,
 * coastal sea-mist clouds, distant rounded islands & lighthouse, shimmering moonlight water
 * reflection, drifting ocean waves, and foreground reef with swaying kelp.
 */
final class AquaticSceneRenderer {

    private AquaticSceneRenderer() {}

    static void render(
            GuiGraphicsExtractor g,
            CalamityBackgroundState state,
            int width,
            int height,
            float time,
            float px,
            float py,
            Palette p
    ) {
        CalamityBackgroundRenderer.drawSky(g, width, height, time, p);
        CalamityBackgroundRenderer.drawStars(g, state, width, height, time, px, py, p);
        CalamityBackgroundRenderer.drawCelestialOrb(g, width, height, time, px, py, false, p);
        CalamityBackgroundRenderer.drawCloudLayer(g, state, width, height, px, py, false, p);
        renderFarCoastalIslands(g, state, width, height, time, px, py, p);
        CalamityBackgroundRenderer.drawCloudLayer(g, state, width, height, px, py, true, p);
        renderMoonlitOcean(g, width, height, time, px, py);
        CalamityBackgroundRenderer.drawParticles(g, state, width, height, time, px, py, ParticleKind.MIDGROUND_SPARK, p);
        renderForegroundReefAndKelp(g, state, width, height, time, px, py, p);
        CalamityBackgroundRenderer.drawParticles(g, state, width, height, time, px, py, ParticleKind.ASH, p);
        CalamityBackgroundRenderer.drawParticles(g, state, width, height, time, px, py, ParticleKind.FOREGROUND_EMBER, p);
        CalamityBackgroundRenderer.drawVignette(g, width, height, p);
    }

    private static void renderFarCoastalIslands(
            GuiGraphicsExtractor g,
            CalamityBackgroundState state,
            int width,
            int height,
            float time,
            float px,
            float py,
            Palette p
    ) {
        float scrollOffset = time * 3.5f + px * 6.0f;
        int horizonY = CalamityBackgroundRenderer.snap((int) (height * 0.62f - py * 3.0f));
        int amp = Math.max(18, (int) (height * 0.14f));

        for (int x = 0; x < width; x += CalamityBackgroundRenderer.PIXEL_STEP) {
            float h = state.sampleRollingHillHeight(x + scrollOffset, 0);
            if (h > 0.36f) {
                int islandH = (int) ((h - 0.36f) / 0.64f * amp);
                int topY = CalamityBackgroundRenderer.snap(horizonY - islandH);
                if (topY < horizonY) {
                    g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, horizonY, p.farMountainFill());
                    g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, topY + CalamityBackgroundRenderer.PIXEL_STEP, p.farMountainRim());
                }
            }
        }

        // Distant coastal lighthouse on an island peak with gentle pulsing cyan beacon
        CalamityBackgroundRenderer.forEachPeriodicX(510.0f, scrollOffset, width, 40, cx -> {
            int towerBase = horizonY - 12;
            int topY = towerBase - 24;
            g.fill(cx - 4, topY, cx + 4, towerBase + 4, p.midCragFill());
            g.fill(cx - 5, topY - 4, cx + 5, topY, p.midCragRim());
            float pulse = 0.60f + 0.40f * (float) Math.sin(time * 1.8f);
            int beaconGlow = CalamityBackgroundState.withAlpha(0x007CE4F5, Math.round(90 * pulse));
            g.fill(cx - 8, topY - 6, cx + 8, topY + 2, beaconGlow);
            g.fill(cx - 2, topY - 3, cx + 2, topY - 1, 0xFFE6FAFF);
        });
    }

    private static void renderMoonlitOcean(
            GuiGraphicsExtractor g,
            int width,
            int height,
            float time,
            float px,
            float py
    ) {
        int horizonY = CalamityBackgroundRenderer.snap((int) (height * 0.62f - py * 3.0f));
        if (horizonY >= height) {
            return;
        }

        // Deep lagoon to abyss ocean surface
        g.fillGradient(0, horizonY, width, height, 0xFF0C3A54, 0xFF031120);
        g.fill(0, horizonY, width, horizonY + 2, 0x667CE4F5);

        // Shimmering Pearl Moon reflection path across the water
        int moonCx = CalamityBackgroundRenderer.snap((int) (width * 0.77f - px * 5.0f));
        int waterDepth = height - horizonY;
        for (int row = 4; row < waterDepth; row += 4) {
            float depthFrac = row / (float) Math.max(1, waterDepth);
            float shimmer = 0.45f + 0.55f * (float) Math.sin(time * 2.2f + row * 0.25f);
            int halfW = CalamityBackgroundRenderer.snap(Math.max(4, (int) (10 + depthFrac * 26 * shimmer)));
            int offset = CalamityBackgroundRenderer.snap((int) (Math.sin(time * 1.5f + row * 0.18f) * 4.0f));
            int alpha = Math.round((1.0f - depthFrac * 0.65f) * 110 * shimmer);
            if (alpha > 8) {
                int y = horizonY + row;
                g.fill(moonCx - halfW + offset, y, moonCx + halfW + offset, y + 2,
                        CalamityBackgroundState.withAlpha(0x00A8F2FF, alpha));
            }
        }

        // Gentle drifting horizontal wave crests
        for (int band = 0; band < 7; band++) {
            float frac = (band + 1) / 8.0f;
            int wy = CalamityBackgroundRenderer.snap(horizonY + (int) (waterDepth * frac));
            float waveScroll = time * (6.0f + band * 2.5f) + px * (10.0f + band * 3.0f);
            int crestW = 18 + (band % 3) * 10;
            for (int i = 0; i < 6; i++) {
                float wx = (i * (CalamityBackgroundState.TERRAIN_CYCLE / 6.0f)) + (band * 130.0f);
                CalamityBackgroundRenderer.forEachPeriodicX(wx, waveScroll, width, 48, cx -> {
                    g.fill(cx - crestW / 2, wy, cx + crestW / 2, wy + 2, 0x337CE4F5);
                });
            }
        }
    }

    private static void renderForegroundReefAndKelp(
            GuiGraphicsExtractor g,
            CalamityBackgroundState state,
            int width,
            int height,
            float time,
            float px,
            float py,
            Palette p
    ) {
        float scrollOffset = time * 14.0f + px * 22.0f;
        int baseY = (int) (height * 0.90f - py * 6.0f);
        int amp = Math.max(14, (int) (height * 0.09f));

        for (int x = 0; x < width; x += CalamityBackgroundRenderer.PIXEL_STEP) {
            float worldX = x + scrollOffset;
            float h = state.sampleRollingHillHeight(worldX, 2);
            int topY = CalamityBackgroundRenderer.snap(baseY - (int) (h * amp));
            if (topY < height) {
                g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, height, p.nearCliffFill());
                g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, topY + CalamityBackgroundRenderer.PIXEL_STEP, p.nearCliffRim());
            }
        }

        // Swaying kelp fronds and soft bioluminescent coral buds
        float[] kelpXs = { 120f, 380f, 690f, 980f, 1290f, 1580f, 1890f };
        for (int i = 0; i < kelpXs.length; i++) {
            float kx = kelpXs[i];
            int idx = i;
            CalamityBackgroundRenderer.forEachPeriodicX(kx, scrollOffset, width, 24, cx -> {
                float h = state.sampleRollingHillHeight(kx, 2);
                int groundY = CalamityBackgroundRenderer.snap(baseY - (int) (h * amp));
                int segments = 6 + (idx % 3) * 2;
                for (int s = 0; s < segments; s++) {
                    int sway = CalamityBackgroundRenderer.snap((int) (Math.sin(time * 1.4f + idx + s * 0.55f) * (1.2f + s * 0.35f)));
                    int sy = groundY - s * 4;
                    g.fill(cx + sway - 1, sy - 4, cx + sway + 3, sy, s % 2 == 0 ? 0xFF0A2E3D : 0xFF0F4457);
                }
                if (idx % 2 == 0) {
                    float glow = 0.65f + 0.35f * (float) Math.sin(time * 2.1f + idx);
                    g.fill(cx - 6, groundY - 4, cx - 2, groundY, CalamityBackgroundState.withAlpha(0x005CE1F5, Math.round(180 * glow)));
                }
            });
        }
    }
}
