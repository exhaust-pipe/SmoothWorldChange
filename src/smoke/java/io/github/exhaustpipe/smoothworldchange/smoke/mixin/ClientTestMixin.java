package io.github.exhaustpipe.smoothworldchange.smoke.mixin;

import io.github.exhaustpipe.smoothworldchange.smoke.ClientScenario;
import io.github.exhaustpipe.smoothworldchange.smoke.FrameProbe;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class ClientTestMixin {
    // Vanilla normally forces a terrain frame per cross-dimension respawn. This test-only fixture
    // models a presentation layer that omits that screen. The packet, level, tracker and ticks are real.
    @Inject(method = "setScreenAndShow", at = @At("HEAD"), cancellable = true)
    private void swcSmoke$omitTerrain(net.minecraft.client.gui.screens.Screen screen, CallbackInfo ci) {
        if (ClientScenario.omitTerrainPresentation() && screen instanceof net.minecraft.client.gui.screens.LevelLoadingScreen) ci.cancel();
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void swcSmoke$tick(CallbackInfo ci) throws Exception {
        ClientScenario.tick((Minecraft) (Object) this);
    }

    @Inject(method = "renderFrame", at = @At("TAIL"))
    private void swcSmoke$sample(CallbackInfo ci) {
        FrameProbe.sample((Minecraft) (Object) this);
    }
}
