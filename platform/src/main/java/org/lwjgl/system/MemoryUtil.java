package org.lwjgl.system;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Browser-side stand-in for the native-memory helpers LWJGL code paths use.
 * Blocks live on the Java heap and are addressed through numeric handles so
 * desktop-style pointer arithmetic still works inside TeaVM.
 */
public final class MemoryUtil {
    private static final TreeMap<Long, ByteBuffer> BLOCKS = new TreeMap<>();
    private static final Map<ByteBuffer, Long> ADDRESSES = new IdentityHashMap<>();
    private static long nextAddress = 0x100000L;

    private MemoryUtil() {
    }

    private static long nextAligned(final long address) {
        return (address + 15L) & ~15L;
    }

    private static long register(final ByteBuffer buffer) {
        long address = nextAddress;
        nextAddress = nextAligned(address + Math.max(1, buffer.capacity()) + 16L);
        BLOCKS.put(address, buffer);
        ADDRESSES.put(buffer, address);
        return address;
    }

    private static ByteBuffer blockAt(final long address) {
        Map.Entry<Long, ByteBuffer> entry = BLOCKS.floorEntry(address);
        if (entry == null) {
            return null;
        }
        long base = entry.getKey();
        ByteBuffer buffer = entry.getValue();
        long offset = address - base;
        if (offset < 0 || offset > buffer.capacity()) {
            return null;
        }
        return buffer;
    }

    private static int offsetIn(final long address) {
        Map.Entry<Long, ByteBuffer> entry = BLOCKS.floorEntry(address);
        if (entry == null) {
            throw new IllegalStateException("Unknown native address 0x" + Long.toHexString(address));
        }
        long offset = address - entry.getKey();
        if (offset < 0 || offset > entry.getValue().capacity()) {
            throw new IllegalStateException("Address outside allocated block: 0x" + Long.toHexString(address));
        }
        return (int) offset;
    }

    public static ByteBuffer memAlloc(final int size) {
        ByteBuffer buffer = ByteBuffer.allocate(Math.max(1, size)).order(ByteOrder.LITTLE_ENDIAN);
        register(buffer);
        return buffer;
    }

    public static ByteBuffer memCalloc(final int size) {
        return memAlloc(size);
    }

    public static ByteBuffer memCalloc(final int count, final int size) {
        return memAlloc(count * size);
    }

    public static void memFree(final ByteBuffer buffer) {
        if (buffer == null) {
            return;
        }
        Long address = ADDRESSES.remove(buffer);
        if (address != null) {
            BLOCKS.remove(address);
        }
    }

    public static void memFree(final Buffer buffer) {
        if (buffer instanceof ByteBuffer byteBuffer) {
            memFree(byteBuffer);
        }
    }

    public static void nmemFree(final long address) {
        BLOCKS.remove(address);
    }

    public static long nmemCallocChecked(final long count, final long size) {
        long total = count * size;
        if (total < 0 || total > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Allocation too large: " + total);
        }
        ByteBuffer buffer = ByteBuffer.allocate((int) Math.max(1L, total)).order(ByteOrder.LITTLE_ENDIAN);
        return register(buffer);
    }

    public static long nmemCalloc(final long count, final long size) {
        return nmemCallocChecked(count, size);
    }

    public static long nmemAllocChecked(final long size) {
        return nmemCallocChecked(1L, size);
    }

    public static long nmemAlloc(final long size) {
        return nmemCallocChecked(1L, size);
    }

    public static ByteBuffer memUTF8(final CharSequence text, final boolean nullTerminate) {
        byte[] bytes = text.toString().getBytes(StandardCharsets.UTF_8);
        int length = bytes.length + (nullTerminate ? 1 : 0);
        ByteBuffer buffer = ByteBuffer.allocate(length).order(ByteOrder.LITTLE_ENDIAN);
        buffer.put(bytes);
        if (nullTerminate) {
            buffer.put((byte) 0);
        }
        buffer.position(0);
        register(buffer);
        return buffer;
    }

    public static ByteBuffer memUTF8(final CharSequence text) {
        return memUTF8(text, true);
    }

    public static String memASCII(final long address) {
        return readUtf8(address);
    }

    public static String memUTF8(final long address) {
        return readUtf8(address);
    }

    public static String readUtf8(final long address) {
        Map.Entry<Long, ByteBuffer> entry = BLOCKS.floorEntry(address);
        if (entry == null) {
            throw new IllegalStateException("Unknown string address 0x" + Long.toHexString(address));
        }
        ByteBuffer buffer = entry.getValue();
        int offset = (int) (address - entry.getKey());
        if (offset < 0 || offset > buffer.capacity()) {
            throw new IllegalStateException("String address outside block: 0x" + Long.toHexString(address));
        }
        int end = offset;
        while (end < buffer.capacity() && buffer.get(end) != 0) {
            end++;
        }
        byte[] bytes = new byte[end - offset];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = buffer.get(offset + i);
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    public static long memAddress(final ByteBuffer buffer) {
        Long address = ADDRESSES.get(buffer);
        if (address == null) {
            return register(buffer);
        }
        return address;
    }

    public static long memAddress(final Buffer buffer) {
        if (buffer instanceof ByteBuffer byteBuffer) {
            return memAddress(byteBuffer);
        }
        return 0L;
    }

    public static long memGetAddress(final long address) {
        ByteBuffer buffer = blockAt(address);
        if (buffer == null) {
            return 0L;
        }
        int offset = offsetIn(address);
        long value = 0L;
        for (int i = 0; i < 8; i++) {
            if (offset + i >= buffer.capacity()) {
                break;
            }
            value |= ((long) buffer.get(offset + i) & 0xFFL) << (8 * i);
        }
        return value;
    }

    public static void memPutAddress(final long address, final long value) {
        int offset = offsetIn(address);
        ByteBuffer buffer = blockAt(address);
        for (int i = 0; i < 8; i++) {
            if (offset + i < buffer.capacity()) {
                buffer.put(offset + i, (byte) (value >>> (8 * i)));
            }
        }
    }

    public static void memCopy(final ByteBuffer source, final ByteBuffer destination) {
        int length = Math.min(source.remaining(), destination.remaining());
        int sourcePosition = source.position();
        int destinationPosition = destination.position();
        for (int i = 0; i < length; i++) {
            destination.put(destinationPosition + i, source.get(sourcePosition + i));
        }
    }

    public static void memCopy(long sourceAddress, long destinationAddress, final long bytes) {
        for (long i = 0; i < bytes; i++) {
            ByteBuffer source = blockAt(sourceAddress);
            ByteBuffer destination = blockAt(destinationAddress);
            if (source == null || destination == null) {
                throw new IllegalStateException("memCopy on unknown address");
            }
            destination.put(offsetIn(destinationAddress), source.get(offsetIn(sourceAddress)));
            sourceAddress++;
            destinationAddress++;
        }
    }
}
