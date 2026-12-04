package io.github.exhaustpipe.smoothworldchange;

import net.caffeinemc.mods.sodium.api.config.ConfigEntryPoint;
import net.caffeinemc.mods.sodium.api.config.StorageEventHandler;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.minecraft.resources.Identifier;

import java.util.Locale;

public final class SodiumIntegration implements ConfigEntryPoint {
    @Override
    public void registerConfigLate(ConfigBuilder builder) {
        var settings = ClientOptions.SETTINGS;
        StorageEventHandler save = ClientOptions::save;
        var group = builder.createOptionGroup().addOption(builder.createBooleanOption(id("enabled"))
                .setName(ClientOptions.label("enabled")).setTooltip(ClientOptions.label("enabled.tooltip"))
                .setDefaultValue(true).setBinding(value -> settings.enabled = value, () -> settings.enabled)
                .setStorageHandler(save));
        for (var timing : TransitionSettings.Timing.values()) {
            group.addOption(builder.createIntegerOption(id(timing.name().toLowerCase(Locale.ROOT)))
                    .setName(ClientOptions.label(timing.key)).setTooltip(ClientOptions.label(timing.key + ".tooltip"))
                    .setRange(0, timing.maximum, 1).setValueFormatter(ClientOptions::milliseconds)
                    .setDefaultValue(timing.initial).setBinding(value -> settings.set(timing, value), () -> settings.get(timing))
                    .setStorageHandler(save));
        }
        builder.registerOwnModOptions().addPage(builder.createOptionPage()
                .setName(ClientOptions.label("title")).addOptionGroup(group));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("smoothworldchange", path);
    }
}
