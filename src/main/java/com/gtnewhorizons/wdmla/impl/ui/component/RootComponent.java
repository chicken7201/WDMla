package com.gtnewhorizons.wdmla.impl.ui.component;

import net.minecraft.util.ResourceLocation;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizons.wdmla.api.Identifiers;
import com.gtnewhorizons.wdmla.api.ui.IDrawable;
import com.gtnewhorizons.wdmla.api.ui.ITooltip;
import com.gtnewhorizons.wdmla.impl.ui.drawable.BackgroundDrawable;
import com.gtnewhorizons.wdmla.impl.ui.drawable.BreakProgressDrawable;
import com.gtnewhorizons.wdmla.impl.ui.sizer.Area;
import com.gtnewhorizons.wdmla.impl.ui.sizer.Size;
import com.gtnewhorizons.wdmla.impl.ui.value.HUDRenderArea;
import com.gtnewhorizons.wdmla.util.GLStateHelper;
import com.gtnewhorizons.wdmla.wailacompat.ChromaticTooltipsBridge;

import mcp.mobius.waila.overlay.OverlayRenderer;
import mcp.mobius.waila.utils.WailaExceptionHandler;

public final class RootComponent extends VPanelComponent {

    private final @NotNull IDrawable background = new BackgroundDrawable();
    private final @NotNull IDrawable breakProgress = BreakProgressDrawable.INSTANCE;

    /** Creates the native HUD root and assigns its reserved tag. */
    public RootComponent() {
        super();
        tagInternal();
    }

    /** Draws exactly one HUD using the optional Chromatic theme or the configured native background. */
    public void renderHUD() {

        if (ChromaticTooltipsBridge.render(this)) return;

        Area bgArea = new HUDRenderArea(new Size(getWidth(), getHeight())).computeBackground();
        if (!OverlayRenderer.beginBox("WDMla", (int) bgArea.getX(), (int) bgArea.getY(),
                (int) Math.ceil(bgArea.getW()), (int) Math.ceil(bgArea.getH()))) return;
        try {
            GLStateHelper.prepareBGDraw();
            try {
                background.draw(bgArea);
                breakProgress.draw(bgArea);

                GLStateHelper.prepareFGDraw();

                Area fgArea = new HUDRenderArea(new Size(getWidth(), getHeight())).computeForeground();
                tick(fgArea.getX(), fgArea.getY());
            } finally {
                GLStateHelper.endDraw();
            }
        } finally {
            OverlayRenderer.endBox();
        }
    }

    /** Rejects attempts to replace the root's reserved tag. */
    @Override
    public ITooltip tag(ResourceLocation tag) {
        WailaExceptionHandler.handleErr(
                new IllegalArgumentException("RootComponent tag cannot be replaced!"),
                RootComponent.class.getName(),
                null);
        return null;
    }

    /** Assigns the reserved root tag during construction. */
    private void tagInternal() {
        super.tag(Identifiers.ROOT);
    }
}
