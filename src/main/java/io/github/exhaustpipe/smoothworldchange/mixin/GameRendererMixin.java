package io.github.exhaustpipe.smoothworldchange.mixin;

import io.github.exhaustpipe.smoothworldchange.FrameTransitions;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    @Inject(method = "extract", at = @At("HEAD"))
    private void smoothworldchange$beginFrame(DeltaTracker delta, boolean advanceGameTime, CallbackInfo ci) {
        FrameTransitions.beginFrame(advanceGameTime);
    }
}
