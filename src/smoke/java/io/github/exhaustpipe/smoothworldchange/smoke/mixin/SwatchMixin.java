package io.github.exhaustpipe.smoothworldchange.smoke.mixin;

import io.github.exhaustpipe.smoothworldchange.smoke.FrameProbe;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GuiGraphicsExtractor.class, priority = 1100)
abstract class SwatchMixin {
    @Inject(method = "applyCursor", at = @At("HEAD"))
    private void swcSmoke$swatches(CallbackInfo ci) {
        FrameProbe.draw((GuiGraphicsExtractor) (Object) this);
    }
}
