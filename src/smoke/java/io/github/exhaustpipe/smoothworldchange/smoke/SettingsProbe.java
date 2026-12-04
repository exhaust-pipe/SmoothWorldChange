package io.github.exhaustpipe.smoothworldchange.smoke;

import io.github.exhaustpipe.smoothworldchange.ClientView;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Properties;

final class SettingsProbe {
    private static final KeyEvent ENTER = new KeyEvent(257, 0, 0);

    static void setBlackEnabled(Minecraft client, boolean enabled) throws IOException {
        client.pauseGame(false);
        button(client, "menu.options").onPress(ENTER);
        button(client, "options.accessibility").onPress(ENTER);
        if (!(ClientView.screen(client) instanceof AccessibilityOptionsScreen accessibility)) {
            throw new AssertionError("The Accessibility menu did not open");
        }
        var toggle = (CycleButton<?>) find(accessibility, text("options.smoothworldchange.blackEnabled"));
        var slider = (AbstractSliderButton) find(accessibility, text("options.smoothworldchange.blackOutMs"));
        if (toggle == null || slider == null) throw new AssertionError("Missing animation controls");
        toggle.onPress(ENTER);
        if (!enabled) {
            var click = new MouseButtonEvent(slider.getX() + slider.getWidth() / 3.0, slider.getY() + 5, new MouseButtonInfo(0, 0));
            slider.onClick(click, false);
            slider.onRelease(click);
        }
        // Leaving the vanilla list commits deferred slider edits.
        accessibility.onClose();
        ClientView.screen(client).onClose();
        ClientView.screen(client).onClose();
        if (ClientView.screen(client) != null) throw new AssertionError("Did not return to the world");
        var values = new Properties();
        try (var reader = Files.newBufferedReader(FabricLoader.getInstance().getConfigDir().resolve("smoothworldchange.properties"))) {
            values.load(reader);
        }
        if (!Boolean.toString(enabled).equals(values.getProperty("blackEnabled"))
                || Integer.parseInt(values.getProperty("blackOutMs")) <= 180) {
            throw new AssertionError("The settings controls did not persist their values: " + values);
        }
    }

    private static Button button(Minecraft client, String key) {
        var widget = find(ClientView.screen(client), text(key));
        if (widget instanceof Button button) return button;
        throw new AssertionError("Could not find " + key + " on " + ClientView.screen(client));
    }

    private static String text(String key) {
        return Component.translatable(key).getString();
    }

    private static AbstractWidget find(ContainerEventHandler container, String label) {
        for (var child : container.children()) {
            if (child instanceof AbstractWidget widget && widget.getMessage().getString().startsWith(label)) return widget;
            if (child instanceof ContainerEventHandler nested) {
                var match = find(nested, label);
                if (match != null) return match;
            }
        }
        return null;
    }
}
