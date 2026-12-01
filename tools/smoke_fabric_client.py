#!/usr/bin/env python3
"""Launch the packaged ReFlash JAR in a disposable Fabric client under Xvfb."""

import argparse
import hashlib
from pathlib import Path
import re
import shutil
import subprocess
import time
from urllib.request import urlopen

from minecraft_launcher_lib.command import get_minecraft_command
from minecraft_launcher_lib.mod_loader import get_mod_loader


def download_fabric_api(version, target):
    artifact = f"fabric-api-{version}.jar"
    url = f"https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/{version}/{artifact}"
    with urlopen(url + ".sha1", timeout=30) as response:
        expected = response.read().decode("ascii").strip()
    with urlopen(url, timeout=60) as response:
        data = response.read()
    if hashlib.sha1(data).hexdigest() != expected:
        raise RuntimeError("Fabric API download checksum mismatch")
    (target / artifact).write_bytes(data)


def check_startup(command, game):
    log = game / "client.log"
    failure = re.compile(r"Mixin apply failed|MixinTransformerError|"
                         r"ReFlash replay engine (?:unavailable|tick failed)|"
                         r"Exception in thread \"Render thread\"|Crash report saved to")
    ready_atlas = "textures/atlas/blocks.png-atlas"
    with log.open("wb") as output:
        client = subprocess.Popen(command, cwd=game, stdout=output, stderr=subprocess.STDOUT)
        try:
            deadline = time.monotonic() + 180
            stable_since = None
            while time.monotonic() < deadline:
                contents = log.read_text(encoding="utf-8", errors="replace")
                if client.poll() is not None or failure.search(contents):
                    raise RuntimeError("Minecraft failed during startup")
                if ready_atlas in contents:
                    if stable_since is None:
                        stable_since = time.monotonic()
                    if time.monotonic() - stable_since >= 8:
                        visible = subprocess.run(
                            ["xdotool", "search", "--onlyvisible", "--name", "^Minecraft"],
                            capture_output=True, text=True, check=False,
                        )
                        if visible.returncode == 0 and visible.stdout.strip():
                            print("PASS: packaged ReFlash reached a rendered Fabric client window")
                            return
                time.sleep(1)
            raise RuntimeError("Timed out waiting for a rendered Minecraft client")
        except RuntimeError:
            print(log.read_text(encoding="utf-8", errors="replace")[-16000:])
            raise
        finally:
            if client.poll() is None:
                client.terminate()
                try:
                    client.wait(timeout=15)
                except subprocess.TimeoutExpired:
                    client.kill()
                    client.wait()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("jar", type=Path)
    parser.add_argument("game", type=Path)
    args = parser.parse_args()
    settings = dict(line.split("=", 1) for line in Path("gradle.properties").read_text().splitlines()
                    if line and not line.startswith("#") and "=" in line)
    game = args.game.resolve()
    mods = game / "mods"
    mods.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(args.jar, mods / "ReFlash.jar")
    download_fabric_api(settings["fabric_api_version"], mods)

    fabric = get_mod_loader("fabric")
    profile = fabric.install(settings["minecraft_version"], game,
                             loader_version=settings["loader_version"])
    options = {
        "username": "ReFlashTest",
        "uuid": "f3c0db38e86946f7b85f04501d6318010",
        "token": "0",
        "executablePath": "java",
        "jvmArguments": ["-Xmx2G"],
        "launcherName": "ReFlash-CI",
    }
    check_startup(get_minecraft_command(profile, game, options), game)


if __name__ == "__main__":
    main()
