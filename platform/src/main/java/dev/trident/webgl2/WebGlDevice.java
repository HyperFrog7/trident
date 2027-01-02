package dev.trident.webgl2;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.GpuQueryPool;
import com.mojang.renderpearl.api.device.DeviceFeatures;
import com.mojang.renderpearl.api.device.DeviceInfo;
import com.mojang.renderpearl.api.device.DeviceLimits;
import com.mojang.renderpearl.api.device.DeviceType;
import com.mojang.renderpearl.api.device.GpuDebugOptions;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.device.GpuSurface;
import com.mojang.renderpearl.api.device.HintsAndWorkarounds;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.pipeline.SpvModule;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.util.ShaderCompileException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;
import dev.trident.browser.Js;
import org.teavm.jso.JSObject;
import org.teavm.jso.webgl.WebGL2RenderingContext;
import org.teavm.jso.webgl.WebGLBuffer;
import org.teavm.jso.webgl.WebGLFramebuffer;
import org.teavm.jso.webgl.WebGLTexture;

final class WebGlDevice implements GpuDevice {
    final WebGL2RenderingContext gl;
    final DeviceInfo info;
    final int anisotropicFiltering;
    final int maxCombinedTextureUnits;
    final int maxUniformBufferBindings;
    final int maxClientWaitTimeoutNanos;
    final boolean timerQueryAvailable;
    private final List<String> debugMessages = new ArrayList<>();
    private final Map<String, WebGLFramebuffer> framebuffers = new HashMap<>();
    private final WebGlCommandEncoder encoder;
    private int nextTextureId = 1;
    private int nextBufferId = 1;
    private int nextViewId = 1;

    WebGlDevice(final WebGL2RenderingContext gl) {
        this.gl = gl;
        JSObject aniso = gl.getExtension("EXT_texture_filter_anisotropic");
        if (!Js.isNull(aniso)) {
            this.anisotropicFiltering = 0x84FE;
        } else {
            this.anisotropicFiltering = 0;
        }
        gl.getExtension("EXT_color_buffer_float");
        gl.getExtension("EXT_color_buffer_half_float");
        gl.getExtension("OES_texture_float_linear");
        gl.getExtension("EXT_disjoint_timer_query_webgl2");
        this.timerQueryAvailable = !Js.isNull(gl.getExtension("EXT_disjoint_timer_query_webgl2"));
        int maxAnisotropy = anisotropicFiltering != 0 ? Math.max(1, Math.min(16, gl.getParameteri(0x84FF))) : 1;
        int minUniformAlignment = Math.max(1, gl.getParameteri(GlConst.UNIFORM_BUFFER_OFFSET_ALIGNMENT));
        int maxTextureSize = Math.max(1, gl.getParameteri(GlConst.MAX_TEXTURE_SIZE));
        this.maxCombinedTextureUnits = Math.max(1, gl.getParameteri(GlConst.MAX_COMBINED_TEXTURE_IMAGE_UNITS));
        this.maxUniformBufferBindings = Math.max(1, gl.getParameteri(GlConst.MAX_UNIFORM_BUFFER_BINDINGS));
        int maxWait = 0;
        try {
            maxWait = gl.getParameteri(GlConst.MAX_CLIENT_WAIT_TIMEOUT_WEBGL);
        } catch (RuntimeException exception) {
            maxWait = 0;
        }
        this.maxClientWaitTimeoutNanos = Math.max(0, maxWait);
        String renderer = safeParameterString(0x1F01, "WebGL2");
        String vendor = safeParameterString(0x1F00, "unknown");
        String version = safeParameterString(0x1F02, "WebGL 2.0");
        // Buffer samplers are emulated as a 1024 wide 2D texture (see GlslEsRewriter),
        // so cap texel buffers to what one such texture can hold.
        int maxTexelBufferElements = GlslEsRewriter.BUFFER_SAMPLER_WIDTH * Math.min(maxTextureSize, 1024);
        DeviceLimits limits = new DeviceLimits(maxAnisotropy, minUniformAlignment, maxTextureSize,
            512L * 1024L * 1024L, 0, 0, maxTexelBufferElements);
        DeviceFeatures features = new DeviceFeatures(false, false, false, false, false, false, false, false, false);
        HintsAndWorkarounds hints = new HintsAndWorkarounds(false, false, false, false);
        this.info = new DeviceInfo(renderer, vendor, version, false, "WebGL2", 1.0F, limits, features, Set.of(), hints,
            DeviceType.OTHER);
        this.encoder = new WebGlCommandEncoder(this);
    }

