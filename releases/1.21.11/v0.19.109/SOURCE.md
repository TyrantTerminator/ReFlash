# Source for v0.19.109

The v0.19.109 rebuild compiles 363 top-level Java classes from editable source, including the modified Momenton engine, without using an older compiled ReFlash or Momenton JAR. The source ZIP includes the Java, resources, notices and build script. The recovered project incorporates saved source and code reconstructed from the historical JAR.

The published JAR rebuilt from an extracted copy of the ZIP has SHA-256 `0317fc3ec19638266e35f8c559139bc9255bbed65b517f95008d5f1575f61783`. [Download the published JAR](https://github.com/TyrantTerminator/ReFlash/releases/download/v0.19.109/ReFlash-v0.19.109.jar).

## Download

[ReFlash-v0.19.109-source.zip](ReFlash-v0.19.109-source.zip)

This archive is the source paired with the rebuilt JAR identified above.

## Verification of the source-built JAR

- Rebuilt the ZIP in a separate directory and verified identical JAR bytes.
- Loaded the JAR in Minecraft Java 1.21.11 with Fabric and exported a 585-frame 720p30 World Replay. FFmpeg decoded the MP4, and all seven sampled inventory transitions matched the fixture.
- Exercised forward and backward seeking, snapshot jumps, recorded chat and the viewer's inventory and settings behavior in Minecraft.
- Ran 145 audio export cases covering World Replay, native replay audio and Window MP4 muxing. FFmpeg decoded audio from every case.
- Physical Windows capture devices and VulkanMod on GPU hardware were outside this verification.

The original candidate had SHA-256 `007ce36cf5b972f652f5169d2ff716d4b6a136349f8bf9413af3e1a58c61cc43`. Its [historical source overlay](source-overlay/) uses an older binary as input. The source ZIP pairs with the new rebuild. [Earlier source audit](https://github.com/TyrantTerminator/ReFlash/blob/6d120448f713cbf51e1433514d6954a586bb26dc/releases/1.21.11/v0.19.109/SOURCE.md)
