package dev.reflash.gametest;

import dev.reflash.client.NativeReplayExporter;
import dev.reflash.client.ReFlashClient;
import dev.reflash.client.ReFlashReplayBridge;
import dev.reflash.core.Preferences;
import dev.reflash.core.ReplayProject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.TitleScreen;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipFile;

public final class PackagedReplayTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        Path replay;
        context.runOnClient(client -> {
            client.options.renderDistance().set(4);
            client.options.simulationDistance().set(5);
        });
        var worldBuilder = context.worldBuilder().setUseConsistentSettings(false)
                .adjustSettings(settings -> settings.setSeed("42"));
        try (TestSingleplayerContext world = worldBuilder.create()) {
            world.getClientWorld().waitForChunksRender();
            if (!FabricLoader.getInstance().isModLoaded("reflash")) {
                System.out.println("ReFlash control: unmodified Fabric test world loaded");
                return;
            }
            replay = record(context);
        }
        context.runOnClient(client -> {
            require(ReFlashReplayBridge.openReplay(client, replay), "Could not open the recorded replay");
        });
        context.waitFor(client -> ReFlashReplayBridge.isInReplay() && client.level != null, 400);
        context.waitTicks(20);
        System.out.println("ReFlash: recorded and played back " + replay.getFileName());
        try {
            export(context, replay);
        } finally {
            context.runOnClient(client -> client.disconnect(new TitleScreen(), false));
        }
        context.waitFor(client -> client.getConnection() == null && !ReFlashReplayBridge.isInReplay());
    }

    private Path record(ClientGameTestContext context) {
        Path folder = ReFlashReplayBridge.replayFolder(FabricLoader.getInstance().getGameDir());

        context.runOnClient(client -> {
            require(ReFlashReplayBridge.backendPresent(), "Embedded replay engine is unavailable");
            ReFlashClient.preferences().setRecordingMode(Preferences.RecordingMode.REPLAY_DATA);
            require(ReFlashClient.toggleRecording(client), "Could not start World Replay recording");
        });
        context.waitFor(client -> ReFlashReplayBridge.recordingTicks() >= 40, 400);
        context.runOnClient(client -> {
            require(ReFlashClient.toggleRecording(client), "Could not stop World Replay recording");
        });
        context.waitFor(client -> findCompletedReplay(folder) != null, 400);
        return findCompletedReplay(folder);
    }

    private void export(ClientGameTestContext context, Path replay) {
        Path gameDir = FabricLoader.getInstance().getGameDir();
        ReplayProject project;
        try {
            project = ReplayProject.open(replay);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
        context.runOnClient(client -> {
            require(NativeReplayExporter.render(client, null, gameDir, project, 30),
                    "Native export did not start: " + NativeReplayExporter.status());
        });
        Path log = gameDir.resolve("logs/latest.log");
        context.waitFor(client -> exportSaved(log), 1600);
        System.out.println("ReFlash: native export completed at 30 FPS");
    }

    private boolean exportSaved(Path log) {
        try {
            return Files.readString(log).contains("Export saved to ");
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private Path findCompletedReplay(Path folder) {
        if (!Files.isDirectory(folder)) {
            return null;
        }
        try (var files = Files.list(folder)) {
            return files.filter(path -> path.getFileName().toString().endsWith(".reflash"))
                    .filter(this::hasMetadata)
                    .findFirst().orElse(null);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private boolean hasMetadata(Path path) {
        try (ZipFile archive = new ZipFile(path.toFile())) {
            return archive.getEntry("metadata.json") != null;
        } catch (IOException stillSaving) {
            return false;
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
