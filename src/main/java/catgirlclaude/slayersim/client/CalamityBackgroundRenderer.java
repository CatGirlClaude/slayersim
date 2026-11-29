package catgirlclaude.slayersim.client;

import catgirlclaude.slayersim.client.CalamityBackgroundState.Cloud;
import catgirlclaude.slayersim.client.CalamityBackgroundState.EmberParticle;
import catgirlclaude.slayersim.client.CalamityBackgroundState.ParticleKind;
import catgirlclaude.slayersim.client.CalamityBackgroundState.Star;
import catgirlclaude.slayersim.client.MenuTheme.Palette;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.function.IntConsumer;

/**
 * Dispatches animated pixel-art main menu scenes per {@link MenuTheme} and provides
 * shared sky, starfield, celestial orb, cloud, particle, and periodic placement primitives.
 */
public final class CalamityBackgroundRenderer {

    static final int PIXEL_STEP = 2;

    private final CalamityBackgroundState state;
    private long lastFrameNanos;

    public CalamityBackgroundRenderer(CalamityBackgroundState state) {
        this.state = state;
    }

    public void render(GuiGraphicsExtractor guiGraphics, int width, int height, int mouseX, int mouseY) {
        render(guiGraphics, width, height, mouseX, mouseY, MenuTheme.CRIMSON);
    }

    public void render(GuiGraphicsExtractor guiGraphics, int width, int height, int mouseX, int mouseY, MenuTheme theme) {
        if (width <= 0 || height <= 0) {
            return;
        }
        MenuTheme activeTheme = theme != null ? theme : MenuTheme.CRIMSON;
        Palette p = activeTheme.palette();

        long now = System.nanoTime();
        float dt = 0.0f;
        if (this.lastFrameNanos != 0L) {
            dt = (now - this.lastFrameNanos) / 1_000_000_000.0f;
        }
        this.lastFrameNanos = now;

        float targetMouseX = (mouseX / (float) width) * 2.0f - 1.0f;
        float targetMouseY = (mouseY / (float) height) * 2.0f - 1.0f;
        this.state.update(dt, targetMouseX, targetMouseY, activeTheme.particleSpeedScale());

        float time = this.state.getTimeSeconds();
        float px = this.state.getMouseParallaxX();
        float py = this.state.getMouseParallaxY();

        switch (activeTheme) {
            case AQUATIC -> AquaticSceneRenderer.render(guiGraphics, this.state, width, height, time, px, py, p);
            case END -> EndSceneRenderer.render(guiGraphics, this.state, width, height, time, px, py, p);
            case HUB -> HubSceneRenderer.render(guiGraphics, this.state, width, height, time, px, py, p);
            case CRIMSON, VANILLA -> CrimsonSceneRenderer.render(guiGraphics, this.state, width, height, time, px, py, p);
        }
    }

    static void drawSky(GuiGraphicsExtractor g, int width, int height, float time, Palette p) {
        float horizonPulse = 0.5f + 0.5f * (float) Math.sin(time * 0.85f);
        int horizonColor = CalamityBackgroundState.lerpArgb(p.horizonA(), p.horizonB(), horizonPulse);

        int y1 = (int) (height * 0.24f);
        int y2 = (int) (height * 0.50f);
        int y3 = (int) (height * 0.72f);
        int y4 = (int) (height * 0.88f);

        g.fillGradient(0, 0, width, y1, p.sky0(), p.sky1());
        g.fillGradient(0, y1, width, y2, p.sky1(), p.sky2());
        g.fillGradient(0, y2, width, y3, p.sky2(), p.sky3());
        g.fillGradient(0, y3, width, y4, p.sky3(), horizonColor);
        g.fillGradient(0, y4, width, height, horizonColor, p.chasmBottom());
    }

