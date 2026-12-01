"""Prepare the post-remap sources and Fabric resources for Minecraft 26.1.2."""

import json
from names import translate_literals, load_names
from hooks import migrate_hooks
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
names = load_names(Path(sys.argv[2]), Path(sys.argv[3]))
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
    text = migrate_gui(translate_literals(text, names))
    text = text.replace("ScreenEvents.afterRender(", "ScreenEvents.afterExtract(")
    text = re.sub(r"\.displayClientMessage\(([^\n]*), true\);", r".sendOverlayMessage(\1);", text)
    text = re.sub(r"\.displayClientMessage\(([^\n]*), false\);", r".sendSystemMessage(\1);", text)
    if file.stem in {"ReFlashAboutUI42", "ReFlashAboutUI60"}:
        text = text.replace("Fabric 1.21.11", "Fabric 26.1.2").replace("FABRIC 1.21.11", "FABRIC 26.1.2")
        text = text.replace("v0.17.66  |  Fabric 26.1.2", "v0.19.109  |  Fabric 26.1.2")
    if file.stem == "DiagnosticsReport":
        text = text.replace(r"ReFlash version: 0.11.0-vulkan-alpha\nMinecraft target: 1.21.11 Fabric",
                            r"ReFlash version: 0.19.109+26.1.2\nMinecraft target: 26.1.2 Fabric")
    if file.stem == "RecordedOptions101":
        text = text.replace("var12.render(var4,", "var12.extractRenderState(var4,")
    if file.stem == "FrameGrabber":
        text = text.replace("import com.mojang.blaze3d.platform.DepthTestFunction;",
                            "import com.mojang.blaze3d.platform.CompareOp;\nimport com.mojang.blaze3d.pipeline.DepthStencilState;")
        text = re.sub(r"\.withDepthWrite\(false\)\s+\.withDepthTestFunction\(DepthTestFunction\.NO_DEPTH_TEST\)",
                      ".withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))", text)
    if file.stem == "ExportFrameCounter97":
        text = text.replace("extends Timer", "extends net.minecraft.client.DeltaTracker.Timer")
    if file.stem == "ServerStateSnapshot":
        text = text.replace("world.getLevelData().isRaining()", "world.isRaining()")
    if file.stem == "WorldSnapshot":
        text = text.replace("new ClientboundSetTimePacket(world.getGameTime(), world.getDayTime(), true)", "snapshotClock(world)")
        pos = text.rfind("}")
        text = text[:pos] + """
   private static ClientboundSetTimePacket snapshotClock(ClientLevel world) {
      java.util.Map<net.minecraft.core.Holder<net.minecraft.world.clock.WorldClock>,
          net.minecraft.world.clock.ClockNetworkState> updates = new java.util.HashMap<>();
      var clocks = world.clockManager();
      world.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_CLOCK)
          .listElements().forEach(clock -> updates.put(clock, new net.minecraft.world.clock.ClockNetworkState(
              clocks.getTotalTicks(clock), 0.0f, 1.0f)));
      return new ClientboundSetTimePacket(world.getGameTime(), updates);
   }
""" + text[pos:]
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
    if file.stem == "GameRendererInvoker":
        file.unlink()
    else:
        file.write_text(migrate_hooks(file, text), encoding="utf-8")

(resources / "META-INF/MANIFEST.MF").unlink(missing_ok=True)
metadata = resources / "fabric.mod.json"
mod = json.loads(metadata.read_text())
mod["version"] = "0.19.109+26.1.2"
mod["description"] = "ReFlash recording and replay export for Minecraft 26.1.2 on Fabric."
mod["depends"]["minecraft"] = "26.1.2"
mod["depends"]["java"] = ">=25"
mod["depends"]["fabricloader"] = ">=0.19.5"
metadata.write_text(json.dumps(mod, indent=2) + "\n")
for file in resources.glob("*.mixins.json"):
    mixins = json.loads(file.read_text())
    mixins["compatibilityLevel"] = "JAVA_25"
    if "client.GameRendererInvoker" in mixins.get("client", []):
        mixins["client"].remove("client.GameRendererInvoker")
    file.write_text(json.dumps(mixins, indent=2) + "\n")
