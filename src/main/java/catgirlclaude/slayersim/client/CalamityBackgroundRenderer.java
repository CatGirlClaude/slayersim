package catgirlclaude.slayersim.client;

import catgirlclaude.slayersim.client.CalamityBackgroundState.Cloud;
import catgirlclaude.slayersim.client.CalamityBackgroundState.EmberParticle;
import catgirlclaude.slayersim.client.CalamityBackgroundState.ParticleKind;
import catgirlclaude.slayersim.client.CalamityBackgroundState.Star;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Renders an animated Terraria Calamity-inspired main menu background:
 * deep volcanic crimson sky, blood eclipse, backlit ash clouds, three
 * seamless parallax crag/spire silhouettes, glowing embers, and drifting ash.
 */
public final class CalamityBackgroundRenderer {

    private static final int PIXEL_STEP = 2;

    private final CalamityBackgroundState state;
    private long lastFrameNanos;

    public CalamityBackgroundRenderer(CalamityBackgroundState state) {
        this.state = state;
    }

    public void render(GuiGraphicsExtractor guiGraphics, int width, int height, int mouseX, int mouseY) {
        if (width <= 0 || height <= 0) {
            return;
        }

        long now = System.nanoTime();
        float dt = 0.0f;
        if (this.lastFrameNanos != 0L) {
            dt = (now - this.lastFrameNanos) / 1_000_000_000.0f;
        }
        this.lastFrameNanos = now;

        float targetMouseX = (mouseX / (float) width) * 2.0f - 1.0f;
        float targetMouseY = (mouseY / (float) height) * 2.0f - 1.0f;
        this.state.update(dt, targetMouseX, targetMouseY);

        float time = this.state.getTimeSeconds();
        float px = this.state.getMouseParallaxX();
        float py = this.state.getMouseParallaxY();

        renderSky(guiGraphics, width, height, time);
        renderStars(guiGraphics, width, height, time, px, py);
        renderBloodEclipse(guiGraphics, width, height, time, px, py);
        renderCloudLayer(guiGraphics, width, height, px, py, false);
        renderFarMountains(guiGraphics, width, height, time, px, py);
        renderCloudLayer(guiGraphics, width, height, px, py, true);
        renderMidCragsAndSpires(guiGraphics, width, height, time, px, py);
        renderParticles(guiGraphics, width, height, time, px, py, ParticleKind.MIDGROUND_SPARK);
        renderForegroundCliffs(guiGraphics, width, height, time, px, py);
        renderParticles(guiGraphics, width, height, time, px, py, ParticleKind.ASH);
        renderParticles(guiGraphics, width, height, time, px, py, ParticleKind.FOREGROUND_EMBER);
        renderVignette(guiGraphics, width, height);
    }

    private void renderSky(GuiGraphicsExtractor g, int width, int height, float time) {
        float horizonPulse = 0.5f + 0.5f * (float) Math.sin(time * 0.85f);
        int moltenHorizon = CalamityBackgroundState.lerpArgb(0xFFB32D19, 0xFFD94B1E, horizonPulse);

        int y1 = (int) (height * 0.24f);
        int y2 = (int) (height * 0.50f);
        int y3 = (int) (height * 0.72f);
        int y4 = (int) (height * 0.88f);

        g.fillGradient(0, 0, width, y1, 0xFF07030A, 0xFF140610);
        g.fillGradient(0, y1, width, y2, 0xFF140610, 0xFF330A13);
        g.fillGradient(0, y2, width, y3, 0xFF330A13, 0xFF6B1519);
        g.fillGradient(0, y3, width, y4, 0xFF6B1519, moltenHorizon);
        g.fillGradient(0, y4, width, height, moltenHorizon, 0xFF470C10);
    }

    private void renderStars(GuiGraphicsExtractor g, int width, int height, float time, float px, float py) {
        for (Star star : this.state.getStars()) {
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
            int baseRgb = star.crimsonTint() ? 0x00E06868 : 0x00EEDDD6;
            int color = CalamityBackgroundState.withAlpha(baseRgb, alpha);
            g.fill(sx, sy, sx + star.size(), sy + star.size(), color);
        }
    }

