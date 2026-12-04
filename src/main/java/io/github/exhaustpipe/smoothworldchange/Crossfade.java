package io.github.exhaustpipe.smoothworldchange;

import static io.github.exhaustpipe.smoothworldchange.TransitionSettings.Timing.*;

/** All times are monotonic nanoseconds. Only extracted frames advance the animation. */
final class Crossfade {
    enum Scene {
        OTHER, WORLD, CONNECTING, PREPARING, TERRAIN;

        boolean loading() {
            return this == CONNECTING || this == PREPARING || this == TERRAIN;
        }
    }

    record Layers(int snapshot, int black) {
        static final Layers CLEAR = new Layers(0, 0);
        static final Layers BLACK = new Layers(0, 255);
    }

    private enum Phase { IDLE, LOADING, TO_BLACK, FROM_BLACK }

    private Scene previous = Scene.OTHER;
    private Phase phase = Phase.IDLE;
    private long begin;
    private long duration;
    private long revealDuration;

    Scene previous() {
        return previous;
    }

    /** True requests a copy of the last presented composite, even during an interrupted fade. */
    boolean advance(Scene scene, long now, boolean valid, boolean replacedLiveWorld, TransitionSettings settings) {
        Scene source = previous;
        previous = scene;
        if (!valid || scene == Scene.OTHER) {
            cancel();
            return false;
        }
        if (!settings.blackEnabled && (phase == Phase.TO_BLACK || phase == Phase.FROM_BLACK)) cancel();
        if (source != scene && (scene.loading() || (source.loading() && scene == Scene.WORLD))) {
            duration = settings.nanos(LOADING_FADE);
            long hold = scene.loading() ? settings.nanos(LOADING_HOLD) : 0;
            phase = duration == 0 && hold == 0 ? Phase.IDLE : Phase.LOADING;
            begin = now + hold;
            return phase != Phase.IDLE;
        }
        if (source == Scene.WORLD && scene == Scene.WORLD && replacedLiveWorld) {
            duration = settings.nanos(BLACK_OUT);
            revealDuration = settings.nanos(BLACK_IN);
            phase = settings.blackEnabled && (duration != 0 || revealDuration != 0) ? Phase.TO_BLACK : Phase.IDLE;
            begin = now;
            return phase == Phase.TO_BLACK && duration != 0;
        }
        return false;
    }

    void cancel() {
        phase = Phase.IDLE;
    }

    Layers layers(long now) {
        long elapsed = now - begin;
        return switch (phase) {
            case IDLE -> Layers.CLEAR;
            case LOADING, FROM_BLACK -> {
                if (elapsed >= duration) {
                    cancel();
                    yield Layers.CLEAR;
                }
                int alpha = 255 - increasingAlpha(elapsed, duration);
                yield phase == Phase.LOADING ? new Layers(alpha, 0) : new Layers(0, alpha);
            }
            case TO_BLACK -> {
                if (elapsed >= duration) {
                    // Preserve a fully black frame even if a slow GPU skipped over the midpoint.
                    phase = Phase.FROM_BLACK;
                    duration = revealDuration;
                    begin = now;
                    yield Layers.BLACK;
                }
                yield new Layers(255, increasingAlpha(elapsed, duration));
            }
        };
    }

    private static int increasingAlpha(long elapsed, long duration) {
        if (elapsed <= 0) return 0;
        double t = (double) elapsed / duration;
        return (int) Math.round(255 * t * t * (3 - 2 * t));
    }
}
