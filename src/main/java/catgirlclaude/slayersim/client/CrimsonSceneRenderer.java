package catgirlclaude.slayersim.client;

import catgirlclaude.slayersim.client.CalamityBackgroundState.ParticleKind;
import catgirlclaude.slayersim.client.MenuTheme.Palette;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Renders the Brimstone / Crimson Isle Calamity scene: blood eclipse, storm ash clouds,
 * jagged volcanic crags with ruined spires, and pulsing foreground magma fissures.
 */
final class CrimsonSceneRenderer {

    private CrimsonSceneRenderer() {}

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
        CalamityBackgroundRenderer.drawCelestialOrb(g, width, height, time, px, py, true, p);
        CalamityBackgroundRenderer.drawCloudLayer(g, state, width, height, px, py, false, p);
        renderFarMountains(g, state, width, height, time, px, py, p);
        CalamityBackgroundRenderer.drawCloudLayer(g, state, width, height, px, py, true, p);
        renderMidCragsAndSpires(g, state, width, height, time, px, py, p);
        CalamityBackgroundRenderer.drawParticles(g, state, width, height, time, px, py, ParticleKind.MIDGROUND_SPARK, p);
        renderForegroundCliffs(g, state, width, height, time, px, py, p);
        CalamityBackgroundRenderer.drawParticles(g, state, width, height, time, px, py, ParticleKind.ASH, p);
        CalamityBackgroundRenderer.drawParticles(g, state, width, height, time, px, py, ParticleKind.FOREGROUND_EMBER, p);
        CalamityBackgroundRenderer.drawVignette(g, width, height, p);
    }

    private static void renderFarMountains(
            GuiGraphicsExtractor g,
            CalamityBackgroundState state,
            int width,
            int height,
            float time,
            float px,
            float py,
            Palette p
    ) {
        float scrollOffset = time * 6.0f + px * 8.0f;
        int baseY = (int) (height * 0.62f - py * 3.0f);
        int amp = Math.max(28, (int) (height * 0.30f));

        for (int x = 0; x < width; x += CalamityBackgroundRenderer.PIXEL_STEP) {
            float h = state.sampleTerrainHeight(x + scrollOffset, 0);
            int topY = CalamityBackgroundRenderer.snap(baseY - (int) (h * amp));
            if (topY < height) {
                g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, height, p.farMountainFill());
                g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, topY + CalamityBackgroundRenderer.PIXEL_STEP, p.farMountainRim());
            }
        }

        int mistTop = (int) (height * 0.50f);
        g.fillGradient(0, mistTop, width, height, p.farMistTop(), p.farMistBottom());
    }

    private static void renderMidCragsAndSpires(
            GuiGraphicsExtractor g,
            CalamityBackgroundState state,
            int width,
            int height,
            float time,
            float px,
            float py,
            Palette p
    ) {
        float scrollOffset = time * 15.0f + px * 18.0f;
        int baseY = (int) (height * 0.74f - py * 5.0f);
        int amp = Math.max(26, (int) (height * 0.24f));
        float flicker = 0.65f + 0.35f * (float) Math.sin(time * 4.2f);
        int ruinGlow = CalamityBackgroundState.withAlpha(p.ruinGlowRgb(), Math.round(185 * flicker));

        for (int x = 0; x < width; x += CalamityBackgroundRenderer.PIXEL_STEP) {
            float worldX = x + scrollOffset;
            float h = state.sampleTerrainHeight(worldX, 1);
            int topY = CalamityBackgroundRenderer.snap(baseY - (int) (h * amp));
            if (topY < height) {
                g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, height, p.midCragFill());
                g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, topY + CalamityBackgroundRenderer.PIXEL_STEP, p.midCragRim());

                for (int slit = 1; slit <= 3; slit++) {
                    if (state.hasRuinEmberWindow(worldX, slit)) {
                        int wy = topY + 10 + slit * 8;
                        if (wy + 4 < height) {
                            g.fill(x, wy, x + CalamityBackgroundRenderer.PIXEL_STEP, wy + 4, ruinGlow);
                        }
                    }
                }
            }
        }
    }

    private static void renderForegroundCliffs(
            GuiGraphicsExtractor g,
            CalamityBackgroundState state,
            int width,
            int height,
            float time,
            float px,
            float py,
            Palette p
    ) {
        float scrollOffset = time * 30.0f + px * 32.0f;
        int baseY = (int) (height * 0.87f - py * 8.0f);
        int amp = Math.max(20, (int) (height * 0.16f));
        float magmaPulse = 0.65f + 0.35f * (float) Math.sin(time * 2.4f);

        for (int x = 0; x < width; x += CalamityBackgroundRenderer.PIXEL_STEP) {
            float worldX = x + scrollOffset;
            float h = state.sampleTerrainHeight(worldX, 2);
            int topY = CalamityBackgroundRenderer.snap(baseY - (int) (h * amp));
            if (topY < height) {
                g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, height, p.nearCliffFill());
                g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, topY + CalamityBackgroundRenderer.PIXEL_STEP, p.nearCliffRim());

                float fissure = state.sampleMagmaFissure(worldX);
                if (fissure > 0.32f) {
                    int crackTop = Math.max(topY + 6, height - Math.round((fissure - 0.25f) * 26.0f));
                    if (crackTop < height) {
                        int crackColor = CalamityBackgroundState.withAlpha(p.fissureRgb(), Math.round(180 * magmaPulse));
                        g.fill(x, crackTop, x + CalamityBackgroundRenderer.PIXEL_STEP, height, crackColor);
                        if (fissure > 0.65f && crackTop + 3 < height) {
                            g.fill(x, crackTop + 2, x + CalamityBackgroundRenderer.PIXEL_STEP, height, p.fissureCoreArgb());
                        }
                    }
                }
            }
        }
    }
}
