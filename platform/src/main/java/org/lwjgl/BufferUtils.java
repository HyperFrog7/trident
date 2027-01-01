package org.lwjgl;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.nio.ShortBuffer;

/** Browser-side stand-in for LWJGL's direct buffer factory. */
public final class BufferUtils {
    private BufferUtils() {
    }

    public static ByteBuffer createByteBuffer(final int size) {
        return ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN);
    }

    public static ShortBuffer createShortBuffer(final int size) {
        return createByteBuffer(size * Short.BYTES).asShortBuffer();
    }

    public static IntBuffer createIntBuffer(final int size) {
        return createByteBuffer(size * Integer.BYTES).asIntBuffer();
    }

    public static LongBuffer createLongBuffer(final int size) {
        return createByteBuffer(size * Long.BYTES).asLongBuffer();
    }

    public static FloatBuffer createFloatBuffer(final int size) {
        return createByteBuffer(size * Float.BYTES).asFloatBuffer();
    }

    public static DoubleBuffer createDoubleBuffer(final int size) {
        return createByteBuffer(size * Double.BYTES).asDoubleBuffer();
    }
}
