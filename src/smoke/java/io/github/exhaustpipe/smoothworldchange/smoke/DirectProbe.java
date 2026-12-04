package io.github.exhaustpipe.smoothworldchange.smoke;

import io.github.exhaustpipe.smoothworldchange.ClientView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.level.Level;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;

final class DirectProbe {
    private static boolean started;
    private static boolean reachedBlack;
    private static long movedAt;
    private static long respawnedAt;

    static void mark(GuiGraphicsExtractor graphics, Screen screen) {
        var level = Minecraft.getInstance().level;
        if (screen != null || level == null) return;
        graphics.nextStratum();
        graphics.fill(40, 0, 56, 16, level.dimension() == Level.NETHER ? 0xff0000ff : 0xffff0000);
    }

    static void sample(Minecraft client, Screen screen) {
        if (screen instanceof LevelLoadingScreen && ClientScenario.omitTerrainPresentation()) {
            throw new AssertionError("The screenless fixture presented a terrain frame");
        }
        if (screen != null || client.level == null || client.player == null) return;
        boolean direct = ClientScenario.direct() && client.level.dimension() == Level.NETHER;
        boolean disabled = ClientScenario.disabled() && client.level.dimension() == Level.OVERWORLD;
        boolean teleported = ClientScenario.teleport() && client.player.getX() >= 31;
        boolean respawned = ClientScenario.immediatelyRespawned(client);
        if (!direct && !disabled && !teleported && !respawned) return;
        boolean first = direct && !started;
        if (direct) started = true;
        long now = System.nanoTime();
        if (teleported && movedAt == 0) movedAt = now;
        if (respawned && respawnedAt == 0) respawnedAt = now;
        Screenshot.takeScreenshot(ClientView.target(client), image -> {
            try (image) {
                int color = image.getPixel(45, 5) & 0xffffff;
                String label;
                if (teleported || disabled || respawned) {
                    int expected = teleported ? 0x0000ff : 0xff0000;
                    if (color != expected) throw new AssertionError("Unexpected fade with unchanged world or toggle off: " + color);
                    if (teleported && now - movedAt < 500_000_000L) return;
                    if (respawned && now - respawnedAt < 500_000_000L) return;
                    label = disabled ? "direct-disabled" : respawned ? "same-world-respawn" : "same-world-teleport";
                } else if (first) {
                    if (color != 0xff0000) throw new AssertionError("Direct switch cut to the destination");
                    label = "direct-old";
                } else if (color == 0) {
                    // Hide a one-pixel rounding difference near the midpoint from the full-frame assertion.
                    for (int y = 0; y < image.getHeight(); y++) {
                        for (int x = 0; x < image.getWidth(); x++) {
                            if ((image.getPixel(x, y) & 0xffffff) != 0) return;
                        }
                    }
                    reachedBlack = true;
                    label = "direct-black";
                } else if ((color & 0xffff) == 0 && !reachedBlack) {
                    if (color == 0xff0000) return;
                    label = "direct-to-black";
                } else if ((color & 0xffff00) == 0 && reachedBlack) {
                    label = color == 255 ? "direct-new" : "direct-from-black";
                } else {
                    throw new AssertionError("Old and new frames crossed without a black midpoint: " + color);
                }
                if (FrameProbe.observations.add(label)) {
                    Files.createDirectories(FrameProbe.OUTPUT);
                    image.writeToFile(FrameProbe.OUTPUT.resolve(label + ".png"));
                    System.out.printf("SWC_PIXEL %s rgb=%06x%n", label, color);
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }
}
