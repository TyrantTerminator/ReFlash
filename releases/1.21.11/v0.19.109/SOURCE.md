# Source for v0.19.109

The [v0.19.109 source overlay](source-overlay/) includes the latest Java sources and build script. It reproduces the release candidate given the pinned, previously compiled v0.18.102 JAR. A build of v0.19.109 from complete modifiable source remains pending.

The available record includes the [original Momenton v1.0.0 sources](../../../third-party-sources/Momenton-v1.0.0-original-source.zip), the historical v0.11.4 Gradle project, and a [v0.17.74 source recovery audit](https://github.com/TyrantTerminator/ReFlash/blob/source-publication-v0.17.74/docs/source-publication/v0.17.74-status.md). The older audit records gaps in the v0.11.4 to v0.15.60 development period. The recovered v0.17.68, v0.17.67 and v0.17.66 overlays still require the already modified v0.17.67, v0.17.66 and v0.17.65 JARs, respectively. The recovered v0.15.60 overlay depends on the v0.15.59 JAR. The separate v0.15.60 ZIP contains the compiled mod, a changelog and its readme.

A name inventory of the current candidate against working files and 45 historical source archives found 109 Java source names matching the 248 top-level ReFlash classes in the JAR. The remaining 139 had no match in that inventory. A matching name alone cannot establish that the source corresponds to the compiled class. Momenton source needs the same comparison, including changes made for ReFlash.

The public release requires a complete corresponding source package with the scripts needed to build the combined mod. If the original sources cannot be recovered, the release build needs to come from a replacement implementation with complete source and pass its own runtime verification.
