import json
import re
import sys
from pathlib import Path

project = Path(sys.argv[1])
metadata = project / "src/main/resources/fabric.mod.json"
mod = json.loads(metadata.read_text(encoding="utf-8"))
mod["version"] = "0.19.109+26.3"
mod["description"] = "ReFlash recording and replay export for Minecraft 26.3 on Fabric."
mod["depends"]["minecraft"] = "26.3"
metadata.write_text(json.dumps(mod, indent=2) + "\n", encoding="utf-8")

input_constants = "com.mojang.blaze3d.platform.InputConstants"
legacy_keys = {
    74: "J", 76: "L", 80: "P", 91: "LBRACKET", 93: "RBRACKET",
    262: "RIGHT", 263: "LEFT", 293: "F4", 268: "HOME", 269: "END", 295: "F6", 296: "F7",
    297: "F8", 298: "F9", 299: "F10", 301: "F12",
    340: "LSHIFT", 341: "LCONTROL", 344: "RSHIFT", 345: "RCONTROL",
}

def key(number):
    return f"{input_constants}.KEY_{legacy_keys[int(number)]}"

def key_down(number):
    return f"{input_constants}.isKeyDown({key(number)})"

for file in (project / "src/main/java").rglob("*.java"):
    source = file.read_text(encoding="utf-8")
    if file.stem in {"ReFlashAboutUI42", "ReFlashAboutUI60", "DiagnosticsReport"}:
        source = source.replace("26.2", "26.3")
    if file.stem in {"ReFlashClient", "ReFlashMicMeter", "MomentonKeybinds", "ReFlashHotkeys", "ReFlashInstantReplay"}:
        source = source.replace("KEYSYM", "KEYBOARD")
        source = re.sub(r"(Type\.KEYBOARD, |var3.get\(null\), |var5, )(\d+)",
                        lambda m: m[1] + key(m[2]), source)
    if file.stem == "MomentonKeybinds":
        source = re.sub(r'(register\("[a-z_]+", )(\d+)', lambda m: m[1] + key(m[2]), source)
        source = source.replace('register("toggle_mic", -1)', f'register("toggle_mic", {input_constants}.UNKNOWN.getValue())')
    if file.stem in {"ReFlash0152Bridge", "ReFlash0159KeybindFix"}:
        source = re.sub(r"private static boolean (shiftDown|shiftHeld)\(Object var0\) \{.*?\n   \}",
                        lambda m: f"private static boolean {m[1]}(Object var0) {{\n"
                                  f"      return {key_down(340)} || {key_down(344)};\n   }}",
                        source, flags=re.S)
    if file.stem == "ReFlashHotkeys":
        source = re.sub(r'         Object var2 = var0.getClass\(\).getMethod\("getWindow"\).*?boolean var8 = [^\n]+',
                        f"         boolean var7 = {key_down(297)};\n         boolean var8 = {key_down(293)};", source, flags=re.S)
    if file.stem == "ReFlashPreviewJump61":
        source = re.sub(r"   private static (?:Method getKey|long handle);\n", "", source)
        source = re.sub(r"            if \(getKey == null\) \{.*?\n            \}\n", "", source, flags=re.S)
        source = re.sub(r"\(Integer\)getKey.invoke\(null, handle, (\d+)\) == 1", lambda m: key_down(m[1]), source)
    if file.stem == "ReFlashPreviewAudioSync":
        source = re.sub(r"   private static (?:Method glfwGetKey|long windowHandle);\n", "", source)
        source = re.sub(r"         if \(glfwGetKey == null.*?\n         boolean var0", "         boolean var0", source, flags=re.S)
        source = re.sub(r"\bkey\((\d+)\)", lambda m: key_down(m[1]), source)
        source = re.sub(r"   private static boolean key\(int var0\).*?(?=   public static int inferStartDelayMs)", "", source, flags=re.S)
    if file.stem == "ReFlashExportPacing57":
        source = re.sub(r'               long var7 = .*?int var10 = [^\n]+',
                        "               int var10 = ((com.mojang.blaze3d.platform.Window)var6).isFocused() ? 1 : 0;", source, flags=re.S)
    if file.stem == "ReFlashExportControls76":
        source = re.sub(r"         long var3 = .*?boolean var10 = [^\n]+", """
         var mouse = net.minecraft.client.Minecraft.getInstance().mouseHandler;
         var window = (com.mojang.blaze3d.platform.Window)var0;
         mx = (int)(mouse.xpos() * var1 / Math.max(1, window.getScreenWidth()));
         my = (int)(mouse.ypos() * var2 / Math.max(1, window.getScreenHeight()));
         boolean var10 = mouse.isLeftPressed();""".strip("\n"), source, flags=re.S)
    source = source.replace("com.mojang.blaze3d.textures.", "com.mojang.renderpearl.api.textures.")
    source = source.replace("com.mojang.blaze3d.buffers.", "com.mojang.renderpearl.api.buffers.")
    source = source.replace("com.mojang.blaze3d.systems.GpuDevice", "com.mojang.renderpearl.api.device.GpuDevice")
    source = source.replace("com.mojang.blaze3d.systems.CommandEncoder", "com.mojang.renderpearl.api.commands.CommandEncoder")
    source = source.replace("com.mojang.blaze3d.GpuFormat", "com.mojang.renderpearl.api.GpuFormat")
    if file.stem == "FrameGrabber":
        source = re.sub(r"^import .*?(?:CompareOp|DepthStencilState|RenderPipeline|ColorTargetState|PrimitiveTopology|BindGroupLayouts|RenderPass|FilterMode|GpuTextureView|GpuFormat|Optional);\n", "", source, flags=re.M)
        source = re.sub(r"   private static final RenderPipeline NV12 = .*?\.build\(\);\n", "", source, flags=re.S)
        source = re.sub(r"   private final GpuTexture(?:View)? nv12(?:View)?;\n", "", source)
        source = re.sub(r"      if \(format == FrameFormat.NV12\) \{.*?\n      \}\n", "", source, flags=re.S)
        source = re.sub(r"      \} else if \(args.contains.*?\n      \} else \{", "      } else {", source, flags=re.S)
        source = re.sub(r"            if \(this.nv12 != null\) \{.*?\} else if \(VulkanMod.LOADED\) \{",
                        "            if (VulkanMod.LOADED) {", source, flags=re.S)
        source = re.sub(r"      if \(this.nv12 != null\) \{.*?\n      \}\n", "", source, flags=re.S)
    if file.stem == "ClientPlayerInteractionManagerMixin":
        source = source.replace("net.minecraft.client.multiplayer.MultiPlayerGameMode", "net.minecraft.client.multiplayer.ClientLevel")
        source = source.replace("@Mixin(MultiPlayerGameMode.class)", "@Mixin(ClientLevel.class)")
        source = source.replace('method = "continueDestroyBlock"', 'method = "playBreakingSound"')
    if file.stem == "GameRendererMixin":
        source = source.replace("render(Lnet/minecraft/client/DeltaTracker;Z)V", "render()V")
        source = source.replace("DeltaTracker counter, boolean tick, CallbackInfo", "CallbackInfo")
        source = source.replace("Recorder.onFrame(Minecraft.getInstance(), counter);", "Minecraft client = Minecraft.getInstance();\n      Recorder.onFrame(client, client.getDeltaTracker());")
        source = source.replace("import net.minecraft.client.DeltaTracker;\n", "")
    if file.stem == "ExportClientMixin":
        source = re.sub(r'\n   @ModifyArg\(method = "renderFrame", [^\n]+\n   private DeltaTracker momenton\$exportCounter.*?\n   \}', "", source, flags=re.S)
        source = source.replace("GameRenderer;render(Lnet/minecraft/client/DeltaTracker;Z)V", "GameRenderer;render()V")
        source = source.replace("com/mojang/blaze3d/systems/GpuSurface", "com/mojang/renderpearl/api/device/GpuSurface")
    if file.stem == "ExportWindowMixin":
        source = source.replace("import org.spongepowered.asm.mixin.Shadow;\n", "")
        source = source.replace("   @Shadow\n   private boolean minimized;\n\n", "")
        source = source.replace("long window, int width", "int width")
        source = source.replace("         this.minimized = width == 0 || height == 0;\n", "")
    if file.stem in {"ExportSession", "ExportProgressOverlay"}:
        source = source.replace("import org.lwjgl.glfw.GLFW;\n", "")
    if file.stem == "ExportSession":
        source = re.sub(r"      int\[\] width = new int\[1\];.*?window.setHeight\(Math.max\(1, height\[0\]\)\);",
                        "      var framebuffer = window.queryFramebufferSize();\n"
                        "      window.setWidth(Math.max(1, framebuffer.width()));\n"
                        "      window.setHeight(Math.max(1, framebuffer.height()));", source, flags=re.S)
    if file.stem == "ExportProgressOverlay":
        source = re.sub(r"   private final int\[\] window(?:Width|Height) = new int\[1\];\n", "", source)
        source = source.replace("GLFW.glfwGetFramebufferSize(window.handle(), this.windowWidth, this.windowHeight);",
                                "var framebuffer = window.queryFramebufferSize();")
        source = source.replace("this.windowWidth[0]", "framebuffer.width()").replace("this.windowHeight[0]", "framebuffer.height()")
    if file.stem == "SnapshotDirtyClientChunkManagerMixin":
        source = source.replace("Ljava/util/Map;Ljava/util/function/Consumer;", "")
        source = source.replace("IILnet/minecraft/network/FriendlyByteBuf;)Lnet/minecraft/world/level/chunk/LevelChunk;",
                                "IILnet/minecraft/network/protocol/game/ClientboundLevelChunkPacketData;)Lnet/minecraft/world/level/chunk/LevelChunk;")
        source = source.replace("FriendlyByteBuf buf, Map<Types, long[]> heightmaps, Consumer<BlockEntityTagOutput> blockEntities,",
                                "ClientboundLevelChunkPacketData data,")
        source = source.replace("ClientboundLevelChunkPacketData.BlockEntityTagOutput;", "ClientboundLevelChunkPacketData;")
        source = re.sub(r"^import (?:java.util.Map|java.util.function.Consumer|net.minecraft.world.level.levelgen.Heightmap.Types);\n", "", source, flags=re.M)
    if file.stem in {"SnapshotDirtyClientPlayNetworkHandlerMixin", "OfflineConnection"}:
        source = re.sub(r"(packet|chunk)\.get([XZ])\(\)", lambda m: f"{m[1]}.{m[2].lower()}()", source)
    if file.stem == "OfflineConnection":
        source = source.replace("spawn.gameType(), spawn.previousGameType()", "spawn.gameType(), spawn.previousGameType().orElse(null)")
    if file.stem in {"Recorder", "UiStateTracker"}:
        source = source.replace("player.swingingArm == InteractionHand.OFF_HAND", "player.isSwinging() && player.getCurrentSwing().hand() == InteractionHand.OFF_HAND")
        source = source.replace("player.swinging ?", "player.isSwinging() ?")
        source = source.replace("player.swingTime", "player.isSwinging() ? Math.round(player.getSwingAnimation(0.0F) * player.getCurrentSwing().durationTicks()) : 0")
    if file.stem == "UiStateDriver":
        source = source.replace("InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);",
                                "InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);")
    if file.stem == "WorldSnapshot":
        source = source.replace("clocks.getTotalTicks(clock)", "clocks.getInstance(clock).totalTicks()")
    file.write_text(source, encoding="utf-8")
