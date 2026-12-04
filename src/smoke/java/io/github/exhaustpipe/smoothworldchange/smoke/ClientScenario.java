package io.github.exhaustpipe.smoothworldchange.smoke;

import io.github.exhaustpipe.smoothworldchange.ClientView;
import io.github.exhaustpipe.smoothworldchange.smoke.mixin.RenderFrameAccess;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.resources.ResourceKey;

/** Only installed in a disposable profile. Every dimension change goes through a vanilla server packet. */
public final class ClientScenario {
    private enum Step { START, OVERWORLD, SINGLE, NETHER, DIALOG, DIALOG_CLOSED, RAPID, DIRECT, TELEPORT, RETURN, DEATH, RESPAWN, IMMEDIATE_RESPAWN, DISCONNECT, MENU, CANCEL, CANCELLED, ERROR, DONE }
    private static Step step = Step.START;
    private static long start;
    private static int readyTicks;
    private static LocalPlayer beforeDeath;
    private static ServerSocket listener;
    private static Screen parent;
    private static int terrainEntries;
    private static boolean wasTerrain;

    private static final List<ResourceKey<Level>> rapidDestinations = new ArrayList<>();

    public static void receivedRespawn(ResourceKey<Level> destination) {
        if (step == Step.RAPID) rapidDestinations.add(destination);
    }

    public static boolean omitTerrainPresentation() {
        return step == Step.DIRECT || step == Step.RETURN || step == Step.IMMEDIATE_RESPAWN;
    }

    static boolean immediatelyRespawned(Minecraft client) {
        return step == Step.IMMEDIATE_RESPAWN && client.player != beforeDeath;
    }
    static boolean direct() { return step == Step.DIRECT; }
    static boolean returning() { return step == Step.RETURN; }
    static boolean teleport() { return step == Step.TELEPORT; }
    static boolean dialogTest() { return step == Step.DIALOG; }
    static boolean dialogClosed() { return step == Step.DIALOG_CLOSED; }
    static boolean singleFrame() { return step == Step.SINGLE; }
    static boolean cancelled() { return step == Step.CANCELLED; }
    static boolean errorScreen() { return step == Step.ERROR || step == Step.DONE; }
    static boolean probingNether() { return step == Step.NETHER; }

    private static void next(Step value) {
        System.out.println("SWC_STEP " + value);
        step = value;
        readyTicks = 0;
        start = System.nanoTime();
    }

