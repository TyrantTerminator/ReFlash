# ReFlash v0.19.109 source patch

This patch rebuilds ReFlash for Minecraft 1.21.11, Fabric Loader 0.19.3 or newer, and Java 21. It includes the new Java classes and the patcher for the classes carried over from the original release.

Use Python 3 and a JDK 21 with `javac` and `java` on your PATH. Set `REFLASH_GAME_CLASSPATH` to the Minecraft 1.21.11 intermediary client JAR, Fabric Loader and its dependencies, and the Minecraft runtime libraries. Supply the original ReFlash v0.18.102 JAR as the build input. The script verifies its SHA-256 before patching.

```sh
python3 build.py /path/to/ReFlash-v0.18.102.jar /path/to/ReFlash-v0.19.109.jar
```

Credits to Tyrant Terminator and the Momenton contributors. See `LICENSES` for the license texts.
