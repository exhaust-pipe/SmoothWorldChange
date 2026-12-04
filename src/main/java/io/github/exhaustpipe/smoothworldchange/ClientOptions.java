package io.github.exhaustpipe.smoothworldchange;

import com.mojang.logging.LogUtils;
import net.fabricmc.loader.api.FabricLoader;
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

    static void save() {
        try {
            SETTINGS.write(PATH);
        } catch (IOException e) {
            LogUtils.getLogger().warn("Could not save {}", PATH, e);
        }
    }

    static Component label(String key) {
        return Component.translatable(PREFIX + key);
    }

    static Component milliseconds(int value) {
        return Component.translatable(PREFIX + "milliseconds", value);
    }
}
