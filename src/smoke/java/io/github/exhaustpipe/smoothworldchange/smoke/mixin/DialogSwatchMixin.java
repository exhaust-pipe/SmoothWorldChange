package io.github.exhaustpipe.smoothworldchange.smoke.mixin;

import io.github.exhaustpipe.smoothworldchange.smoke.DialogProbe;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Screen.class, priority = 1100)
abstract class DialogSwatchMixin {
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", shift = At.Shift.AFTER))
    private void swcSmoke$background(GuiGraphicsExtractor gui, int x, int y, float partial, CallbackInfo ci) {
        if ((Object) this instanceof DialogScreen<?>) DialogProbe.markBackground(gui);
    }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("RETURN"))
    private void swcSmoke$foreground(GuiGraphicsExtractor gui, int x, int y, float partial, CallbackInfo ci) {
        if ((Object) this instanceof DialogScreen<?>) DialogProbe.markForeground(gui);
    }
}
