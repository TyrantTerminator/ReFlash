"""Build v0.19.109 from the exact v0.18.102 release input with Java 21."""
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

PIN = "e7b167539401697b0e5b8250e1f7bbd3d6b044733c6f1cca8f4e349106996346"
HERE = Path(__file__).resolve().parent
FLAGS = [arg for pkg in ("asm", "asm.tree") for arg in ("--add-exports", "java.base/jdk.internal.org.objectweb." + pkg + "=ALL-UNNAMED")]
TARGETS = {
    "com/relapzz/momenton/playback/UiStateDriver.class",
    "com/relapzz/momenton/playback/ReplaySession.class",
    "dev/reflash/client/ReFlashAudioWarp69.class",
    "dev/reflash/client/ReFlashCaptureModeSelector.class",
    "dev/reflash/client/ReFlash112CaptureScreen.class",
    "dev/reflash/client/ReFlashSingleAudioMux.class",
    "com/relapzz/momenton/export/ExportFinisher.class",
    "dev/reflash/client/ReFlashMicQualityUI.class",
    "dev/reflash/client/ReFlashAudioEngine63.class",
    "dev/reflash/client/ReFlashAudioMuxer.class",
    "com/relapzz/momenton/export/FfmpegProcess.class",
    "dev/reflash/client/ReFlashScreen.class",
    "dev/reflash/client/ReFlashAboutUI60.class",
    "dev/reflash/client/ReFlashBeta74.class",
}


def build(base, output):
    if hashlib.sha256(base.read_bytes()).hexdigest() != PIN:
        raise ValueError("Expected the original ReFlash v0.18.102 JAR")
    output.parent.mkdir(exist_ok=True, parents=True)
    with tempfile.TemporaryDirectory(dir=output.parent) as temp:
        temp = Path(temp)
        subprocess.run(["javac", *FLAGS, "-d", temp, HERE/"Patch109.java"], check=True)
        staged = temp/"candidate.jar"
        classes = temp / "classes"
        subprocess.run(["javac", "-encoding", "UTF-8", "-proc:none", "-cp", str(base) + os.pathsep + os.environ["REFLASH_GAME_CLASSPATH"],
                        "-d", classes, *sorted((HERE/"src").rglob("*.java"))], check=True)
        with ZipFile(base) as src, ZipFile(staged, "w") as dst:
            if not TARGETS <= set(src.namelist()):
                raise ValueError("Missing release classes")
            for info in src.infolist():
                data = src.read(info)
                if info.filename in TARGETS:
                    cls = temp/"input.class"
                    cls.write_bytes(data)
                    subprocess.run(["java", *FLAGS, "-cp", temp, "Patch109", cls], check=True)
                    data = cls.read_bytes()
                if info.filename == "fabric.mod.json":
                    meta = json.loads(data)
                    meta["version"] = "0.19.109"
                    data = (json.dumps(meta, indent=2, ensure_ascii=False) + "\n").encode()
                overlay = classes / info.filename
                if overlay.is_file():
                    data = overlay.read_bytes()
                    overlay.unlink()
                dst.writestr(info, data)
            for item in sorted(classes.rglob("*.class")):
                info = ZipInfo(item.relative_to(classes).as_posix())
                info.compress_type = ZIP_DEFLATED
                dst.writestr(info, item.read_bytes())
            resources = HERE / "resources"
            for item in sorted(resources.rglob("*")):
                if item.is_file():
                    info = ZipInfo(item.relative_to(resources).as_posix())
                    info.compress_type = ZIP_DEFLATED
                    dst.writestr(info, item.read_bytes())
        with ZipFile(staged) as jar:
            if jar.testzip() is not None: raise ValueError("Invalid candidate")
        os.link(staged, output)
if __name__ == "__main__":
    build(Path(sys.argv[1]), Path(sys.argv[2]).absolute())
