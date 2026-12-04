package io.github.exhaustpipe.smoothworldchange.mixin;

import io.github.exhaustpipe.smoothworldchange.FrameTransitions;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
abstract class ScreenMixin {
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"), cancellable = true)
    private void smoothworldchange$skipRestoredTerrain(GuiGraphicsExtractor graphics, int x, int y, float partial, CallbackInfo ci) {
        if (FrameTransitions.restoredReadyTerrain((Screen) (Object) this)) ci.cancel();
    }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
    private void smoothworldchange$dialogBackground(GuiGraphicsExtractor graphics, int x, int y, float partial, CallbackInfo ci) {
        FrameTransitions.behindDialog((Screen) (Object) this, graphics);
    }
}
