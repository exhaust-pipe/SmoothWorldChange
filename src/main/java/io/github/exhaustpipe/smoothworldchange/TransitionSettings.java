package io.github.exhaustpipe.smoothworldchange;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.Properties;

final class TransitionSettings {
    enum Timing {
        LOADING_FADE("loadingFadeMs", 440, 2000),
        LOADING_HOLD("loadingHoldMs", 80, 1000),
        BLACK_OUT("blackOutMs", 180, 2000),
        BLACK_IN("blackInMs", 220, 2000);

        final String key;
        final int initial;
        final int maximum;

        Timing(String key, int initial, int maximum) {
            this.key = key;
            this.initial = initial;
            this.maximum = maximum;
        }
    }

    private final EnumMap<Timing, Integer> timings = new EnumMap<>(Timing.class);
    boolean blackEnabled = true;

    int get(Timing timing) {
        return timings.getOrDefault(timing, timing.initial);
    }

    long nanos(Timing timing) {
        return get(timing) * 1_000_000L;
    }

    void set(Timing timing, int milliseconds) {
        timings.put(timing, Math.clamp(milliseconds, 0, timing.maximum));
    }

    static TransitionSettings read(Path path) throws IOException {
        var settings = new TransitionSettings();
        if (Files.notExists(path)) return settings;
        var values = new Properties();
        try (var reader = Files.newBufferedReader(path)) {
            values.load(reader);
        }
        for (var timing : Timing.values()) {
            String raw = values.getProperty(timing.key);
            if (raw == null) continue;
            try {
                settings.set(timing, Integer.parseInt(raw.trim()));
            } catch (NumberFormatException ignored) {
                // A bad value only resets this individual slider.
            }
        }
        settings.blackEnabled = !"false".equalsIgnoreCase(values.getProperty("blackEnabled", "").trim());
        return settings;
    }

    void write(Path path) throws IOException {
        var values = new Properties();
        for (var timing : Timing.values()) values.setProperty(timing.key, Integer.toString(get(timing)));
        values.setProperty("blackEnabled", Boolean.toString(blackEnabled));
        Files.createDirectories(path.getParent());
        var temporary = Files.createTempFile(path.getParent(), "smoothworldchange-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(temporary)) {
                values.store(writer, "Smooth World Change - animation durations in milliseconds");
            }
            try {
                Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