    private void renderBloodEclipse(GuiGraphicsExtractor g, int width, int height, float time, float px, float py) {
        int cx = snap((int) (width * 0.77f - px * 5.0f));
        int cy = snap((int) (height * 0.21f - py * 3.0f));
        int baseRadius = Math.max(16, Math.min(width, height) / 15);
        int r = snap(baseRadius);

        float pulse = 0.5f + 0.5f * (float) Math.sin(time * 1.3f);
        int outerHaloColor = CalamityBackgroundState.withAlpha(0x00C82018, 18 + Math.round(12 * pulse));
        int midGlowColor = CalamityBackgroundState.withAlpha(0x00E03A1A, 34 + Math.round(16 * pulse));
        int coronaColor = CalamityBackgroundState.withAlpha(0x00FF6E24, 96 + Math.round(28 * pulse));

        drawPixelCircle(g, cx, cy, snap((int) (r * 2.4f)), outerHaloColor);
        drawPixelCircle(g, cx, cy, snap((int) (r * 1.65f)), midGlowColor);
        drawPixelCircle(g, cx, cy, snap((int) (r * 1.18f)), coronaColor);
        drawPixelCircle(g, cx, cy, snap((int) (r * 1.04f)), 0xFFE84C1E);
        drawPixelCircle(g, cx - PIXEL_STEP, cy + PIXEL_STEP, snap((int) (r * 0.90f)), 0xFF0C0308);
    }

