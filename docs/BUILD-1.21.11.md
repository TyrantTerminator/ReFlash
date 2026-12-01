# Minecraft 1.21.11 source rebuild

This branch rebuilds the historical v0.11.4 ReFlash project. The v0.19.109 archive and overlays describe a later development build and require older ReFlash binaries.

## Build

Use JDK 25 for Gradle, Gradle 9.7.0 and Python 3. The compiled mod targets Java 21 and runs on Fabric for Minecraft 1.21.11.

Build the ReFlash and Momenton checkouts side by side. Use Momenton commit [ea34c03](https://github.com/Relapzzz/momenton/tree/ea34c03a5e789c25481e999bf47ccdeb05aa6142), the commit at v1.0.0.

```sh
gradle --no-daemon clean build
gradle --no-daemon -p ../momenton clean build -Ploom_version=1.18.2
python3 tools/merge_standalone_engine.py --compiled-from-source \
  build/libs/reflash-0.11.4-vulkan-alpha.jar \
  ../momenton/build/libs/momenton-1.0.0.jar
python3 tools/check_standalone_engine.py build/libs/reflash-0.11.4-vulkan-alpha.jar
python3 tools/verify_jar.py build/libs/reflash-0.11.4-vulkan-alpha.jar
```

The [GitHub Actions workflow](../.github/workflows/build.yml) runs Gradle tests, integrates the locally compiled engine, verifies the resulting JAR and bundles both exact source checkouts with the build. The repository includes the integration script that modifies the upstream engine's literals and resources, plus the license notices. The workflow also launches the packaged mod in a real Fabric client with Linux software OpenGL and checks for loader, Mixin and engine startup failures. Recording, replay playback, export and VulkanMod compatibility need their own runtime checks.
