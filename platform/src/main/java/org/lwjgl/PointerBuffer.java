package org.lwjgl;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Browser-side stand-in for LWJGL's off-heap pointer buffer. */
public class PointerBuffer implements Comparable<PointerBuffer> {
    private final long[] values;
    private int position;
    private int limit;

    private PointerBuffer(final int capacity) {
        this.values = new long[Math.max(0, capacity)];
        this.limit = capacity;
    }

    public static PointerBuffer create(final int capacity) {
        return new PointerBuffer(capacity);
    }

    public static PointerBuffer allocateDirect(final int capacity) {
        return new PointerBuffer(capacity);
    }

    public static PointerBuffer create(final long address, final int capacity) {
        PointerBuffer buffer = new PointerBuffer(capacity);
        for (int i = 0; i < capacity; i++) {
            buffer.values[i] = org.lwjgl.system.MemoryUtil.memGetLong(address + (long) i * Long.BYTES);
        }
        return buffer;
    }

    public static PointerBuffer create(final ByteBuffer source) {
        ByteBuffer duplicate = source.duplicate().order(ByteOrder.LITTLE_ENDIAN);
        PointerBuffer buffer = new PointerBuffer(duplicate.remaining() / Long.BYTES);
        duplicate.clear();
        for (int i = 0; i < buffer.values.length; i++) {
            buffer.values[i] = duplicate.getLong(i * Long.BYTES);
        }
        return buffer;
    }

    public int sizeof() {
        return Long.BYTES;
    }

    public int capacity() {
        return values.length;
    }

    public int position() {
        return position;
    }

    public PointerBuffer position(final int newPosition) {
        this.position = newPosition;
        return this;
    }

    public int limit() {
        return limit;
    }

    public PointerBuffer limit(final int newLimit) {
        this.limit = newLimit;
        return this;
    }

    public int remaining() {
        return limit - position;
    }

    public boolean hasRemaining() {
        return position < limit;
    }

    public PointerBuffer clear() {
        position = 0;
        limit = values.length;
        return this;
    }

    public PointerBuffer flip() {
        limit = position;
        position = 0;
        return this;
    }

    public PointerBuffer rewind() {
        position = 0;
        return this;
    }

    public long get() {
        if (position >= limit) {
            throw new IndexOutOfBoundsException("PointerBuffer position " + position + " limit " + limit);
        }
        return values[position++];
    }

    public long get(final int index) {
        return values[index];
    }

    public PointerBuffer put(final long value) {
        values[position++] = value;
        return this;
    }

    public PointerBuffer put(final int index, final long value) {
        values[index] = value;
        return this;
    }

    public long getAddress(final int index) {
        return values[index];
    }

    @Override
    public int compareTo(final PointerBuffer other) {
        return Integer.compare(this.remaining(), other.remaining());
    }
}
