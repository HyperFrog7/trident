package dev.trident.webgl2;

import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import java.util.OptionalDouble;
import org.teavm.jso.webgl.WebGLSampler;

final class WebGlSampler implements GpuSampler {
    private final WebGlDevice device;
    final WebGLSampler handle;
    private final AddressMode addressModeU;
    private final AddressMode addressModeV;
    private final FilterMode minFilter;
    private final FilterMode magFilter;
    private final int maxAnisotropy;
    private final OptionalDouble maxLod;
    private boolean closed;

    WebGlSampler(final WebGlDevice device, final AddressMode addressModeU, final AddressMode addressModeV,
        final FilterMode minFilter, final FilterMode magFilter, final int maxAnisotropy, final OptionalDouble maxLod) {
        this.device = device;
        this.addressModeU = addressModeU;
        this.addressModeV = addressModeV;
        this.minFilter = minFilter;
        this.magFilter = magFilter;
        this.maxAnisotropy = maxAnisotropy;
        this.maxLod = maxLod;
        this.handle = device.gl.createSampler();
        device.gl.samplerParameteri(handle, GlConst.TEXTURE_WRAP_S, GlConst.toGl(addressModeU));
        device.gl.samplerParameteri(handle, GlConst.TEXTURE_WRAP_T, GlConst.toGl(addressModeV));
        if (maxAnisotropy > 1 && device.anisotropicFiltering != 0) {
            device.gl.samplerParameterf(handle, device.anisotropicFiltering, maxAnisotropy);
        }
        device.gl.samplerParameteri(handle, GlConst.TEXTURE_MIN_FILTER,
            minFilter == FilterMode.NEAREST ? GlConst.NEAREST_MIPMAP_LINEAR : GlConst.LINEAR_MIPMAP_LINEAR);
        device.gl.samplerParameteri(handle, GlConst.TEXTURE_MAG_FILTER,
            magFilter == FilterMode.NEAREST ? GlConst.NEAREST : GlConst.LINEAR);
        if (maxLod.isPresent()) {
            device.gl.samplerParameterf(handle, GlConst.TEXTURE_MAX_LOD, (float) maxLod.getAsDouble());
        }
    }

    void configureMipLevels(final int mipLevels) {
        int minFilterGl = mipLevels <= 1
            ? (minFilter == FilterMode.NEAREST ? GlConst.NEAREST : GlConst.LINEAR)
            : (minFilter == FilterMode.NEAREST ? GlConst.NEAREST_MIPMAP_LINEAR : GlConst.LINEAR_MIPMAP_LINEAR);
        device.gl.samplerParameteri(handle, GlConst.TEXTURE_MIN_FILTER, minFilterGl);
    }

    @Override
    public AddressMode getAddressModeU() {
        return addressModeU;
    }

    @Override
    public AddressMode getAddressModeV() {
        return addressModeV;
    }

    @Override
    public FilterMode getMinFilter() {
        return minFilter;
    }

    @Override
    public FilterMode getMagFilter() {
        return magFilter;
    }

    @Override
    public int getMaxAnisotropy() {
        return maxAnisotropy;
    }

    @Override
    public OptionalDouble getMaxLod() {
        return maxLod;
    }

    @Override
    public boolean isClosed() {
        return closed;
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            device.gl.deleteSampler(handle);
        }
    }
}
