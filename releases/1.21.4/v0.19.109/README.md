# ReFlash v0.19.109 for Minecraft 1.21.4

[GitHub beta](https://github.com/TyrantTerminator/ReFlash/releases/tag/v0.19.109-mc1.21.4) · [Installable JAR](https://github.com/TyrantTerminator/ReFlash/releases/download/v0.19.109-mc1.21.4/ReFlash-v0.19.109-Minecraft-1.21.4.jar) · [Matching source ZIP](https://github.com/TyrantTerminator/ReFlash/releases/download/v0.19.109-mc1.21.4/ReFlash-v0.19.109-Minecraft-1.21.4-source.zip) · [JAR SHA-256](https://github.com/TyrantTerminator/ReFlash/releases/download/v0.19.109-mc1.21.4/ReFlash-v0.19.109-Minecraft-1.21.4.jar.sha256)

## Modrinth upload

| Field | Value |
| --- | --- |
| Version number | `0.19.109+1.21.4` |
| Release channel | Beta |
| Minecraft version | 1.21.4 |
| Mod loader | Fabric |
| Primary file | `ReFlash-v0.19.109-Minecraft-1.21.4.jar` |
| Required dependency | Fabric API |
| Runtime | Java 21 and Fabric Loader 0.19.3 or newer |

The test used Fabric Loader 0.19.5 and [Fabric API 0.119.4+1.21.4](https://modrinth.com/mod/fabric-api/version/0.119.4%2B1.21.4). Use a separate profile for Flashback or Momenton.

## Verification and source

The packaged Linux OpenGL client recorded and reopened a World Replay, restored and cleared the recorded inventory during forward and backward seeks, and exported a scaled 2560 × 1440 MP4 at 30 FPS. FFmpeg decoded the export and confirmed that its frames changed. The source ZIP rebuilt the JAR byte for byte. [GitHub Actions test](https://github.com/TyrantTerminator/ReFlash/actions/runs/46902106235/job/143534228253)

The same packaged JAR passed the record, seek, and 1440p30 export test with [VulkanMod 0.5.6](https://modrinth.com/mod/vulkanmod/version/RAtVo03C) on Mesa lavapipe software Vulkan.

Starting an export before closing the recording’s save confirmation can put that dialog in the video. The verification waited for that dialog and dismissed it before opening the replay.

Windows audio capture, direct Window MP4, and cross-version replay imports remain unverified.

Extract the matching source ZIP and run `gradle build` with JDK 25 and Gradle 9.7.0. The archive includes the license and third-party notices.
