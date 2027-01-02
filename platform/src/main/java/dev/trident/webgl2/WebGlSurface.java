package dev.trident.webgl2;

import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.GpuSurface;
import com.mojang.renderpearl.api.device.SurfaceException;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.trident.web.BrowserYield;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;

final class WebGlSurface implements GpuSurface {
    private static final Set<PresentMode> SUPPORTED_MODES = EnumSet.of(PresentMode.FIFO, PresentMode.IMMEDIATE);
    private final WebGlDevice device;
    private final long windowHandle;
    private final BooleanSupplier isIconified;
    private Configuration configuration;
    private boolean acquired;
    private boolean closed;

    WebGlSurface(final WebGlDevice device, final long windowHandle, final BooleanSupplier isIconified) {
        this.device = device;
        this.windowHandle = windowHandle;
        this.isIconified = isIconified;
    }

    @Override
    public boolean isDXGI() {
        return false;
    }

    @Override
    public void configure(final Configuration config) throws SurfaceException {
        if (config.width() <= 0 || config.height() <= 0) {
            throw new SurfaceException("Surface size must be positive");
        }
        this.configuration = config;
    }

    @Override
    public Optional<Configuration> currentConfiguration() {
        return Optional.ofNullable(configuration);
    }

    @Override
    public Collection<PresentMode> supportedPresentModes() {
        return SUPPORTED_MODES;
    }

    @Override
    public boolean isSuboptimal() {
        return false;
    }

    @Override
    public boolean isAcquired() {
        return acquired;
    }

    @Override
    public void acquireNextTexture() throws SurfaceException {
        if (isIconified.getAsBoolean()) {
            throw new SurfaceException("Cannot acquire minimized window");
        }
        acquired = true;
    }

    @Override
    public void blitFromTexture(final CommandEncoder commandEncoder, final GpuTextureView textureView) {
        if (configuration == null) {
            throw new IllegalStateException("Surface is not configured");
        }
        if (!(commandEncoder instanceof WebGlCommandEncoder encoder)) {
            throw new IllegalArgumentException("Command encoder does not belong to the WebGL2 device");
        }
        device.presentTexture((WebGlTextureView) textureView, configuration.width(), configuration.height());
        acquired = false;
        BrowserYield.yieldNow();
    }

    @Override
    public void present() {
        device.gl.flush();
        BrowserYield.yieldNow();
    }

    @Override
    public void close() {
        closed = true;
    }

    boolean isClosed() {
        return closed;
    }
}
