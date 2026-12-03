package io.github.exhaustpipe.smoothworldchange;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class ClientView {
    private ClientView() {}

    public static Screen screen(Minecraft client) {
        return client.screen;
    }

    static boolean hasOverlay(Minecraft client) {
        return client.getOverlay() != null;
    }

    public static RenderTarget target(Minecraft client) {
        return client.getMainRenderTarget();
    }
}
