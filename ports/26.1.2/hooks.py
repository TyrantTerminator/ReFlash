"""26.1.2 injection target changes for ReFlash's replay engine."""

import re

HUD_METHODS = (
    "ItemHotbar", "SelectedItemName", "PlayerHealth", "VehicleHealth",
    "HotbarAndDecorations", "Crosshair", "Chat", "BossOverlay", "Effects",
    "Title", "OverlayMessage", "ScoreboardSidebar", "ExperienceLevel",
)

def migrate_hooks(file, text):
    if file.stem == "ExportClientMixin":
        return text.replace("advanceTime(JZ)I", "advanceGameTime(J)I").replace('method = "resizeDisplay"', 'method = "resizeGui"')
    if file.stem == "CameraMixin":
        text = text.replace('method = "setup"', 'method = "update"')
        text = re.sub(
            r"Level area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickProgress, CallbackInfo info",
            "net.minecraft.client.DeltaTracker deltaTracker, CallbackInfo info", text)
        text = text.replace("      PovDriver.driveLook(focusedEntity, tickProgress);",
            """      Camera camera = (Camera)(Object)this;
      PovDriver.driveLook(camera.entity(), camera.getCameraEntityPartialTicks(deltaTracker));""")
        text = text.replace("PovDriver.pose(tickProgress)",
            "PovDriver.pose(((Camera)(Object)this).getCameraEntityPartialTicks(deltaTracker))")
        return text
    if file.stem == "Recorder":
        return text.replace("((GameRendererInvoker)client.gameRenderer).callGetFov(camera, tickProgress, true)", "camera.getFov()").replace(
            "import com.relapzz.momenton.mixin.client.GameRendererInvoker;\n", "")
    if file.stem == "FovMixin":
        return """package com.relapzz.momenton.mixin.client.playback;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.relapzz.momenton.playback.PovDriver;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Camera.class, priority = 1500)
public class FovMixin {
    @ModifyReturnValue(method = "getFov", at = @At("RETURN"))
    private float momenton$recordedFov(float fov) {
        Camera camera = (Camera)(Object)this;
        return PovDriver.fov(camera.getCameraEntityPartialTicks(Minecraft.getInstance().getDeltaTracker()), fov);
    }
}
"""
    if file.stem == "ExportGameRendererAccessor":
        return re.sub(r'(?m)^\s*@Accessor\("guiRenderState"\)\s+GuiRenderState momenton\$guiState\(\);\n', "\n", text)
    if file.stem == "ExportProgressOverlay":
        return text.replace("renderer.momenton$guiState()", "this.client.gameRenderer.getGameRenderState().guiRenderState")
    if file.stem == "ExportGameRendererMixin":
        text = text.replace(
            'target = "Lnet/minecraft/client/Minecraft;isWindowActive()Z"))',
            'target = "Lnet/minecraft/client/Minecraft;isWindowActive()Z"), require = 0)')
        text = text.replace("ToastManager;render(", "ToastManager;extractRenderState(")
        text = text.replace("Screen;renderWithTooltipAndSubtitles(", "Screen;extractRenderStateWithTooltipAndSubtitles(")
        return re.sub(r'(@(?:WrapWithCondition|WrapOperation)\(\s+method = )"render\(Lnet/minecraft/client/DeltaTracker;Z\)V"',
                      r'\1"extractGui"', text)
    if file.stem == "SoundEngineMixin":
        return (text.replace("openDeviceOrFallback(Ljava/lang/String;)J", "openDeviceOrFallback(Ljava/lang/String;Ljava/lang/String;)J")
                .replace("String deviceSpecifier, Operation<Long> original", "String deviceSpecifier, String fallbackDevice, Operation<Long> original")
                .replace("original.call(new Object[]{deviceSpecifier})", "original.call(deviceSpecifier, fallbackDevice)"))
    if file.stem == "InGameHudMixin":
        for method in HUD_METHODS:
            text = text.replace("render" + method, "extract" + method)
        return text.replace("ContextualBarRenderer;render(", "ContextualBarRenderer;extractRenderState(")
    return text
