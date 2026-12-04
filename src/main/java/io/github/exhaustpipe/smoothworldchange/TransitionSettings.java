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
        WAIT("waitMs", "loadingHoldMs", 200, 1000),
        TRANSITION("transitionMs", "loadingFadeMs", 300, 2000);

        final String key;
        final String legacyKey;
        final int initial;
        final int maximum;

        Timing(String key, String legacyKey, int initial, int maximum) {
            this.key = key;
            this.legacyKey = legacyKey;
            this.initial = initial;
            this.maximum = maximum;
        }
    }

    private final EnumMap<Timing, Integer> timings = new EnumMap<>(Timing.class);
    boolean enabled = true;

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
            String raw = values.getProperty(timing.key, values.getProperty(timing.legacyKey));
            if (raw == null) continue;
            try {
                settings.set(timing, Integer.parseInt(raw.trim()));
            } catch (NumberFormatException ignored) {
                // A bad value only resets this individual slider.
            }
        }
        settings.enabled = !"false".equalsIgnoreCase(values.getProperty("enabled", "").trim());
        if (values.containsKey("loadingHoldMs") || values.containsKey("loadingFadeMs") || values.containsKey("blackEnabled")
                || values.containsKey("blackInMs") || values.containsKey("blackOutMs")) {
            // v1.1 wrote all timing fields on save. Preserve explicit values, including the old defaults.
            try {
                settings.write(path);
            } catch (IOException e) {
                com.mojang.logging.LogUtils.getLogger().warn("Could not save migrated settings to {}", path, e);
            }
        }
        return settings;
    }

    void write(Path path) throws IOException {
        var values = new Properties();
        for (var timing : Timing.values()) values.setProperty(timing.key, Integer.toString(get(timing)));
        values.setProperty("enabled", Boolean.toString(enabled));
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
