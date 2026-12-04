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
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.client.gui.screens.dialog.WaitingForResponseScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import io.github.exhaustpipe.smoothworldchange.mixin.LoadingScreenAccess;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;

import static io.github.exhaustpipe.smoothworldchange.Crossfade.Scene;

public final class FrameTransitions {
    private static final Identifier SNAPSHOT = Identifier.fromNamespaceAndPath("smoothworldchange", "last_frame");
    private static final Crossfade FADE = new Crossfade();
    private static Object lastAttachment;
    private static boolean renderWorld;
    private static boolean drewBehindDialog;
    private static LevelLoadingScreen coveredTerrain;
    private static ClientLevel coveredLevel;
    private static boolean hasSnapshot;
    private static boolean reportedCopyFailure;
    private static ClientLevel lastWorld;
    private static LocalPlayer lastPlayer;

    private FrameTransitions() {}

    public static void beginFrame(boolean advanceGameTime) {
        var client = Minecraft.getInstance();
        renderWorld = advanceGameTime && client.isGameLoadFinished() && client.level != null;
        drewBehindDialog = false;
    }

    // Called between the vanilla background and the widgets. Input, focus, and screen ticks stay vanilla.
    public static void behindDialog(Screen screen, GuiGraphicsExtractor graphics) {
        var client = Minecraft.getInstance();
        if (!renderWorld || ClientView.hasOverlay(client)) return;
        Screen parent;
        if (screen instanceof DialogScreen<?> dialog) parent = dialog.previousScreen();
        else if (screen instanceof WaitingForResponseScreen waiting) parent = waiting.previousScreen();
        else return;

        coveredTerrain = parent instanceof LevelLoadingScreen terrain ? terrain : null;
        coveredLevel = coveredTerrain == null ? null : client.level;
        draw(graphics, Scene.WORLD);
        graphics.nextStratum();
        drewBehindDialog = true;
    }

    // Closing a dialog can restore the exact old terrain screen for a frame before tick() closes it.
    public static boolean restoredReadyTerrain(Screen screen) {
        return renderWorld && coveredTerrain != null && screen == coveredTerrain
                && coveredLevel == Minecraft.getInstance().level
                && ((LoadingScreenAccess) coveredTerrain).smoothworldchange$tracker().isLevelReady();
    }

    public static void extract(GuiGraphicsExtractor graphics) {
        if (drewBehindDialog) return;
        var client = Minecraft.getInstance();
        var screen = ClientView.screen(client);
        boolean restored = !ClientView.hasOverlay(client) && restoredReadyTerrain(screen);
        if (!restored) {
            coveredTerrain = null;
            coveredLevel = null;
        }
        draw(graphics, restored ? Scene.WORLD : scene(client));
    }

    private static void draw(GuiGraphicsExtractor graphics, Scene scene) {
        var client = Minecraft.getInstance();
        var target = ClientView.target(client);
        var attachment = target.getColorTexture();
        long now = System.nanoTime();

        // GUI extraction runs before vanilla clears the main target, even in setScreenAndShow().
        // Identity also detects a resize or target replacement before that target has a valid frame.
        // A position update or same-dimension respawn retains ClientLevel. A displayed loading screen
        // clears this pair, so even a single forced terrain frame takes the regular loading path.
        boolean replacedLiveWorld = scene == Scene.WORLD && lastWorld != null && lastWorld != client.level
                && lastPlayer != null && lastPlayer.level() == lastWorld && !lastPlayer.isDeadOrDying()
                && client.player != null && client.player.level() == client.level;
        lastWorld = scene == Scene.WORLD ? client.level : null;
        lastPlayer = scene == Scene.WORLD ? client.player : null;
        if (FADE.advance(scene, now, attachment != null && attachment == lastAttachment, replacedLiveWorld, ClientOptions.SETTINGS)) {
            try {
                client.getTextureManager().register(SNAPSHOT, new FrameTexture(target));
                hasSnapshot = true;
            } catch (RuntimeException failure) {
                // A renderer can replace its target during a device or window change. Let vanilla draw this frame.
                if (hasSnapshot) client.getTextureManager().release(SNAPSHOT);
                hasSnapshot = false;
                FADE.cancel();
                if (!reportedCopyFailure) {
                    LogUtils.getLogger().warn("Could not copy the world transition frame", failure);
                    reportedCopyFailure = true;
                }
            }
        }
        lastAttachment = attachment;
        var layers = FADE.layers(now);
        if (layers.snapshot() == 0 && hasSnapshot) {
            client.getTextureManager().release(SNAPSHOT);
            hasSnapshot = false;
        }
        if (layers.snapshot() != 0 && hasSnapshot) {
            graphics.nextStratum();
            graphics.blit(SnapshotGpu.pipeline, SNAPSHOT, 0, 0, 0, 1,
                    graphics.guiWidth(), graphics.guiHeight(), 1, -1, 1, 1, (layers.snapshot() << 24) | 0xffffff);
        }
        if (layers.black() != 0) {
            graphics.nextStratum();
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), layers.black() << 24);
        }
    }

    private static Scene scene(Minecraft client) {
        if (ClientView.hasOverlay(client) || !client.isGameLoadFinished()) return Scene.OTHER;
        Screen screen = ClientView.screen(client);
        if (screen == null && renderWorld) return Scene.WORLD;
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
