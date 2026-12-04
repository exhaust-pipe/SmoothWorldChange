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

    @Test void absentAndEmptyFilesUseEnabledAndTwoHundredThreeHundred() throws IOException {
        var path = directory.resolve("settings");
        for (int pass = 0; pass < 2; pass++) {
            var settings = TransitionSettings.read(path);
            assertTrue(settings.enabled);
            assertEquals(200, settings.get(WAIT));
            assertEquals(300, settings.get(TRANSITION));
            Files.writeString(path, "");
        }
    }

    @Test void migrationKeepsValuesAndDiscardsBlackOnlySwitch() throws IOException {
        var path = directory.resolve("settings");
        Files.writeString(path, "loadingHoldMs=67\nloadingFadeMs=0\nblackOutMs=123\nblackInMs=321\nblackEnabled=false\n");
        var settings = TransitionSettings.read(path);
        assertTrue(settings.enabled);
        assertEquals(67, settings.get(WAIT));
        assertEquals(0, settings.get(TRANSITION));
        assertFalse(Files.readString(path).matches("(?s).*(black|loadingHold|loadingFade).*"));
        assertEquals(67, TransitionSettings.read(path).get(WAIT));
    }

    @Test void explicitOldDefaultsSurviveAndNewKeysWinInMixedFiles() throws IOException {
        var path = directory.resolve("settings");
        Files.writeString(path, "loadingHoldMs=80\nloadingFadeMs=440\n");
        var settings = TransitionSettings.read(path);
        assertEquals(80, settings.get(WAIT));
        assertEquals(440, settings.get(TRANSITION));
        Files.writeString(path, "enabled=false\nwaitMs=187\nloadingHoldMs=42\n");
        settings = TransitionSettings.read(path);
        assertFalse(settings.enabled);
        assertEquals(187, settings.get(WAIT));
        assertEquals(300, settings.get(TRANSITION));
    }

    @Test void clampsBoundsAndRoundTripsMasterOff() throws IOException {
        var path = directory.resolve("settings");
        Files.writeString(path, "waitMs=-7\ntransitionMs=bad\n");
        var settings = TransitionSettings.read(path);
        assertEquals(0, settings.get(WAIT));
        assertEquals(300, settings.get(TRANSITION));
        settings.set(TRANSITION, 9999);
        settings.enabled = false;
        settings.write(path);
        var loaded = TransitionSettings.read(path);
        assertFalse(loaded.enabled);
        assertEquals(2000, loaded.get(TRANSITION));
    }
}
