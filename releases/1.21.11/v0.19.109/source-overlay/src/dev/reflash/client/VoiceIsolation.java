package dev.reflash.client;

import com.relapzz.momenton.export.FfmpegProcess;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/** Applies the optional voice enhancement to the microphone branch of the export graph. */
public final class VoiceIsolation {
    private static final String PEAK_CONTROL = "alimiter=limit=0.82:attack=4:release=75:level=0:latency=1";
    // The AAC encoder can reconstruct short peaks above the PCM sample ceiling.
    private static final String MIX_PEAK_CONTROL = "alimiter=limit=0.62:attack=4:release=75:level=0:latency=1";
    private static final String WORLD_RESAMPLER = "aresample=48000:async=1:first_pts=0,";
    private static final String FFMPEG_UNAVAILABLE = "Unavailable - original settings used";
    private enum Route { WORLD, REPLAY, DIRECT_MIC, DIRECT_MIX }
    private record Capability(String ffmpeg, Strength strength) {}

    private static final Map<Capability, Boolean> supported = new ConcurrentHashMap<>();
    static final ThreadLocal<Boolean> audition = new ThreadLocal<>();

    private VoiceIsolation() {}

    static String binary() {
        return FfmpegProcess.defaultCommand();
    }

    public static List<String> world(List<String> command) {
        return insert(command, Route.WORLD, "[2:a:0]");
    }

    public static List<String> replay(List<String> command, FfmpegProcess.MuxAudio audio) {
        if (audio == null || audio.mic() == null || audio.micVolume() <= 0) return tag(command, "No mic track");
        return insert(command, Route.REPLAY, audio.gameVolume() > 0 ? "[2:a]" : "[1:a]");
    }

    public static List<String> direct(List<String> command, boolean mic, boolean desktop) {
        if (!mic) return tag(command, "No mic track");
        return insert(command, desktop ? Route.DIRECT_MIX : Route.DIRECT_MIC, desktop ? "[1:a]" : "");
    }

    private static List<String> insert(List<String> command, Route route, String mic) {
        String option = route == Route.DIRECT_MIC ? "-af" : "-filter_complex";
        int index = command.indexOf(option);
        if (index < 0 || index + 1 >= command.size()) return tag(command, "No mic track");
        String graph = command.get(index + 1);
        int branchStart = graph.indexOf(mic);
        if (branchStart < 0) return tag(command, "No mic track");

        Boolean override = audition.get();
        if (!(override == null ? BetaSetting.enabled() : override)) return tag(command, "Off");
        Strength strength = Strength.get();
        if (!supported.computeIfAbsent(new Capability(command.getFirst(), strength), VoiceIsolation::probe)) {
            return tag(command, FFMPEG_UNAVAILABLE);
        }

        int start = branchStart + mic.length();
        int end = graph.indexOf(';', start);
        if (end < 0) end = graph.length();
        String micBranch = graph.substring(start, end);
        String processed = processMic(micBranch, route, strength);
        if (processed == null) return tag(command, FFMPEG_UNAVAILABLE);

        String updatedGraph = graph.substring(0, start) + processed + graph.substring(end);
        if (route == Route.DIRECT_MIX) {
            // Match the desktop layout for the mixed stream and retain the separate mic stream.
            updatedGraph = updatedGraph.replace("[ma][sa]amix", "[sa][ma]amix");
        }
        if (route == Route.DIRECT_MIX || route == Route.REPLAY) {
            updatedGraph = updatedGraph.replace("normalize=0[mix]", "normalize=0," + MIX_PEAK_CONTROL + "[mix]");
        } else if (route == Route.WORLD) {
            updatedGraph = updatedGraph.replace("alimiter=limit=0.84:level=0:latency=1[out]", MIX_PEAK_CONTROL + "[out]");
        }

        var updated = new ArrayList<>(command);
        updated.set(index + 1, updatedGraph);
        return tag(updated, strength.name());
    }

    private static String processMic(String original, Route route, Strength strength) {
        if (route == Route.WORLD) {
            // Keep the replay's timestamp-aware resampling before the voice filters.
            if (!original.startsWith(WORLD_RESAMPLER)) return null;
            return WORLD_RESAMPLER + strength.filter + "," + original.substring(WORLD_RESAMPLER.length());
        }

        int limitAt = route == Route.REPLAY ? original.lastIndexOf('[') : original.lastIndexOf(",apad");
        if (limitAt < 0) return null;

        String micWithGain = original.substring(0, limitAt);
        // The older manual-boost limiter used lookahead without compensating for the delay.
        micWithGain = micWithGain.replace(
            "alimiter=limit=0.89:attack=5:release=80:level=0",
            "alimiter=limit=0.89:attack=5:release=80:level=0:latency=1");

        // Use the same analysis bandwidth for USB and narrow-band microphone inputs.
        return "aresample=48000," + strength.filter + "," + micWithGain + "," + PEAK_CONTROL
            + original.substring(limitAt);
    }

    private static List<String> tag(List<String> command, String result) {
        var out = new ArrayList<>(command);
        out.addAll(out.size() - 1, List.of("-metadata", "comment=ReFlash Voice Enhancement: " + result));
        return out;
    }

    private static boolean probe(Capability capability) {
        Process process = null;
        try {
            String filters = "aresample=48000," + capability.strength.filter + "," + PEAK_CONTROL;
            process = new ProcessBuilder(capability.ffmpeg, "-v", "error", "-nostdin", "-f", "lavfi",
                "-i", "anullsrc=r=16000:cl=mono:d=0.12", "-af", filters, "-f", "null", "-")
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();
            return process.waitFor(3, TimeUnit.SECONDS) && process.exitValue() == 0;
        } catch (IOException | SecurityException ignored) {
            return false;
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return false;
        } finally {
            if (process != null && process.isAlive()) process.destroyForcibly();
        }
    }
}
