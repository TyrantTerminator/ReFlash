"""26.1.2 injection target changes for ReFlash's replay engine."""

import re

HUD_METHODS = (
    "ItemHotbar", "SelectedItemName", "PlayerHealth", "VehicleHealth",
    "HotbarAndDecorations", "Crosshair", "Chat", "BossOverlay", "Effects",
    "Title", "OverlayMessage", "ScoreboardSidebar", "ExperienceLevel",
)

def migrate_hooks(file, text):
    if file.stem == "ExportClientMixin":
        text = text.replace("advanceTime(JZ)I", "advanceGameTime(J)I").replace('method = "resizeDisplay"', 'method = "resizeGui"')
        text = text.replace("import com.llamalad7.mixinextras.injector.ModifyReturnValue;",
                            "import com.llamalad7.mixinextras.injector.ModifyReturnValue;\nimport com.llamalad7.mixinextras.injector.v2.WrapWithCondition;")
        text = re.sub(r'(method = )"runTick"(?=,\s*at = @At\(value = "INVOKE", target = "(?:Lnet/minecraft/client/renderer/GameRenderer;render|Lcom/mojang/blaze3d/platform/FramerateLimitTracker;))',
                      r'\1"renderFrame"', text)
        text = re.sub(r'(momenton\$export(?:RenderStart|Frame)\()boolean tick, ', r'\1', text)
        close = text.rfind("}")
        text = text[:close] + """
   @ModifyArg(method = "renderFrame", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/client/renderer/GameRenderer;update(Lnet/minecraft/client/DeltaTracker;Z)V"))
   private DeltaTracker momenton$exportUpdateCounter(DeltaTracker counter) {
      return ExportSession.counter(counter);
   }

   @ModifyArg(method = "renderFrame", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/client/renderer/GameRenderer;extract(Lnet/minecraft/client/DeltaTracker;Z)V"))
   private DeltaTracker momenton$exportExtractionCounter(DeltaTracker counter) {
      return ExportSession.counter(counter);
   }

   @WrapWithCondition(method = "pauseIfInactive", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/client/Minecraft;pauseGame(Z)V"))
   private boolean momenton$suppressInactivePause(Minecraft client, boolean pauseMenu) {
      return !ExportSession.isExporting();
   }
""" + text[close:]
        return text
    if file.stem == "CameraMixin":
        text = text.replace('method = "setup"', 'method = "update"')
        text = re.sub(
            r"Level area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickProgress, CallbackInfo info",
            "net.minecraft.client.DeltaTracker deltaTracker, CallbackInfo info", text)
        text = text.replace("      PovDriver.driveLook(focusedEntity, tickProgress);",
            """      Camera camera = (Camera)(Object)this;
      if (camera.entity() != null) {
         PovDriver.driveLook(camera.entity(), camera.getCameraEntityPartialTicks(deltaTracker));
      }""")
        text = text.replace('@Inject(method = "update", at = @At("TAIL"))',
            '@Inject(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;calculateFov(F)F"))')
        text = text.replace("PovDriver.pose(tickProgress)",
            "PovDriver.pose(((Camera)(Object)this).getCameraEntityPartialTicks(deltaTracker))")
        return text
    if file.stem == "Recorder":
        return text.replace("((GameRendererInvoker)client.gameRenderer).callGetFov(camera, tickProgress, true)", "camera.getFov()").replace(
            "import com.relapzz.momenton.mixin.client.GameRendererInvoker;\n", "")
    if file.stem == "FovMixin":
        return """package com.relapzz.momenton.mixin.client.playback;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.relapzz.momenton.playback.PovDriver;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Camera.class, priority = 1500)
public class FovMixin {
    @ModifyExpressionValue(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;calculateFov(F)F"))
    private float momenton$recordedFov(float fov, @Local(argsOnly = true) DeltaTracker tracker) {
        Camera camera = (Camera)(Object)this;
        return PovDriver.fov(camera.getCameraEntityPartialTicks(tracker), fov);
    }
}
"""
    if file.stem == "ExportGameRendererAccessor":
        return re.sub(r'(?m)^\s*@Accessor\("guiRenderState"\)\s+GuiRenderState momenton\$guiState\(\);\n', "\n", text)
    if file.stem == "ExportProgressOverlay":
        return text.replace("renderer.momenton$guiState()", "this.client.gameRenderer.getGameRenderState().guiRenderState")
    if file.stem == "ReFlashMenuTimeline":
        return text.replace('.getName().equals("drawString")', '.getName().equals("text")')
    if file.stem == "ExportGameRendererMixin":
        start = text.index("   @ModifyExpressionValue(")
        end = text.index("   @WrapWithCondition(", start)
        text = text[:start] + text[end:]
        text = text.replace("import com.llamalad7.mixinextras.injector.ModifyExpressionValue;\n", "")
        text = text.replace("ToastManager;render(", "ToastManager;extractRenderState(")
        text = text.replace("Screen;renderWithTooltipAndSubtitles(", "Screen;extractRenderStateWithTooltipAndSubtitles(")
        return re.sub(r'(@(?:WrapWithCondition|WrapOperation)\(\s+method = )"render\(Lnet/minecraft/client/DeltaTracker;Z\)V"',
                      r'\1"extractGui"', text)
    if file.stem == "ScreenCursorMixin":
        return text.replace('method = "render(Lnet/minecraft/client/DeltaTracker;Z)V"', 'method = "extractGui"')
    if file.stem == "SoundEngineMixin":
        return (text.replace("openDeviceOrFallback(Ljava/lang/String;)J", "openDeviceOrFallback(Ljava/lang/String;Ljava/lang/String;)J")
                .replace("String deviceSpecifier, Operation<Long> original", "String deviceSpecifier, String fallbackDevice, Operation<Long> original")
                .replace("original.call(new Object[]{deviceSpecifier})", "original.call(deviceSpecifier, fallbackDevice)"))
    if file.stem == "InGameHudMixin":
        for method in HUD_METHODS:
            text = text.replace("render" + method, "extract" + method)
        return text.replace("ContextualBarRenderer;render(", "ContextualBarRenderer;extractRenderState(")
    return text
