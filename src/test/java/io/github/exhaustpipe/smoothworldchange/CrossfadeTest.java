package io.github.exhaustpipe.smoothworldchange;

import org.junit.jupiter.api.Test;
import static io.github.exhaustpipe.smoothworldchange.Crossfade.Scene.*;
import static org.junit.jupiter.api.Assertions.*;

class CrossfadeTest {
    private final Crossfade fade = new Crossfade();

    @Test void firstFrameAndOrdinaryMenusDoNotCapture() {
        assertFalse(fade.advance(TERRAIN, 0, false));
        assertEquals(0, fade.opacity(0));
        assertFalse(fade.advance(OTHER, 10, true));
        assertFalse(fade.advance(WORLD, 20, true));
    }

    @Test void holdsOldFrameThenFadesMonotonicallyAndReleases() {
        assertTrue(fade.advance(TERRAIN, 100, true));
        assertEquals(255, fade.opacity(100 + Crossfade.GRACE));
        int previous = 255;
        for (long t = 0; t <= Crossfade.DURATION; t += 1_000_000) {
            int alpha = fade.opacity(100 + Crossfade.GRACE + t);
            assertTrue(alpha <= previous);
            previous = alpha;
        }
        assertEquals(0, previous);
        assertFalse(fade.advance(TERRAIN, Long.MAX_VALUE, true));
        assertEquals(0, fade.opacity(Long.MAX_VALUE));
    }

    @Test void shortLoadNeverContributesAnOpaqueLoadingFrame() {
        fade.advance(WORLD, 0, true);
        fade.advance(TERRAIN, 1, true);
        assertEquals(255, fade.opacity(50_000_000));
        assertTrue(fade.advance(WORLD, 50_000_001, true));
        assertEquals(255, fade.opacity(50_000_001));
        assertEquals(128, fade.opacity(50_000_001 + Crossfade.DURATION / 2));
    }

    @Test void repeatedSwitchUsesLastCompositeAndUnchangedScreenKeepsTime() {
        fade.advance(TERRAIN, 0, true);
        fade.advance(WORLD, 400_000_000, true);
        assertFalse(fade.advance(WORLD, 510_000_000, true));
        assertEquals(128, fade.opacity(510_000_000));
        assertTrue(fade.advance(TERRAIN, 510_000_001, true));
        assertEquals(255, fade.opacity(510_000_001));
    }

    @Test void cancelDisconnectOrOverlayReleasesImmediately() {
        for (var scene : new Crossfade.Scene[]{CONNECTING, PREPARING, TERRAIN}) {
            assertTrue(fade.advance(scene, 1, true));
            assertFalse(fade.advance(OTHER, 2, true));
            assertEquals(0, fade.opacity(2));
        }
    }

    @Test void replacedFramebufferDiscardsPreviousPixels() {
        fade.advance(TERRAIN, 0, true);
        assertFalse(fade.advance(TERRAIN, 1, false));
        assertEquals(0, fade.opacity(1));
    }
}
