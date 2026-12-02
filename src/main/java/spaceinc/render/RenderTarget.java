package spaceinc.render;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL30.*;

/** An off-screen HDR image that can be drawn into and then sampled as a texture. */
final class RenderTarget {
    private final boolean hasDepth;
    private int fbo;
    private int texture;
    private int depthBuffer;
    private int width;
    private int height;

    RenderTarget(boolean hasDepth) {
        this.hasDepth = hasDepth;
    }

    /** Starts drawing into the image, creating it again first if the size has changed. */
    void bind(int newWidth, int newHeight) {
        if (fbo == 0 || newWidth != width || newHeight != height) create(newWidth, newHeight);
        glBindFramebuffer(GL_FRAMEBUFFER, fbo);
        glViewport(0, 0, width, height);
    }

    int texture() {
        return texture;
    }

    private void create(int newWidth, int newHeight) {
        dispose();
        width = newWidth;
        height = newHeight;
        fbo = glGenFramebuffers();
        glBindFramebuffer(GL_FRAMEBUFFER, fbo);

        texture = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, texture);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA16F, width, height, 0, GL_RGBA, GL_FLOAT, 0L);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, texture, 0);

        if (hasDepth) {
            depthBuffer = glGenRenderbuffers();
            glBindRenderbuffer(GL_RENDERBUFFER, depthBuffer);
            glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH24_STENCIL8, width, height);
            glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_STENCIL_ATTACHMENT, GL_RENDERBUFFER, depthBuffer);
        }
    }

    void dispose() {
        if (fbo == 0) return;
        glDeleteFramebuffers(fbo);
        glDeleteTextures(texture);
        if (hasDepth) glDeleteRenderbuffers(depthBuffer);
        fbo = 0;
    }
}
