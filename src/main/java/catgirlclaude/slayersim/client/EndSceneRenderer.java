package catgirlclaude.slayersim.client;

import catgirlclaude.slayersim.client.CalamityBackgroundState.EndPillar;
import catgirlclaude.slayersim.client.CalamityBackgroundState.FloatingEndIsland;
import catgirlclaude.slayersim.client.CalamityBackgroundState.ParticleKind;
import catgirlclaude.slayersim.client.MenuTheme.Palette;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Renders the Hypixel SkyBlock End Island scene: void nebula sky, Void Rift eclipse
 * with orbiting crystal shards, floating Chorus Endstone islets, Dragon's Nest obsidian pillars
 * topped with End Crystals, End Gateway portals, and shattered void cliffs.
 */
final class EndSceneRenderer {

    private EndSceneRenderer() {}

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
        renderNebulaStreaks(g, width, height, time, px, py);
        CalamityBackgroundRenderer.drawStars(g, state, width, height, time, px, py, p);
        renderVoidEclipseWithShards(g, width, height, time, px, py, p);

        renderFloatingIslands(g, state, width, height, time, px, py, false);
        renderFarDragonsNestAndPillars(g, state, width, height, time, px, py, p);
        renderFloatingIslands(g, state, width, height, time, px, py, true);
        renderMidVoidSepulture(g, state, width, height, time, px, py, p);
        CalamityBackgroundRenderer.drawParticles(g, state, width, height, time, px, py, ParticleKind.MIDGROUND_SPARK, p);
        renderForegroundVoidCliffs(g, state, width, height, time, px, py, p);
        CalamityBackgroundRenderer.drawParticles(g, state, width, height, time, px, py, ParticleKind.ASH, p);
        CalamityBackgroundRenderer.drawParticles(g, state, width, height, time, px, py, ParticleKind.FOREGROUND_EMBER, p);
        CalamityBackgroundRenderer.drawVignette(g, width, height, p);
    }

    private static void renderNebulaStreaks(GuiGraphicsExtractor g, int width, int height, float time, float px, float py) {
        int bandShift = CalamityBackgroundRenderer.snap((int) (Math.sin(time * 0.25f) * 12.0f - px * 3.0f));
        int yBase = (int) (height * 0.16f - py * 2.0f);
        for (int i = 0; i < 6; i++) {
            int bx = (int) (width * (0.08f + i * 0.15f)) + bandShift;
            int by = yBase + (i % 3) * 18;
            int bw = Math.max(48, width / 8);
            g.fill(bx, by, bx + bw, by + 10, 0x168E33CC);
            g.fill(bx + 12, by + 4, bx + bw - 8, by + 8, 0x1CC95EFF);
        }
    }

    private static void renderVoidEclipseWithShards(
            GuiGraphicsExtractor g,
            int width,
            int height,
            float time,
            float px,
            float py,
            Palette p
    ) {
        CalamityBackgroundRenderer.drawCelestialOrb(g, width, height, time, px, py, true, p);

        int cx = CalamityBackgroundRenderer.snap((int) (width * 0.77f - px * 5.0f));
        int cy = CalamityBackgroundRenderer.snap((int) (height * 0.21f - py * 3.0f));
        int baseRadius = Math.max(16, Math.min(width, height) / 15);
        float orbitR = baseRadius * 1.65f;

        for (int i = 0; i < 4; i++) {
            float angle = time * 0.65f + i * (float) (Math.PI * 0.5);
            int sx = CalamityBackgroundRenderer.snap(cx + (int) (Math.cos(angle) * orbitR));
            int sy = CalamityBackgroundRenderer.snap(cy + (int) (Math.sin(angle) * orbitR * 0.62f));
            g.fill(sx - 3, sy - 3, sx + 5, sy + 5, 0x38D866FF);
            g.fill(sx - 1, sy - 2, sx + 3, sy + 2, 0xFFEFA8FF);
            g.fill(sx, sy - 1, sx + 2, sy + 1, 0xFFFFFFFF);
        }
    }

    private static void renderFloatingIslands(
            GuiGraphicsExtractor g,
            CalamityBackgroundState state,
            int width,
            int height,
            float time,
            float px,
            float py,
            boolean nearLayer
    ) {
        float scrollOffset = time * (nearLayer ? 10.0f : 4.5f) + px * (nearLayer ? 14.0f : 7.0f);
        float pyScale = nearLayer ? 5.0f : 2.5f;
        int capColor = nearLayer ? 0xFF3E3552 : 0xFF2D2442;
        int capRimColor = nearLayer ? 0x88C9BA8A : 0x55A69570;
        int undersideColor = nearLayer ? 0xFF170B29 : 0xFF1D1033;

        for (FloatingEndIsland island : state.getFloatingEndIslands()) {
            if ((island.width() >= 64) != nearLayer) {
                continue;
            }
            int baseCy = CalamityBackgroundRenderer.snap(
                    (int) (island.normY() * height - py * pyScale + Math.sin(time * 0.9f + island.bobPhase()) * 3.0f)
            );
            CalamityBackgroundRenderer.forEachPeriodicX(island.worldX(), scrollOffset, width, island.width() + 20, cx -> {
                int w = CalamityBackgroundRenderer.snap(island.width());
                int t = CalamityBackgroundRenderer.snap(island.thickness());
                int left = cx - w / 2;

                // Top endstone crust
                g.fill(left, baseCy, left + w, baseCy + 4, capColor);
                g.fill(left + 2, baseCy, left + w - 2, baseCy + 2, capRimColor);

                // Tapered jagged underside
                int layers = Math.max(3, t / 4);
                for (int i = 1; i <= layers; i++) {
                    float frac = i / (float) layers;
                    int inset = CalamityBackgroundRenderer.snap((int) (w * 0.44f * frac * frac));
                    int rowY = baseCy + i * 4;
                    if (left + inset < left + w - inset) {
                        g.fill(left + inset, rowY, left + w - inset, rowY + 4, undersideColor);
                    }
                }

                // Small Chorus plant silhouette on selected islets
                if (island.hasChorus()) {
                    int stalkX = cx - 4;
                    g.fill(stalkX, baseCy - 10, stalkX + 2, baseCy, 0xFF5C287A);
                    g.fill(stalkX + 2, baseCy - 8, stalkX + 8, baseCy - 6, 0xFF5C287A);
                    g.fill(stalkX + 6, baseCy - 14, stalkX + 8, baseCy - 6, 0xFF5C287A);
                    g.fill(stalkX - 2, baseCy - 12, stalkX + 2, baseCy - 10, 0xFFD68CFF);
                    g.fill(stalkX + 6, baseCy - 16, stalkX + 10, baseCy - 12, 0xFFD68CFF);
                }
            });
        }
    }

    private static void renderFarDragonsNestAndPillars(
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
        int baseY = (int) (height * 0.65f - py * 3.0f);
        int amp = Math.max(24, (int) (height * 0.24f));

        // Obsidian pillars behind/rising out of Dragon's Nest rim
        for (EndPillar pillar : state.getEndPillars()) {
            CalamityBackgroundRenderer.forEachPeriodicX(pillar.worldX(), scrollOffset, width, pillar.width() + 24, cx -> {
                int pw = CalamityBackgroundRenderer.snap(pillar.width());
                int left = cx - pw / 2;
                int topY = CalamityBackgroundRenderer.snap(baseY - pillar.heightPx());
                if (topY < height) {
                    g.fill(left, topY, left + pw, height, 0xFF140724);
                    g.fill(left, topY, left + 2, height, 0x559B3CE0);
                    g.fill(left, topY, left + pw, topY + 2, 0x77BA5EF5);

                    // Bobbing End Crystal above pillar
                    int crystalBob = CalamityBackgroundRenderer.snap((int) (Math.sin(time * 2.2f + pillar.crystalPhase()) * 3.0f));
                    int cryY = topY - 10 + crystalBob;
                    float glow = 0.65f + 0.35f * (float) Math.sin(time * 3.5f + pillar.crystalPhase());
                    int halo = CalamityBackgroundState.withAlpha(0x00D85CFF, Math.round(70 * glow));
                    g.fill(cx - 5, cryY - 5, cx + 5, cryY + 5, halo);
                    g.fill(cx - 2, cryY - 3, cx + 2, cryY + 3, 0xFFE866FF);
                    g.fill(cx - 1, cryY - 1, cx + 1, cryY + 1, 0xFFFFFFFF);
                }
            });
        }

        // Far terraced Dragon's Nest rim
        for (int x = 0; x < width; x += CalamityBackgroundRenderer.PIXEL_STEP) {
            float h = state.sampleEndRidgeHeight(x + scrollOffset, 0);
            int topY = CalamityBackgroundRenderer.snap(baseY - (int) (h * amp));
            if (topY < height) {
                g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, height, p.farMountainFill());
                g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, topY + CalamityBackgroundRenderer.PIXEL_STEP, p.farMountainRim());
            }
        }

        int mistTop = (int) (height * 0.52f);
        g.fillGradient(0, mistTop, width, height, p.farMistTop(), p.farMistBottom());
    }

    private static void renderMidVoidSepulture(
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
        int baseY = (int) (height * 0.76f - py * 5.0f);
        int amp = Math.max(22, (int) (height * 0.20f));

        for (int x = 0; x < width; x += CalamityBackgroundRenderer.PIXEL_STEP) {
            float worldX = x + scrollOffset;
            float h = state.sampleEndRidgeHeight(worldX, 1);
            int topY = CalamityBackgroundRenderer.snap(baseY - (int) (h * amp));
            if (topY < height) {
                g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, height, p.midCragFill());
                g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, topY + CalamityBackgroundRenderer.PIXEL_STEP, p.midCragRim());
            }
        }

        // Periodic End Gateways and Chorus trees anchored on the plateau
        float[] gatewayWorldXs = { 340.0f, 1360.0f };
        for (float gwX : gatewayWorldXs) {
            CalamityBackgroundRenderer.forEachPeriodicX(gwX, scrollOffset, width, 48, cx -> {
                float h = state.sampleEndRidgeHeight(gwX, 1);
                int groundY = CalamityBackgroundRenderer.snap(baseY - (int) (h * amp));
                drawEndGateway(g, cx, groundY, time);
            });
        }

        float[] chorusWorldXs = { 160.0f, 760.0f, 1080.0f, 1740.0f };
        for (float chX : chorusWorldXs) {
            CalamityBackgroundRenderer.forEachPeriodicX(chX, scrollOffset, width, 32, cx -> {
                float h = state.sampleEndRidgeHeight(chX, 1);
                int groundY = CalamityBackgroundRenderer.snap(baseY - (int) (h * amp));
                drawChorusTree(g, cx, groundY);
            });
        }
    }

    private static void drawEndGateway(GuiGraphicsExtractor g, int cx, int groundY, float time) {
        int topY = groundY - 26;
        // Obsidian gateway arch frame
        g.fill(cx - 10, topY, cx + 10, groundY + 4, 0xFF140724);
        g.fill(cx - 10, topY, cx + 10, topY + 2, 0xAA9D4AE8);
        // Starry void portal interior
        g.fill(cx - 6, topY + 4, cx + 6, groundY - 2, 0xFF060412);
        float pulse = 0.5f + 0.5f * (float) Math.sin(time * 3.2f);
        int starA = CalamityBackgroundState.withAlpha(0x004CE8D8, Math.round(140 + 95 * pulse));
        int starB = CalamityBackgroundState.withAlpha(0x00D866FF, Math.round(160 + 80 * (1.0f - pulse)));
        g.fill(cx - 4, topY + 8, cx - 2, topY + 10, starA);
        g.fill(cx + 2, topY + 12, cx + 4, topY + 14, starB);
        g.fill(cx - 1, topY + 16, cx + 1, topY + 18, 0xFFE6FAFF);
    }

    private static void drawChorusTree(GuiGraphicsExtractor g, int cx, int groundY) {
        int stem = 0xFF4C216B;
        int blossom = 0xFFD68CFF;
        g.fill(cx - 1, groundY - 16, cx + 1, groundY + 2, stem);
        g.fill(cx - 7, groundY - 12, cx - 1, groundY - 10, stem);
        g.fill(cx - 7, groundY - 18, cx - 5, groundY - 12, stem);
        g.fill(cx + 1, groundY - 14, cx + 7, groundY - 12, stem);
        g.fill(cx + 5, groundY - 22, cx + 7, groundY - 14, stem);
        g.fill(cx - 8, groundY - 20, cx - 4, groundY - 17, blossom);
        g.fill(cx - 2, groundY - 20, cx + 2, groundY - 16, blossom);
        g.fill(cx + 4, groundY - 24, cx + 8, groundY - 21, blossom);
    }

    private static void renderForegroundVoidCliffs(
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
        float pulse = 0.65f + 0.35f * (float) Math.sin(time * 2.4f);

        for (int x = 0; x < width; x += CalamityBackgroundRenderer.PIXEL_STEP) {
            float worldX = x + scrollOffset;
            float h = state.sampleEndRidgeHeight(worldX, 2);
            int topY = CalamityBackgroundRenderer.snap(baseY - (int) (h * amp));
            if (topY < height) {
                g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, height, p.nearCliffFill());
                g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, topY + CalamityBackgroundRenderer.PIXEL_STEP, p.nearCliffRim());

                float fissure = state.sampleMagmaFissure(worldX);
                if (fissure > 0.32f) {
                    int crackTop = Math.max(topY + 6, height - Math.round((fissure - 0.25f) * 26.0f));
                    if (crackTop < height) {
                        int crackColor = CalamityBackgroundState.withAlpha(p.fissureRgb(), Math.round(180 * pulse));
                        g.fill(x, crackTop, x + CalamityBackgroundRenderer.PIXEL_STEP, height, crackColor);
                        if (fissure > 0.65f && crackTop + 3 < height) {
                            g.fill(x, crackTop + 2, x + CalamityBackgroundRenderer.PIXEL_STEP, height, p.fissureCoreArgb());
                        }
                    }
                }
            }
        }

        // Hovering fractured obsidian debris above the void rim
        float[] debrisXs = { 180f, 520f, 940f, 1380f, 1780f };
        for (int i = 0; i < debrisXs.length; i++) {
            float dx = debrisXs[i];
            int idx = i;
            CalamityBackgroundRenderer.forEachPeriodicX(dx, scrollOffset, width, 16, cx -> {
                int y = CalamityBackgroundRenderer.snap(baseY - 22 - (idx % 3) * 8 + (int) (Math.sin(time * 1.6f + idx) * 3.0f));
                g.fill(cx - 2, y, cx + 4, y + 4, 0xFF140724);
                g.fill(cx - 2, y, cx + 4, y + 1, 0x88BA5EF5);
            });
        }
    }
}
