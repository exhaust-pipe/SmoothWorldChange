package io.github.exhaustpipe.smoothworldchange.smoke;

import io.github.exhaustpipe.smoothworldchange.ClientView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

/** Sample actual GPU output. Opposite corners distinguish a crossfade from a vertical flip. */
public final class FrameProbe {
    static final Path OUTPUT = Path.of("swc-results");
    static final Set<String> observations = new HashSet<>();
    private static boolean enabled;
    private static boolean lastTerrain;
    private static String transition = "";
    private static long extractedAt;
    private static long changedAt;
    private static int lastBlue;
    private static int exitSourceBlue;

    public static void draw(GuiGraphicsExtractor gui) {
        if (!enabled) return;
        var screen = ClientView.screen(Minecraft.getInstance());
        if (screen instanceof net.minecraft.client.gui.screens.dialog.DialogScreen<?>) return;
        boolean terrain = screen instanceof LevelLoadingScreen;
        boolean menu = screen instanceof TitleScreen || screen instanceof DisconnectedScreen;
        if (ClientScenario.probingNether()) {
            extractedAt = System.nanoTime();
            if (terrain != lastTerrain) changedAt = extractedAt;
        }
        DirectProbe.mark(gui, screen);
        gui.nextStratum();
        gui.fill(0, 0, 16, 16, ClientScenario.dialogClosed() ? 0xff00ff00 : menu ? 0xffff9900 : terrain ? 0xff0000ff : 0xffff0000);
        gui.fill(0, gui.guiHeight() - 16, 16, gui.guiHeight(), terrain ? 0xffffff00 : 0xff00ff00);
    }

    static boolean disabledRun() {
        return "disabled".equals(System.getProperty("swc.smoke.mode"));
    }

    static void start() {
        enabled = true;
    }

    public static void sample(Minecraft client) {
        if (!enabled) return;
        var screen = ClientView.screen(client);
        boolean terrain = screen instanceof LevelLoadingScreen;
        DialogProbe.sample(client, screen);
        DirectProbe.sample(client, screen);
        if (ClientScenario.singleFrame()) {
            checkFirstFrame(client, terrain ? "single-loading" : "single-world", terrain && disabledRun() ? 0x0000ff : 0xff0000);
        } else if (ClientScenario.cancelled() && screen instanceof TitleScreen) {
            checkFirstFrame(client, "cancel-menu", 0xff9900);
        } else if (ClientScenario.errorScreen() && screen instanceof DisconnectedScreen) {
            checkFirstFrame(client, "error-screen", 0xff9900);
        }
        if (!ClientScenario.probingNether()) return;
        if (terrain != lastTerrain) {
            transition = terrain ? "enter" : "leave";
        }
        boolean first = terrain != lastTerrain;
        lastTerrain = terrain;
        if (transition.isEmpty()) return;
        String label = transition;
        long elapsed = extractedAt - changedAt;
        if (elapsed > 800_000_000L && observations.contains(label + "-endpoint")) return;
        long fading = elapsed - (terrain ? 200_000_000L : 0);
        boolean middleFrame = fading > 75_000_000L && fading < 225_000_000L;
        Screenshot.takeScreenshot(ClientView.target(client), image -> {
            try (image) {
                int top = image.getPixel(5, 5);
                int bottom = image.getPixel(5, image.getHeight() - 6);
                int red = top >> 16 & 255, green = top >> 8 & 255, blue = top & 255;
                // Top moves red -> blue and bottom green -> yellow, then both reverse.
                if (green > 8 || (bottom >> 8 & 255) < 245) throw new AssertionError("Swatches flipped or obscured");
                if (Math.abs(red + blue - 255) > 8 || Math.abs((bottom >> 16 & 255) - blue) > 8) {
                    throw new AssertionError("Frame blend does not preserve both corner colors");
                }
                if (first && label.equals("leave")) {
                    exitSourceBlue = lastBlue;
                    if (Math.abs(blue - lastBlue) > 8) throw new AssertionError("Loading screen cut away on exit");
                }
                // A slow GPU may present no frame during this interval. Check every frame it does present.
                if (middleFrame && (terrain || exitSourceBlue > 245) && (red < 5 || blue < 5)) {
                    throw new AssertionError("Missing intermediate opacity during " + label);
                }
                lastBlue = blue;
                boolean destination = label.equals("enter") ? blue >= 247 : red >= 247;
                if (!first && !destination && (red <= 8 || blue <= 8)) return;
                String kind = first ? "first" : destination ? "endpoint" : "blend";
                if (first && label.equals("enter") && (red < 245 || blue > 8)) throw new AssertionError("Loading flashed on entry");
                if (observations.add(label + "-" + kind)) {
                    System.out.printf("SWC_PIXEL %s-%s top=%08x bottom=%08x%n", label, kind, top, bottom);
                    Files.createDirectories(OUTPUT);
                    image.writeToFile(OUTPUT.resolve(label + "-" + kind + ".png"));
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    private static final Set<String> requested = new HashSet<>();

    private static void checkFirstFrame(Minecraft client, String key, int expectedRgb) {
        if (!requested.add(key)) return;
        Screenshot.takeScreenshot(ClientView.target(client), image -> {
            try (image) {
                int actual = image.getPixel(5, 5) & 0xffffff;
                if (actual != expectedRgb) {
                    throw new AssertionError(key + ": expected " + Integer.toHexString(expectedRgb)
                            + ", got " + Integer.toHexString(actual));
                }
                observations.add(key);
                System.out.printf("SWC_PIXEL %s top=%06x%n", key, actual);
            }
        });
    }
}
