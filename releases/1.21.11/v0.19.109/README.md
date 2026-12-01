# ReFlash v0.19.109 for Minecraft 1.21.11

**Public release pending.** The candidate JAR has been tested. The complete source needed to distribute it is still being recovered.

- [Changelog and verification](CHANGELOG.md)
- [Modrinth listing draft](MODRINTH.md)
- [Source availability](SOURCE.md)

## Changes since v0.19.107

- World Replay follows recorded inventory and chat transitions, including after a seek. This fixes a case where a modded inventory stayed open after its recorded close.
- Optional Voice Enhancement improves quiet speech, softens sharp S sounds, and uses separate peak control for mic and combined tracks. It starts off and asks for opt-in. Results depend on the recording.
- The five-second Before/After audition uses the same updated processing. Existing replay files can be re-exported with their recorded UI transitions.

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