    private void drawPixelCircle(GuiGraphicsExtractor g, int cx, int cy, int radius, int color) {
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

    private void renderCloudLayer(GuiGraphicsExtractor g, int width, int height, float px, float py, boolean nearLayer) {
        float parallaxScaleX = nearLayer ? 12.0f : 6.0f;
        float parallaxScaleY = nearLayer ? 5.0f : 3.0f;
        int bodyColor = nearLayer ? 0xBB1E0811 : 0x9916070F;
        int rimColor = nearLayer ? 0x99E04820 : 0x66A8291A;

        for (Cloud cloud : this.state.getClouds()) {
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

    private void renderFarMountains(GuiGraphicsExtractor g, int width, int height, float time, float px, float py) {
        float scrollOffset = time * 6.0f + px * 8.0f;
        int baseY = (int) (height * 0.62f - py * 3.0f);
        int amp = Math.max(28, (int) (height * 0.30f));

        for (int x = 0; x < width; x += PIXEL_STEP) {
            float h = this.state.sampleTerrainHeight(x + scrollOffset, 0);
            int topY = snap(baseY - (int) (h * amp));
            if (topY < height) {
                g.fill(x, topY, x + PIXEL_STEP, height, 0xFF260911);
                g.fill(x, topY, x + PIXEL_STEP, topY + PIXEL_STEP, 0x44A82B1E);
            }
        }

        int mistTop = (int) (height * 0.50f);
        g.fillGradient(0, mistTop, width, height, 0x005A1416, 0x4C8C1F18);
    }

    private void renderMidCragsAndSpires(GuiGraphicsExtractor g, int width, int height, float time, float px, float py) {
        float scrollOffset = time * 15.0f + px * 18.0f;
        int baseY = (int) (height * 0.74f - py * 5.0f);
        int amp = Math.max(26, (int) (height * 0.24f));
        float flicker = 0.65f + 0.35f * (float) Math.sin(time * 4.2f);
        int ruinGlow = CalamityBackgroundState.withAlpha(0x00FF6E1E, Math.round(185 * flicker));

        for (int x = 0; x < width; x += PIXEL_STEP) {
            float worldX = x + scrollOffset;
            float h = this.state.sampleTerrainHeight(worldX, 1);
            int topY = snap(baseY - (int) (h * amp));
            if (topY < height) {
                g.fill(x, topY, x + PIXEL_STEP, height, 0xFF16050A);
                g.fill(x, topY, x + PIXEL_STEP, topY + PIXEL_STEP, 0x66CC3A1C);

                for (int slit = 1; slit <= 3; slit++) {
                    if (this.state.hasRuinEmberWindow(worldX, slit)) {
                        int wy = topY + 10 + slit * 8;
                        if (wy + 4 < height) {
                            g.fill(x, wy, x + PIXEL_STEP, wy + 4, ruinGlow);
                        }
                    }
                }
            }
        }
    }

    private void renderForegroundCliffs(GuiGraphicsExtractor g, int width, int height, float time, float px, float py) {
        float scrollOffset = time * 30.0f + px * 32.0f;
        int baseY = (int) (height * 0.87f - py * 8.0f);
        int amp = Math.max(20, (int) (height * 0.16f));
        float magmaPulse = 0.65f + 0.35f * (float) Math.sin(time * 2.4f);

        for (int x = 0; x < width; x += PIXEL_STEP) {
            float worldX = x + scrollOffset;
            float h = this.state.sampleTerrainHeight(worldX, 2);
            int topY = snap(baseY - (int) (h * amp));
            if (topY < height) {
                g.fill(x, topY, x + PIXEL_STEP, height, 0xFF0B0307);
                g.fill(x, topY, x + PIXEL_STEP, topY + PIXEL_STEP, 0x557A1A1A);

                float fissure = this.state.sampleMagmaFissure(worldX);
                if (fissure > 0.32f) {
                    int crackTop = Math.max(topY + 6, height - Math.round((fissure - 0.25f) * 26.0f));
                    if (crackTop < height) {
                        int crackColor = CalamityBackgroundState.withAlpha(0x00FF4D1A, Math.round(180 * magmaPulse));
                        g.fill(x, crackTop, x + PIXEL_STEP, height, crackColor);
                        if (fissure > 0.65f && crackTop + 3 < height) {
                            g.fill(x, crackTop + 2, x + PIXEL_STEP, height, 0xEEFFA833);
                        }
                    }
                }
            }
        }
    }

    private void renderParticles(
            GuiGraphicsExtractor g,
            int width,
            int height,
            float time,
            float px,
            float py,
            ParticleKind targetKind
    ) {
        float parallaxScale = switch (targetKind) {
            case MIDGROUND_SPARK -> 22.0f;
            case ASH -> 28.0f;
            case FOREGROUND_EMBER -> 38.0f;
        };

        for (EmberParticle p : this.state.getParticles()) {
            if (p.kind != targetKind) {
                continue;
            }
            int x = (int) (p.normX * width - px * parallaxScale);
            int y = (int) (p.normY * height - py * (parallaxScale * 0.4f));
            if (x < -4 || x > width + 4 || y < -4 || y > height + 4) {
                continue;
            }

            if (p.kind == ParticleKind.ASH) {
                int ashColor = p.size > 1 ? 0x882E121A : 0x774A2026;
                g.fill(x, y, x + p.size, y + p.size, ashColor);
                continue;
            }

            float shimmer = 0.55f + 0.45f * (float) Math.sin(time * 5.0f + p.phase);
            int coreRgb = p.heat > 0.78f ? 0x00FFD25A : (p.heat > 0.45f ? 0x00FF7B24 : 0x00E0341E);

            if (p.kind == ParticleKind.FOREGROUND_EMBER) {
                int bloomAlpha = Math.round(72 * shimmer);
                int bloomColor = CalamityBackgroundState.withAlpha(0x00FF541A, bloomAlpha);
                g.fill(x - 1, y - 1, x + p.size + 1, y + p.size + 1, bloomColor);

                int coreAlpha = Math.round(215 * shimmer + 35);
                g.fill(x, y, x + p.size, y + p.size, CalamityBackgroundState.withAlpha(coreRgb, coreAlpha));
            } else {
                int sparkAlpha = Math.round(165 * shimmer + 25);
                g.fill(x, y, x + p.size, y + p.size, CalamityBackgroundState.withAlpha(coreRgb, sparkAlpha));
            }
        }
    }

    private void renderVignette(GuiGraphicsExtractor g, int width, int height) {
        int topBand = Math.max(16, (int) (height * 0.12f));
        g.fillGradient(0, 0, width, topBand, 0x66050208, 0x00050208);
    }

    private static int snap(int value) {
        return (value / PIXEL_STEP) * PIXEL_STEP;
    }
}
