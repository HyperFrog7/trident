package org.lwjgl.stb;

import java.nio.ByteBuffer;

/** Browser-side stand-in for stb's write callback wrapper. */
public abstract class STBIWriteCallback implements STBIWriteCallbackI {
    protected long address() {
        return 1L;
    }

    protected static ByteBuffer getData(final long data, final int size) {
        return org.lwjgl.system.MemoryUtil.memByteBuffer(data, size);
    }

    public void free() {
    }

    public void close() {
    }
}
