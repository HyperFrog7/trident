package org.teavm.classlib.java.nio.channels;

import java.io.IOException;
import java.nio.ByteBuffer;

/** Browser classlib mapping for java.nio.channels.ScatteringByteChannel. */
public interface TScatteringByteChannel extends java.nio.channels.ReadableByteChannel {
    long read(ByteBuffer[] dsts, int offset, int length) throws IOException;

    default long read(ByteBuffer[] dsts) throws IOException {
        return read(dsts, 0, dsts.length);
    }
}
