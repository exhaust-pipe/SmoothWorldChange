package io.github.exhaustpipe.smoothworldchange;

import com.mojang.logging.LogUtils;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Path;

public final class ClientOptions {
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("smoothworldchange.properties");
    static final TransitionSettings SETTINGS = load();
    private static final String PREFIX = "options.smoothworldchange.";

    private ClientOptions() {}

    private static TransitionSettings load() {
        try {
            return TransitionSettings.read(PATH);
        } catch (IOException | IllegalArgumentException e) {
            LogUtils.getLogger().warn("Could not read {}", PATH, e);
            return new TransitionSettings();
        }
    }

    private static void save() {
        try {
            SETTINGS.write(PATH);
        } catch (IOException e) {
            LogUtils.getLogger().warn("Could not save {}", PATH, e);
        }
    }

    public static void addTo(OptionsList list) {
        list.addHeader(Component.translatable(PREFIX + "title"));
        var toggle = OptionInstance.createBoolean(PREFIX + "blackEnabled", true, value -> {
            if (SETTINGS.blackEnabled != value) {
                SETTINGS.blackEnabled = value;
                save();
            }
        });
        toggle.set(SETTINGS.blackEnabled);
        list.addBig(toggle);
        for (var timing : TransitionSettings.Timing.values()) {
            var slider = new OptionInstance<>(PREFIX + timing.key, OptionInstance.noTooltip(),
                    (label, value) -> Options.genericValueLabel(label, Component.translatable(PREFIX + "milliseconds", value)),
                    new OptionInstance.IntRange(0, timing.maximum, false), timing.initial, value -> {
                        if (SETTINGS.get(timing) != value) {
                            SETTINGS.set(timing, value);
                            save();
                        }
                    });
            slider.set(SETTINGS.get(timing));
            list.addBig(slider);
        }
    }
}
