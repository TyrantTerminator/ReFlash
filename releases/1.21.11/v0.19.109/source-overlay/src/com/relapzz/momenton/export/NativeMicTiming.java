package com.relapzz.momenton.export;

import dev.reflash.client.ReFlashAudioWarp69;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipFile;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;

final class NativeMicTiming {
    private NativeMicTiming() {}

    static void write(Path archive, List<ExportFinisher.Span> legacySpans, Path output,
                      ExportSettings settings, int rate, long samples) throws IOException {
        if (writeAligned(archive, output, settings, rate, samples)) return;
        ExportFinisher.writeCommentary(archive, legacySpans, output);
    }

    private static boolean writeAligned(Path archive, Path output, ExportSettings settings,
                                        int rate, long samples) throws IOException {
        try (var zip = new ZipFile(archive.toFile())) {
            var mic = zip.getEntry("audio/mic.wav");
            if (mic == null || zip.getEntry("reflash_audio_clock_v1.csv") == null) return false;
            Path wav = Files.createTempFile(output.toAbsolutePath().getParent(), ".reflash-native-mic-", ".wav");
            try {
                try (var in = zip.getInputStream(mic)) {
                    Files.copy(in, wav, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
                if (!ReFlashAudioWarp69.prepare(archive, null, wav)) return false;
                var format = AudioSystem.getAudioFileFormat(wav.toFile()).getFormat();
                if (!format.getEncoding().equals(AudioFormat.Encoding.PCM_SIGNED)
                    || format.getSampleSizeInBits() != 16 || format.getChannels() != 1
                    || format.isBigEndian() || format.getSampleRate() != rate) return false;

                var spans = ExportFinisher.spans(settings.clips(), 0, rate, samples);
                var buffer = new byte[32768];
                var silence = new byte[32768];
                try (var out = new BufferedOutputStream(Files.newOutputStream(output))) {
                    for (var span : spans) {
                        try (var in = AudioSystem.getAudioInputStream(wav.toFile())) {
                            long frames = in.getFrameLength();
                            long start = Math.min(span.from(), frames);
                            in.skipNBytes(start * 2);
                            long available = Math.min(span.length(), frames - start) * 2;
                            long remaining = span.length() * 2;
                            while (available > 0) {
                                int count = in.readNBytes(buffer, 0, (int)Math.min(available, buffer.length));
                                if (count == 0) break;
                                out.write(buffer, 0, count);
                                available -= count;
                                remaining -= count;
                            }
                            while (remaining > 0) {
                                int count = (int)Math.min(remaining, silence.length);
                                out.write(silence, 0, count);
                                remaining -= count;
                            }
                        }
                    }
                }
                return true;
            } catch (UnsupportedAudioFileException | IOException e) {
                System.err.println("[ReFlash] Using the saved mic offset: " + e.getMessage());
                return false;
            } finally {
                Files.deleteIfExists(wav);
            }
        }
    }
}
