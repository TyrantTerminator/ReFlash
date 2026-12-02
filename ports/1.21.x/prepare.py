"""Adapt the 1.21.11 intermediary sources to Minecraft 1.21.9 and 1.21.10."""

import json
import re
import sys
from pathlib import Path

project = Path(sys.argv[1])
target = sys.argv[2]
metadata = project / "src/main/resources/fabric.mod.json"
mod = json.loads(metadata.read_text(encoding="utf-8"))
mod["version"] = f"0.19.109+{target}"
mod["description"] = f"ReFlash recording and replay export for Minecraft {target} on Fabric."
mod["depends"]["minecraft"] = target
metadata.write_text(json.dumps(mod, indent=2) + "\n", encoding="utf-8")

for file in (project / "src/main/java").rglob("*.java"):
    source = file.read_text(encoding="utf-8")
    if file.stem in {"ReFlashAboutUI42", "ReFlashAboutUI60", "DiagnosticsReport"}:
        source = source.replace("1.21.11", target).replace("0.11.0-vulkan-alpha", f"0.19.109+{target}")
    if file.stem == "CameraMixin":
        source = source.replace("class_1937", "class_1922")
    if file.stem == "FrameGrabber":
        source = source.replace("pass.bindTexture(\"InSampler\", framebuffer.method_71639(), RenderSystem.getSamplerCache().method_75294(FilterMode.NEAREST));",
                                "pass.bindSampler(\"InSampler\", framebuffer.method_71639());")
        source = source.replace("import com.mojang.blaze3d.textures.FilterMode;\n", "")
        source = source.replace("buffer, 0L, () ->", "buffer, 0, () ->")
    if file.stem == "ExportProgressOverlay":
        source = source.replace("new class_332(this.client, state, 0, 0)", "new class_332(this.client, state)")
        source = source.replace("this.field_63613 = RenderSystem.getSamplerCache().method_75294(FilterMode.LINEAR);",
                                "this.field_56974.setTextureFilter(FilterMode.LINEAR, false);")
    if file.stem == "ReplaySession":
        source = source.replace("session.client.method_76795(", "session.client.method_18096(")
    if file.stem == "PlayerAttackCountersMixin":
        source = re.sub(r'\n   @Inject\(method = "method_75203"[^\n]+\n.*?\n   \}\n', "\n", source, flags=re.S)
    if file.stem == "UiStateDriver":
        source = source.replace("if ((resets & 2) != 0) {\n         player.method_7350();\n      } else if ((resets & 1) != 0) {\n         player.method_75203();",
                                "if ((resets & 3) != 0) {\n         player.method_7350();")
    if file.stem == "WorldSnapshot":
        source = source.replace("world.method_75260()", "world.method_8510()")
    if file.stem == "ExportScreen":
        source = source.replace("method_32606(ExportScreen::presetText, this.preset)",
                                "method_32606(ExportScreen::presetText).method_32619(this.preset)")
        source = source.replace("method_32614(this.cursor == null || this.cursor.method_32603())",
                                "method_32614().method_32619(this.cursor == null || this.cursor.method_32603())")
        source = source.replace('class_2561.method_43471("screen.momenton.export.voice.separate"),\n'
                                "                  this.mix == null ? ExportFinisher.mixCommentary : this.mix.method_32603()\n"
                                "               )", 'class_2561.method_43471("screen.momenton.export.voice.separate")\n'
                                "               ).method_32619(this.mix == null ? ExportFinisher.mixCommentary : this.mix.method_32603())")
    if file.stem == "SettingsScreen":
        source = source.replace("method_32614(config.micEnabled)", "method_32614().method_32619(config.micEnabled)")
        source = source.replace("method_32606(device -> deviceText(device, available), config.micDevice)",
                                "method_32606(device -> deviceText(device, available)).method_32619(config.micDevice)")
    file.write_text(source, encoding="utf-8")
