package io.github.exhaustpipe.smoothworldchange.mixin;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import io.github.exhaustpipe.smoothworldchange.SnapshotGpu;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderPipelines.class)
abstract class PipelineMixin {
    @Shadow @Final private static RenderPipeline.Snippet GUI_TEXTURED_SNIPPET;
    @Shadow private static RenderPipeline register(RenderPipeline pipeline) { throw new AssertionError(); }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void smoothworldchange$register(CallbackInfo ci) {
        SnapshotGpu.pipeline = register(RenderPipeline.builder(GUI_TEXTURED_SNIPPET)
                .withLocation(Identifier.fromNamespaceAndPath("smoothworldchange", "pipeline/crossfade"))
                .withFragmentShader(Identifier.fromNamespaceAndPath("smoothworldchange", "core/crossfade")).build());
    }
}
