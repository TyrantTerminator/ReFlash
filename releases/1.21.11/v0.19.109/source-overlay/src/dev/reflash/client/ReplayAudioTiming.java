package dev.reflash.client;

import java.nio.file.Path;

/** Keeps the recorded desktop start from being applied again after clock alignment. */
public final class ReplayAudioTiming {
    private static final ThreadLocal<Boolean> desktopAligned = new ThreadLocal<>();

    private ReplayAudioTiming() {}

    public static long adjustDelay(Path archive, Path desktop, Path mic, long legacyMicDelay) {
        desktopAligned.set(false);
        return ReFlashAudioWarp69.adjustDelay(archive, desktop, mic, legacyMicDelay);
    }

    public static boolean warp(Path audio, ReFlashAudioWarp69.MapData clock, boolean microphone) {
        boolean aligned = ReFlashAudioWarp69.warp(audio, clock, microphone);
        if (!microphone && desktopAligned.get() != null) {
            desktopAligned.set(aligned);
        }
        return aligned;
    }

    public static int desktopDelayMs() {
        boolean aligned = Boolean.TRUE.equals(desktopAligned.get());
        desktopAligned.remove();
        return aligned ? ReFlashPreviewAudioSync.manualDelayMs() : ReFlashPreviewAudioSync.totalDelayMs();
    }
}
