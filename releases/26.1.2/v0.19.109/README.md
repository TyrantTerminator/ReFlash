# ReFlash v0.19.109 for Minecraft 26.1.2

[GitHub release](https://github.com/TyrantTerminator/ReFlash/releases/tag/v0.19.109-mc26.1.2) · [Installable JAR](https://github.com/TyrantTerminator/ReFlash/releases/download/v0.19.109-mc26.1.2/ReFlash-v0.19.109-Minecraft-26.1.2.jar) · [Matching source ZIP](https://github.com/TyrantTerminator/ReFlash/releases/download/v0.19.109-mc26.1.2/ReFlash-v0.19.109-Minecraft-26.1.2-source.zip) · [JAR SHA-256](https://github.com/TyrantTerminator/ReFlash/releases/download/v0.19.109-mc26.1.2/ReFlash-v0.19.109-Minecraft-26.1.2.jar.sha256)

This client-side Fabric port includes World Replay recording and export, Window MP4 capture, and optional Voice Enhancement (Beta). Voice Enhancement is off by default. Its opt-in dialog warns that processing can make some microphones sound worse.

## Modrinth version settings

| Field | Value |
| --- | --- |
| Version title | ReFlash v0.19.109 for Minecraft 26.1.2 |
| Version number | `0.19.109+26.1.2` |
| Release channel | Release |
| Game version | 26.1.2 |
| Loader | Fabric |
| Primary file | `ReFlash-v0.19.109-Minecraft-26.1.2.jar` |
| Required dependency | Fabric API |
| Runtime | Java 25 and Fabric Loader 0.19.5 or newer |

Install [Fabric API for 26.1.2](https://modrinth.com/mod/fabric-api/versions?g=26.1.2&l=fabric). The automated test used Fabric API `0.154.0+26.1.2`. Use a separate profile for Flashback or Momenton. ReFlash can set up missing FFmpeg on Windows x64. The Linux verification used system FFmpeg.

## Verification and source build

The packaged JAR launched in a Linux Minecraft 26.1.2 client, recorded and reopened a World Replay, and exported a 2560 × 1440 MP4 at 30 FPS. FFmpeg decoded all video frames. The published source ZIP rebuilt the JAR byte for byte. Windows microphone and system audio, Window MP4, VulkanMod, third-party HUD capture, and using 1.21.11 replays on 26.1.2 were outside this test. [GitHub Actions build and test run](https://github.com/TyrantTerminator/ReFlash/actions/runs/46704576132)

The published JAR also passed World Replay recording, playback, and 1440p30 MP4 export on Linux with VulkanMod 0.6.8+26.1.2 and Mesa lavapipe software Vulkan. FFmpeg decoded all 60 exported frames. [Vulkan test](https://github.com/TyrantTerminator/ReFlash/actions/runs/46814796726/job/143233636426)

Extract the source ZIP and run `gradle build` with JDK 25 and Gradle 9.7.0. The build writes `build/libs/reflash-0.19.109+26.1.2.jar`. The project is GPL-3.0-only and contains a modified Momenton engine. See the source ZIP for the license and third-party notices.
