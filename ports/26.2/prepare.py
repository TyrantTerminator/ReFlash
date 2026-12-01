from pathlib import Path
import json
import re
import sys

project = Path(sys.argv[1])
metadata = project / "src/main/resources/fabric.mod.json"
mod = json.loads(metadata.read_text(encoding="utf-8"))
mod["version"] = "0.19.109+26.2"
mod["description"] = "ReFlash recording and replay export for Minecraft 26.2 on Fabric."
mod["depends"]["minecraft"] = "26.2"
metadata.write_text(json.dumps(mod, indent=2) + "\n", encoding="utf-8")

# Minecraft 26.2 moved screens into Gui and the status overlay into Hud.
client = r"(?:Minecraft\.getInstance\(\)|\b(?:minecraft|client|var0|var1|var2))"
hud_members = r"getChat|getBossOverlay|getTabList|setOverlayMessage|clearTitles"
for file in (project / "src").rglob("*.java"):
    source = file.read_text(encoding="utf-8")
    source = re.sub(rf"({client})\.screen(?![\w(]|\.v1\b)", r"\1.gui.screen()", source)
    source = re.sub(rf"({client})\.setScreen\(", r"\1.gui.setScreen(", source)
    source = re.sub(rf"({client})\.getOverlay\(", r"\1.gui.overlay(", source)
    source = re.sub(rf"({client})\.getToastManager\(", r"\1.gui.toastManager(", source)
    source = re.sub(rf"\.gui\.({hud_members})\(", r".gui.hud.\1(", source)
    source = source.replace(".getMainRenderTarget()", ".gameRenderer.mainRenderTarget()")
    source = source.replace(".gameRenderer.getMainCamera()", ".gameRenderer.mainCamera()")
    source = source.replace(".gameRenderer.getGameRenderState()", ".gameRenderer.gameRenderState()")
    if "getMethod(\"setScreen\"" in source:
        source = re.sub(r'\w+(?:\.getClass\(\))?\.getMethod\("setScreen", \w+\)\.invoke\((\w+), (\w+)\);',
                        r'((net.minecraft.client.Minecraft)\1).gui.setScreen((net.minecraft.client.gui.screens.Screen)\2);', source)
    if file.stem == "ReFlashFps74":
        source = source.replace('Method var6 = var5.getClass().getMethod("setScreen", var1);\n         var6.invoke(var5, var4);',
                                '((net.minecraft.client.Minecraft)var5).gui.setScreen((net.minecraft.client.gui.screens.Screen)var4);')
    if file.stem == "ReFlashPauseRecovery":
        source = source.replace("   private static Field currentScreen;\n", "")
        source = source.replace('            currentScreen = var3.getField("screen");\n', "")
        source = source.replace("currentScreen.get(var0)", "((net.minecraft.client.Minecraft)var0).gui.screen()")
    if file.stem in {"ExportGameRendererMixin", "ScreenCursorMixin"}:
        source = source.replace("import net.minecraft.client.renderer.GameRenderer;",
                                "import net.minecraft.client.gui.Gui;")
        source = source.replace("@Mixin(GameRenderer.class)", "@Mixin(Gui.class)")
        source = source.replace('method = "extractGui"', 'method = "extractRenderState"')
    if file.stem == "InGameHudMixin":
        source = source.replace("import net.minecraft.client.gui.Gui;", "import net.minecraft.client.gui.Hud;")
        source = source.replace("@Mixin(Gui.class)", "@Mixin(Hud.class)")
        source = source.replace("ContextualBarRenderer", "ContextualBar")
    if file.stem == "EditorHostMixin":
        source = source.replace("import net.minecraft.client.gui.screens.Screen;",
                                "import net.minecraft.client.gui.Gui;\nimport net.minecraft.client.gui.screens.Screen;")
        source = source.replace("@Mixin(Minecraft.class)", "@Mixin(Gui.class)")
        source = source.replace("(Minecraft)(Object)this", "Minecraft.getInstance()")
    if file.stem == "ReplayExitScreenMixin":
        source = source.replace("Lnet/minecraft/client/Minecraft;setScreen", "Lnet/minecraft/client/gui/Gui;setScreen")
    if file.stem == "Recorder":
        source = source.replace("         join.enforcesSecureChat()", "         join.onlineMode(),\n         join.enforcesSecureChat()")
    if file.stem == "OfflineConnection":
        source = source.replace("createWorldSessionManager(false, null, null)", "createWorldSessionManager(false, null, null, java.util.UUID.randomUUID())")
    if file.stem in {"FrameGrabber", "ExportProgressOverlay"}:
        source = source.replace("com.mojang.blaze3d.textures.TextureFormat", "com.mojang.blaze3d.GpuFormat")
        source = source.replace("TextureFormat.RGBA8", "GpuFormat.RGBA8_UNORM")
    if file.stem == "FrameGrabber":
        source = source.replace("GpuBuffer.MappedView", "GpuBufferSlice.MappedView")
        source = source.replace("import com.mojang.blaze3d.vertex.DefaultVertexFormat;\n", "import com.mojang.blaze3d.pipeline.ColorTargetState;\n")
        source = source.replace("import com.mojang.blaze3d.vertex.VertexFormat.Mode;", "import com.mojang.blaze3d.PrimitiveTopology;\nimport net.minecraft.client.renderer.BindGroupLayouts;")
        source = source.replace('withSampler("InSampler")', "withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)")
        source = source.replace("withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)", "withColorTargetState(ColorTargetState.DEFAULT)\n      .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)")
        source = source.replace("OptionalInt", "Optional")
        source = source.replace("pass.draw(0, 3)", "pass.draw(3, 1, 0, 0)")
        source = source.replace("RenderSystem.getDevice().createCommandEncoder().mapBuffer(buffer, true, false)", "buffer.map(true, false)")
        source = source.replace("      } else if (args.contains(",
                                '      } else if ("Vulkan".equals(RenderSystem.getDevice().getDeviceInfo().backendName())) {\n'
                                '         return args.contains("%INPUT%") ? FrameFormat.NV12_FROM_RGBA : FrameFormat.RGBA_TOP_DOWN;\n'
                                "      } else if (args.contains(")
    if file.stem == "ExportProgressOverlay":
        source = source.replace("import net.minecraft.client.renderer.fog.FogRenderer.FogMode;\n", "")
        source = source.replace("render(renderer.momenton$fogRenderer().getBuffer(FogMode.NONE))", "render()")
    if file.stem == "ExportSession":
        source = source.replace("window.updateVsync(false);", "client.invalidateSurfaceConfiguration();")
        source = source.replace("window.updateVsync(this.client.options.enableVsync().get());", "this.client.invalidateSurfaceConfiguration();")
        source = source.replace("window.setHeight(settings.height());", "window.setHeight(settings.height());\n                  client.gameRenderer.resize(settings.width(), settings.height());")
        source = source.replace("window.setHeight(Math.max(1, height[0]));", "window.setHeight(Math.max(1, height[0]));\n      this.client.gameRenderer.resize(window.getWidth(), window.getHeight());")
        source = source.replace("renderer.getSectionOcclusionGraph()", "renderer.sectionOcclusionGraph()")
        source = source.replace("this.client.renderBuffers()", "this.client.gameRenderer.renderBuffers()")
    if file.stem == "ExportClientMixin":
        source = source.replace("GameRenderer;update(Lnet/minecraft/client/DeltaTracker;Z)V", "GameRenderer;update(Lnet/minecraft/client/DeltaTracker;)V")
        pos = source.rfind("}")
        source = source[:pos] + """
   @ModifyArg(method = "renderFrame", at = @At(value = "INVOKE",
      target = "Lcom/mojang/blaze3d/systems/GpuSurface$PresentMode;getSupportedVsyncMode(Ljava/util/Collection;Z)Lcom/mojang/blaze3d/systems/GpuSurface$PresentMode;"), index = 1)
   private boolean momenton$exportVsync(boolean enabled) {
      return enabled && !ExportSession.isExporting();
   }
""" + source[pos:]
    if file.stem in {"ReFlashAboutUI42", "ReFlashAboutUI60", "DiagnosticsReport"}:
        source = source.replace("26.1.2", "26.2")
    file.write_text(source, encoding="utf-8")
