package dev.reflash.client;

import com.relapzz.momenton.export.ExportSession;
import net.minecraft.class_310;
import net.minecraft.class_332;

public final class ReplayMenuRender91 {
    private ReplayMenuRender91() {}

    public static void renderAfterScreen(class_332 draw) {
        if (ExportSession.isExporting()) ReFlashMenuTimeline.renderOverlay(draw);
    }

    static void renderHud(class_332 draw) {
        // With an export screen present the screen hook renders on top of it.
        if (!ExportSession.isExporting() || class_310.method_1551().field_1755 == null) {
            ReFlashMenuTimeline.renderOverlay(draw);
        }
    }
}
