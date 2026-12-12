package com.gtnewhorizons.wdmla.impl.ui.drawable;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizons.wdmla.api.ui.IDrawable;
import com.gtnewhorizons.wdmla.api.ui.sizer.IArea;
import com.gtnewhorizons.wdmla.config.PluginsConfig;
import com.gtnewhorizons.wdmla.overlay.GuiBlockDraw;

import mcp.mobius.waila.overlay.OverlayConfig;

public class BlockDrawable implements IDrawable {

    private static final float SIZE_MULTIPLIER = 1.5f;

    protected static float rotationPitch = 30f;

    private final int blockX;
    private final int blockY;
    private final int blockZ;

    /** Stores the world coordinates rendered by this block model component. */
    public BlockDrawable(int blockX, int blockY, int blockZ) {
        this.blockX = blockX;
        this.blockY = blockY;
        this.blockZ = blockZ;
    }

    /** Advances the shared block-model rotation for one actively targeted client tick. */
    public static void advanceRotation() {
        rotationPitch += PluginsConfig.core.defaultBlock.rendererRotationSpeed;
    }

    /** Renders the selected world block using the rotation accumulated only while targeting blocks. */
    @Override
    public void draw(IArea area) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) return;
        Block block = mc.theWorld.getBlock(blockX, blockY, blockZ);
        int meta = mc.theWorld.getBlockMetadata(blockX, blockY, blockZ);
        String key = Block.getIdFromBlock(block) + ":" + meta;
        PreviewGuard.BLOCKS.draw(key, () -> PreviewState.draw(() -> model(area, mc)),
                () -> PreviewState.draw(() -> sprite(area, block, meta)));
    }

    /** Draws an atlas face without re-entering an item renderer or TESR. */
    private static void sprite(IArea area, Block block, int meta) {
        IIcon icon;
        try {
            icon = block.getIcon(2, meta);
        } catch (RuntimeException | LinkageError ignored) {
            icon = null;
        }
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
        new IconDrawable(icon == null ? Blocks.stone.getIcon(2, 0) : icon, TextureMap.locationBlocksTexture).draw(area);
    }

    /** Renders the placed item or world block in the protected preview pass. */
    private void model(IArea area, Minecraft mc) {
        ItemStack placedItem = PlacedItemDrawable.getPlacedItem(mc.theWorld.getTileEntity(blockX, blockY, blockZ));
        if (placedItem != null) {
            PlacedItemDrawable.draw(area, placedItem, rotationPitch);
            return;
        }
        // custom viewport is unaffected by GLScalef
        GuiBlockDraw.drawWorldBlock(
                (int) ((area.getX() - area.getW() * (SIZE_MULTIPLIER - 1) / 2) * OverlayConfig.scale),
                (int) ((area.getY() - area.getH() * (SIZE_MULTIPLIER - 1) / 2) * OverlayConfig.scale),
                (int) (area.getW() * OverlayConfig.scale * SIZE_MULTIPLIER),
                (int) (area.getH() * OverlayConfig.scale * SIZE_MULTIPLIER),
                blockX,
                blockY,
                blockZ,
                30f,
                rotationPitch);
    }
}
