package io.github.exhaustpipe.smoothworldchange;

/** All times are monotonic nanoseconds. Only displayed frames advance this state. */
final class Crossfade {
    enum Scene {
        OTHER, WORLD, CONNECTING, PREPARING, TERRAIN;

        boolean loading() {
            return this == CONNECTING || this == PREPARING || this == TERRAIN;
        }
    }

    static final long GRACE = 80_000_000L;
    static final long DURATION = 220_000_000L;

    private Scene previous = Scene.OTHER;
    private boolean active;
    private long begin;
    private long grace;

    Scene previous() {
        return previous;
    }

    /** True requests a copy of the last composite, including any interrupted fade. */
    boolean advance(Scene scene, long now, boolean previousFrameAvailable) {
        boolean changed = scene != previous;
        boolean transition = changed && (scene.loading() || (previous.loading() && scene == Scene.WORLD));
        previous = scene;
        if (!previousFrameAvailable || scene == Scene.OTHER) {
            active = false;
        } else if (transition) {
            active = true;
            begin = now;
            grace = scene.loading() ? GRACE : 0;
            return true;
        }
        return false;
    }

    int opacity(long now) {
        if (!active) return 0;
        long elapsed = now - begin - grace;
        if (elapsed <= 0) return 255;
        if (elapsed >= DURATION) {
            active = false;
            return 0;
        }
        double t = (double) elapsed / DURATION;
        return (int) Math.round(255 * (1 - t * t * (3 - 2 * t)));
    }
}
