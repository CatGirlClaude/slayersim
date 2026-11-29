package catgirlclaude.slayersim.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Pure-Java animation, parallax, procedural terrain, and particle state for the
 * Calamity-inspired main title screen background.
 */
public final class CalamityBackgroundState {

    public static final float TERRAIN_CYCLE = 2048.0f;
    public static final float MAX_DT_SECONDS = 0.1f;

    private static final long FIXED_SEED = 0xCA1A_317AL;
    private static final float TWO_PI = (float) (Math.PI * 2.0);
    private static final float[] SPIRE_CENTERS = { 260f, 790f, 1340f, 1810f };
    private static final float[] SPIRE_HALF_WIDTHS = { 34f, 44f, 30f, 38f };
    private static final float[] SPIRE_HEIGHTS = { 0.34f, 0.42f, 0.29f, 0.37f };

    public enum ParticleKind {
        FOREGROUND_EMBER,
        MIDGROUND_SPARK,
        ASH
    }

    public enum HubLandmarkType {
        WIZARD_TOWER,
        VILLAGE_CENTER,
        COLOSSEUM,
        FARM_WINDMILL_CARNIVAL,
        MUSEUM_RUINS
    }

    public record FloatingEndIsland(
            float worldX,
            float normY,
            int width,
            int thickness,
            float bobPhase,
            boolean hasChorus
    ) {}

    public record EndPillar(
            float worldX,
            int width,
            int heightPx,
            float crystalPhase
    ) {}

    public record HubLandmark(
            float worldX,
            HubLandmarkType type
    ) {}

    public record Star(
            float normX,
            float normY,
            float phase,
            float twinkleSpeed,
            int size,
            boolean crimsonTint
    ) {}

    public static final class Cloud {
        public float normX;
        public final float normY;
        public final float widthFrac;
        public final float heightFrac;
        public final float speed;
        public final boolean nearLayer;
        public final int seed;

        public Cloud(float normX, float normY, float widthFrac, float heightFrac, float speed, boolean nearLayer, int seed) {
            this.normX = normX;
            this.normY = normY;
            this.widthFrac = widthFrac;
            this.heightFrac = heightFrac;
            this.speed = speed;
            this.nearLayer = nearLayer;
            this.seed = seed;
        }
    }

    public static final class EmberParticle {
        public float normX;
        public float normY;
        public final float vx;
        public final float vy;
        public final float swayAmp;
        public final float swayFreq;
        public final float phase;
        public final int size;
        public final float heat;
        public final ParticleKind kind;

        public EmberParticle(
                float normX,
                float normY,
                float vx,
                float vy,
                float swayAmp,
                float swayFreq,
                float phase,
                int size,
                float heat,
                ParticleKind kind
        ) {
            this.normX = normX;
            this.normY = normY;
            this.vx = vx;
            this.vy = vy;
            this.swayAmp = swayAmp;
            this.swayFreq = swayFreq;
            this.phase = phase;
            this.size = size;
            this.heat = heat;
            this.kind = kind;
        }
    }

    private float timeSeconds;
    private float mouseParallaxX;
    private float mouseParallaxY;

    private final List<Star> stars;
    private final List<Cloud> clouds;
    private final List<EmberParticle> particles;
    private final List<FloatingEndIsland> floatingEndIslands;
    private final List<EndPillar> endPillars;
    private final List<HubLandmark> hubLandmarks;

