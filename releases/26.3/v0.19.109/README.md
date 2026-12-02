# ReFlash v0.19.109 for Minecraft 26.3

[GitHub beta](https://github.com/TyrantTerminator/ReFlash/releases/tag/v0.19.109-mc26.3) · [Installable JAR](https://github.com/TyrantTerminator/ReFlash/releases/download/v0.19.109-mc26.3/ReFlash-v0.19.109-Minecraft-26.3.jar) · [Matching source ZIP](https://github.com/TyrantTerminator/ReFlash/releases/download/v0.19.109-mc26.3/ReFlash-v0.19.109-Minecraft-26.3-source.zip) · [JAR SHA-256](https://github.com/TyrantTerminator/ReFlash/releases/download/v0.19.109-mc26.3/ReFlash-v0.19.109-Minecraft-26.3.jar.sha256)

## Modrinth upload

| Field | Value |
| --- | --- |
| Version number | `0.19.109+26.3` |
| Release channel | Beta |
| Minecraft version | 26.3 |
| Mod loader | Fabric |
| Primary file | `ReFlash-v0.19.109-Minecraft-26.3.jar` |
| Required dependency | Fabric API |
| Runtime | Java 25 and Fabric Loader 0.19.5 or newer |

The test used Fabric Loader 0.19.5 and [Fabric API 0.166.2+26.3](https://modrinth.com/mod/fabric-api/version/0.166.2%2B26.3). Use a separate profile for Flashback or Momenton.

## Verification and source

The published JAR launched on Linux with OpenGL, recorded and reopened a World Replay, and restored and cleared the recorded inventory during forward and backward seeks. It exported a 75-frame, 2560 × 1440 MP4 at 30 FPS using the scaled-output path. FFmpeg decoded all frames and confirmed they changed. The source ZIP rebuilt the same JAR byte for byte. This test used Mesa software rendering on Wayland. [GitHub Actions test](https://github.com/TyrantTerminator/ReFlash/actions/runs/46813140993)

Windows microphone and system audio capture, direct Window MP4, VulkanMod, and cross-version replay imports remain unverified for this port.

The published JAR also passed World Replay recording, playback, and 1440p30 MP4 export on Linux with built-in Vulkan and Mesa lavapipe software Vulkan. FFmpeg decoded all 75 exported frames. [Vulkan test](https://github.com/TyrantTerminator/ReFlash/actions/runs/46814796726/job/143233636149)

Extract the matching source ZIP and run `gradle build` with JDK 25 and Gradle 9.7.0. The ZIP includes the license and third-party notices.
