package com.gtnewhorizons.wdmla.wailacompat;

import java.lang.reflect.Field;

import com.gtnewhorizons.wdmla.config.General;
import com.gtnewhorizons.wdmla.impl.ui.component.RootComponent;

import cpw.mods.fml.common.Loader;
import mcp.mobius.waila.Waila;

/** Keeps optional ChromaticTooltips classes out of the normal client and dedicated-server loading paths. */
public final class ChromaticTooltipsBridge {

    private static boolean failed;
    private static Field compatEnabled;

    /** Prevents construction of the optional integration entry point. */
    private ChromaticTooltipsBridge() {}

    /** Draws the native component tree once, or leaves rendering to WDMla when unavailable or disabled. */
    public static boolean render(RootComponent root) {
        if (failed || !General.chromaticTooltips || !Loader.isModLoaded("chromatictooltips")) return false;
        try {
            if (Loader.isModLoaded("chromatictooltipscompat")) {
                if (compatEnabled == null) compatEnabled = Class
                        .forName("com.slprime.chromatictooltipscompat.CompatConfig").getField("wailaEnabled");
                if (!compatEnabled.getBoolean(null)) return false;
            }
            return NativeChromaticTooltip.render(root);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            failed = true;
            Waila.log.error("ChromaticTooltips integration unavailable; using the WDMla theme", e);
            return false;
        }
    }

    /** Releases cached component trees when the HUD closes, without loading absent optional classes. */
    public static void clear() {
        if (!failed && Loader.isModLoaded("chromatictooltips")) {
            try {
                NativeChromaticTooltip.clear();
            } catch (LinkageError e) {
                failed = true;
                Waila.log.error("ChromaticTooltips API unavailable; using the WDMla theme", e);
            }
        }
    }
}
