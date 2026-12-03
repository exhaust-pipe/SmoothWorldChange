package io.github.exhaustpipe.smoothworldchange;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.texture.AbstractTexture;

final class FrameTexture extends AbstractTexture {
    FrameTexture(RenderTarget target) {
        var device = RenderSystem.getDevice();
        var source = target.getColorTexture();
        texture = device.createTexture(() -> "Smooth World Change / last frame", SnapshotGpu.USAGE,
                source.getFormat(), target.width, target.height, 1, 1);
        try {
            textureView = device.createTextureView(texture);
            sampler = SnapshotGpu.sampler();
            device.createCommandEncoder().copyTextureToTexture(source, texture, 0, 0, 0, 0, 0, target.width, target.height);
        } catch (RuntimeException failure) {
            close();
            throw failure;
        }
    }
}
