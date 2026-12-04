package io.github.exhaustpipe.smoothworldchange;

import org.junit.jupiter.api.Test;
import static io.github.exhaustpipe.smoothworldchange.Crossfade.Scene.*;
import static io.github.exhaustpipe.smoothworldchange.TransitionSettings.Timing.*;
import static org.junit.jupiter.api.Assertions.*;

class CrossfadeTest {
    private final Crossfade fade = new Crossfade();
    private final TransitionSettings settings = new TransitionSettings();

    private boolean frame(Crossfade.Scene scene, long ms, boolean valid, boolean replaced) {
        return fade.advance(scene, ms * 1_000_000L, valid, replaced, settings);
    }

    private Crossfade.Layers layers(long ms) {
        return fade.layers(ms * 1_000_000L);
    }

    @Test void firstFrameAndOrdinaryMenusDoNotCapture() {
        assertFalse(frame(TERRAIN, 0, false, false));
        assertEquals(Crossfade.Layers.CLEAR, layers(0));
        assertFalse(frame(OTHER, 10, true, false));
        assertFalse(frame(WORLD, 20, true, true));
    }

    @Test void holdsForEightyMsThenFadesMonotonicallyForFourHundredForty() {
        assertTrue(frame(TERRAIN, 0, true, false));
        assertEquals(255, layers(80).snapshot());
        int previous = 255;
        for (int ms = 80; ms <= 520; ms++) {
            var layers = layers(ms);
            assertTrue(layers.snapshot() <= previous);
            assertEquals(0, layers.black());
            previous = layers.snapshot();
        }
        assertEquals(0, previous);
        assertFalse(frame(TERRAIN, 900, true, false));
    }

    @Test void shortLoadUsesItsActualCompositeAndNeverSelectsBlack() {
        frame(WORLD, 0, true, false);
        frame(TERRAIN, 1, true, true);
        assertEquals(255, layers(50).snapshot());
        assertTrue(frame(WORLD, 51, true, true));
        assertEquals(new Crossfade.Layers(255, 0), layers(51));
        assertEquals(new Crossfade.Layers(127, 0), layers(271));
    }

    @Test void dialogOnAnExistingWorldDoesNotRestartItsFade() {
        frame(TERRAIN, 0, true, false);
        assertTrue(frame(WORLD, 500, true, false));
        assertFalse(frame(WORLD, 720, true, false));
        assertEquals(127, layers(720).snapshot());
        assertFalse(frame(WORLD, 1300, true, false));
        assertEquals(Crossfade.Layers.CLEAR, layers(1300));
    }

    @Test void cancelAndTargetReplacementDiscardBothLayers() {
        for (var scene : new Crossfade.Scene[]{CONNECTING, PREPARING, TERRAIN}) {
            assertTrue(frame(scene, 1, true, false));
            assertFalse(frame(OTHER, 2, true, false));
            assertEquals(Crossfade.Layers.CLEAR, layers(2));
        }
        frame(WORLD, 3, true, false);
        frame(WORLD, 4, true, true);
        assertFalse(frame(WORLD, 5, false, false));
        assertEquals(Crossfade.Layers.CLEAR, layers(5));
    }

    @Test void directReplacementKeepsOldFrameUntilBlackThenRevealsLiveWorld() {
        frame(WORLD, 0, true, false);
        assertTrue(frame(WORLD, 1, true, true));
        assertEquals(new Crossfade.Layers(255, 0), layers(1));
        assertEquals(new Crossfade.Layers(255, 128), layers(91));
        assertEquals(Crossfade.Layers.BLACK, layers(800)); // skipped past the midpoint
        assertFalse(frame(WORLD, 910, true, false));
        assertEquals(new Crossfade.Layers(0, 127), layers(910));
        assertEquals(Crossfade.Layers.CLEAR, layers(1020));
    }

    @Test void blackCanBeDisabledIndependentlyAndInterruptedByANewCapture() {
        frame(WORLD, 0, true, false);
        frame(WORLD, 1, true, true);
        assertTrue(frame(WORLD, 80, true, true));
        assertEquals(new Crossfade.Layers(255, 0), layers(80));
        settings.blackEnabled = false;
        assertFalse(frame(WORLD, 100, true, false));
        assertEquals(Crossfade.Layers.CLEAR, layers(100));
        assertFalse(frame(WORLD, 110, true, true));
        assertTrue(frame(TERRAIN, 200, true, false));
        assertEquals(255, layers(280).snapshot());
    }

    @Test void zeroTimingsAreIndependent() {
        settings.set(LOADING_FADE, 0);
        assertTrue(frame(TERRAIN, 0, true, false));
        assertEquals(255, layers(79).snapshot());
        assertEquals(Crossfade.Layers.CLEAR, layers(80));
        // Reset the scene before exercising zero-duration legs on the direct path.
        frame(WORLD, 81, true, false);
        settings.set(BLACK_OUT, 0);
        assertFalse(frame(WORLD, 120, true, true));
        assertEquals(Crossfade.Layers.BLACK, layers(120));
        assertEquals(127, layers(230).black());
        settings.set(BLACK_IN, 0);
        assertFalse(frame(WORLD, 300, true, true));
        assertEquals(Crossfade.Layers.CLEAR, layers(300));
        settings.set(BLACK_OUT, 100);
        assertTrue(frame(WORLD, 400, true, true));
        assertEquals(Crossfade.Layers.BLACK, layers(500));
        assertEquals(Crossfade.Layers.CLEAR, layers(501));
        settings.set(LOADING_FADE, 200);
        settings.set(LOADING_HOLD, 0);
        assertTrue(frame(TERRAIN, 600, true, false));
        assertEquals(127, layers(700).snapshot());
    }
}
