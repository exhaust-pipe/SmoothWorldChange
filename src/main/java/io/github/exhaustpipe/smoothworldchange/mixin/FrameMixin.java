package io.github.exhaustpipe.smoothworldchange.mixin;

import io.github.exhaustpipe.smoothworldchange.FrameTransitions;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
abstract class FrameMixin {
    // The final GUI extraction call occurs for menus, forced loading frames and HUD-hidden gameplay.
    @Inject(method = "applyCursor", at = @At("TAIL"))
    private void smoothworldchange$finishGui(CallbackInfo ci) {
        FrameTransitions.extract((GuiGraphicsExtractor) (Object) this);
    }
}
