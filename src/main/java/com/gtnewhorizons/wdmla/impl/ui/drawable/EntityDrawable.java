package com.gtnewhorizons.wdmla.impl.ui.drawable;

import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.init.Items;

import org.jetbrains.annotations.NotNull;
import org.lwjgl.opengl.GL11;

import com.gtnewhorizons.wdmla.api.ui.IDrawable;
import com.gtnewhorizons.wdmla.api.ui.sizer.IArea;
import com.gtnewhorizons.wdmla.config.PluginsConfig;
import com.gtnewhorizons.wdmla.overlay.GuiDraw;

public class EntityDrawable implements IDrawable {

    private final @NotNull Entity entity;

    /** Retains the targeted entity for this HUD. */
    public EntityDrawable(@NotNull Entity entity) {
        this.entity = entity;
    }

    /** Uses a static spawn egg sprite when the entity renderer fails. */
    @Override
    public void draw(IArea area) {
        PreviewGuard.ENTITIES.draw(entity.getClass(), () -> PreviewState.draw(() -> model(area)),
                () -> PreviewState.draw(() -> {
                    GL11.glDisable(GL11.GL_LIGHTING);
                    GL11.glDisable(GL11.GL_DEPTH_TEST);
                    GL11.glEnable(GL11.GL_TEXTURE_2D);
                    GL11.glColor4f(1, 1, 1, 1);
                    new IconDrawable(Items.spawn_egg.getIconFromDamage(0), TextureMap.locationItemsTexture).draw(area);
                }));
    }

    /** Restores vanilla renderer globals and entity pose even after a failed custom render. */
    private void model(IArea area) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        float autoScale = Math.max(PluginsConfig.core.defaultEntity.iconDefaultScale, 0.1f)
                / Math.max(0.01f, Math.max(entity.width, entity.height));
        float view = RenderManager.instance.playerViewY;
        float viewX = RenderManager.instance.playerViewX;
        String bossName = BossStatus.bossName;
        int bossTimeout = BossStatus.statusBarTime;
        float bossHealth = BossStatus.healthScale;
        boolean bossHasColorModifier = BossStatus.hasColorModifier;
        float renderTagRange = RendererLivingEntity.NAME_TAG_RANGE;
        float renderTagRangeSneaking = RendererLivingEntity.NAME_TAG_RANGE_SNEAK;
        try {
            if (entity instanceof EntityLiving living) {
                // editing entity custom name directly will trigger DataWatcher
                RendererLivingEntity.NAME_TAG_RANGE = 0;
                RendererLivingEntity.NAME_TAG_RANGE_SNEAK = 0;
                GL11.glTranslatef(area.getX(), area.getY() + area.getH(), 0);
                if (PluginsConfig.core.defaultEntity.iconAutoScale) {
                    GL11.glScalef(autoScale, autoScale, 1.0f);
                }
                float yaw = living.rotationYaw;
                float pitch = living.rotationPitch;
                float offset = living.renderYawOffset;
                float head = living.rotationYawHead;
                float previous = living.prevRotationYawHead;
                try {
                    GuiInventory.func_147046_a(0, 0, (int) area.getW(), 135, 0, living);
                } finally {
                    living.rotationYaw = yaw;
                    living.rotationPitch = pitch;
                    living.renderYawOffset = offset;
                    living.rotationYawHead = head;
                    living.prevRotationYawHead = previous;
                }
            } else {
                // yOffset
                GL11.glTranslatef(area.getX(), (area.getY() + area.getH() - area.getW() / 2), 0);
                if (PluginsConfig.core.defaultEntity.iconAutoScale) {
                    GL11.glScalef(autoScale, autoScale, 1.0f);
                }
                GuiDraw.drawNonLivingEntity(
                        0,
                        0,
                        (int) area.getW(),
                        135 + (entity.ticksExisted * PluginsConfig.core.defaultEntity.rendererRotationSpeed) % 360,
                        -0,
                        entity);
            }
        } finally {
            RenderManager.instance.playerViewY = view;
            RenderManager.instance.playerViewX = viewX;
            RendererLivingEntity.NAME_TAG_RANGE = renderTagRange;
            RendererLivingEntity.NAME_TAG_RANGE_SNEAK = renderTagRangeSneaking;
            BossStatus.bossName = bossName;
            BossStatus.statusBarTime = bossTimeout;
            BossStatus.healthScale = bossHealth;
            BossStatus.hasColorModifier = bossHasColorModifier;
        }
    }
}
