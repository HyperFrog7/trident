package dev.trident.webgl2;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;
import org.teavm.jso.typedarrays.Uint8Array;
import org.teavm.jso.webgl.WebGLBuffer;

final class WebGlBuffer implements GpuBuffer {
    final WebGlDevice device;
    final WebGLBuffer handle;
    private final int usage;
    private final long size;
    final long allocatedSize;
    private final String label;
    final int target;
    int serial;
    private boolean closed;
    private int mappingRefCount;
    private final List<WebGlTexelBuffer> texelViews = new ArrayList<>();

    WebGlBuffer(final WebGlDevice device, final @Nullable Supplier<String> label, final int usage, final long size,
        final long allocatedSize, final WebGLBuffer handle) {
        this.device = device;
        this.usage = usage;
        this.size = size;
        this.allocatedSize = allocatedSize;
        this.label = label != null ? label.get() : "buffer";
        this.handle = handle;
        this.target = (usage & GpuBuffer.USAGE_INDEX) != 0 && (usage & GpuBuffer.USAGE_VERTEX) == 0
            ? GlConst.ELEMENT_ARRAY_BUFFER
            : GlConst.ARRAY_BUFFER;
    }

    String label() {
        return label;
    }

    long byteSize() {
        return size;
    }

    int glUsage() {
        if ((usage & (GpuBuffer.USAGE_MAP_READ | GpuBuffer.USAGE_MAP_WRITE | GpuBuffer.USAGE_HINT_CLIENT_STORAGE)) != 0) {
            return GlConst.DYNAMIC_DRAW;
        }
        return GlConst.STATIC_DRAW;
    }

    @Override
    public long size() {
        return size;
    }

    @Override
    public int usage() {
        return usage;
    }

    @Override
    public boolean isClosed() {
        return closed;
    }

    void checkUsable() {
        if (closed) {
            throw new IllegalStateException("Buffer '" + label + "' is closed");
        }
        if (mappingRefCount != 0 && (usage & GpuBuffer.USAGE_MAP_WRITE) == 0) {
            throw new IllegalStateException("Attempt to use buffer '" + label + "' while mapped");
        }
    }

    void markDirty(final long offset, final long length) {
        if (length <= 0) {
            return;
        }
        for (WebGlTexelBuffer view : texelViews) {
            view.markDirty(offset, length);
        }
    }

    WebGlTexelBuffer texelTexture(final GpuFormat format) {
        for (WebGlTexelBuffer view : texelViews) {
            if (view.format == format) {
                return view;
            }
        }
        WebGlTexelBuffer view = new WebGlTexelBuffer(this, format);
        texelViews.add(view);
        return view;
    }

    @Override
    public GpuBufferSlice.MappedView map(final long offset, final long length, final boolean read, final boolean write) {
        if (closed) {
            throw new IllegalStateException("Buffer '" + label + "' already closed");
        }
        if (!read && !write) {
            throw new IllegalArgumentException("At least read or write must be true");
        }
        if (read && (usage & GpuBuffer.USAGE_MAP_READ) == 0) {
            throw new IllegalStateException("Buffer '" + label + "' is not readable");
        }
        if (write && (usage & GpuBuffer.USAGE_MAP_WRITE) == 0) {
            throw new IllegalStateException("Buffer '" + label + "' is not writable");
        }
        if (offset < 0 || length < 0 || offset + length > size) {
            throw new IllegalArgumentException("Mapping range " + offset + "+" + length + " exceeds buffer size " + size);
        }
        // Minecraft writes std140 data through typed puts, which expect native (little-endian) order.
        ByteBuffer data = ByteBuffer.allocate((int) length).order(ByteOrder.LITTLE_ENDIAN);
        device.gl.bindBuffer(target, handle);
        if (read) {
            Uint8Array readBack = Uint8Array.create((int) length);
            device.gl.getBufferSubData(target, (int) offset, readBack);
            GlBuffers.copyIntoByteBuffer(readBack, data.duplicate());
        }
        mappingRefCount++;
        GpuBufferSlice slice = new GpuBufferSlice(this, offset, length);
        boolean[] released = { false };
        return new GpuBufferSlice.MappedView(slice, data, () -> {
            if (released[0]) {
                return;
            }
            released[0] = true;
            mappingRefCount--;
            if (write) {
                device.gl.bindBuffer(target, handle);
                device.gl.bufferSubData(target, (int) offset, GlBuffers.fullView(data));
                markDirty(offset, length);
            }
        });
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            for (WebGlTexelBuffer view : texelViews) {
                view.close();
            }
            texelViews.clear();
            device.gl.deleteBuffer(handle);
        }
    }
}
