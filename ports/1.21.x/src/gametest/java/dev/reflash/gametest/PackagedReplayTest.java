package dev.reflash.gametest;

import com.relapzz.momenton.playback.ReplaySession;
import dev.reflash.client.NativeReplayExporter;
import dev.reflash.client.ReFlashClient;
import dev.reflash.client.ReFlashReplayBridge;
import dev.reflash.core.Preferences;
import dev.reflash.core.ReplayProject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_442;
import net.minecraft.class_490;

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
            client.field_1690.method_42503().method_41748(4);
            client.field_1690.method_42510().method_41748(5);
        });
        var worldBuilder = context.worldBuilder().setUseConsistentSettings(false)
                .adjustSettings(settings -> settings.setSeed("42"));
        try (TestSingleplayerContext world = worldBuilder.create()) {
            context.waitFor(client -> client.field_1687 != null && client.field_1724 != null
                    && client.field_1769.method_3281(), 400);
            replay = record(context);
        }
        context.runOnClient(client -> {
            require(ReFlashReplayBridge.openReplay(client, replay), "Could not open the recorded replay");
        });
        context.waitFor(client -> ReFlashReplayBridge.isInReplay() && client.field_1687 != null, 400);
        try {
            verifyInventoryTransitions(context);
            System.out.println("ReFlash: recorded and played back " + replay.getFileName());
            export(context, replay);
        } finally {
            context.runOnClient(client -> client.method_18096(new class_442(), false));
        }
        context.waitFor(client -> client.method_1562() == null && !ReFlashReplayBridge.isInReplay());
    }

    private Path record(ClientGameTestContext context) {
        Path folder = ReFlashReplayBridge.replayFolder(FabricLoader.getInstance().getGameDir());

        context.runOnClient(client -> {
            require(ReFlashReplayBridge.backendPresent(), "Embedded replay engine is unavailable");
            ReFlashClient.preferences().setRecordingMode(Preferences.RecordingMode.REPLAY_DATA);
            require(ReFlashClient.toggleRecording(client), "Could not start World Replay recording");
        });
        context.waitFor(client -> ReFlashReplayBridge.recordingTicks() >= 12, 400);
        context.runOnClient(client -> client.method_1507(new class_490(client.field_1724)));
        context.waitFor(client -> ReFlashReplayBridge.recordingTicks() >= 28, 400);
        context.runOnClient(client -> client.field_1724.method_3137());
        context.waitFor(client -> ReFlashReplayBridge.recordingTicks() >= 50, 400);
        context.runOnClient(client -> {
            require(ReFlashClient.toggleRecording(client), "Could not stop World Replay recording");
        });
        context.waitFor(client -> findCompletedReplay(folder) != null, 400);
        return findCompletedReplay(folder);
    }

    private void verifyInventoryTransitions(ClientGameTestContext context) {
        context.waitFor(client -> client.field_1724 != null && client.field_1755 == null, 400);
        context.runOnClient(client -> {
            if (!ReplaySession.isPaused()) {
                ReplaySession.togglePause();
            }
            ReplaySession.seek(20);
        });
        context.waitFor(client -> client.field_1755 instanceof class_490, 100);
        context.runOnClient(client -> ReplaySession.seek(36));
        context.waitFor(client -> client.field_1755 == null, 100);
        context.runOnClient(client -> ReplaySession.seek(20));
        context.waitFor(client -> client.field_1755 instanceof class_490, 100);
        context.runOnClient(client -> ReplaySession.seek(36));
        context.waitFor(client -> client.field_1755 == null, 100);
        System.out.println("ReFlash: inventory opened and cleared during forward and backward replay seeks");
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
