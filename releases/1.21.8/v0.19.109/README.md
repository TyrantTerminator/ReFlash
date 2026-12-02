# ReFlash v0.19.109 for Minecraft 1.21.8

[GitHub beta](https://github.com/TyrantTerminator/ReFlash/releases/tag/v0.19.109-mc1.21.8) · [Installable JAR](https://github.com/TyrantTerminator/ReFlash/releases/download/v0.19.109-mc1.21.8/ReFlash-v0.19.109-Minecraft-1.21.8.jar) · [Matching source ZIP](https://github.com/TyrantTerminator/ReFlash/releases/download/v0.19.109-mc1.21.8/ReFlash-v0.19.109-Minecraft-1.21.8-source.zip) · [JAR SHA-256](https://github.com/TyrantTerminator/ReFlash/releases/download/v0.19.109-mc1.21.8/ReFlash-v0.19.109-Minecraft-1.21.8.jar.sha256)

## Modrinth upload

| Field | Value |
| --- | --- |
| Version number | `0.19.109+1.21.8` |
| Release channel | Beta |
| Minecraft version | 1.21.8 |
| Mod loader | Fabric |
| Primary file | `ReFlash-v0.19.109-Minecraft-1.21.8.jar` |
| Required dependency | Fabric API |
| Runtime | Java 21 and Fabric Loader 0.19.3 or newer |

The test used Fabric Loader 0.19.5 and [Fabric API 0.136.1+1.21.8](https://modrinth.com/mod/fabric-api/version/0.136.1%2B1.21.8). Use a separate profile for Flashback or Momenton.

## Verification and source

The packaged JAR ran on Linux with OpenGL. The client recorded and reopened a World Replay, restored and cleared recorded inventory during forward and backward seeks, and exported a scaled 2560 × 1440 MP4 at 30 FPS. FFmpeg decoded the export and verified that the frames changed. The packaged source rebuilt the JAR byte for byte. [GitHub Actions test](https://github.com/TyrantTerminator/ReFlash/actions/runs/46819049919/job/143247875946)

[VulkanMod's published builds](https://modrinth.com/mod/vulkanmod/versions) do not include Minecraft 1.21.8. Windows audio capture, direct Window MP4, and cross-version replay imports remain unverified.

Extract the matching source ZIP and run `gradle build` with JDK 25 and Gradle 9.7.0. The archive includes the license and third-party notices.
