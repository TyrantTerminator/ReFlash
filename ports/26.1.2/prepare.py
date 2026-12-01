"""Prepare the post-remap sources and Fabric resources for Minecraft 26.1.2."""

import json
import re
import sys
from pathlib import Path

project = Path(sys.argv[1])
src = project / "src/main/java"
resources = project / "src/main/resources"
if len(list(src.rglob("*.java"))) != 363:
    raise ValueError("Migration must preserve all 363 Java source files")

for file in src.rglob("*.java"):
    text = file.read_text(encoding="utf-8")
    text = text.replace(
        "net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper",
        "net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper",
    ).replace("KeyBindingHelper", "KeyMappingHelper").replace("registerKeyBinding", "registerKeyMapping")
    file.write_text(text, encoding="utf-8")

metadata = resources / "fabric.mod.json"
mod = json.loads(metadata.read_text())
mod["version"] = "0.19.109+26.1.2"
mod["depends"]["minecraft"] = "26.1.2"
mod["depends"]["java"] = ">=25"
mod["depends"]["fabricloader"] = ">=0.19.5"
metadata.write_text(json.dumps(mod, indent=2) + "\n")
for file in resources.glob("*.mixins.json"):
    file.write_text(file.read_text().replace('"JAVA_21"', '"JAVA_25"'))