    public static void tick(Minecraft client) throws Exception {
        if (start == 0) start = System.nanoTime();
        if (System.nanoTime() - start > 120_000_000_000L) {
            throw new AssertionError("Timeout at " + step + ", captured frames: " + FrameProbe.observations);
        }
        Screen screen = ClientView.screen(client);
        boolean terrain = screen instanceof LevelLoadingScreen;
        boolean ready = client.player != null && client.level != null && screen == null;
        readyTicks = ready ? readyTicks + 1 : 0;
        if (terrain && !wasTerrain) terrainEntries++;
        wasTerrain = terrain;
        switch (step) {
            case START -> {
                if (!(screen instanceof TitleScreen) || !client.isGameLoadFinished()) return;
                next(Step.OVERWORLD);
                FrameProbe.start();
                var settings = new LevelSettings("Smooth World Change test", GameType.CREATIVE,
                        LevelSettings.DifficultySettings.DEFAULT, true, WorldDataConfiguration.DEFAULT);
                client.createWorldOpenFlows().createFreshLevel("swc-" + java.util.UUID.randomUUID(), settings,
                        new WorldOptions(42L, false, false), registries -> registries.lookupOrThrow(Registries.WORLD_PRESET)
                                .getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), screen);
            }
            case OVERWORLD -> {
                if (readyTicks < 30 || client.level.dimension() != Level.OVERWORLD) return;
                next(Step.SINGLE);
                // Deterministic fast path alongside the packet-driven cases: exactly one presented loading frame.
                var shortLoad = new LevelLoadingScreen(new LevelLoadTracker(), LevelLoadingScreen.Reason.OTHER);
                client.setScreenAndShow(shortLoad);
                shortLoad.onClose();
            }
            case SINGLE -> {
                // Vulkan may complete readbacks after several catch-up ticks, especially on a software device.
                if (readyTicks < 12 || !FrameProbe.observations.containsAll(Set.of("single-loading", "single-world"))) return;
                if (FrameProbe.disabledRun()) {
                    Files.createDirectories(FrameProbe.OUTPUT);
                    Files.writeString(FrameProbe.OUTPUT.resolve("PASS.txt"), "PASS: master off, vanilla loading and world visible on their first frames");
                    client.stop();
                    return;
                }
                next(Step.NETHER);
                client.getConnection().sendCommand("execute in minecraft:the_nether run tp @s 0 135 0");
            }
            case NETHER -> {
                if (readyTicks < 40 || client.level.dimension() != Level.NETHER) return;
                if (!FrameProbe.observations.containsAll(Set.of("enter-first", "leave-first", "leave-endpoint"))) return;
                next(Step.DIALOG);
                var server = client.getSingleplayerServer();
                server.execute(() -> {
                    var source = server.createCommandSourceStack();
                    server.getCommands().performPrefixedCommand(source, "execute as @a in minecraft:overworld run tp @s 0 85 0");
                    server.getCommands().performPrefixedCommand(source, "dialog show @a {type:'minecraft:notice',title:'SWC Dialog',pause:false,inputs:[{type:'minecraft:text',key:'entry',label:'Type here'}]}");
                });
            }
            case DIALOG -> {
                if (!(screen instanceof DialogScreen<?> dialog)) return;
                DialogProbe.checkInput(dialog);
                if (!FrameProbe.observations.containsAll(Set.of("dialog-first", "dialog-finished-open"))
                        || !client.getConnection().hasClientLoaded()) return;
                next(Step.DIALOG_CLOSED);
                dialog.onClose();
                // Vanilla may restore the now-ready terrain screen until its next tick.
                ((RenderFrameAccess) client).swcSmoke$renderFrame(true);
            }
            case DIALOG_CLOSED -> {
                if (readyTicks < 5 || !FrameProbe.observations.contains("dialog-closed")) return;
                next(Step.RAPID);
                // Back-to-back on the server. The client handles both without waiting for either fade.
                var server = client.getSingleplayerServer();
                server.execute(() -> {
                    var source = server.createCommandSourceStack();
                    server.getCommands().performPrefixedCommand(source, "execute as @a in minecraft:the_end run tp @s 0 135 0");
                    server.getCommands().performPrefixedCommand(source, "execute as @a in minecraft:overworld run tp @s 0 85 0");
                });
            }
            case RAPID -> {
                if (readyTicks < 20 || client.level.dimension() != Level.OVERWORLD) return;
                if (!rapidDestinations.equals(List.of(Level.END, Level.OVERWORLD))) {
                    throw new AssertionError("Unexpected rapid respawn packets: " + rapidDestinations);
                }
                next(Step.DIRECT);
                client.getConnection().sendCommand("execute in minecraft:the_nether run tp @s 0 135 0");
            }
            case DIRECT -> {
                if (readyTicks < 25 || !client.getConnection().hasClientLoaded() || client.level.dimension() != Level.NETHER
                        || !FrameProbe.observations.contains("direct-new")) return;
                next(Step.TELEPORT);
                client.getConnection().sendCommand("tp @s 32 135 0");
            }
            case TELEPORT -> {
                if (!FrameProbe.observations.contains("same-world-teleport")) return;
                next(Step.RETURN);
                client.getConnection().sendCommand("execute in minecraft:overworld run tp @s 0 85 0");
            }
            case RETURN -> {
                if (readyTicks < 20 || !client.getConnection().hasClientLoaded() || client.level.dimension() != Level.OVERWORLD
                        || !FrameProbe.observations.contains("direct-return")) return;
                next(Step.DEATH);
                beforeDeath = client.player;
                client.getConnection().sendCommand("kill @s");
            }
            case DEATH -> {
                if (!(screen instanceof DeathScreen)) return;
                next(Step.RESPAWN);
                client.player.respawn();
            }
            case RESPAWN -> {
                if (readyTicks < 15 || !client.getConnection().hasClientLoaded() || client.player == beforeDeath || client.level.dimension() != Level.OVERWORLD) return;
                next(Step.IMMEDIATE_RESPAWN);
                beforeDeath = client.player;
                client.getConnection().sendCommand("gamerule minecraft:immediate_respawn true");
                client.getConnection().sendCommand("kill @s");
            }
            case IMMEDIATE_RESPAWN -> {
                if (!FrameProbe.observations.contains("same-world-respawn")) return;
                next(Step.DISCONNECT);
                client.getConnection().sendCommand("execute in minecraft:the_nether run tp @s 0 135 0");
            }
            case DISCONNECT -> {
                if (!terrain && (client.level == null || client.level.dimension() != Level.NETHER)) return;
                next(Step.MENU);
                client.disconnectFromWorld(Component.literal("Smoke test"));
            }
            case MENU -> {
                if (!(screen instanceof TitleScreen)) return;
                parent = screen;
                // A loopback endpoint accepts TCP but never completes a login, so Cancel is exercised deterministically.
                listener = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));
                next(Step.CANCEL);
                connect(client, listener.getLocalPort());
            }
            case CANCEL -> {
                if (!(screen instanceof ConnectScreen)) return;
                var cancel = screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                        .filter(button -> button.getMessage().equals(CommonComponents.GUI_CANCEL)).findFirst().orElseThrow();
                cancel.onPress(new KeyEvent(257, 0, 0));
                if (ClientView.screen(client) != parent) throw new AssertionError("Cancel did not restore the menu");
                next(Step.CANCELLED);
            }
            case CANCELLED -> {
                if (!FrameProbe.observations.contains("cancel-menu")) return;
                int closedPort = listener.getLocalPort();
                listener.close();
                next(Step.ERROR);
                connect(client, closedPort);
            }
            case ERROR -> {
                if (!(screen instanceof DisconnectedScreen)) return;
                next(Step.DONE);
            }
            case DONE -> {
                if (!(screen instanceof DisconnectedScreen)) throw new AssertionError("Disconnect screen was replaced");
                if (!FrameProbe.observations.contains("error-screen")) return;
                Files.createDirectories(FrameProbe.OUTPUT);
                Files.writeString(FrameProbe.OUTPUT.resolve("PASS.txt"),
                        "PASS integrated world, one-frame load, Nether, server dialog with text input and held-open background fade, unmodified direct switch with real respawn packet, ordinary teleport, rapid End/Overworld packets, death/respawn, disconnect, cancel, connection failure\n"
                                + "Terrain screens observed at tick boundaries: " + terrainEntries + "\nFramebuffer observations: " + FrameProbe.observations + "\n");
                client.stop();
            }
        }
    }

    private static void connect(Minecraft client, int port) {
        String address = "127.0.0.1:" + port;
        var server = new ServerData("Smoke test", address, ServerData.Type.OTHER);
        ConnectScreen.startConnecting(parent, client, ServerAddress.parseString(address), server, false, null);
    }
}
