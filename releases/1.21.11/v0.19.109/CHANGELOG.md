# ReFlash v0.19.109

Audio-quality release for Minecraft 1.21.11 with Fabric and Java 21.

## Voice Enhancement

- Light, Balanced, and Strong now raise quiet words with a bounded gain curve and soften prominent S sounds. The mic EQ runs in floating point to preserve headroom during processing.
- Low-rate mic sources are resampled before tone shaping. The enhanced isolated mic and combined tracks have independent peak control. The combined track has extra headroom for peaks that can appear after AAC encoding.
- Voice Enhancement remains optional under **ReFlash Studio → Audio Sources → Mic Quality**. The five-second Before/After audition uses the updated processing.

## Verification

- On the speech fixture, Balanced raised the quiet portion by 1.5–2.1 dB and reduced the tested sibilant band by 1.5–5.2 dB compared with v0.19.108 across the tested export paths.
- All three strengths kept the reconstructed peaks below full scale on a deliberately loud mic and desktop mix. The largest measured peak was −0.79 dBTP. Matched speech onsets differed by about one 48 kHz sample.
- Exercised World Replay, the native replay fallback, and the Window MP4 audio mux, including 8, 16, and 44.1 kHz input fixtures. Verified Before/After using a virtual input and output device. The source patch rebuilds the JAR byte for byte.
- All 145 export-matrix cases decoded with the correct enhancement status. The 720p30 Minecraft World Replay export completed with Balanced audio. Desktop-only and enhancement-off PCM matched the previous implementation in the regression fixtures.
- Physical Windows microphone capture was outside the test environment.

Credits to Tyrant Terminator and the Momenton contributors.
