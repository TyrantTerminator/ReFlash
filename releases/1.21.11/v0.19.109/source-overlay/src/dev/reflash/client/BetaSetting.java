package dev.reflash.client;

import java.io.IOException;
import java.nio.file.*;
import net.fabricmc.loader.api.FabricLoader;

final class BetaSetting {
    private static volatile Boolean current;
    static Path file() {
        try {
            return FabricLoader.getInstance().getConfigDir().resolve("reflash-voice-enhancement-beta.enabled");
        } catch (LinkageError | IllegalStateException e) {
            return Path.of(System.getProperty("user.dir"), "config", "reflash-voice-enhancement-beta.enabled");
        }
    }
    static synchronized boolean enabled() {
        if (current == null) current = Files.isRegularFile(file());
        return current;
    }
    static synchronized void save(boolean value) throws IOException {
        Path path = file();
        if (value) {
            Files.createDirectories(path.getParent());
            try { Files.createFile(path); } catch (FileAlreadyExistsException exists) {
                if (!Files.isRegularFile(path)) throw exists;
            }
        } else {
            Files.deleteIfExists(path);
        }
        current = value;
    }
}
