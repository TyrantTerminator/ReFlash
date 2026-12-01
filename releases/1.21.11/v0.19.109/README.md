# ReFlash v0.19.109 for Minecraft 1.21.11

**Public release pending.** The candidate JAR has been tested. The complete source needed to distribute it is still being recovered.

- [Changelog and verification](CHANGELOG.md)
- [Modrinth listing draft](MODRINTH.md)
- [Source availability](SOURCE.md)

## What’s new since v0.11.4

- **World Replay** saves gameplay for later playback and export. It can reproduce supported inventory, chat and settings transitions, including after a seek. Newer recordings can preserve supported HUD details such as the clock and server TPS.
- **Window MP4** captures the Minecraft window as displayed on supported Windows setups, including the cursor, chat and modded menus. Use it when the original screen pixels matter.
- **Export Studio** provides an in-process preview with controls for video quality, frame rate and encoding. The preview and video use the same image orientation.
- **Audio** uses recorded timing to align the microphone and desktop tracks during replay export. Optional **Voice Enhancement (Beta)** offers a five-second Before/After audition, three strengths, and processing that lifts quiet speech and softens harsh S sounds. It is off by default.
- **Replay compatibility** retains the existing archive format. Re-exporting an existing recording can apply the new inventory transition handling where the recording contains the necessary data.

## Tested candidate

| Field | Value |
| --- | --- |
| Artifact | `ReFlash-v0.19.109.jar` |
| SHA-256 | `007ce36cf5b972f652f5169d2ff716d4b6a136349f8bf9413af3e1a58c61cc43` |
| Game | Minecraft Java Edition 1.21.11 |
| Loader | Fabric Loader 0.19.3 or newer |
| Dependencies | Fabric API for 1.21.11, Java 21 |
| Environment | Client |
| License | GPL-3.0-only |

Verification included 145 automated export cases, an in-game 720p30 World Replay export, and a virtual microphone audition. The inventory fix was verified with FastClient HUD and a test mod that substitutes the inventory screen. A physical Windows microphone and the original affected installation were outside the test environment.
