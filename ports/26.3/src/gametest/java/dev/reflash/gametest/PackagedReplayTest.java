package dev.reflash.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.relapzz.momenton.playback.ReplaySession;
import dev.reflash.client.NativeReplayExporter;
import dev.reflash.client.ReFlashClient;
import dev.reflash.client.ReFlashReplayBridge;
import dev.reflash.core.Preferences;
import dev.reflash.core.ReplayProject;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipFile;

/** Exercises the packaged mod on the normal client loop and exits after the MP4 is saved. */
public final class PackagedReplayTest implements ClientModInitializer {
    private enum Step { TITLE, WORLD, OPEN_INVENTORY, CLOSE_INVENTORY, SAVE, PLAY, SEEK, EXPORT, DONE }

    private final Path gameDir = FabricLoader.getInstance().getGameDir();
    private Step step = Step.TITLE;
    private int ticksWaiting;
    private Path replay;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft client) {
        if (step == Step.DONE) return;
        if (++ticksWaiting > 1600) throw new AssertionError("Timed out at " + step + " with " + client.gui.screen());

        if (client.gui.screen() instanceof net.minecraft.client.gui.screens.DisconnectedScreen) {
            throw new AssertionError("Client disconnected while running " + step);
        }
        try {
            switch (step) {
                case TITLE -> {
                    if (client.gui.overlay() != null || client.gui.screen() == null || ticksWaiting < 40) return;
                    System.out.println("ReFlash client test startup screen: " + client.gui.screen().getClass().getSimpleName());
                    next(Step.WORLD);
                    createWorld(client);
                }
                case WORLD -> {
                    if (client.player == null || client.gui.screen() != null || !client.levelRenderer.hasRenderedAllSections()) return;
                    require(ReFlashReplayBridge.backendPresent(), "Replay engine is missing");
                    ReFlashClient.preferences().setRecordingMode(Preferences.RecordingMode.REPLAY_DATA);
                    require(ReFlashClient.toggleRecording(client), "World Replay did not start");
                    next(Step.OPEN_INVENTORY);
                }
                case OPEN_INVENTORY -> {
                    if (ReFlashReplayBridge.recordingTicks() < 12) return;
                    client.gui.setScreen(new InventoryScreen(client.player));
                    next(Step.CLOSE_INVENTORY);
                }
                case CLOSE_INVENTORY -> {
                    if (ReFlashReplayBridge.recordingTicks() < 28) return;
                    client.player.clientSideCloseContainer();
                    next(Step.SAVE);
                }
                case SAVE -> {
                    if (ReFlashReplayBridge.recordingTicks() < 50) return;
                    require(ReFlashClient.toggleRecording(client), "World Replay did not stop");
                    next(Step.PLAY);
                }
                case PLAY -> {
                    replay = completedReplay();
                    if (replay == null) return;
                    next(Step.SEEK);
                    require(ReFlashReplayBridge.openReplay(client, replay), "Could not reopen the World Replay");
                }
                case SEEK -> {
                    if (!ReplaySession.isPlaying() || client.player == null || client.gui.screen() != null) return;
                    if (!ReplaySession.isPaused()) ReplaySession.togglePause();
                    for (int i = 0; i < 2; i++) {
                        ReplaySession.seek(20);
                        require(client.gui.screen() instanceof InventoryScreen, "Recorded inventory did not open");
                        ReplaySession.seek(36);
                        require(client.gui.screen() == null, "Recorded inventory did not clear");
                    }
                    System.out.println("ReFlash: inventory opened and cleared during forward and backward replay seeks");
                    require(NativeReplayExporter.render(client, null, gameDir, ReplayProject.open(replay), 30),
                            "Native export did not start: " + NativeReplayExporter.status());
                    next(Step.EXPORT);
                }
                case EXPORT -> {
                    if (!Files.readString(gameDir.resolve("logs/latest.log")).contains("Export saved to ")) return;
                    System.out.println("ReFlash: packaged client finished 30 FPS export");
                    next(Step.DONE);
                    client.stop();
                }
                case DONE -> { }
            }
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private void createWorld(Minecraft client) {
        client.options.renderDistance().set(4);
        client.options.simulationDistance().set(5);
        CreateWorldScreen.openFresh(client, () -> client.gui.setScreen(new TitleScreen()));
        require(client.gui.screen() instanceof CreateWorldScreen, "Could not open the world creation screen");
        CreateWorldScreen screen = (CreateWorldScreen) client.gui.screen();
        screen.getUiState().setSeed("42");
        Button create = screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> button.getMessage().equals(Component.translatable("selectWorld.create")))
                .findFirst().orElseThrow(() -> new AssertionError("World creation button is missing"));
        create.onPress(new KeyEvent(InputConstants.KEY_RETURN, 0, 0));
    }

    private Path completedReplay() throws IOException {
        Path folder = ReFlashReplayBridge.replayFolder(gameDir);
        if (!Files.isDirectory(folder)) return null;
        try (var files = Files.list(folder)) {
            return files.filter(path -> path.getFileName().toString().endsWith(".reflash"))
                    .filter(PackagedReplayTest::hasMetadata)
                    .findFirst().orElse(null);
        }
    }

    private static boolean hasMetadata(Path path) {
        try (ZipFile archive = new ZipFile(path.toFile())) {
            return archive.getEntry("metadata.json") != null;
        } catch (IOException stillSaving) {
            return false;
        }
    }

    private void next(Step next) {
        System.out.println("ReFlash client test: " + next);
        step = next;
        ticksWaiting = 0;
    }

    private static void require(boolean proven, String message) {
        if (!proven) throw new AssertionError(message);
    }
}
