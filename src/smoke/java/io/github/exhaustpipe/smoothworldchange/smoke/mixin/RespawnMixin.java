package io.github.exhaustpipe.smoothworldchange.smoke.mixin;

import io.github.exhaustpipe.smoothworldchange.smoke.ClientScenario;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class RespawnMixin {
    @Inject(method = "handleRespawn", at = @At("TAIL"))
    private void swcSmoke$observeDestination(CallbackInfo ci) {
        ClientScenario.receivedRespawn(Minecraft.getInstance().level.dimension());
    }
}
