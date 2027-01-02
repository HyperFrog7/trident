package dev.trident.webgl2;

import com.mojang.renderpearl.api.GpuFormat;
import org.jspecify.annotations.Nullable;
import org.teavm.jso.webgl.WebGLBuffer;
import org.teavm.jso.webgl.WebGLTexture;

/**
 * Emulates a texel buffer as a 2D texture. GlslEsRewriter maps samplerBuffer
 * fetches to texelFetch on a 1024-wide 2D texture, so the buffer is uploaded
 * into that layout and only dirty rows are sent again.
 */
final class WebGlTexelBuffer {
    private static final int WIDTH = GlslEsRewriter.BUFFER_SAMPLER_WIDTH;

    final WebGlBuffer buffer;
    final GpuFormat format;
    @Nullable WebGLTexture handle;
    private int width;
    private int height;
    private int texelBytes;
    private int totalTexels;
    private boolean created;
    private long dirtyStart = Long.MAX_VALUE;
    private long dirtyEnd;

    WebGlTexelBuffer(final WebGlBuffer buffer, final GpuFormat format) {
        this.buffer = buffer;
        this.format = format;
    }

    void markDirty(final long offset, final long length) {
        if (!created || length <= 0) {
            return;
        }
        long start = Math.max(0, offset);
        long end = Math.min(buffer.size(), offset + length);
        if (end <= start) {
            return;
        }
        dirtyStart = Math.min(dirtyStart, start);
        dirtyEnd = Math.max(dirtyEnd, end);
    }

    void update() {
        if (handle == null) {
            create();
        }
        if (dirtyStart >= dirtyEnd) {
            return;
        }
        WebGlDevice device = buffer.device;
        long firstTexel = dirtyStart / texelBytes;
        long lastTexel = (dirtyEnd + texelBytes - 1) / texelBytes;
        int firstRow = (int) (firstTexel / width);
        int lastRow = (int) Math.min(height - 1, (lastTexel - 1) / width);
        uploadRows(firstRow, lastRow);
        dirtyStart = Long.MAX_VALUE;
        dirtyEnd = 0;
    }

    private void create() {
        WebGlDevice device = buffer.device;
        GlConst.FormatInfo info = GlConst.formatInfo(format);
        texelBytes = format.blockSize();
        totalTexels = (int) (buffer.size() / texelBytes);
        if (totalTexels <= 0) {
            throw new IllegalArgumentException("Texel buffer '" + buffer.label() + "' is smaller than one texel");
        }
        width = Math.min(WIDTH, totalTexels);
        height = (totalTexels + width - 1) / width;
        int maxTextureSize = device.info.limits().maxTextureSize();
        if (width > maxTextureSize || height > maxTextureSize) {
            throw new IllegalStateException("Texel buffer '" + buffer.label() + "' needs a " + width + "x" + height
                + " texture, above the device limit " + maxTextureSize);
        }
        int savedUnit = device.gl.getParameteri(GlConst.ACTIVE_TEXTURE);
        device.gl.activeTexture(GlConst.TEXTURE0);
        WebGLTexture savedBinding = GlExt.textureParameter(device.gl, GlConst.TEXTURE_BINDING_2D);
        WebGLTexture texture = null;
        try {
            texture = device.gl.createTexture();
            device.gl.bindTexture(GlConst.TEXTURE_2D, texture);
            device.gl.texStorage2D(GlConst.TEXTURE_2D, 1, info.internalFormat, width, height);
            int error = device.gl.getError();
            if (error != 0) {
                device.gl.deleteTexture(texture);
                texture = null;
                throw new IllegalStateException("Could not allocate texel texture for buffer '" + buffer.label()
                    + "' (" + width + "x" + height + ", " + format + ", GL error " + error + ")");
            }
            device.gl.texParameteri(GlConst.TEXTURE_2D, GlConst.TEXTURE_MIN_FILTER, GlConst.NEAREST);
            device.gl.texParameteri(GlConst.TEXTURE_2D, GlConst.TEXTURE_MAG_FILTER, GlConst.NEAREST);
            device.gl.texParameteri(GlConst.TEXTURE_2D, GlConst.TEXTURE_WRAP_S, GlConst.CLAMP_TO_EDGE);
            device.gl.texParameteri(GlConst.TEXTURE_2D, GlConst.TEXTURE_WRAP_T, GlConst.CLAMP_TO_EDGE);
            device.gl.texParameteri(GlConst.TEXTURE_2D, GlConst.TEXTURE_BASE_LEVEL, 0);
            device.gl.texParameteri(GlConst.TEXTURE_2D, GlConst.TEXTURE_MAX_LEVEL, 0);
        } finally {
            device.gl.bindTexture(GlConst.TEXTURE_2D, savedBinding);
            device.gl.activeTexture(savedUnit);
        }
        handle = texture;
        created = true;
        // Upload the whole buffer on first bind.
        dirtyStart = 0;
        dirtyEnd = buffer.size();
    }

