package dev.trident.webgl2;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import java.nio.ByteBuffer;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;
import org.teavm.jso.typedarrays.Uint8Array;
import org.teavm.jso.webgl.WebGLBuffer;

final class WebGlBuffer implements GpuBuffer {
    final WebGlDevice device;
    final WebGLBuffer handle;
    private final int usage;
    private final long size;
    private final String label;
    final int target;
    int serial;
    private boolean closed;
    private int mappingRefCount;

    WebGlBuffer(final WebGlDevice device, final @Nullable Supplier<String> label, final int usage, final long size,
        final WebGLBuffer handle) {
        this.device = device;
        this.usage = usage;
        this.size = size;
        this.label = label != null ? label.get() : "buffer";
        this.handle = handle;
        this.target = (usage & GpuBuffer.USAGE_INDEX) != 0 && (usage & GpuBuffer.USAGE_VERTEX) == 0
            ? GlConst.ELEMENT_ARRAY_BUFFER
            : GlConst.ARRAY_BUFFER;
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
        ByteBuffer data = ByteBuffer.allocate((int) length);
        device.gl.bindBuffer(target, handle);
        if (read || write) {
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
                byte[] bytes = new byte[(int) length];
                ByteBuffer full = data.duplicate();
                full.clear();
                full.get(bytes);
                device.gl.bufferSubData(target, (int) offset, GlBuffers.view(ByteBuffer.wrap(bytes)));
            }
        });
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            device.gl.deleteBuffer(handle);
        }
    }
}
