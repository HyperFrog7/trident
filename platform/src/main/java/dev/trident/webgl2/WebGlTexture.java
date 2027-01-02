package dev.trident.webgl2;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.GpuTexture;
import org.teavm.jso.webgl.WebGLTexture;

final class WebGlTexture implements GpuTexture {
    final WebGlDevice device;
    final WebGLTexture handle;
    private final int usage;
    private final GpuFormat format;
    private final int width;
    private final int height;
    private final int depthOrLayers;
    private final int mipLevels;
    private final String label;
    final boolean cubemap;
    int serial;
    private boolean closed;
    private boolean destroyed;
    private int views;

    WebGlTexture(final WebGlDevice device, final int usage, final String label, final GpuFormat format, final int width,
        final int height, final int depthOrLayers, final int mipLevels, final WebGLTexture handle) {
        this.device = device;
        this.usage = usage;
        this.label = label != null ? label : "texture";
        this.format = format;
        this.width = width;
        this.height = height;
        this.depthOrLayers = depthOrLayers;
        this.mipLevels = mipLevels;
        this.handle = handle;
        this.cubemap = (usage & GpuTexture.USAGE_CUBEMAP_COMPATIBLE) != 0;
    }

    @Override
    public int getWidth(final int mipLevel) {
        return width >> mipLevel;
    }

    @Override
    public int getHeight(final int mipLevel) {
        return height >> mipLevel;
    }

    @Override
    public int getDepthOrLayers() {
        return depthOrLayers;
    }

    @Override
    public int getMipLevels() {
        return mipLevels;
    }

    @Override
    public GpuFormat getFormat() {
        return format;
    }

    @Override
    public int usage() {
        return usage;
    }

    @Override
    public String getLabel() {
        return label;
    }

    @Override
    public boolean isClosed() {
        return closed;
    }

    void addView() {
        views++;
    }

    void removeView() {
        views--;
        if (closed && views <= 0) {
            destroy();
        }
    }

    private void destroy() {
        if (!destroyed) {
            destroyed = true;
            device.gl.deleteTexture(handle);
        }
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            if (views <= 0) {
                destroy();
            }
        }
    }
}