    private String safeParameterString(final int parameter, final String fallback) {
        try {
            String value = gl.getParameterString(parameter);
            return value != null ? value : fallback;
        } catch (RuntimeException exception) {
            return fallback;
        }
    }

    void debug(final String message) {
        if (debugMessages.size() >= 256) {
            debugMessages.remove(0);
        }
        debugMessages.add(message);
    }

    int allocateTextureId() {
        return nextTextureId++;
    }

    int allocateBufferId() {
        return nextBufferId++;
    }

    int allocateViewId() {
        return nextViewId++;
    }

    private boolean contextLostReported;

    void drainErrors() {
        int error = gl.getError();
        if (error == 0) {
            return;
        }
        if (gl.isContextLost()) {
            if (!contextLostReported) {
                contextLostReported = true;
                Js.log("WebGL context lost");
            }
            return;
        }
        // WebGL keeps one error flag, but cap the drain so a stuck driver cannot spin here.
        for (int i = 0; i < 8 && gl.getError() != 0; i++) {
        }
    }

    @Override
    public GpuSurface createSurface(final long windowHandle, final BooleanSupplier isIconified, final boolean dxgi) {
        if (dxgi) {
            throw new IllegalArgumentException("WebGL2 does not support a DXGI surface");
        }
        return new WebGlSurface(this, windowHandle, isIconified);
    }

    @Override
    public CommandEncoder createCommandEncoder() {
        return encoder;
    }

    @Override
    public GpuSampler createSampler(final AddressMode addressModeU, final AddressMode addressModeV,
        final FilterMode minFilter, final FilterMode magFilter, final int maxAnisotropy, final OptionalDouble maxLod) {
        return new WebGlSampler(this, addressModeU, addressModeV, minFilter, magFilter, maxAnisotropy, maxLod);
    }

    @Override
    public GpuTexture createTexture(final @Nullable Supplier<String> label, final int usage, final GpuFormat format,
        final int width, final int height, final int depthOrLayers, final int mipLevels) {
        return createTexture(label != null ? label.get() : null, usage, format, width, height, depthOrLayers, mipLevels);
    }

    @Override
    public GpuTexture createTexture(final @Nullable String label, final int usage, final GpuFormat format,
        final int width, final int height, final int depthOrLayers, final int mipLevels) {
        boolean cubemap = (usage & GpuTexture.USAGE_CUBEMAP_COMPATIBLE) != 0;
        if (depthOrLayers > 1 && !cubemap) {
            throw new UnsupportedOperationException("Array and 3D textures are not supported by the WebGL2 backend yet");
        }
        if (cubemap && depthOrLayers % 6 != 0) {
            throw new IllegalArgumentException("Cubemap textures need a layer count that is a multiple of six");
        }
        GlConst.FormatInfo formatInfo = GlConst.formatInfo(format);
        int target = cubemap ? GlConst.TEXTURE_CUBE_MAP : GlConst.TEXTURE_2D;
        int bindingParameter = cubemap ? GlConst.TEXTURE_BINDING_CUBE_MAP : GlConst.TEXTURE_BINDING_2D;
        int savedUnit = gl.getParameteri(GlConst.ACTIVE_TEXTURE);
        gl.activeTexture(GlConst.TEXTURE0);
        WebGLTexture savedBinding = GlExt.textureParameter(gl, bindingParameter);
        try {
            WebGLTexture handle = gl.createTexture();
            gl.bindTexture(target, handle);
            drainErrors();
            gl.texStorage2D(target, mipLevels, formatInfo.internalFormat, width, height);
            int error = gl.getError();
            if (error != 0) {
                gl.deleteTexture(handle);
                throw new IllegalArgumentException("Could not allocate " + width + "x" + height + " " + format + " texture '" + label + "' (GL error " + error + ")");
            }
            gl.texParameteri(target, GlConst.TEXTURE_BASE_LEVEL, 0);
            gl.texParameteri(target, GlConst.TEXTURE_MAX_LEVEL, mipLevels - 1);
            gl.texParameteri(target, GlConst.TEXTURE_MIN_FILTER, GlConst.NEAREST);
            gl.texParameteri(target, GlConst.TEXTURE_MAG_FILTER, GlConst.NEAREST);
            gl.texParameteri(target, GlConst.TEXTURE_WRAP_S, GlConst.CLAMP_TO_EDGE);
            gl.texParameteri(target, GlConst.TEXTURE_WRAP_T, GlConst.CLAMP_TO_EDGE);
            if (formatInfo.depth || formatInfo.stencil) {
                gl.texParameteri(target, GlConst.TEXTURE_COMPARE_MODE, GlConst.NONE);
            }
            WebGlTexture texture = new WebGlTexture(this, usage, label, format, width, height, depthOrLayers, mipLevels, handle);
            texture.serial = allocateTextureId();
            return texture;
        } finally {
            gl.bindTexture(target, savedBinding);
            gl.activeTexture(savedUnit);
        }
    }

