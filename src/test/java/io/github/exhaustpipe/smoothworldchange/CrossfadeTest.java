package io.github.exhaustpipe.smoothworldchange;

import org.junit.jupiter.api.Test;
import static io.github.exhaustpipe.smoothworldchange.Crossfade.Scene.*;
import static io.github.exhaustpipe.smoothworldchange.TransitionSettings.Timing.*;
import static org.junit.jupiter.api.Assertions.*;

class CrossfadeTest {
    private final Crossfade fade = new Crossfade();
    private final TransitionSettings settings = new TransitionSettings();

    private boolean frame(Crossfade.Scene scene, int ms, boolean valid) {
        return fade.advance(scene, ms * 1_000_000L, valid, settings);
    }

    private int alpha(int ms) {
        return fade.opacity(ms * 1_000_000L);
    }

    @Test void regularWorldFramesAndMenusDoNotStartFades() {
        assertFalse(frame(TERRAIN, 0, false));
        assertFalse(frame(OTHER, 1, true));
        assertFalse(frame(WORLD, 2, true));
        assertFalse(frame(WORLD, 3, true));
        assertEquals(0, alpha(3));
    }

    @Test void defaultHoldAndFadeHaveIndependentEndpoints() {
        assertTrue(frame(TERRAIN, 0, true));
        assertEquals(255, alpha(200));
        assertEquals(128, alpha(350));
        assertEquals(0, alpha(500));
        assertTrue(frame(WORLD, 600, true));
        assertEquals(128, alpha(750));
        assertEquals(0, alpha(900));
    }

    @Test void singleFrameLoadingAndDialogUseLastComposite() {
        frame(WORLD, 0, true);
        frame(TERRAIN, 1, true);
        assertEquals(255, alpha(100));
        assertTrue(frame(WORLD, 101, true));
        assertEquals(255, alpha(101));
        assertFalse(frame(WORLD, 201, true));
        assertTrue(alpha(201) < 255);
        assertFalse(frame(WORLD, 601, true));
        assertEquals(0, alpha(601));
    }

    @Test void disablingCancelsEvenDuringHoldOrFadeAndRetainsTiming() {
        settings.set(WAIT, 123);
        settings.set(TRANSITION, 456);
        frame(TERRAIN, 0, true);
        settings.enabled = false;
        assertFalse(frame(TERRAIN, 1, true));
        assertEquals(0, alpha(1));
        assertFalse(frame(WORLD, 2, true));
        settings.enabled = true;
        assertFalse(frame(WORLD, 3, true));
        assertTrue(frame(TERRAIN, 10, true));
        assertEquals(255, alpha(133));
        assertEquals(128, alpha(361));
        settings.enabled = false;
        frame(TERRAIN, 370, true);
        assertEquals(0, alpha(370));
    }

    @Test void zeroSettingsAndInterruptedTransitions() {
        settings.set(TRANSITION, 0);
        assertTrue(frame(TERRAIN, 0, true));
        assertEquals(255, alpha(199));
        assertEquals(0, alpha(200));
        assertFalse(frame(WORLD, 201, true));
        settings.set(WAIT, 0);
        assertFalse(frame(TERRAIN, 210, true));
        settings.set(TRANSITION, 300);
        assertTrue(frame(WORLD, 220, true));
        assertTrue(frame(PREPARING, 240, true));
        assertEquals(255, alpha(240));
        assertFalse(frame(OTHER, 241, true));
        assertEquals(0, alpha(241));
        assertTrue(frame(CONNECTING, 242, true));
        assertFalse(frame(CONNECTING, 243, false));
        assertEquals(0, alpha(243));
    }
}
