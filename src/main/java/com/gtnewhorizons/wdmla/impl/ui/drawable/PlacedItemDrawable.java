package com.gtnewhorizons.wdmla.impl.ui.drawable;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.gtnewhorizons.wdmla.api.ui.sizer.IArea;

/** Renders DE's placed stacks at inventory-icon size instead of their smaller world-placement size. */
final class PlacedItemDrawable {

    private static final String PLACED_ITEM_TILE =
            "com.brandon3055.draconicevolution.common.tileentities.TilePlacedItem";
    private static final RenderItem RENDERER = new RenderItem() {

        /** Keeps the preview stationary instead of applying dropped-item bobbing. */
        @Override
        public boolean shouldBob() {
            return false;
        }
    };

    /** Prevents construction of the shared placed-item rendering helper. */
    private PlacedItemDrawable() {}

    /** Reads the actual placed stack without requiring Draconic Evolution on the classpath. */
    static ItemStack getPlacedItem(TileEntity tile) {
        if (tile == null) return null;
        for (Class<?> type = tile.getClass(); type != null; type = type.getSuperclass()) {
            if (PLACED_ITEM_TILE.equals(type.getName())) {
                NBTTagCompound data = new NBTTagCompound();
                tile.writeToNBT(data);
                return ItemStack.loadItemStackFromNBT(data.getCompoundTag("Item0"));
            }
        }
        return null;
    }

    /** Draws one rotating, extruded item with its tint, render passes, and custom entity renderer. */
    static void draw(IArea area, ItemStack stack, float rotation) {
        Minecraft mc = Minecraft.getMinecraft();
        ItemStack single = stack.copy();
        single.stackSize = 1;
        EntityItem entity = new EntityItem(mc.theWorld, 0, 0, 0, single);
        entity.hoverStart = 0;
        boolean savedFancyGraphics = mc.gameSettings.fancyGraphics;
        boolean savedRenderInFrame = RenderItem.renderInFrame;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            // Fancy rendering extrudes sprites even when the world's graphics setting is Fast.
            mc.gameSettings.fancyGraphics = true;
            RenderItem.renderInFrame = false;
            RENDERER.setRenderManager(RenderManager.instance);
            GL11.glTranslatef(area.getX() + area.getW() / 2, area.getY() + area.getH() / 2, 100);
            boolean block = stack.getItem() instanceof ItemBlock
                    && RenderBlocks.renderItemIn3d(Block.getBlockFromItem(stack.getItem()).getRenderType());
            // RenderItem scales sprites to 1/2 unit and block meshes to 1/4 unit.
            float scale = Math.min(area.getW(), area.getH()) * (block ? 4 : 2);
            GL11.glScalef(scale, -scale, scale);
            GL11.glRotatef(rotation, 0, 1, 0);
            if (block) {
                GL11.glRotatef(20, 1, 0, 0);
            } else {
                // The dropped sprite's center is 1/8 unit above the entity origin.
                GL11.glTranslatef(0, -0.125f, 0);
            }
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(true);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            GL11.glColor4f(1, 1, 1, 1);
            RenderHelper.enableStandardItemLighting();
            RENDERER.doRender(entity, 0, 0, 0, 0, 0);
        } finally {
            mc.gameSettings.fancyGraphics = savedFancyGraphics;
            RenderItem.renderInFrame = savedRenderInFrame;
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}
