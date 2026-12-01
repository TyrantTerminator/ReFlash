from pathlib import Path
import json
import sys

project = Path(sys.argv[1])
metadata = project / "src/main/resources/fabric.mod.json"
mod = json.loads(metadata.read_text(encoding="utf-8"))
mod["version"] = "0.19.109+26.2"
mod["description"] = "ReFlash recording and replay export for Minecraft 26.2 on Fabric."
mod["depends"]["minecraft"] = "26.2"
metadata.write_text(json.dumps(mod, indent=2) + "\n", encoding="utf-8")
