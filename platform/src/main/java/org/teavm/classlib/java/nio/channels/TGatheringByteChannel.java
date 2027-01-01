package org.teavm.classlib.java.nio.channels;

import java.io.IOException;
import java.nio.ByteBuffer;

/** Browser classlib mapping for java.nio.channels.GatheringByteChannel. */
public interface TGatheringByteChannel extends java.nio.channels.WritableByteChannel {
    long write(ByteBuffer[] srcs, int offset, int length) throws IOException;

    default long write(ByteBuffer[] srcs) throws IOException {
        return write(srcs, 0, srcs.length);
    }
}