    @Override
    public GpuTextureView createTextureView(final GpuTexture texture, final int baseMipLevel, final int mipLevels) {
        WebGlTextureView view = new WebGlTextureView((WebGlTexture) texture, baseMipLevel, mipLevels);
        view.serial = allocateViewId();
        return view;
    }

    @Override
    public GpuTextureView createTextureView(final GpuTexture texture) {
        return createTextureView(texture, 0, texture.getMipLevels());
    }

    // std140 rounds a block's trailing vec3/struct tail up to 16 bytes, while the
    // Java size calculators keep the raw member sum. ANGLE rejects a UBO binding
    // whose range is smaller than the shader block, so every uniform buffer gets
    // 16 bytes of tail slack and bindings stretch to the declared block size.
    private static final int UNIFORM_BUFFER_SLACK = 16;

    private static int allocationSize(final int usage, final long size) {
        long allocated = size + ((usage & GpuBuffer.USAGE_UNIFORM) != 0 ? UNIFORM_BUFFER_SLACK : 0);
        if (allocated > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Buffer size too large: " + size);
        }
        return (int) allocated;
    }

    @Override
    public GpuBuffer createBuffer(final @Nullable Supplier<String> label, final int usage, final long size) {
        if (size <= 0 || size > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Buffer size must be between 1 and " + Integer.MAX_VALUE + ", was " + size);
        }
        int allocated = allocationSize(usage, size);
        WebGLBuffer handle = gl.createBuffer();
        int hint = bufferUsageHint(usage);
        int target = (usage & GpuBuffer.USAGE_INDEX) != 0 && (usage & GpuBuffer.USAGE_VERTEX) == 0
            ? GlConst.ELEMENT_ARRAY_BUFFER
            : GlConst.ARRAY_BUFFER;
        gl.bindBuffer(target, handle);
        drainErrors();
        gl.bufferData(target, allocated, hint);
        int error = gl.getError();
        if (error != 0) {
            gl.deleteBuffer(handle);
            throw new IllegalStateException("Could not allocate buffer of " + size + " bytes (GL error " + error + ")");
        }
        WebGlBuffer buffer = new WebGlBuffer(this, label, usage, size, allocated, handle);
        buffer.serial = allocateBufferId();
        return buffer;
    }

    @Override
    public GpuBuffer createBuffer(final @Nullable Supplier<String> label, final int usage, final ByteBuffer data) {
        int size = data.remaining();
        if (size <= 0) {
            throw new IllegalArgumentException("Buffer source must not be empty");
        }
        int allocated = allocationSize(usage, size);
        WebGLBuffer handle = gl.createBuffer();
        int hint = bufferUsageHint(usage);
        int target = (usage & GpuBuffer.USAGE_INDEX) != 0 && (usage & GpuBuffer.USAGE_VERTEX) == 0
            ? GlConst.ELEMENT_ARRAY_BUFFER
            : GlConst.ARRAY_BUFFER;
        gl.bindBuffer(target, handle);
        drainErrors();
        if (allocated == size) {
            gl.bufferData(target, GlBuffers.view(data), hint);
        } else {
            gl.bufferData(target, allocated, hint);
            gl.bufferSubData(target, 0, GlBuffers.view(data));
        }
        int error = gl.getError();
        if (error != 0) {
            gl.deleteBuffer(handle);
            throw new IllegalStateException("Could not upload buffer of " + size + " bytes (GL error " + error + ")");
        }
        WebGlBuffer buffer = new WebGlBuffer(this, label, usage, size, allocated, handle);
        buffer.serial = allocateBufferId();
        return buffer;
    }

