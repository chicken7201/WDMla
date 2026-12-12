package com.gtnewhorizons.wdmla.impl.ui.drawable;

import static org.lwjgl.opengl.GL11.*;

import java.lang.reflect.Method;
import java.nio.FloatBuffer;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.ARBFramebufferObject;
import org.lwjgl.opengl.ContextCapabilities;
import org.lwjgl.opengl.EXTFramebufferObject;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GLContext;

import cpw.mods.fml.relauncher.ReflectionHelper;

/** Saves the caller's actual framebuffer and transforms, including a nested GUI or shader pass. */
final class PreviewState {
    private static Method flush = findFlush();
    private static final PreviewState INSTANCE = new PreviewState();
    private final FloatBuffer model = BufferUtils.createFloatBuffer(16);
    private final FloatBuffer projection = BufferUtils.createFloatBuffer(16);
    private final FloatBuffer texture = BufferUtils.createFloatBuffer(16);
    private final FloatBuffer lightmap = BufferUtils.createFloatBuffer(16);
    private boolean active;

    /** Resolves only the optional deferred text flush, never ending an outer font batch. */
    private static Method findFlush() {
        try {
            return Class.forName("com.gtnewhorizons.angelica.client.font.BatchingFontRenderer", false,
                    PreviewState.class.getClassLoader()).getMethod("flushDeferredText");
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    /** Finishes deferred text before switching the viewport or framebuffer. */
    private static void flushText() {
        if (flush == null) return;
        try {
            flush.invoke(null);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            flush = null;
        }
    }

    /** Keeps recursive TESRs from overwriting the shared matrix buffers. */
    static void draw(Runnable render) {
        if (INSTANCE.active) return;
        INSTANCE.active = true;
        try {
            flushText();
            INSTANCE.render(render);
        } finally {
            INSTANCE.active = false;
        }
    }

    /** Protects fixed-function, shader, framebuffer and lightmap state across mod callbacks. */
    private void render(Runnable render) {
        ContextCapabilities caps = GLContext.getCapabilities();
        boolean split = caps.OpenGL30 || caps.GL_ARB_framebuffer_object;
        boolean fbo = split || caps.GL_EXT_framebuffer_object;
        int draw = fbo ? glGetInteger(GL30.GL_FRAMEBUFFER_BINDING) : 0;
        int read = split ? glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING) : 0;
        int buffer = fbo ? glGetInteger(GL30.GL_RENDERBUFFER_BINDING) : 0;
        int program = caps.OpenGL20 ? glGetInteger(GL20.GL_CURRENT_PROGRAM) : 0;
        int mode = glGetInteger(GL_MATRIX_MODE);
        int unit = glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        float lightX = OpenGlHelper.lastBrightnessX;
        float lightY = OpenGlHelper.lastBrightnessY;
        int attributes = glGetInteger(GL_ATTRIB_STACK_DEPTH);
        int client = glGetInteger(GL_CLIENT_ATTRIB_STACK_DEPTH);
        int modelDepth = save(model, GL_MODELVIEW_MATRIX, GL_MODELVIEW_STACK_DEPTH);
        int projectionDepth = save(projection, GL_PROJECTION_MATRIX, GL_PROJECTION_STACK_DEPTH);
        OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        int lightDepth = save(lightmap, GL_TEXTURE_MATRIX, GL_TEXTURE_STACK_DEPTH);
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        int textureDepth = save(texture, GL_TEXTURE_MATRIX, GL_TEXTURE_STACK_DEPTH);
        OpenGlHelper.setActiveTexture(unit);
        glPushAttrib(GL_ALL_ATTRIB_BITS);
        glPushClientAttrib(GL_ALL_CLIENT_ATTRIB_BITS);
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        glMatrixMode(GL_MODELVIEW);
        boolean completed = false;
        try {
            render.run();
            completed = true;
        } finally {
            if (!completed) discardIncompleteBatch();
            flushText();
            if (fbo && (glGetInteger(GL30.GL_FRAMEBUFFER_BINDING) != draw
                    || split && glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING) != read
                    || glGetInteger(GL30.GL_RENDERBUFFER_BINDING) != buffer)) {
                restoreFramebuffer(caps, draw, read, buffer);
            }
            if (caps.OpenGL20 && glGetInteger(GL20.GL_CURRENT_PROGRAM) != program) GL20.glUseProgram(program);
            for (int i = glGetInteger(GL_CLIENT_ATTRIB_STACK_DEPTH); i > client; i--) glPopClientAttrib();
            for (int i = glGetInteger(GL_ATTRIB_STACK_DEPTH); i > attributes; i--) glPopAttrib();
            restore(model, GL_MODELVIEW, GL_MODELVIEW_STACK_DEPTH, modelDepth);
            restore(projection, GL_PROJECTION, GL_PROJECTION_STACK_DEPTH, projectionDepth);
            OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
            restore(lightmap, GL_TEXTURE, GL_TEXTURE_STACK_DEPTH, lightDepth);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            restore(texture, GL_TEXTURE, GL_TEXTURE_STACK_DEPTH, textureDepth);
            OpenGlHelper.setActiveTexture(unit);
            glMatrixMode(mode);
        }
    }

    /** Reads a matrix without consuming another slot on shallow texture/projection stacks. */
    private static int save(FloatBuffer values, int matrix, int depth) {
        values.clear();
        glGetFloat(matrix, values);
        return glGetInteger(depth);
    }

    /** Unwinds leaked pushes before restoring the original matrix. */
    private static void restore(FloatBuffer values, int mode, int depth, int original) {
        glMatrixMode(mode);
        int current = glGetInteger(depth);
        for (int i = current; i > original; i--) glPopMatrix();
        for (int i = current; i < original; i++) glPushMatrix();
        glLoadMatrix(values);
    }

    /** Restores draw and read targets separately where supported. */
    private static void restoreFramebuffer(ContextCapabilities caps, int draw, int read, int buffer) {
        if (caps.OpenGL30) {
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
            GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, buffer);
        } else if (caps.GL_ARB_framebuffer_object) {
            ARBFramebufferObject.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
            ARBFramebufferObject.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
            ARBFramebufferObject.glBindRenderbuffer(GL30.GL_RENDERBUFFER, buffer);
        } else {
            EXTFramebufferObject.glBindFramebufferEXT(GL30.GL_FRAMEBUFFER, draw);
            EXTFramebufferObject.glBindRenderbufferEXT(GL30.GL_RENDERBUFFER, buffer);
        }
    }

    /** Discards an interrupted TESR batch without submitting its incomplete geometry. */
    private static void discardIncompleteBatch() {
        Tessellator tessellator = Tessellator.instance;
        tessellator.setTranslation(0, 0, 0);
        try {
            ReflectionHelper.findField(Tessellator.class, "isDrawing", "field_78415_z").setBoolean(tessellator, false);
        } catch (IllegalAccessException | RuntimeException ignored) {
            // Replacement tessellators may own their batching state.
        }
    }
}
