package io.github.exhaustpipe.smoothworldchange.smoke;

import io.github.exhaustpipe.smoothworldchange.ClientView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.client.input.CharacterEvent;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;

public final class DialogProbe {
    private static long opened;
    private static boolean entered;
    private static boolean sampledClosed;

    public static void markBackground(GuiGraphicsExtractor gui) {
        if (!ClientScenario.dialogTest()) return;
        gui.nextStratum();
        gui.fill(0, 0, 16, 16, 0xff00ff00);
    }

    public static void markForeground(GuiGraphicsExtractor gui) {
        if (!ClientScenario.dialogTest()) return;
        gui.nextStratum();
        gui.fill(18, 0, 32, 16, 0xffff00ff);
    }

    static void checkInput(DialogScreen<?> dialog) {
        if (entered) return;
        EditBox box = focusTextField(dialog);
        if (box == null || !dialog.charTyped(new CharacterEvent('x')) || !box.getValue().equals("x")) {
            throw new AssertionError("The server dialog did not receive text input");
        }
        entered = true;
    }

    private static EditBox focusTextField(ContainerEventHandler container) {
        for (var child : container.children()) {
            EditBox box = child instanceof EditBox field ? field
                    : child instanceof ContainerEventHandler nested ? focusTextField(nested) : null;
            if (box != null) {
                container.setFocused(child);
                return box;
            }
        }
        return null;
    }

    static void sample(Minecraft client, Screen screen) {
        if (ClientScenario.dialogClosed() && !sampledClosed) {
            sampledClosed = true;
            Screenshot.takeScreenshot(ClientView.target(client), image -> {
                try (image) {
                    if ((image.getPixel(5, 5) & 0xffffff) != 0x00ff00 ||
                            (image.getPixel(24, 5) & 0xffffff) == 0xff00ff) {
                        throw new AssertionError("Closing the dialog replayed the old screen");
                    }
                    FrameProbe.observations.add("dialog-closed");
                }
            });
        }
        if (!ClientScenario.dialogTest() || !(screen instanceof DialogScreen<?>)) return;
        long now = System.nanoTime();
        boolean first = opened == 0;
        if (first) opened = now;
        boolean finished = now - opened > 850_000_000L;
        Screenshot.takeScreenshot(ClientView.target(client), image -> {
            try (image) {
                int green = image.getPixel(5, 5) >> 8 & 255;
                int foreground = image.getPixel(24, 5) & 0xffffff;
                if (foreground != 0xff00ff || (first && green > 8) || (finished && green < 247)) {
                    throw new AssertionError("Dialog background/controls: first=" + first + ", finished=" + finished
                            + ", green=" + green + ", controls=" + Integer.toHexString(foreground));
                }
                String label = first ? "dialog-first" : finished ? "dialog-finished-open"
                        : green > 8 && green < 247 ? "dialog-blend" : null;
                if (label != null && FrameProbe.observations.add(label)) {
                    Files.createDirectories(FrameProbe.OUTPUT);
                    image.writeToFile(FrameProbe.OUTPUT.resolve(label + ".png"));
                    System.out.println("SWC_PIXEL " + label + " green=" + green);
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }
}
