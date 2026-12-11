package com.gtnewhorizons.wdmla.wailacompat;

import java.awt.Dimension;
import java.util.Collections;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraftforge.common.config.Configuration;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.gtnewhorizons.wdmla.impl.ui.component.RootComponent;
import com.gtnewhorizons.wdmla.impl.ui.drawable.BreakProgressDrawable;
import com.gtnewhorizons.wdmla.impl.ui.sizer.Area;
import com.gtnewhorizons.wdmla.util.GLStateHelper;
import com.slprime.chromatictooltips.TooltipHandler;
import com.slprime.chromatictooltips.api.ITooltipComponent;
import com.slprime.chromatictooltips.api.TooltipContext;
import com.slprime.chromatictooltips.api.TooltipRequest;
import com.slprime.chromatictooltips.api.TooltipTarget;

import mcp.mobius.waila.api.impl.ConfigHandler;
import mcp.mobius.waila.overlay.OverlayConfig;
import mcp.mobius.waila.overlay.OverlayRenderer;
import mcp.mobius.waila.utils.Constants;

/** Adapts the complete native tree, including 3D icons and bars, without converting it back to Waila strings. */
final class NativeChromaticTooltip {

    private static final TooltipRequest REQUEST = new TooltipRequest("waila", TooltipTarget.EMPTY, null, null);
    private static TooltipContext context;
    private static RootComponent previousRoot;
    private static boolean listening;

    /** Prevents construction of the renderer adapter. */
    private NativeChromaticTooltip() {}

    /** Forgets themed layout after resource reloads, screen changes, and world disconnects. */
    static void clear() {
        context = null;
        previousRoot = null;
    }

    /** Renders one themed HUD at the configured Waila position and scale. */
    static boolean render(RootComponent root) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!listening && mc.getResourceManager() instanceof IReloadableResourceManager manager) {
            manager.registerReloadListener(resources -> clear());
            listening = true;
        }
        ScaledResolution screen = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        if (root != previousRoot || context == null || context.getScaleFactor() != screen.getScaleFactor()) {
            previousRoot = root;
            context = context == null ? new TooltipContext(REQUEST, TooltipHandler.getRendererFor(REQUEST))
                    : new TooltipContext(REQUEST, context);
            context.setScaleFactor(screen.getScaleFactor());
            context.addSection("body", Collections.singletonList(new NativeComponent(root)));
        }
        Dimension size = context.getTooltipSize();
        if (size == null) return false;
        int posX = ConfigHandler.instance().getConfig(Configuration.CATEGORY_GENERAL, Constants.CFG_WAILA_POSX, 0);
        int posY = ConfigHandler.instance().getConfig(Configuration.CATEGORY_GENERAL, Constants.CFG_WAILA_POSY, 0);
        float scale = OverlayConfig.scale;
        int x = (int) ((screen.getScaledWidth() / scale - size.width - 1) * posX / 10000);
        int y = (int) ((screen.getScaledHeight() / scale - size.height - 1) * posY / 10000);
        if (!OverlayRenderer.beginBox("ChromaticTooltips", x, y, size.width, size.height)) return true;
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            GL11.glScalef(scale, scale, 1);
            context.drawAt(x, y);
            BreakProgressDrawable.INSTANCE.draw(new Area(x, y, size.width, size.height));
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
            OverlayRenderer.endBox();
        }
        return true;
    }

    /** Carries native measurements and rendering into a ChromaticTooltips body section. */
    private static final class NativeComponent implements ITooltipComponent {

        private final RootComponent root;

        /** Retains the already assembled native component tree. */
        private NativeComponent(RootComponent root) {
            this.root = root;
        }

        /** Reserves the full native tree width. */
        @Override
        public int getWidth() {
            return (int) Math.ceil(root.getWidth());
        }

        /** Reserves the full native tree height. */
        @Override
        public int getHeight() {
            return (int) Math.ceil(root.getHeight());
        }

        /** Leaves inter-section spacing to the theme. */
        @Override
        public int getSpacing() {
            return 0;
        }

        /** Draws native foreground only, with no second background or legacy overlay call. */
        @Override
        public void draw(int x, int y, int availableWidth, TooltipContext tooltipContext) {
            GL11.glPushMatrix();
            GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
            GLStateHelper.save();
            try {
                GL11.glDisable(GL12.GL_RESCALE_NORMAL);
                RenderHelper.disableStandardItemLighting();
                GL11.glDisable(GL11.GL_LIGHTING);
                GL11.glDisable(GL11.GL_DEPTH_TEST);
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                root.tick(x, y);
            } finally {
                GLStateHelper.load();
                GL11.glPopAttrib();
                GL11.glPopMatrix();
            }
        }
    }
}
