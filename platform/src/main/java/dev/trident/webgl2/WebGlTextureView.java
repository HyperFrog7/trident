package dev.trident.webgl2;

import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;

final class WebGlTextureView implements GpuTextureView {
    int serial;
    private final WebGlTexture texture;
    private final int baseMipLevel;
    private final int mipLevels;
    private boolean closed;

    WebGlTextureView(final WebGlTexture texture, final int baseMipLevel, final int mipLevels) {
        this.texture = texture;
        this.baseMipLevel = baseMipLevel;
        this.mipLevels = mipLevels;
        texture.addView();
    }

    @Override
    public boolean isClosed() {
        return closed;
    }

    @Override
    public GpuTexture texture() {
        return texture;
    }

    WebGlTexture webGlTexture() {
        return texture;
    }

    @Override
    public int baseMipLevel() {
        return baseMipLevel;
    }

    @Override
    public int mipLevels() {
        return mipLevels;
    }

    @Override
    public int getWidth(final int mipLevel) {
        return texture.getWidth(mipLevel + baseMipLevel);
    }

    @Override
    public int getHeight(final int mipLevel) {
        return texture.getHeight(mipLevel + baseMipLevel);
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            texture.removeView();
        }
    }
}
