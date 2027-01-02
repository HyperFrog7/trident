package dev.trident.webgl2;

import java.nio.ByteBuffer;
import org.teavm.jso.typedarrays.Int8Array;
import org.teavm.jso.typedarrays.Uint8Array;

final class GlBuffers {
    private GlBuffers() {
    }

    static Uint8Array view(final ByteBuffer buffer) {
        ByteBuffer duplicate = buffer.duplicate();
        int length = duplicate.remaining();
        if (duplicate.hasArray()) {
            byte[] array = duplicate.array();
            if (duplicate.arrayOffset() == 0 && duplicate.position() == 0 && array.length == length) {
                return toUint8Array(array);
            }
        }
        byte[] bytes = new byte[length];
        duplicate.get(bytes);
        return toUint8Array(bytes);
    }

    static Uint8Array fullView(final ByteBuffer buffer) {
        ByteBuffer duplicate = buffer.duplicate();
        if (duplicate.hasArray()) {
            byte[] array = duplicate.array();
            if (duplicate.arrayOffset() == 0 && array.length == duplicate.capacity()) {
                return toUint8Array(array);
            }
        }
        duplicate.clear();
        byte[] bytes = new byte[duplicate.remaining()];
        duplicate.get(bytes);
        return toUint8Array(bytes);
    }

    static Uint8Array toUint8Array(final byte[] bytes) {
        Int8Array copy = Int8Array.fromJavaArray(bytes);
        return GlExt.uint8View(copy.getBuffer(), copy.getByteOffset(), copy.getByteLength());
    }

    static void copyIntoByteBuffer(final Uint8Array source, final ByteBuffer target) {
        int length = target.remaining();
        for (int i = 0; i < length; i++) {
            target.put((byte) (source.get(i) & 0xFF));
        }
    }

    static byte[] bytes(final ByteBuffer buffer) {
        byte[] result = new byte[buffer.remaining()];
        ByteBuffer duplicate = buffer.duplicate();
        duplicate.get(result);
        return result;
    }
}
