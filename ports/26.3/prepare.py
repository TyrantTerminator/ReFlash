import json
import sys
from pathlib import Path

project = Path(sys.argv[1])
metadata = project / "src/main/resources/fabric.mod.json"
mod = json.loads(metadata.read_text(encoding="utf-8"))
mod["version"] = "0.19.109+26.3"
mod["description"] = "ReFlash recording and replay export for Minecraft 26.3 on Fabric."
mod["depends"]["minecraft"] = "26.3"
metadata.write_text(json.dumps(mod, indent=2) + "\n", encoding="utf-8")

for file in (project / "src/main/java").rglob("*.java"):
    if file.stem in {"ReFlashAboutUI42", "ReFlashAboutUI60", "DiagnosticsReport"}:
        file.write_text(file.read_text(encoding="utf-8").replace("26.2", "26.3"), encoding="utf-8")
