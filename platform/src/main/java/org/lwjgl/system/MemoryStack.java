package org.lwjgl.system;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.nio.ShortBuffer;
import java.nio.charset.StandardCharsets;
import org.lwjgl.PointerBuffer;

/** Browser-side stand-in for LWJGL's stack allocator; frames are plain heap buffers. */
public class MemoryStack implements AutoCloseable {
    private static final MemoryStack STACK = new MemoryStack();

    private MemoryStack() {
    }

    public static MemoryStack stackPush() {
        return STACK;
    }

    public static MemoryStack stackGet() {
        return STACK;
    }

    public static MemoryStack stackPop() {
        return STACK;
    }

    public MemoryStack push() {
        return this;
    }

    public MemoryStack pop() {
        return this;
    }

    @Override
    public void close() {
    }

    public int getSize() {
        return Integer.MAX_VALUE;
    }

    public int getPointer() {
        return Integer.MAX_VALUE;
    }

    public long getAddress() {
        return 0L;
    }

    public ByteBuffer malloc(final int size) {
        return ByteBuffer.allocate(Math.max(1, size)).order(ByteOrder.LITTLE_ENDIAN);
    }

    public ByteBuffer calloc(final int size) {
        return malloc(size);
    }

    public ByteBuffer malloc(final int count, final int size) {
        return malloc(count * size);
    }

    public ByteBuffer calloc(final int count, final int size) {
        return malloc(count, size);
    }

    public ByteBuffer UTF8(final CharSequence text) {
        return UTF8(text, true);
    }

    public ByteBuffer UTF8(final CharSequence text, final boolean nullTerminate) {
        byte[] bytes = text.toString().getBytes(StandardCharsets.UTF_8);
        ByteBuffer buffer = ByteBuffer.allocate(bytes.length + (nullTerminate ? 1 : 0)).order(ByteOrder.LITTLE_ENDIAN);
        buffer.put(bytes);
        if (nullTerminate) {
            buffer.put((byte) 0);
        }
        buffer.position(0);
        return buffer;
    }

    public ByteBuffer ASCII(final CharSequence text) {
        return ASCII(text, true);
    }

    public ByteBuffer ASCII(final CharSequence text, final boolean nullTerminate) {
        byte[] bytes = text.toString().getBytes(StandardCharsets.ISO_8859_1);
        ByteBuffer buffer = ByteBuffer.allocate(bytes.length + (nullTerminate ? 1 : 0)).order(ByteOrder.LITTLE_ENDIAN);
        buffer.put(bytes);
        if (nullTerminate) {
            buffer.put((byte) 0);
        }
        buffer.position(0);
        return buffer;
    }

    public ByteBuffer bytes(final byte... values) {
        ByteBuffer buffer = malloc(values.length);
        buffer.put(values);
        buffer.flip();
        return buffer;
    }

    public ShortBuffer mallocShort(final int size) {
        return malloc(size * Short.BYTES).asShortBuffer();
    }

    public ShortBuffer callocShort(final int size) {
        return mallocShort(size);
    }

    public ShortBuffer shorts(final short... values) {
        ShortBuffer buffer = mallocShort(values.length);
        buffer.put(values);
        buffer.flip();
        return buffer;
    }

    public IntBuffer mallocInt(final int size) {
        return malloc(size * Integer.BYTES).asIntBuffer();
    }

    public IntBuffer callocInt(final int size) {
        return mallocInt(size);
    }

    public IntBuffer ints(final int... values) {
        IntBuffer buffer = mallocInt(values.length);
        buffer.put(values);
        buffer.flip();
        return buffer;
    }

    public LongBuffer mallocLong(final int size) {
        return malloc(size * Long.BYTES).asLongBuffer();
    }

    public LongBuffer callocLong(final int size) {
        return mallocLong(size);
    }

    public LongBuffer longs(final long... values) {
        LongBuffer buffer = mallocLong(values.length);
        buffer.put(values);
        buffer.flip();
        return buffer;
    }

    public FloatBuffer mallocFloat(final int size) {
        return malloc(size * Float.BYTES).asFloatBuffer();
    }

    public FloatBuffer callocFloat(final int size) {
        return mallocFloat(size);
    }

    public FloatBuffer floats(final float... values) {
        FloatBuffer buffer = mallocFloat(values.length);
        buffer.put(values);
        buffer.flip();
        return buffer;
    }

    public DoubleBuffer mallocDouble(final int size) {
        return malloc(size * Double.BYTES).asDoubleBuffer();
    }

    public PointerBuffer mallocPointer(final int size) {
        return PointerBuffer.create(size);
    }

    public PointerBuffer callocPointer(final int size) {
        return mallocPointer(size);
    }

    public PointerBuffer pointers(final PointerBuffer source) {
        return source;
    }

    public PointerBuffer pointers(final long... values) {
        PointerBuffer buffer = mallocPointer(values.length);
        for (long value : values) {
            buffer.put(value);
        }
        return buffer;
    }
}
