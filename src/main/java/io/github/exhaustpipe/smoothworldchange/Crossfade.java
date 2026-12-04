package io.github.exhaustpipe.smoothworldchange;

import static io.github.exhaustpipe.smoothworldchange.TransitionSettings.Timing.TRANSITION;
import static io.github.exhaustpipe.smoothworldchange.TransitionSettings.Timing.WAIT;

/** Advances only when a GUI frame is extracted. All times are monotonic nanoseconds. */
final class Crossfade {
    enum Scene {
        OTHER, WORLD, CONNECTING, PREPARING, TERRAIN;

        boolean loading() {
            return this == CONNECTING || this == PREPARING || this == TERRAIN;
        }
    }

    private Scene previous = Scene.OTHER;
    private boolean active;
    private long begin;
    private long duration;

    Scene previous() {
        return previous;
    }

    boolean advance(Scene scene, long now, boolean valid, TransitionSettings settings) {
        Scene source = previous;
        previous = scene;
        if (!valid || scene == Scene.OTHER || !settings.enabled) {
            cancel();
            return false;
        }
        if (scene == source || !(scene.loading() || (source.loading() && scene == Scene.WORLD))) return false;
        long hold = scene.loading() ? settings.nanos(WAIT) : 0;
        duration = settings.nanos(TRANSITION);
        begin = now + hold;
        active = hold != 0 || duration != 0;
        return active;
    }

    void cancel() {
        active = false;
    }

    int opacity(long now) {
        if (!active) return 0;
        long elapsed = now - begin;
        if (elapsed < 0) return 255;
        if (elapsed >= duration) {
            cancel();
            return 0;
        }
        double t = (double) elapsed / duration;
        return (int) Math.round(255 * (1 - t * t * (3 - 2 * t)));
    }
}
