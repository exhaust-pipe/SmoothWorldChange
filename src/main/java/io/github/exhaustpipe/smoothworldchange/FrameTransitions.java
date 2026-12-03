package io.github.exhaustpipe.smoothworldchange;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.ServerReconfigScreen;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;

import static io.github.exhaustpipe.smoothworldchange.Crossfade.Scene;

public final class FrameTransitions {
    private static final Identifier SNAPSHOT = Identifier.fromNamespaceAndPath("smoothworldchange", "last_frame");
    private static final Crossfade FADE = new Crossfade();
    private static Object lastAttachment;
    private static boolean hasSnapshot;
    private static boolean reportedCopyFailure;

    private FrameTransitions() {}

    public static void extract(GuiGraphicsExtractor graphics) {
        var client = Minecraft.getInstance();
        var target = ClientView.target(client);
        var attachment = target.getColorTexture();
        long now = System.nanoTime();

        // GUI extraction runs before vanilla clears the main target, even in setScreenAndShow().
        // Identity also detects a resize or target replacement before that target has a valid frame.
        if (FADE.advance(scene(client), now, attachment != null && attachment == lastAttachment)) {
            try {
                client.getTextureManager().register(SNAPSHOT, new FrameTexture(target));
                hasSnapshot = true;
            } catch (RuntimeException failure) {
                // A renderer can replace its target during a device or window change. Let vanilla draw this frame.
                if (hasSnapshot) client.getTextureManager().release(SNAPSHOT);
                hasSnapshot = false;
                if (!reportedCopyFailure) {
                    LogUtils.getLogger().warn("Could not copy the world transition frame", failure);
                    reportedCopyFailure = true;
                }
            }
        }
        lastAttachment = attachment;
        int alpha = FADE.opacity(now);
        if (!hasSnapshot) return;
        if (alpha == 0) {
            client.getTextureManager().release(SNAPSHOT);
            hasSnapshot = false;
            return;
        }

        graphics.nextStratum();
        graphics.blit(SnapshotGpu.pipeline, SNAPSHOT, 0, 0, 0, 1,
                graphics.guiWidth(), graphics.guiHeight(), 1, -1, 1, 1, (alpha << 24) | 0xffffff);
    }

    private static Scene scene(Minecraft client) {
        if (ClientView.hasOverlay(client) || !client.isGameLoadFinished()) return Scene.OTHER;
        Screen screen = ClientView.screen(client);
        if (screen == null && client.level != null) return Scene.WORLD;
        if (screen instanceof LevelLoadingScreen) return Scene.TERRAIN;
        if (screen instanceof ConnectScreen) return Scene.CONNECTING;
        if (screen instanceof ServerReconfigScreen) return Scene.PREPARING;
        if (screen instanceof GenericMessageScreen && screen.getTitle().getContents() instanceof TranslatableContents text) {
            return switch (text.getKey()) {
                case "selectWorld.data_read", "selectWorld.resource_load", "menu.savingLevel" -> Scene.PREPARING;
                default -> Scene.OTHER;
            };
        }
        // Vanilla forces a progress frame while tearing down the old connection, even before a new join.
        if (screen instanceof ProgressScreen) return FADE.previous().loading() ? FADE.previous() : Scene.PREPARING;
        return Scene.OTHER;
    }
}