    public CalamityBackgroundState() {
        Random rng = new Random(FIXED_SEED);

        List<Star> starList = new ArrayList<>(45);
        for (int i = 0; i < 45; i++) {
            float normX = 0.01f + rng.nextFloat() * 0.98f;
            float normY = 0.02f + rng.nextFloat() * 0.40f;
            float phase = rng.nextFloat() * TWO_PI;
            float twinkleSpeed = 0.9f + rng.nextFloat() * 2.4f;
            int size = rng.nextFloat() < 0.22f ? 2 : 1;
            boolean crimsonTint = rng.nextFloat() < 0.34f;
            starList.add(new Star(normX, normY, phase, twinkleSpeed, size, crimsonTint));
        }
        this.stars = Collections.unmodifiableList(starList);

        List<Cloud> cloudList = new ArrayList<>(14);
        for (int i = 0; i < 14; i++) {
            boolean near = i >= 7;
            float normX = rng.nextFloat() * 1.4f;
            float normY = near ? (0.28f + rng.nextFloat() * 0.28f) : (0.10f + rng.nextFloat() * 0.26f);
            float widthFrac = 0.12f + rng.nextFloat() * 0.16f;
            float heightFrac = 0.035f + rng.nextFloat() * 0.040f;
            float speed = near ? (0.009f + rng.nextFloat() * 0.005f) : (0.004f + rng.nextFloat() * 0.004f);
            cloudList.add(new Cloud(normX, normY, widthFrac, heightFrac, speed, near, rng.nextInt()));
        }
        this.clouds = Collections.unmodifiableList(cloudList);

        List<EmberParticle> particleList = new ArrayList<>(75);
        for (int i = 0; i < 28; i++) {
            particleList.add(createParticle(rng, ParticleKind.FOREGROUND_EMBER));
        }
        for (int i = 0; i < 27; i++) {
            particleList.add(createParticle(rng, ParticleKind.MIDGROUND_SPARK));
        }
        for (int i = 0; i < 20; i++) {
            particleList.add(createParticle(rng, ParticleKind.ASH));
        }
        this.particles = Collections.unmodifiableList(particleList);

        List<FloatingEndIsland> islands = new ArrayList<>(7);
        float[] islandNormYs = { 0.24f, 0.36f, 0.28f, 0.44f, 0.22f, 0.39f, 0.31f };
        int[] islandWidths = { 56, 74, 48, 86, 52, 68, 62 };
        int[] islandThickness = { 16, 22, 14, 24, 15, 20, 18 };
        for (int i = 0; i < 7; i++) {
            float worldX = (i * (TERRAIN_CYCLE / 7.0f)) + 75.0f + rng.nextFloat() * 90.0f;
            islands.add(new FloatingEndIsland(
                    wrapCycle(worldX),
                    islandNormYs[i],
                    islandWidths[i],
                    islandThickness[i],
                    rng.nextFloat() * TWO_PI,
                    i % 2 == 0
            ));
        }
        this.floatingEndIslands = Collections.unmodifiableList(islands);

        List<EndPillar> pillars = new ArrayList<>(8);
        int[] pillarWidths = { 16, 20, 14, 22, 18, 14, 20, 16 };
        int[] pillarHeights = { 58, 82, 46, 92, 68, 52, 76, 62 };
        for (int i = 0; i < 8; i++) {
            float worldX = wrapCycle((i * (TERRAIN_CYCLE / 8.0f)) + 45.0f + rng.nextFloat() * 70.0f);
            pillars.add(new EndPillar(worldX, pillarWidths[i], pillarHeights[i], rng.nextFloat() * TWO_PI));
        }
        this.endPillars = Collections.unmodifiableList(pillars);

        this.hubLandmarks = List.of(
                new HubLandmark(200.0f, HubLandmarkType.WIZARD_TOWER),
                new HubLandmark(610.0f, HubLandmarkType.VILLAGE_CENTER),
                new HubLandmark(1020.0f, HubLandmarkType.COLOSSEUM),
                new HubLandmark(1430.0f, HubLandmarkType.FARM_WINDMILL_CARNIVAL),
                new HubLandmark(1820.0f, HubLandmarkType.MUSEUM_RUINS)
        );
    }

    private static EmberParticle createParticle(Random rng, ParticleKind kind) {
        float normX = rng.nextFloat();
        float normY = rng.nextFloat();
        float phase = rng.nextFloat() * TWO_PI;
        return switch (kind) {
            case FOREGROUND_EMBER -> new EmberParticle(
                    normX,
                    normY,
                    -0.018f - rng.nextFloat() * 0.022f,
                    -0.055f - rng.nextFloat() * 0.065f,
                    0.012f + rng.nextFloat() * 0.016f,
                    1.4f + rng.nextFloat() * 1.8f,
                    phase,
                    rng.nextFloat() < 0.35f ? 2 : 1,
                    0.45f + rng.nextFloat() * 0.55f,
                    ParticleKind.FOREGROUND_EMBER
            );
            case MIDGROUND_SPARK -> new EmberParticle(
                    normX,
                    normY,
                    -0.010f - rng.nextFloat() * 0.015f,
                    -0.028f - rng.nextFloat() * 0.036f,
                    0.007f + rng.nextFloat() * 0.010f,
                    1.1f + rng.nextFloat() * 1.4f,
                    phase,
                    1,
                    0.25f + rng.nextFloat() * 0.65f,
                    ParticleKind.MIDGROUND_SPARK
            );
            case ASH -> new EmberParticle(
                    normX,
                    normY,
                    -0.025f - rng.nextFloat() * 0.020f,
                    0.004f + rng.nextFloat() * 0.012f,
                    0.010f + rng.nextFloat() * 0.014f,
                    0.8f + rng.nextFloat() * 1.1f,
                    phase,
                    rng.nextFloat() < 0.30f ? 2 : 1,
                    0.0f,
                    ParticleKind.ASH
            );
        };
    }

