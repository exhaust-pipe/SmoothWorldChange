package io.github.exhaustpipe.smoothworldchange.mixin;

import io.github.exhaustpipe.smoothworldchange.ClientOptions;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AccessibilityOptionsScreen.class)
abstract class AccessibilityMixin extends OptionsSubScreen {
    private AccessibilityMixin(Screen parent, Options options, Component title) {
        super(parent, options, title);
    }

    @Inject(method = "addOptions", at = @At("RETURN"))
    private void smoothworldchange$addSettings(CallbackInfo ci) {
        ClientOptions.addTo(list);
    }
}
