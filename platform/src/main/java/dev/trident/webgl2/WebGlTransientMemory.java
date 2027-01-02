package dev.trident.webgl2;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.buffers.TransientMemory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import org.teavm.jso.typedarrays.Uint8Array;

final class WebGlTransientMemory implements TransientMemory {
    private final WebGlDevice device;
    private final List<WebGlBuffer> currentFrame = new ArrayList<>();
    private final List<WebGlBuffer> previousFrame = new ArrayList<>();
    private boolean closed;

    WebGlTransientMemory(final WebGlDevice device, final WebGlCommandEncoder encoder) {
        this.device = device;
    }

    private static long roundUp(final long value, final long alignment) {
        long a = Math.max(1L, alignment);
        long remainder = value % a;
        return remainder == 0L ? value : value + (a - remainder);
    }

    private int capacity(final long size, final long alignment, final long minimumAllocation, final long elementSize) {
        if (size < 0 || size > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Transient allocation size out of range: " + size);
        }
        long capacity = roundUp(Math.max(size, minimumAllocation), Math.max(1L, alignment));
        if (elementSize > 1) {
            capacity = roundUp(capacity, elementSize);
        }
        if (capacity <= 0) {
            capacity = 1;
        }
        if (capacity > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Transient allocation too large: " + capacity);
        }
        return (int) capacity;
    }

    private WebGlBuffer track(final WebGlBuffer buffer) {
        currentFrame.add(buffer);
        return buffer;
    }

    void endFrame() {
        for (WebGlBuffer buffer : previousFrame) {
            buffer.close();
        }
        previousFrame.clear();
        previousFrame.addAll(currentFrame);
        currentFrame.clear();
    }

    void close() {
        if (!closed) {
            closed = true;
            for (WebGlBuffer buffer : previousFrame) {
                buffer.close();
            }
            for (WebGlBuffer buffer : currentFrame) {
                buffer.close();
            }
            previousFrame.clear();
            currentFrame.clear();
        }
    }

    @Override
    public ByteBuffer allocateCpu(final long size, final long alignment, final long minimumAllocation, final long elementSize) {
        return ByteBuffer.allocate(capacity(size, alignment, minimumAllocation, elementSize)).order(ByteOrder.LITTLE_ENDIAN);
    }

    @Override
    public GpuBufferSlice.MappedView allocateStaging(final long size, final long alignment, final int usage,
        final long minimumAllocation, final long elementSize) {
        int capacity = capacity(size, alignment, minimumAllocation, elementSize);
        WebGlBuffer buffer = track((WebGlBuffer) device.createBuffer(null, usage, capacity));
        ByteBuffer cpu = ByteBuffer.allocate(capacity).order(ByteOrder.LITTLE_ENDIAN);
        GpuBufferSlice slice = new GpuBufferSlice(buffer, 0, capacity);
        boolean[] released = { false };
        return new GpuBufferSlice.MappedView(slice, cpu, () -> {
            if (released[0]) {
                return;
            }
            released[0] = true;
            uploadBuffer(buffer, 0, cpu);
        });
    }

    @Override
    public GpuBufferSlice allocateGpu(final long size, final long alignment, final int usage, final long minimumAllocation,
        final long elementSize) {
        int capacity = capacity(size, alignment, minimumAllocation, elementSize);
        WebGlBuffer buffer = track((WebGlBuffer) device.createBuffer(null, usage, capacity));
        return new GpuBufferSlice(buffer, 0, capacity);
    }

    @Override
    public GpuBufferSlice.MappedView allocateGpuMapped(final long size, final long alignment, final int usage,
        final long minimumAllocation, final long elementSize) {
        return allocateStaging(size, alignment, usage, minimumAllocation, elementSize);
    }

    private void uploadBuffer(final WebGlBuffer buffer, final int offset, final ByteBuffer source) {
        ByteBuffer duplicate = source.duplicate();
        duplicate.clear();
        device.gl.bindBuffer(buffer.target, buffer.handle);
        device.gl.bufferSubData(buffer.target, offset, GlBuffers.view(duplicate));
    }

    @Override
    public GpuBufferSlice uploadStaging(final List<ByteBuffer> data, final long alignment, final int usage,
        final long minimumAllocation, final long elementSize) {
        return uploadGpu(data, alignment, usage, minimumAllocation, elementSize);
    }

    @Override
    public GpuBufferSlice uploadGpu(final List<ByteBuffer> data, final long alignment, final int usage,
        final long minimumAllocation, final long elementSize) {
        long total = 0;
        for (ByteBuffer buffer : data) {
            total += buffer.remaining();
            total = roundUp(total, alignment);
        }
        long min = Math.max(total, minimumAllocation);
        total = roundUp(min, alignment);
        if (total <= 0) {
            total = 1;
        }
        byte[] bytes = new byte[(int) total];
        int cursor = 0;
        for (ByteBuffer buffer : data) {
            ByteBuffer duplicate = buffer.duplicate();
            int length = duplicate.remaining();
            duplicate.get(bytes, cursor, length);
            cursor = (int) roundUp(cursor + length, alignment);
        }
        WebGlBuffer buffer = (WebGlBuffer) device.createBuffer(null, usage, ByteBuffer.wrap(bytes));
        track(buffer);
        return new GpuBufferSlice(buffer, 0, total);
    }

    @Override
    public List<GpuBufferSlice> multiUploadStaging(final List<ByteBuffer> data, final long alignment, final int usage) {
        return multiUploadGpu(data, alignment, usage);
    }

    @Override
    public List<GpuBufferSlice> multiUploadGpu(final List<ByteBuffer> data, final long alignment, final int usage) {
        List<GpuBufferSlice> result = new ArrayList<>(data.size());
        for (ByteBuffer buffer : data) {
            ByteBuffer copy = buffer.duplicate();
            WebGlBuffer gpuBuffer = (WebGlBuffer) device.createBuffer(null, usage, copy);
            track(gpuBuffer);
            result.add(gpuBuffer.slice());
        }
        return result;
    }
}