    private static int bufferUsageHint(final int usage) {
        if ((usage & (GpuBuffer.USAGE_MAP_READ | GpuBuffer.USAGE_MAP_WRITE | GpuBuffer.USAGE_HINT_CLIENT_STORAGE)) != 0) {
            return GlConst.DYNAMIC_DRAW;
        }
        return GlConst.STATIC_DRAW;
    }

    @Override
    public List<String> getLastDebugMessages() {
        return List.copyOf(debugMessages);
    }

    @Override
    public boolean isDebuggingEnabled() {
        return false;
    }

    @Override
    public SpvModule createSpvModule(final String name, final ByteBuffer spv, final ShaderType type, final String entryPoint)
        throws ShaderCompileException {
        return GlslModule.fromBuffer(name, spv, type, entryPoint);
    }

    @Override
    public CompiledRenderPipeline.Pending compilePipeline(final CompiledRenderPipeline.CreateInfo createInfo) {
        WebGlPipeline pipeline = WebGlPipeline.compile(this, createInfo);
        if (pipeline == null) {
            return CompiledRenderPipeline.Pending.NULL;
        }
        return () -> pipeline;
    }

    @Override
    public void close() {
        encoder.close();
        for (WebGLFramebuffer framebuffer : framebuffers.values()) {
            gl.deleteFramebuffer(framebuffer);
        }
        framebuffers.clear();
    }

    @Override
    public GpuQueryPool createTimestampQueryPool(final int size) {
        return new WebGlQueryPool(this, size);
    }

    @Override
    public DeviceInfo getDeviceInfo() {
        return info;
    }

    WebGlCommandEncoder encoder() {
        return encoder;
    }

    WebGLFramebuffer framebufferFor(final List<@Nullable WebGlTextureView> colors, final @Nullable WebGlTextureView depth,
        final int mipOffset) {
        StringBuilder key = new StringBuilder("c:");
        for (WebGlTextureView view : colors) {
            key.append(view == null ? -1 : view.serial).append(',');
        }
        key.append(";d:").append(depth == null ? -1 : depth.serial).append(";m:").append(mipOffset);
        String cacheKey = key.toString();
        WebGLFramebuffer cached = framebuffers.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        WebGLFramebuffer framebuffer = gl.createFramebuffer();
        gl.bindFramebuffer(GlConst.FRAMEBUFFER, framebuffer);
        int[] drawBuffers = new int[Math.max(1, colors.size())];
        if (colors.isEmpty()) {
            drawBuffers[0] = GlConst.NONE;
        } else {
            for (int i = 0; i < colors.size(); i++) {
                WebGlTextureView view = colors.get(i);
                if (view == null) {
                    drawBuffers[i] = GlConst.NONE;
                } else {
                    WebGlTexture texture = view.webGlTexture();
                    int target = texture.cubemap ? GlConst.CUBEMAP_TARGETS[0] : GlConst.TEXTURE_2D;
                    gl.framebufferTexture2D(GlConst.FRAMEBUFFER, GlConst.COLOR_ATTACHMENT0 + i, target, texture.handle,
                        view.baseMipLevel() + mipOffset);
                    drawBuffers[i] = GlConst.COLOR_ATTACHMENT0 + i;
                }
            }
        }
        gl.drawBuffers(drawBuffers);
        if (depth != null) {
            WebGlTexture texture = depth.webGlTexture();
            GpuFormat format = texture.getFormat();
            int attachment;
            if (format.hasDepthAspect() && format.hasStencilAspect()) {
                attachment = GlConst.DEPTH_STENCIL_ATTACHMENT;
            } else if (format.hasDepthAspect()) {
                attachment = GlConst.DEPTH_ATTACHMENT;
            } else {
                attachment = GlConst.STENCIL_ATTACHMENT;
            }
            int target = texture.cubemap ? GlConst.CUBEMAP_TARGETS[0] : GlConst.TEXTURE_2D;
            gl.framebufferTexture2D(GlConst.FRAMEBUFFER, attachment, target, texture.handle,
                depth.baseMipLevel() + mipOffset);
        }
        int status = gl.checkFramebufferStatus(GlConst.FRAMEBUFFER);
        gl.bindFramebuffer(GlConst.FRAMEBUFFER, null);
        if (status != GlConst.FRAMEBUFFER_COMPLETE) {
            gl.deleteFramebuffer(framebuffer);
            debug("Incomplete framebuffer " + cacheKey + " status 0x" + Integer.toHexString(status));
            throw new IllegalStateException("Incomplete WebGL2 framebuffer (status 0x" + Integer.toHexString(status) + ")");
        }
        framebuffers.put(cacheKey, framebuffer);
        return framebuffer;
    }

