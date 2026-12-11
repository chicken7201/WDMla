package mcp.mobius.waila.overlay.tooltiprenderers;

/** Preserves the legacy text renderer constructor using Minecraft's active font, as used by native WDMla. */
@Deprecated
public class TTRenderTrueTyper extends TTRenderString {

    /** Measures and draws legacy custom-font text through the active Minecraft font. */
    public TTRenderTrueTyper(String text) {
        super(text);
    }
}
