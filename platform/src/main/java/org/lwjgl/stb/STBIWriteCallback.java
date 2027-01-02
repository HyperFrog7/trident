package org.lwjgl.stb;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

/** Browser-side stand-in for stb's write callback trampoline. */
public abstract class STBIWriteCallback implements STBIWriteCallbackI {
    private static final Map<Long, STBIWriteCallback> CALLBACKS = new HashMap<>();
    private static long nextAddress = 0x7F00000000000000L;

    private final long callbackAddress;

    protected STBIWriteCallback() {
        synchronized (CALLBACKS) {
            callbackAddress = nextAddress;
            nextAddress += 8L;
            CALLBACKS.put(callbackAddress, this);
        }
    }

    protected long address() {
        return callbackAddress;
    }

    protected static ByteBuffer getData(final long data, final int size) {
        return org.lwjgl.system.MemoryUtil.memByteBuffer(data, size);
    }

    static void dispatch(final long address, final long data, final int size) {
        STBIWriteCallback callback;
        synchronized (CALLBACKS) {
            callback = CALLBACKS.get(address);
        }
        if (callback != null) {
            callback.invoke(0L, data, size);
        }
    }

    public void free() {
        synchronized (CALLBACKS) {
            CALLBACKS.remove(callbackAddress);
        }
    }

    public void close() {
        free();
    }
}
