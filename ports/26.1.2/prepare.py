"""Prepare the post-remap sources and Fabric resources for Minecraft 26.1.2."""

import json
import re
import sys
from pathlib import Path

GUI_MEMBERS = {
    "hLine": "horizontalLine", "vLine": "verticalLine", "renderOutline": "outline",
    "drawCenteredString": "centeredText", "drawString": "text",
    "drawStringWithBackdrop": "textWithBackdrop", "drawWordWrap": "textWithWordWrap",
    "renderTooltip": "tooltip", "renderItem": "item", "renderFakeItem": "fakeItem",
    "renderItemDecorations": "itemDecorations", "submitMapRenderState": "map",
    "submitEntityRenderState": "entity", "submitSkinRenderState": "skin",
    "submitBookModelRenderState": "book", "submitBannerPatternRenderState": "bannerPattern",
    "submitSignRenderState": "sign", "renderBackground": "extractBackground",
    "renderTransparentBackground": "extractTransparentBackground",
    "renderMenuBackground": "extractMenuBackground", "renderWidget": "extractWidgetRenderState",
}

def migrate_gui(source):
    if "GuiGraphics" not in source:
        return source
    source = source.replace("GuiGraphics", "GuiGraphicsExtractor")
    source = re.sub(r"\b(public|protected)\s+void\s+render(?=\(\s*GuiGraphicsExtractor\b)",
                    r"\1 void extractRenderState", source)
    source = source.replace("super.render(", "super.extractRenderState(")
    for old, new in GUI_MEMBERS.items():
        source = re.sub(rf"\b{old}(?=\()", new, source)
    return source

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
    text = migrate_gui(text)
    text = text.replace("net.minecraft.client.gui.render.state.", "net.minecraft.client.renderer.state.gui.")
    text = text.replace("Screens.getButtons(", "Screens.getWidgets(")
    text = text.replace("ChunkPos.asLong(", "ChunkPos.pack(")
    text = re.sub(r"(\bgetPos\(\)|\bpos\(\))\.toLong\(\)", r"\1.pack()", text) if file.stem in {
        "WorldSnapshot", "OfflineConnection"
    } else text
    if file.stem == "WorldSnapshot":
        text = re.sub(r"\bplayerChunk\.([xz])\b(?!\()", r"playerChunk.\1()", text)
    if file.stem == "SnapshotDirtyClientChunkManagerMixin":
        text = re.sub(r"\bpos\.([xz])\b(?!\()", r"pos.\1()", text)
    if file.stem == "OfflineConnection":
        text = text.replace("new ChunkPos(pos)", "ChunkPos.unpack(pos)")
    text = text.replace(".resizeDisplay()", ".resizeGui()")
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