    private void uploadRows(final int firstRow, final int lastRow) {
        WebGlDevice device = buffer.device;
        GlConst.FormatInfo info = GlConst.formatInfo(format);
        int fullRows = totalTexels / width;
        int tailWidth = totalTexels % width;
        int savedUnit = device.gl.getParameteri(GlConst.ACTIVE_TEXTURE);
        device.gl.activeTexture(GlConst.TEXTURE0);
        WebGLTexture savedBinding = GlExt.textureParameter(device.gl, GlConst.TEXTURE_BINDING_2D);
        WebGLBuffer savedUnpack = GlExt.bufferParameter(device.gl, GlConst.PIXEL_UNPACK_BUFFER_BINDING);
        int savedAlignment = device.gl.getParameteri(GlConst.UNPACK_ALIGNMENT);
        int savedRowLength = device.gl.getParameteri(GlConst.UNPACK_ROW_LENGTH);
        int savedImageHeight = device.gl.getParameteri(GlConst.UNPACK_IMAGE_HEIGHT);
        int savedSkipPixels = device.gl.getParameteri(GlConst.UNPACK_SKIP_PIXELS);
        int savedSkipRows = device.gl.getParameteri(GlConst.UNPACK_SKIP_ROWS);
        int error;
        try {
            device.gl.bindTexture(GlConst.TEXTURE_2D, handle);
            device.gl.bindBuffer(GlConst.PIXEL_UNPACK_BUFFER, buffer.handle);
            device.gl.pixelStorei(GlConst.UNPACK_ALIGNMENT, Math.max(1, format.byteAlignment()));
            device.gl.pixelStorei(GlConst.UNPACK_ROW_LENGTH, 0);
            device.gl.pixelStorei(GlConst.UNPACK_IMAGE_HEIGHT, 0);
            device.gl.pixelStorei(GlConst.UNPACK_SKIP_PIXELS, 0);
            device.gl.pixelStorei(GlConst.UNPACK_SKIP_ROWS, 0);
            int rowBytes = width * texelBytes;
            int fullEnd = Math.min(lastRow, fullRows - 1);
            if (firstRow <= fullEnd) {
                int rows = fullEnd - firstRow + 1;
                GlExt.texSubImage2DOffset(device.gl, GlConst.TEXTURE_2D, 0, 0, firstRow, width, rows, info.format, info.type,
                    (long) firstRow * rowBytes);
            }
            if (tailWidth != 0 && lastRow >= fullRows && firstRow <= fullRows) {
                GlExt.texSubImage2DOffset(device.gl, GlConst.TEXTURE_2D, 0, 0, fullRows, tailWidth, 1, info.format, info.type,
                    (long) fullRows * rowBytes);
            }
            error = device.gl.getError();
        } finally {
            device.gl.bindBuffer(GlConst.PIXEL_UNPACK_BUFFER, savedUnpack);
            device.gl.pixelStorei(GlConst.UNPACK_ALIGNMENT, savedAlignment);
            device.gl.pixelStorei(GlConst.UNPACK_ROW_LENGTH, savedRowLength);
            device.gl.pixelStorei(GlConst.UNPACK_IMAGE_HEIGHT, savedImageHeight);
            device.gl.pixelStorei(GlConst.UNPACK_SKIP_PIXELS, savedSkipPixels);
            device.gl.pixelStorei(GlConst.UNPACK_SKIP_ROWS, savedSkipRows);
            device.gl.bindTexture(GlConst.TEXTURE_2D, savedBinding);
            device.gl.activeTexture(savedUnit);
        }
        if (error != 0) {
            throw new IllegalStateException("Texel texture upload failed for buffer '" + buffer.label()
                + "' (" + format + ", GL error " + error + ")");
        }
    }

    void close() {
        if (handle != null) {
            buffer.device.gl.deleteTexture(handle);
            handle = null;
        }
        created = false;
    }
}
