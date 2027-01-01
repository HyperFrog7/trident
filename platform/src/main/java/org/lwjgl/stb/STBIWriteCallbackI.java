package org.lwjgl.stb;

/** Browser-side stand-in for stb's write callback. */
public interface STBIWriteCallbackI {
    void invoke(long context, long data, int size);
}
