# ReFlash v0.19.109 for Minecraft 26.2

[GitHub beta](https://github.com/TyrantTerminator/ReFlash/releases/tag/v0.19.109-mc26.2) · [Installable JAR](https://github.com/TyrantTerminator/ReFlash/releases/download/v0.19.109-mc26.2/ReFlash-v0.19.109-Minecraft-26.2.jar) · [Matching source ZIP](https://github.com/TyrantTerminator/ReFlash/releases/download/v0.19.109-mc26.2/ReFlash-v0.19.109-Minecraft-26.2-source.zip) · [JAR SHA-256](https://github.com/TyrantTerminator/ReFlash/releases/download/v0.19.109-mc26.2/ReFlash-v0.19.109-Minecraft-26.2.jar.sha256)

This client-side port adapts World Replay, recorded screen transitions, and export frame capture to Minecraft 26.2. Voice Enhancement (Beta) stays optional and off by default.

## Modrinth upload

| Field | Value |
| --- | --- |
| Version title | ReFlash v0.19.109 for Minecraft 26.2 |
| Version number | `0.19.109+26.2` |
| Channel | Beta |
| Game version | 26.2 |
| Loader | Fabric |
| Primary file | `ReFlash-v0.19.109-Minecraft-26.2.jar` |
| Required dependency | Fabric API |
| Runtime | Java 25 and Fabric Loader 0.19.5 or newer |

Use [Fabric API for Minecraft 26.2](https://modrinth.com/mod/fabric-api/version/0.155.0%2B26.2). Use a separate profile for Flashback or Momenton.

## Verification and source build

GitHub Actions tested a Linux client using OpenGL. The published JAR recorded and reopened a World Replay and correctly restored and cleared its inventory across forward and backward seeks. The export produced a 2560 × 1440 MP4 at 30 FPS with changing frames that FFmpeg decoded. This fixture uses the exporter's scaled-output path. The matching source ZIP rebuilt the JAR byte for byte. Windows microphone and system capture, direct Window MP4 capture, native Vulkan, VulkanMod, third-party HUDs, and older Minecraft replay files were outside this test. [Build and test run](https://github.com/TyrantTerminator/ReFlash/actions/runs/46711169575)

The published JAR also passed World Replay recording, playback, and 1440p30 MP4 export on Linux with built-in Vulkan and Mesa lavapipe software Vulkan. FFmpeg decoded all 75 exported frames. [Vulkan test](https://github.com/TyrantTerminator/ReFlash/actions/runs/46814796726/job/143233635812)

Extract the source ZIP and run `gradle build` with JDK 25 and Gradle 9.7.0 to build `build/libs/reflash-0.19.109+26.2.jar`. The source archive includes the license and third-party notices. The combined mod is GPL-3.0-only.