    static void drawStars(
            GuiGraphicsExtractor g,
            CalamityBackgroundState state,
            int width,
            int height,
            float time,
            float px,
            float py,
            Palette p
    ) {
        for (Star star : state.getStars()) {
            int sx = (int) (star.normX() * width - px * 2.5f);
            int sy = (int) (star.normY() * height - py * 1.5f);
            if (sx < 0 || sx >= width || sy < 0 || sy >= height) {
                continue;
            }
            float heightFade = Math.max(0.0f, 1.0f - (star.normY() / 0.44f));
            float twinkle = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(time * star.twinkleSpeed() + star.phase()));
            int alpha = Math.round(215 * heightFade * twinkle);
            if (alpha <= 8) {
                continue;
            }
            int baseRgb = star.crimsonTint() ? p.starAccentRgb() : p.starPrimaryRgb();
            int color = CalamityBackgroundState.withAlpha(baseRgb, alpha);
            g.fill(sx, sy, sx + star.size(), sy + star.size(), color);
        }
    }

    static void drawCelestialOrb(
            GuiGraphicsExtractor g,
            int width,
            int height,
            float time,
            float px,
            float py,
            boolean offsetCore,
            Palette p
    ) {
        int cx = snap((int) (width * 0.77f - px * 5.0f));
        int cy = snap((int) (height * 0.21f - py * 3.0f));
        int baseRadius = Math.max(16, Math.min(width, height) / 15);
        int r = snap(baseRadius);

        float pulse = 0.5f + 0.5f * (float) Math.sin(time * 1.3f);
        int outerHaloColor = CalamityBackgroundState.withAlpha(p.orbOuterRgb(), 18 + Math.round(12 * pulse));
        int midGlowColor = CalamityBackgroundState.withAlpha(p.orbMidRgb(), 34 + Math.round(16 * pulse));
        int coronaColor = CalamityBackgroundState.withAlpha(p.orbCoronaRgb(), 96 + Math.round(28 * pulse));

        drawPixelCircle(g, cx, cy, snap((int) (r * 2.4f)), outerHaloColor);
        drawPixelCircle(g, cx, cy, snap((int) (r * 1.65f)), midGlowColor);
        drawPixelCircle(g, cx, cy, snap((int) (r * 1.18f)), coronaColor);
        drawPixelCircle(g, cx, cy, snap((int) (r * 1.04f)), p.orbRimArgb());
        int coreCx = offsetCore ? cx - PIXEL_STEP : cx;
        int coreCy = offsetCore ? cy + PIXEL_STEP : cy;
        drawPixelCircle(g, coreCx, coreCy, snap((int) (r * 0.90f)), p.orbCoreArgb());
    }

    static void drawPixelCircle(GuiGraphicsExtractor g, int cx, int cy, int radius, int color) {
        if (radius <= 0) {
            return;
        }
        int rSq = radius * radius;
        for (int dy = -radius; dy <= radius; dy += PIXEL_STEP) {
            int rem = rSq - dy * dy;
            if (rem <= 0) {
                continue;
            }
            int dx = snap((int) Math.sqrt(rem));
            if (dx > 0) {
                g.fill(cx - dx, cy + dy, cx + dx, cy + dy + PIXEL_STEP, color);
            }
        }
    }

    static void drawCloudLayer(
            GuiGraphicsExtractor g,
            CalamityBackgroundState state,
            int width,
            int height,
            float px,
            float py,
            boolean nearLayer,
            Palette p
    ) {
        float parallaxScaleX = nearLayer ? 12.0f : 6.0f;
        float parallaxScaleY = nearLayer ? 5.0f : 3.0f;
        int bodyColor = nearLayer ? p.nearCloudBody() : p.farCloudBody();
        int rimColor = nearLayer ? p.nearCloudRim() : p.farCloudRim();

        for (Cloud cloud : state.getClouds()) {
            if (cloud.nearLayer != nearLayer) {
                continue;
            }
            int cx = snap((int) (cloud.normX * width - px * parallaxScaleX));
            int cy = snap((int) (cloud.normY * height - py * parallaxScaleY));
            int cw = Math.max(28, snap((int) (cloud.widthFrac * width)));
            int ch = Math.max(10, snap((int) (cloud.heightFrac * height)));

            if (cx + cw < -40 || cx - cw > width + 40) {
                continue;
            }

            int lobes = 5 + Math.abs(cloud.seed % 3);
            for (int i = 0; i < lobes; i++) {
                float t = lobes == 1 ? 0.5f : i / (float) (lobes - 1);
                float dome = 1.0f - Math.abs(t * 2.0f - 1.0f);
                int lobeX = snap(cx + (int) ((t - 0.5f) * cw));
                int lobeW = Math.max(14, snap((int) (cw * (0.28f + 0.16f * dome))));
                int lobeH = Math.max(6, snap((int) (ch * (0.55f + 0.55f * dome))));
                int jitterY = snap(((cloud.seed >> (i * 3)) & 3) * 2 - 2);
                int topY = cy - lobeH + jitterY;
                int botY = cy + (nearLayer ? 4 : 2);

                g.fill(lobeX - lobeW / 2, topY, lobeX + lobeW / 2, botY, bodyColor);
                g.fill(lobeX - lobeW / 2 + 2, botY - PIXEL_STEP, lobeX + lobeW / 2 - 2, botY, rimColor);
            }
        }
    }

    static void drawParticles(
            GuiGraphicsExtractor g,
            CalamityBackgroundState state,
            int width,
            int height,
            float time,
            float px,
            float py,
            ParticleKind targetKind,
            Palette p
    ) {
        float parallaxScale = switch (targetKind) {
            case MIDGROUND_SPARK -> 22.0f;
            case ASH -> 28.0f;
            case FOREGROUND_EMBER -> 38.0f;
        };

        for (EmberParticle particle : state.getParticles()) {
            if (particle.kind != targetKind) {
                continue;
            }
            int x = (int) (particle.normX * width - px * parallaxScale);
            int y = (int) (particle.normY * height - py * (parallaxScale * 0.4f));
            if (x < -4 || x > width + 4 || y < -4 || y > height + 4) {
                continue;
            }

            if (particle.kind == ParticleKind.ASH) {
                int ashColor = particle.size > 1 ? p.ashLargeArgb() : p.ashSmallArgb();
                g.fill(x, y, x + particle.size, y + particle.size, ashColor);
                continue;
            }

            float shimmer = 0.55f + 0.45f * (float) Math.sin(time * 5.0f + particle.phase);
            int coreRgb = particle.heat > 0.78f
                    ? p.emberHotRgb()
                    : (particle.heat > 0.45f ? p.emberWarmRgb() : p.emberCoolRgb());

            if (particle.kind == ParticleKind.FOREGROUND_EMBER) {
                int bloomAlpha = Math.round(72 * shimmer);
                int bloomColor = CalamityBackgroundState.withAlpha(p.emberBloomRgb(), bloomAlpha);
                g.fill(x - 1, y - 1, x + particle.size + 1, y + particle.size + 1, bloomColor);

                int coreAlpha = Math.round(215 * shimmer + 35);
                g.fill(x, y, x + particle.size, y + particle.size, CalamityBackgroundState.withAlpha(coreRgb, coreAlpha));
            } else {
                int sparkAlpha = Math.round(165 * shimmer + 25);
                g.fill(x, y, x + particle.size, y + particle.size, CalamityBackgroundState.withAlpha(coreRgb, sparkAlpha));
            }
        }
    }

    static void drawVignette(GuiGraphicsExtractor g, int width, int height, Palette p) {
        int topBand = Math.max(16, (int) (height * 0.12f));
        g.fillGradient(0, 0, width, topBand, p.vignetteTop(), p.vignetteTop() & 0x00FFFFFF);
    }

    static void forEachPeriodicX(float worldX, float scrollOffset, int width, int margin, IntConsumer drawer) {
        float cycle = CalamityBackgroundState.TERRAIN_CYCLE;
        float rel = (((worldX - scrollOffset) % cycle) + cycle) % cycle;
        for (float sx = rel - cycle; sx <= width + margin; sx += cycle) {
            if (sx >= -margin) {
                drawer.accept(snap((int) sx));
            }
        }
    }

    static int snap(int value) {
        return (value / PIXEL_STEP) * PIXEL_STEP;
    }
}
