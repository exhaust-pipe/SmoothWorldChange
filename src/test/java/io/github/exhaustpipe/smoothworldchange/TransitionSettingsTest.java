package io.github.exhaustpipe.smoothworldchange;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import static io.github.exhaustpipe.smoothworldchange.TransitionSettings.Timing.*;
import static org.junit.jupiter.api.Assertions.*;

class TransitionSettingsTest {
    @TempDir Path directory;

    @Test void absentFileUsesIndependentDefaults() throws IOException {
        var settings = TransitionSettings.read(directory.resolve("missing"));
        assertTrue(settings.blackEnabled);
        assertEquals(440, settings.get(LOADING_FADE));
        assertEquals(80, settings.get(LOADING_HOLD));
        assertEquals(180, settings.get(BLACK_OUT));
        assertEquals(220, settings.get(BLACK_IN));
    }

    @Test void handlesBoundsAndMalformedFieldsIndividually() throws IOException {
        var path = directory.resolve("settings");
        Files.writeString(path, "loadingFadeMs=9000\nloadingHoldMs=-7\nblackOutMs=broken\nblackInMs=0\nblackEnabled=FaLsE\n");
        var settings = TransitionSettings.read(path);
        assertEquals(2000, settings.get(LOADING_FADE));
        assertEquals(0, settings.get(LOADING_HOLD));
        assertEquals(180, settings.get(BLACK_OUT));
        assertEquals(0, settings.get(BLACK_IN));
        assertFalse(settings.blackEnabled);
    }

    @Test void changesSurviveReplacingAndRereadingFile() throws IOException {
        var path = directory.resolve("config/settings");
        var settings = new TransitionSettings();
        settings.write(path);
        settings.blackEnabled = false;
        settings.set(BLACK_OUT, 321);
        settings.write(path);
        var loaded = TransitionSettings.read(path);
        assertEquals(321, loaded.get(BLACK_OUT));
        assertFalse(loaded.blackEnabled);
        assertEquals(80, loaded.get(LOADING_HOLD));
    }
}
