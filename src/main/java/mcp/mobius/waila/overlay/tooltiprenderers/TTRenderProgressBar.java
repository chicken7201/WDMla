package mcp.mobius.waila.overlay.tooltiprenderers;

import java.awt.Dimension;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;

import mcp.mobius.waila.api.IWailaCommonAccessor;
import mcp.mobius.waila.api.IWailaTooltipRenderer;
import mcp.mobius.waila.api.SpecialChars;
import mcp.mobius.waila.overlay.DisplayUtil;

public class TTRenderProgressBar implements IWailaTooltipRenderer {

    Minecraft mc = Minecraft.getMinecraft();
    ResourceLocation texture = new ResourceLocation("waila", "textures/sprites.png");

    @Override
    // Measures the area reserved by this legacy renderer.
    public Dimension getSize(String[] params, IWailaCommonAccessor accessor) {
        return new Dimension(32, 16);
    }

    @Override
    // Draws the legacy foreground in its current coordinate space.
    public void draw(String[] params, IWailaCommonAccessor accessor) {
        int currentValue = Integer.parseInt(params[0]);
        int maxValue = Integer.parseInt(params[1]);

        int progress = (currentValue * 28) / maxValue;

        this.mc.getTextureManager().bindTexture(texture);

        DisplayUtil.drawTexturedModalRect(4, 0, 4, 16, 28, 16, 28, 16);
        DisplayUtil.drawTexturedModalRect(4, 0, 4, 0, progress + 1, 16, progress + 1, 16);

    }

    // Encodes a legacy progress renderer token.
    public static String create(int currentValue, int maxValue) {
        return SpecialChars.getRenderString("waila.progress", String.valueOf(currentValue), String.valueOf(maxValue));
    }

}