    /**
     * Advances animations, parallax damping, clouds, and drifting ember/ash particles.
     */
    public void update(float dtSeconds, float targetMouseNormX, float targetMouseNormY) {
        update(dtSeconds, targetMouseNormX, targetMouseNormY, 1.0f);
    }

    /**
     * Advances animations, parallax damping, clouds, and drifting ember/ash particles
     * using the supplied theme speed multiplier.
     */
    public void update(float dtSeconds, float targetMouseNormX, float targetMouseNormY, float speedScale) {
        float dt = Math.max(0.0f, Math.min(dtSeconds, MAX_DT_SECONDS));
        float clampedScale = clamp(speedScale, 0.25f, 2.0f);
        float cloudScale = 0.5f + 0.5f * clampedScale;
        this.timeSeconds += dt;

        float clampedTargetX = clamp(targetMouseNormX, -1.0f, 1.0f);
        float clampedTargetY = clamp(targetMouseNormY, -1.0f, 1.0f);
        float lerpFactor = 1.0f - (float) Math.exp(-5.0 * dt);
        this.mouseParallaxX += (clampedTargetX - this.mouseParallaxX) * lerpFactor;
        this.mouseParallaxY += (clampedTargetY - this.mouseParallaxY) * lerpFactor;

        for (Cloud cloud : clouds) {
            cloud.normX -= cloud.speed * dt * cloudScale;
            if (cloud.normX < -0.35f) {
                cloud.normX = 1.15f;
            }
        }

        float particleDt = dt * clampedScale;
        for (EmberParticle p : particles) {
            if (p.kind == ParticleKind.ASH) {
                p.normX += (p.vx + (float) Math.sin(this.timeSeconds * p.swayFreq + p.phase) * p.swayAmp) * particleDt;
                p.normY += (p.vy + (float) Math.cos(this.timeSeconds * p.swayFreq * 0.7f + p.phase) * 0.008f) * particleDt;
                if (p.normY > 1.05f) {
                    p.normY = -0.04f;
                } else if (p.normY < -0.05f) {
                    p.normY = 1.04f;
                }
            } else {
                p.normX += (p.vx + (float) Math.sin(this.timeSeconds * p.swayFreq + p.phase) * p.swayAmp) * particleDt;
                p.normY += p.vy * particleDt;
                if (p.normY < -0.05f) {
                    p.normY = 1.04f;
                }
            }

            if (p.normX < -0.05f) {
                p.normX += 1.10f;
            } else if (p.normX > 1.05f) {
                p.normX -= 1.10f;
            }
        }
    }

    /**
     * Samples normalized jagged volcanic mountain/crag height in {@code [0.0, 1.0]}
     * strictly periodic over {@link #TERRAIN_CYCLE} for layers 0 (far), 1 (mid + spires), and 2 (near).
     */
    public float sampleTerrainHeight(float worldX, int layer) {
        float wrappedX = wrapCycle(worldX);
        float u = (wrappedX / TERRAIN_CYCLE) * TWO_PI;

        return switch (layer) {
            case 0 -> {
                float h = 0.42f * ridge(u * 3.0f + 0.4f, 1.9f)
                        + 0.30f * ridge(u * 7.0f + 1.7f, 2.0f)
                        + 0.18f * ridge(u * 13.0f + 2.9f, 2.1f)
                        + 0.10f * ridge(u * 23.0f + 0.8f, 1.8f);
                yield clamp(h, 0.0f, 1.0f);
            }
            case 1 -> {
                float crags = 0.36f * ridge(u * 4.0f + 1.1f, 2.0f)
                        + 0.27f * ridge(u * 9.0f + 2.5f, 2.1f)
                        + 0.17f * ridge(u * 17.0f + 0.3f, 2.2f)
                        + 0.08f * ridge(u * 31.0f + 1.9f, 1.8f);
                float spires = sampleRuinedSpires(wrappedX);
                yield clamp(Math.max(crags * 0.88f, spires), 0.0f, 1.0f);
            }
            default -> {
                float h = 0.38f * ridge(u * 5.0f + 2.2f, 2.1f)
                        + 0.28f * ridge(u * 11.0f + 0.9f, 2.2f)
                        + 0.20f * ridge(u * 21.0f + 1.6f, 2.0f)
                        + 0.14f * ridge(u * 39.0f + 2.7f, 1.9f);
                yield clamp(h, 0.0f, 1.0f);
            }
        };
    }

