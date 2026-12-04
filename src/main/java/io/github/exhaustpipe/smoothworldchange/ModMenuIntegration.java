package io.github.exhaustpipe.smoothworldchange;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;

public final class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return SettingsScreen::new;
    }

    private static final class SettingsScreen extends OptionsSubScreen {
        SettingsScreen(Screen parent) {
            super(parent, Minecraft.getInstance().options, ClientOptions.label("title"));
        }

        @Override
        protected void addOptions() {
            var settings = ClientOptions.SETTINGS;
            var toggle = OptionInstance.createBoolean("options.smoothworldchange.enabled", true, enabled -> {
                if (settings.enabled != enabled) {
                    settings.enabled = enabled;
                    ClientOptions.save();
                }
            });
            toggle.set(settings.enabled);
            list.addBig(toggle);
            for (var timing : TransitionSettings.Timing.values()) {
                var slider = new OptionInstance<>("options.smoothworldchange." + timing.key, OptionInstance.noTooltip(),
                        (label, value) -> Options.genericValueLabel(label, ClientOptions.milliseconds(value)),
                        new OptionInstance.IntRange(0, timing.maximum, false), timing.initial, value -> {
                            if (settings.get(timing) != value) {
                                settings.set(timing, value);
                                ClientOptions.save();
                            }
                        });
                slider.set(settings.get(timing));
                list.addBig(slider);
            }
        }
    }
}
