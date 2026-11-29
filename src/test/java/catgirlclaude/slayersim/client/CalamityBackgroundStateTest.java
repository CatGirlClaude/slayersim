package catgirlclaude.slayersim.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CalamityBackgroundStateTest {

    @Test
    void updateAdvancesTimeAndClampsLargeDelta() {
        CalamityBackgroundState state = new CalamityBackgroundState();

        state.update(0.05f, 0.0f, 0.0f);
        assertEquals(0.05f, state.getTimeSeconds(), 1e-6f);

        state.update(5.0f, 0.0f, 0.0f);
        assertEquals(0.05f + CalamityBackgroundState.MAX_DT_SECONDS, state.getTimeSeconds(), 1e-6f);

        state.update(-1.0f, 0.0f, 0.0f);
        assertEquals(0.05f + CalamityBackgroundState.MAX_DT_SECONDS, state.getTimeSeconds(), 1e-6f);
    }

    @Test
    void terrainHeightIsStrictlyPeriodicAndWithinUnitRange() {
        CalamityBackgroundState state = new CalamityBackgroundState();

        for (int layer = 0; layer <= 2; layer++) {
            for (float x = -400.0f; x <= 2400.0f; x += 17.5f) {
                float h = state.sampleTerrainHeight(x, layer);
                float hShifted = state.sampleTerrainHeight(x + CalamityBackgroundState.TERRAIN_CYCLE, layer);
                assertTrue(h >= 0.0f && h <= 1.0f, "Height out of [0,1] for layer " + layer + " at " + x + ": " + h);
                assertEquals(h, hShifted, 1e-5f, "Terrain not periodic for layer " + layer + " at " + x);
            }
        }
    }

    @Test
    void mouseParallaxClampsAndConvergesSmoothly() {
        CalamityBackgroundState state = new CalamityBackgroundState();

        for (int i = 0; i < 120; i++) {
            state.update(0.05f, 3.5f, -4.0f);
        }

        assertTrue(state.getMouseParallaxX() <= 1.0f && state.getMouseParallaxX() > 0.99f);
        assertTrue(state.getMouseParallaxY() >= -1.0f && state.getMouseParallaxY() < -0.99f);
    }

    @Test
    void particlesAndCloudsStayBoundedAfterManyUpdates() {
        CalamityBackgroundState state = new CalamityBackgroundState();

        for (int i = 0; i < 500; i++) {
            state.update(0.05f, 0.25f, -0.25f);
        }

        assertFalse(state.getParticles().isEmpty());
        for (CalamityBackgroundState.EmberParticle p : state.getParticles()) {
            assertTrue(p.normX >= -0.05f && p.normX <= 1.05f, "Particle normX out of bounds: " + p.normX);
            assertTrue(p.normY >= -0.05f && p.normY <= 1.05f, "Particle normY out of bounds: " + p.normY);
        }

        assertFalse(state.getClouds().isEmpty());
        for (CalamityBackgroundState.Cloud c : state.getClouds()) {
            assertTrue(c.normX >= -0.35f && c.normX <= 1.45f, "Cloud normX out of bounds: " + c.normX);
        }
    }

    @Test
    void lerpArgbAndWithAlphaHandleBounds() {
        assertEquals(0xFF102030, CalamityBackgroundState.lerpArgb(0xFF102030, 0xFF506070, 0.0f));
        assertEquals(0xFF506070, CalamityBackgroundState.lerpArgb(0xFF102030, 0xFF506070, 1.0f));
        assertEquals(0xFF102030, CalamityBackgroundState.lerpArgb(0xFF102030, 0xFF506070, -2.0f));
        assertEquals(0xFF506070, CalamityBackgroundState.lerpArgb(0xFF102030, 0xFF506070, 3.0f));
        assertEquals(0xFF304050, CalamityBackgroundState.lerpArgb(0xFF102030, 0xFF506070, 0.5f));

        assertEquals(0x00AA2244, CalamityBackgroundState.withAlpha(0xFFAA2244, -10));
        assertEquals(0xFFAA2244, CalamityBackgroundState.withAlpha(0x11AA2244, 999));
        assertEquals(0x80AA2244, CalamityBackgroundState.withAlpha(0xFFAA2244, 128));
    }

    @Test
    void speedScaleControlsParticleTravelSpeed() {
        CalamityBackgroundState fastState = new CalamityBackgroundState();
        CalamityBackgroundState calmState = new CalamityBackgroundState();

        fastState.update(0.05f, 0.0f, 0.0f, MenuTheme.CRIMSON.particleSpeedScale());
        calmState.update(0.05f, 0.0f, 0.0f, MenuTheme.AQUATIC.particleSpeedScale());

        float fastDeltaY = Math.abs(fastState.getParticles().get(0).normY - new CalamityBackgroundState().getParticles().get(0).normY);
        float calmDeltaY = Math.abs(calmState.getParticles().get(0).normY - new CalamityBackgroundState().getParticles().get(0).normY);
        assertTrue(calmDeltaY < fastDeltaY, "Calm aquatic particle travel should be slower than crimson");
    }
}