    private static float sampleRuinedSpires(float wrappedX) {
        float best = 0.0f;
        for (int i = 0; i < SPIRE_CENTERS.length; i++) {
            float dx = cyclicDistance(wrappedX, SPIRE_CENTERS[i]);
            float halfW = SPIRE_HALF_WIDTHS[i];
            if (dx <= halfW) {
                float towerBase = SPIRE_HEIGHTS[i];
                float t = dx / halfW;
                float stepped;
                if (t < 0.28f) {
                    // Upper broken battlement notch
                    float notch = ((int) (dx / 6.0f) % 2 == 0) ? 0.07f : 0.0f;
                    stepped = towerBase + 0.34f + notch;
                } else if (t < 0.56f) {
                    stepped = towerBase + 0.20f;
                } else {
                    stepped = towerBase + (1.0f - t) * 0.18f;
                }
                if (stepped > best) {
                    best = stepped;
                }
            }
        }
        return best;
    }

    /**
     * Returns true at small ember slit windows inside the Layer 1 ruined obsidian spires.
     */
    public boolean hasRuinEmberWindow(float worldX, int verticalIndex) {
        if (verticalIndex < 1 || verticalIndex > 3) {
            return false;
        }
        float wrappedX = wrapCycle(worldX);
        for (int i = 0; i < SPIRE_CENTERS.length; i++) {
            float dx = cyclicDistance(wrappedX, SPIRE_CENTERS[i]);
            if (dx <= 7.0f) {
                if (verticalIndex == 1 && dx >= 2.0f && dx <= 5.0f) {
                    return true;
                }
                if (verticalIndex == 2 && dx <= 2.5f && (i % 2 == 0)) {
                    return true;
                }
                if (verticalIndex == 3 && dx >= 3.0f && dx <= 6.0f && (i % 2 == 1)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Samples smooth, rounded rolling mountain and hill height in {@code [0.0, 1.0]}
     * strictly periodic over {@link #TERRAIN_CYCLE} for Hub and Aquatic horizons.
     */
    public float sampleRollingHillHeight(float worldX, int layer) {
        float wrappedX = wrapCycle(worldX);
        float u = (wrappedX / TERRAIN_CYCLE) * TWO_PI;

        return switch (layer) {
            case 0 -> {
                // Majestic alpine Hub Mountain / distant coastal islands
                float h = 0.42f + 0.24f * (float) Math.sin(u * 2.0f + 0.3f)
                        + 0.16f * (float) Math.sin(u * 3.0f - 0.8f)
                        + 0.10f * (float) Math.sin(u * 6.0f + 1.4f)
                        + 0.05f * (float) Math.cos(u * 11.0f + 0.2f);
                yield clamp(h, 0.0f, 1.0f);
            }
            case 1 -> {
                // Gentle rolling Village plains and foothills
                float h = 0.45f + 0.22f * (float) Math.sin(u * 3.0f + 1.1f)
                        + 0.14f * (float) Math.cos(u * 5.0f + 0.4f)
                        + 0.07f * (float) Math.sin(u * 9.0f - 0.7f);
                yield clamp(h, 0.0f, 1.0f);
            }
            default -> {
                // Foreground Hub forest banks / cove shore
                float h = 0.42f + 0.22f * (float) Math.sin(u * 4.0f + 2.0f)
                        + 0.15f * (float) Math.cos(u * 7.0f - 0.5f)
                        + 0.08f * (float) Math.sin(u * 13.0f + 1.2f);
                yield clamp(h, 0.0f, 1.0f);
            }
        };
    }

    /**
     * Samples terraced Dragon's Nest rim and shattered End plateau height in {@code [0.0, 1.0]}
     * strictly periodic over {@link #TERRAIN_CYCLE}.
     */
    public float sampleEndRidgeHeight(float worldX, int layer) {
        float wrappedX = wrapCycle(worldX);
        float u = (wrappedX / TERRAIN_CYCLE) * TWO_PI;

        return switch (layer) {
            case 0 -> {
                // Wide, flat-topped Dragon's Nest amphitheater endstone rim
                float wave = 0.48f + 0.28f * (float) Math.sin(u * 2.0f + 0.6f)
                        + 0.14f * (float) Math.cos(u * 5.0f - 0.4f)
                        + 0.06f * (float) Math.sin(u * 9.0f + 1.8f);
                float terraced = Math.round(clamp(wave, 0.0f, 1.0f) * 8.0f) / 8.0f;
                yield clamp(terraced * 0.85f + 0.10f, 0.0f, 1.0f);
            }
            case 1 -> {
                // Stepped obsidian Void Sepulture plateau
                float raw = 0.44f + 0.24f * (float) Math.sin(u * 4.0f + 1.5f)
                        + 0.16f * (float) Math.cos(u * 7.0f + 0.2f)
                        + 0.10f * ridge(u * 11.0f + 0.9f, 1.5f);
                float stepped = Math.round(clamp(raw, 0.0f, 1.0f) * 6.0f) / 6.0f;
                yield clamp(stepped, 0.0f, 1.0f);
            }
            default -> {
                // Shattered foreground void cliffs
                float raw = 0.36f * ridge(u * 6.0f + 1.1f, 1.8f)
                        + 0.28f * ridge(u * 13.0f + 2.4f, 1.9f)
                        + 0.20f * (0.5f + 0.5f * (float) Math.sin(u * 3.0f - 0.6f))
                        + 0.10f * ridge(u * 27.0f + 0.5f, 1.6f);
                yield clamp(raw, 0.0f, 1.0f);
            }
        };
    }

    /**
     * Periodic [0, 1] magma fissure intensity for glowing cracks along the foreground cliffs.
     */
    public float sampleMagmaFissure(float worldX) {
        float wrappedX = wrapCycle(worldX);
        float u = (wrappedX / TERRAIN_CYCLE) * TWO_PI;
        float vein = (float) Math.pow(Math.max(0.0, Math.sin(u * 19.0f + 0.5f) * Math.cos(u * 11.0f - 1.2f)), 3.0);
        return clamp(vein * 1.45f, 0.0f, 1.0f);
    }

    public static int lerpArgb(int a, int b, float t) {
        float f = clamp(t, 0.0f, 1.0f);
        int aA = (a >>> 24) & 0xFF;
        int aR = (a >>> 16) & 0xFF;
        int aG = (a >>> 8) & 0xFF;
        int aB = a & 0xFF;

        int bA = (b >>> 24) & 0xFF;
        int bR = (b >>> 16) & 0xFF;
        int bG = (b >>> 8) & 0xFF;
        int bB = b & 0xFF;

        int outA = Math.round(aA + (bA - aA) * f);
        int outR = Math.round(aR + (bR - aR) * f);
        int outG = Math.round(aG + (bG - aG) * f);
        int outB = Math.round(aB + (bB - aB) * f);
        return (outA << 24) | (outR << 16) | (outG << 8) | outB;
    }

    public static int withAlpha(int rgb, int alpha) {
        int a = Math.max(0, Math.min(255, alpha));
        return (a << 24) | (rgb & 0x00FFFFFF);
    }

    private static float ridge(float angle, float power) {
        float base = 1.0f - Math.abs((float) Math.sin(angle));
        return (float) Math.pow(base, power);
    }

    private static float wrapCycle(float worldX) {
        return ((worldX % TERRAIN_CYCLE) + TERRAIN_CYCLE) % TERRAIN_CYCLE;
    }

    private static float cyclicDistance(float x, float center) {
        float d = Math.abs(x - center);
        return Math.min(d, TERRAIN_CYCLE - d);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public float getTimeSeconds() {
        return timeSeconds;
    }

    public float getMouseParallaxX() {
        return mouseParallaxX;
    }

    public float getMouseParallaxY() {
        return mouseParallaxY;
    }

    public List<Star> getStars() {
        return stars;
    }

    public List<Cloud> getClouds() {
        return clouds;
    }

    public List<EmberParticle> getParticles() {
        return particles;
    }

    public List<FloatingEndIsland> getFloatingEndIslands() {
        return floatingEndIslands;
    }

    public List<EndPillar> getEndPillars() {
        return endPillars;
    }

    public List<HubLandmark> getHubLandmarks() {
        return hubLandmarks;
    }
}