    WebGLFramebuffer rawTextureFramebuffer(final WebGlTexture texture, final int mipLevel, final boolean color,
        final boolean depth, final boolean stencil) {
        String cacheKey = "raw:" + texture.serial + ":" + mipLevel + ":" + color + ":" + depth + ":" + stencil;
        WebGLFramebuffer cached = framebuffers.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        WebGLFramebuffer framebuffer = gl.createFramebuffer();
        gl.bindFramebuffer(GlConst.FRAMEBUFFER, framebuffer);
        int target = texture.cubemap ? GlConst.CUBEMAP_TARGETS[0] : GlConst.TEXTURE_2D;
        if (color) {
            gl.framebufferTexture2D(GlConst.FRAMEBUFFER, GlConst.COLOR_ATTACHMENT0, target, texture.handle, mipLevel);
            gl.drawBuffers(new int[] { GlConst.COLOR_ATTACHMENT0 });
        } else {
            gl.drawBuffers(new int[] { GlConst.NONE });
        }
        if (depth && stencil) {
            gl.framebufferTexture2D(GlConst.FRAMEBUFFER, GlConst.DEPTH_STENCIL_ATTACHMENT, target, texture.handle, mipLevel);
        } else if (depth) {
            gl.framebufferTexture2D(GlConst.FRAMEBUFFER, GlConst.DEPTH_ATTACHMENT, target, texture.handle, mipLevel);
        } else if (stencil) {
            gl.framebufferTexture2D(GlConst.FRAMEBUFFER, GlConst.STENCIL_ATTACHMENT, target, texture.handle, mipLevel);
        }
        int status = gl.checkFramebufferStatus(GlConst.FRAMEBUFFER);
        gl.bindFramebuffer(GlConst.FRAMEBUFFER, null);
        if (status != GlConst.FRAMEBUFFER_COMPLETE) {
            gl.deleteFramebuffer(framebuffer);
            throw new IllegalStateException("Incomplete WebGL2 texture framebuffer for " + texture.getLabel()
                + " (status 0x" + Integer.toHexString(status) + ")");
        }
        framebuffers.put(cacheKey, framebuffer);
        return framebuffer;
    }

    void presentTexture(final WebGlTextureView view, final int width, final int height) {
        WebGlTexture texture = view.webGlTexture();
        WebGLFramebuffer framebuffer = rawTextureFramebuffer(texture, view.baseMipLevel(), true, false, false);
        gl.bindFramebuffer(GlConst.READ_FRAMEBUFFER, framebuffer);
        gl.bindFramebuffer(GlConst.DRAW_FRAMEBUFFER, null);
        gl.disable(GlConst.SCISSOR_TEST);
        gl.colorMask(true, true, true, true);
        gl.depthMask(true);
        int textureWidth = view.getWidth(0);
        int textureHeight = view.getHeight(0);
        int copyWidth = Math.min(width, textureWidth);
        int copyHeight = Math.min(height, textureHeight);
        int destY = Math.max(0, height - textureHeight);
        gl.blitFramebuffer(0, 0, copyWidth, copyHeight, 0, destY, copyWidth, copyHeight + destY,
            GlConst.COLOR_BUFFER_BIT, GlConst.NEAREST);
        gl.bindFramebuffer(GlConst.FRAMEBUFFER, null);
    }
}
