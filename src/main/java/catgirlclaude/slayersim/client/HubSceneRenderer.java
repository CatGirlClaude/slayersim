package catgirlclaude.slayersim.client;

import catgirlclaude.slayersim.client.CalamityBackgroundState.HubLandmark;
import catgirlclaude.slayersim.client.CalamityBackgroundState.ParticleKind;
import catgirlclaude.slayersim.client.MenuTheme.Palette;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Renders the current (0.24.2) Hypixel SkyBlock Hub Island twilight skyline:
 * Hub Mountain with its drifting Hot Air Balloon, High-Level Castle Ruins,
 * Wizard Tower with glowing Rift Portal spire, Community Center & Village Center,
 * Colosseum arches, Farmhouse / rotating Windmill / Carnival tents, Museum & Ruins,
 * and foreground Oak Forest with warm village lanterns.
 */
final class HubSceneRenderer {

    private HubSceneRenderer() {}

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
        renderHotAirBalloon(g, width, height, time, px, py);
        renderFarHubMountainAndCastle(g, state, width, height, time, px, py, p);
        CalamityBackgroundRenderer.drawCloudLayer(g, state, width, height, px, py, true, p);
        renderMidHubSkyline(g, state, width, height, time, px, py, p);
        CalamityBackgroundRenderer.drawParticles(g, state, width, height, time, px, py, ParticleKind.MIDGROUND_SPARK, p);
        renderForegroundHubForest(g, state, width, height, time, px, py, p);
        CalamityBackgroundRenderer.drawParticles(g, state, width, height, time, px, py, ParticleKind.ASH, p);
        CalamityBackgroundRenderer.drawParticles(g, state, width, height, time, px, py, ParticleKind.FOREGROUND_EMBER, p);
        CalamityBackgroundRenderer.drawVignette(g, width, height, p);
    }

    private static void renderHotAirBalloon(GuiGraphicsExtractor g, int width, int height, float time, float px, float py) {
        float drift = (time * 0.008f) % 1.3f;
        int bx = CalamityBackgroundRenderer.snap((int) ((0.22f + drift) % 1.25f * width - px * 6.0f));
        int by = CalamityBackgroundRenderer.snap((int) (height * 0.25f - py * 3.0f + Math.sin(time * 0.9f) * 4.0f));
        if (bx < -32 || bx > width + 32) {
            return;
        }

        // Balloon envelope (pixel-art rounded silhouette with warm stripes)
        g.fill(bx - 6, by - 16, bx + 6, by - 14, 0xFF9C352E);
        g.fill(bx - 10, by - 14, bx + 10, by - 8, 0xFFBA4438);
        g.fill(bx - 6, by - 14, bx + 6, by - 8, 0xFFE8BA54);
        g.fill(bx - 8, by - 8, bx + 8, by - 4, 0xFF2F7D4A);
        g.fill(bx - 4, by - 4, bx + 4, by, 0xFF7D3028);

        // Burner flame & basket ropes
        float flicker = 0.7f + 0.3f * (float) Math.sin(time * 7.5f);
        g.fill(bx - 1, by, bx + 1, by + 3, CalamityBackgroundState.withAlpha(0x00FFCC55, Math.round(220 * flicker)));
        g.fill(bx - 4, by, bx - 3, by + 5, 0x883A281A);
        g.fill(bx + 3, by, bx + 4, by + 5, 0x883A281A);
        g.fill(bx - 4, by + 5, bx + 4, by + 9, 0xFF3E2618);
    }

    private static void renderFarHubMountainAndCastle(
            GuiGraphicsExtractor g,
            CalamityBackgroundState state,
            int width,
            int height,
            float time,
            float px,
            float py,
            Palette p
    ) {
        float scrollOffset = time * 5.0f + px * 8.0f;
        int baseY = (int) (height * 0.63f - py * 3.0f);
        int amp = Math.max(28, (int) (height * 0.26f));

        for (int x = 0; x < width; x += CalamityBackgroundRenderer.PIXEL_STEP) {
            float h = state.sampleRollingHillHeight(x + scrollOffset, 0);
            int topY = CalamityBackgroundRenderer.snap(baseY - (int) (h * amp));
            if (topY < height) {
                g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, height, p.farMountainFill());
                g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, topY + CalamityBackgroundRenderer.PIXEL_STEP, p.farMountainRim());
            }
        }

        // Distant High-Level Castle / Ruins keep silhouetted on the Hub ridge
        CalamityBackgroundRenderer.forEachPeriodicX(720.0f, scrollOffset, width, 70, cx -> {
            float h = state.sampleRollingHillHeight(720.0f, 0);
            int ridgeY = CalamityBackgroundRenderer.snap(baseY - (int) (h * amp));
            int keepTop = ridgeY - 18;
            g.fill(cx - 22, keepTop + 6, cx + 22, ridgeY + 6, p.farMountainFill());
            g.fill(cx - 22, keepTop, cx - 12, keepTop + 10, p.farMountainFill());
            g.fill(cx + 12, keepTop, cx + 22, keepTop + 10, p.farMountainFill());
            g.fill(cx - 6, keepTop - 6, cx + 6, keepTop + 8, p.farMountainFill());
            g.fill(cx - 2, keepTop, cx, keepTop + 4, 0x99FFD266);
        });

        int mistTop = (int) (height * 0.50f);
        g.fillGradient(0, mistTop, width, height, p.farMistTop(), p.farMistBottom());
    }

    private static void renderMidHubSkyline(
            GuiGraphicsExtractor g,
            CalamityBackgroundState state,
            int width,
            int height,
            float time,
            float px,
            float py,
            Palette p
    ) {
        float scrollOffset = time * 12.0f + px * 16.0f;
        int baseY = (int) (height * 0.76f - py * 5.0f);
        int amp = Math.max(18, (int) (height * 0.14f));

        for (int x = 0; x < width; x += CalamityBackgroundRenderer.PIXEL_STEP) {
            float worldX = x + scrollOffset;
            float h = state.sampleRollingHillHeight(worldX, 1);
            int topY = CalamityBackgroundRenderer.snap(baseY - (int) (h * amp));
            if (topY < height) {
                g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, height, p.midCragFill());
                g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, topY + CalamityBackgroundRenderer.PIXEL_STEP, p.midCragRim());
            }
        }

        // Draw current 0.24.2 Hub Island landmarks seamlessly along the ridge
        for (HubLandmark landmark : state.getHubLandmarks()) {
            CalamityBackgroundRenderer.forEachPeriodicX(landmark.worldX(), scrollOffset, width, 120, cx -> {
                float h = state.sampleRollingHillHeight(landmark.worldX(), 1);
                int groundY = CalamityBackgroundRenderer.snap(baseY - (int) (h * amp));
                switch (landmark.type()) {
                    case WIZARD_TOWER -> drawWizardTower(g, cx, groundY, time, p);
                    case VILLAGE_CENTER -> drawVillageCenter(g, cx, groundY, p);
                    case COLOSSEUM -> drawColosseum(g, cx, groundY, p);
                    case FARM_WINDMILL_CARNIVAL -> drawFarmWindmillAndCarnival(g, cx, groundY, time, p);
                    case MUSEUM_RUINS -> drawMuseumAndRuins(g, cx, groundY, p);
                }
            });
        }
    }

    private static void drawWizardTower(GuiGraphicsExtractor g, int cx, int groundY, float time, Palette p) {
        int wall = p.midCragFill();
        int rim = p.midCragRim();
        // Slender stone shaft + flared top chamber
        g.fill(cx - 10, groundY - 38, cx + 10, groundY + 6, wall);
        g.fill(cx - 14, groundY - 50, cx + 14, groundY - 36, wall);
        g.fill(cx - 14, groundY - 50, cx + 14, groundY - 48, rim);
        // Tall pointed wizard roof
        for (int row = 0; row < 18; row += 2) {
            int halfW = Math.max(2, 16 - (row * 16) / 18);
            g.fill(cx - halfW, groundY - 52 - row, cx + halfW, groundY - 50 - row, 0xFF14243D);
        }
        // Cozy tower windows
        g.fill(cx - 2, groundY - 28, cx + 2, groundY - 22, 0xDDFFD266);
        g.fill(cx - 8, groundY - 44, cx - 4, groundY - 40, 0xDDFFD266);
        g.fill(cx + 4, groundY - 44, cx + 8, groundY - 40, 0xDDFFD266);

        // Glowing Rift Portal beacon at the Wizard Tower spire
        int riftY = groundY - 74;
        float pulse = 0.65f + 0.35f * (float) Math.sin(time * 3.2f);
        g.fill(cx - 6, riftY - 6, cx + 6, riftY + 6, CalamityBackgroundState.withAlpha(0x00A855FF, Math.round(80 * pulse)));
        g.fill(cx - 3, riftY - 3, cx + 3, riftY + 3, 0xCC70E6FF);
        g.fill(cx - 1, riftY - 1, cx + 1, riftY + 1, 0xFFFFFFFF);
    }

    private static void drawVillageCenter(GuiGraphicsExtractor g, int cx, int groundY, Palette p) {
        int wall = p.midCragFill();
        int rim = p.midCragRim();
        // Left village building (Bank / Bazaar Alley)
        g.fill(cx - 56, groundY - 24, cx - 24, groundY + 6, wall);
        g.fill(cx - 58, groundY - 28, cx - 22, groundY - 24, rim);
        g.fill(cx - 48, groundY - 18, cx - 44, groundY - 14, 0xDDFFD266);
        g.fill(cx - 36, groundY - 18, cx - 32, groundY - 14, 0xDDFFD266);

        // Central grand Community Center with stepped dome & clock/banner spire
        g.fill(cx - 20, groundY - 32, cx + 20, groundY + 6, wall);
        g.fill(cx - 14, groundY - 40, cx + 14, groundY - 32, wall);
        g.fill(cx - 8, groundY - 46, cx + 8, groundY - 40, rim);
        g.fill(cx - 2, groundY - 56, cx + 2, groundY - 46, rim);
        g.fill(cx - 12, groundY - 24, cx - 8, groundY - 18, 0xEEFFE082);
        g.fill(cx - 2, groundY - 26, cx + 2, groundY - 16, 0xEEFFE082);
        g.fill(cx + 8, groundY - 24, cx + 12, groundY - 18, 0xEEFFE082);

        // Right village building (Auction House)
        g.fill(cx + 24, groundY - 26, cx + 56, groundY + 6, wall);
        g.fill(cx + 28, groundY - 32, cx + 52, groundY - 26, wall);
        g.fill(cx + 28, groundY - 32, cx + 52, groundY - 30, rim);
        g.fill(cx + 32, groundY - 20, cx + 36, groundY - 16, 0xDDFFD266);
        g.fill(cx + 44, groundY - 20, cx + 48, groundY - 16, 0xDDFFD266);
    }

    private static void drawColosseum(GuiGraphicsExtractor g, int cx, int groundY, Palette p) {
        int wall = p.midCragFill();
        int rim = p.midCragRim();
        g.fill(cx - 46, groundY - 26, cx + 46, groundY + 6, wall);
        g.fill(cx - 48, groundY - 30, cx + 48, groundY - 26, rim);
        g.fill(cx - 38, groundY - 34, cx + 38, groundY - 30, wall);
        // Arched colonnade openings glowing warmly
        for (int ax = cx - 34; ax <= cx + 30; ax += 12) {
            g.fill(ax, groundY - 20, ax + 6, groundY - 10, 0xAAFFBE55);
            g.fill(ax + 1, groundY - 22, ax + 5, groundY - 20, 0x88FFBE55);
        }
    }

    private static void drawFarmWindmillAndCarnival(
            GuiGraphicsExtractor g,
            int cx,
            int groundY,
            float time,
            Palette p
    ) {
        int wall = p.midCragFill();
        int rim = p.midCragRim();
        // Farmhouse
        g.fill(cx - 50, groundY - 18, cx - 22, groundY + 6, wall);
        g.fill(cx - 44, groundY - 24, cx - 28, groundY - 18, wall);
        g.fill(cx - 40, groundY - 12, cx - 36, groundY - 8, 0xDDFFD266);

        // Windmill tower with 4 slowly rotating pixel-art sails
        g.fill(cx - 10, groundY - 36, cx + 10, groundY + 6, wall);
        g.fill(cx - 8, groundY - 46, cx + 8, groundY - 36, wall);
        g.fill(cx - 6, groundY - 52, cx + 6, groundY - 46, rim);
        int hubX = cx;
        int hubY = groundY - 40;
        float baseAngle = time * 0.55f;
        for (int blade = 0; blade < 4; blade++) {
            float angle = baseAngle + blade * (float) (Math.PI * 0.5);
            for (int step = 2; step <= 22; step += 2) {
                int sx = CalamityBackgroundRenderer.snap(hubX + (int) (Math.cos(angle) * step));
                int sy = CalamityBackgroundRenderer.snap(hubY + (int) (Math.sin(angle) * step));
                g.fill(sx - 1, sy - 1, sx + 2, sy + 2, 0xCCC9D8BA);
            }
        }
        g.fill(hubX - 2, hubY - 2, hubX + 2, hubY + 2, 0xFFFFD86B);

        // Carnival pointed tents with festive warm pennant glow
        for (int t = 0; t < 2; t++) {
            int tx = cx + 28 + t * 24;
            g.fill(tx - 10, groundY - 12, tx + 10, groundY + 6, wall);
            for (int row = 0; row < 10; row += 2) {
                int halfW = Math.max(2, 10 - row);
                int tentColor = (row % 4 == 0) ? 0xFF7D2528 : 0xFF345E4A;
                g.fill(tx - halfW, groundY - 14 - row, tx + halfW, groundY - 12 - row, tentColor);
            }
            g.fill(tx - 2, groundY - 8, tx + 2, groundY - 4, 0xEEFFE082);
        }
    }

    private static void drawMuseumAndRuins(GuiGraphicsExtractor g, int cx, int groundY, Palette p) {
        int wall = p.midCragFill();
        int rim = p.midCragRim();
        // Classical Museum pediment & columns
        g.fill(cx - 42, groundY - 24, cx + 2, groundY + 6, wall);
        g.fill(cx - 38, groundY - 28, cx - 2, groundY - 24, rim);
        g.fill(cx - 30, groundY - 32, cx - 10, groundY - 28, rim);
        for (int px = cx - 38; px <= cx - 6; px += 8) {
            g.fill(px, groundY - 20, px + 4, groundY, 0x44A8E0A0);
        }
        g.fill(cx - 24, groundY - 14, cx - 16, groundY - 4, 0xAAFFD266);

        // Ancient notched Hub Ruins beside it
        g.fill(cx + 12, groundY - 22, cx + 42, groundY + 6, wall);
        g.fill(cx + 14, groundY - 28, cx + 22, groundY - 22, rim);
        g.fill(cx + 30, groundY - 26, cx + 38, groundY - 22, rim);
    }

    private static void renderForegroundHubForest(
            GuiGraphicsExtractor g,
            CalamityBackgroundState state,
            int width,
            int height,
            float time,
            float px,
            float py,
            Palette p
    ) {
        float scrollOffset = time * 24.0f + px * 28.0f;
        int baseY = (int) (height * 0.88f - py * 8.0f);
        int amp = Math.max(16, (int) (height * 0.12f));

        for (int x = 0; x < width; x += CalamityBackgroundRenderer.PIXEL_STEP) {
            float worldX = x + scrollOffset;
            float h = state.sampleRollingHillHeight(worldX, 2);
            int topY = CalamityBackgroundRenderer.snap(baseY - (int) (h * amp));
            if (topY < height) {
                g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, height, p.nearCliffFill());
                g.fill(x, topY, x + CalamityBackgroundRenderer.PIXEL_STEP, topY + CalamityBackgroundRenderer.PIXEL_STEP, p.nearCliffRim());
            }
        }

        // Periodic Oak Trees along the Hub Forest edge
        float[] treeXs = { 90f, 310f, 540f, 820f, 1110f, 1390f, 1650f, 1920f };
        for (int i = 0; i < treeXs.length; i++) {
            float tx = treeXs[i];
            int idx = i;
            CalamityBackgroundRenderer.forEachPeriodicX(tx, scrollOffset, width, 40, cx -> {
                float h = state.sampleRollingHillHeight(tx, 2);
                int groundY = CalamityBackgroundRenderer.snap(baseY - (int) (h * amp));
                int trunkH = 14 + (idx % 3) * 4;
                g.fill(cx - 2, groundY - trunkH, cx + 2, groundY + 4, 0xFF0A140D);
                g.fill(cx - 12, groundY - trunkH - 12, cx + 12, groundY - trunkH + 2, 0xFF06160C);
                g.fill(cx - 8, groundY - trunkH - 18, cx + 8, groundY - trunkH - 10, 0xFF0B2414);
                g.fill(cx - 8, groundY - trunkH - 18, cx + 8, groundY - trunkH - 16, p.nearCliffRim());
            });
        }

        // Cozy Hub streetlamps with glowing amber lantern halos
        float[] lampXs = { 210f, 670f, 1240f, 1780f };
        float lanternPulse = 0.78f + 0.22f * (float) Math.sin(time * 2.6f);
        for (float lx : lampXs) {
            CalamityBackgroundRenderer.forEachPeriodicX(lx, scrollOffset, width, 24, cx -> {
                float h = state.sampleRollingHillHeight(lx, 2);
                int groundY = CalamityBackgroundRenderer.snap(baseY - (int) (h * amp));
                int topY = groundY - 18;
                g.fill(cx - 1, topY, cx + 1, groundY + 4, 0xFF0A140D);
                g.fill(cx - 6, topY - 6, cx + 6, topY + 4, CalamityBackgroundState.withAlpha(0x00FFD266, Math.round(64 * lanternPulse)));
                g.fill(cx - 2, topY - 2, cx + 2, topY + 2, 0xFFFFEC99);
            });
        }
    }
}
