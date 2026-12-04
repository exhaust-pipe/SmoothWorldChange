package io.github.exhaustpipe.smoothworldchange.smoke.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface RenderFrameAccess {
    @Invoker("renderFrame")
    void swcSmoke$renderFrame(boolean advanceGameTime);
}
