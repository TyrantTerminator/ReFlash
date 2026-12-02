# ReFlash v0.19.109 for Minecraft 1.21.11

**Available as a [GitHub beta](https://github.com/TyrantTerminator/ReFlash/releases/tag/v0.19.109).** The JAR rebuilt from the recovered source has passed replay, export and audio verification.

- [Download the 1.21.11 JAR](https://github.com/TyrantTerminator/ReFlash/releases/download/v0.19.109/ReFlash-v0.19.109.jar)
- [Changelog and verification](CHANGELOG.md)
- [Modrinth listing draft](MODRINTH.md)
- [Source availability](SOURCE.md)

## What’s new since v0.11.4

- **World Replay** saves gameplay for later playback and export. It can reproduce supported inventory, chat and settings transitions, including after a seek. Newer recordings can preserve supported HUD details such as the clock and server TPS.
- **Window MP4** captures the Minecraft window as displayed on supported Windows setups, including the cursor, chat and modded menus. Use it when the original screen pixels matter.
- **Export Studio** provides an in-process preview with controls for video quality, frame rate and encoding. The preview and video use the same image orientation.
- **Audio** uses recorded timing to align the microphone and desktop tracks during replay export. Optional **Voice Enhancement (Beta)** offers a five-second Before/After audition, three strengths, and processing that lifts quiet speech and softens harsh S sounds. It is off by default.
- **Replay compatibility** retains the existing archive format. Re-exporting an existing recording can apply the new inventory transition handling where the recording contains the necessary data.

The published JAR also passed World Replay recording, playback, and 1440p30 MP4 export on Linux with VulkanMod 0.6.8+1.21.11 and Mesa lavapipe software Vulkan. FFmpeg decoded all 75 exported frames. [Vulkan test](https://github.com/TyrantTerminator/ReFlash/actions/runs/46814796726/job/143233636110)

## Source-built release

| Field | Value |
| --- | --- |
| Artifact | `ReFlash-v0.19.109.jar` |
| SHA-256 | `0317fc3ec19638266e35f8c559139bc9255bbed65b517f95008d5f1575f61783` |
| Game | Minecraft Java Edition 1.21.11 |
| Loader | Fabric Loader 0.19.3 or newer |
| Dependencies | Fabric API for 1.21.11, Java 21 |
| Environment | Client |
| License | GPL-3.0-only |

The source-built JAR exported a 585-frame 720p30 replay in Minecraft, passed inventory and seek checks, and produced 145 audio exports that FFmpeg decoded. See the [source and verification details](SOURCE.md).
