package org.lwjgl.system;

import java.nio.CharBuffer;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.nio.ShortBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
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
    private static long cachedBase = Long.MIN_VALUE;
    private static ByteBuffer cachedBuffer;

    private static void invalidateBlockCache() {
        cachedBase = Long.MIN_VALUE;
        cachedBuffer = null;
    }

    private static ByteBuffer lookup(final long address) {
        ByteBuffer buffer = cachedBuffer;
        if (buffer != null) {
            long offset = address - cachedBase;
            if (offset >= 0 && offset <= buffer.capacity()) {
                return buffer;
            }
        }
        Map.Entry<Long, ByteBuffer> entry = BLOCKS.floorEntry(address);
        if (entry == null) {
            throw new IllegalStateException("Unknown native address 0x" + Long.toHexString(address));
        }
        long offset = address - entry.getKey();
        buffer = entry.getValue();
        if (offset < 0 || offset > buffer.capacity()) {
            throw new IllegalStateException("Address outside allocated block: 0x" + Long.toHexString(address));
        }
        cachedBase = entry.getKey();
        cachedBuffer = buffer;
        return buffer;
    }

    private static int offsetIn(final long address) {
        lookup(address);
        return (int) (address - cachedBase);
    }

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
        ByteBuffer buffer = cachedBuffer;
        if (buffer != null) {
            long offset = address - cachedBase;
            if (offset >= 0 && offset <= buffer.capacity()) {
                return buffer;
            }
        }
        Map.Entry<Long, ByteBuffer> entry = BLOCKS.floorEntry(address);
        if (entry == null) {
            return null;
        }
        long base = entry.getKey();
        buffer = entry.getValue();
        long offset = address - base;
        if (offset < 0 || offset > buffer.capacity()) {
            return null;
        }
        cachedBase = base;
        cachedBuffer = buffer;
        return buffer;
    }

    private static ByteBuffer bufferAt(final long address, final int length) {
        ByteBuffer source = lookup(address);
        long offset = address - cachedBase;
        int available = (int) Math.min(length, source.capacity() - offset);
        return source.slice((int) offset, Math.max(0, available)).order(ByteOrder.LITTLE_ENDIAN);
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

    public static ShortBuffer memAllocShort(final int size) {
        return memAlloc(size * Short.BYTES).asShortBuffer();
    }

    public static IntBuffer memAllocInt(final int size) {
        return memAlloc(size * Integer.BYTES).asIntBuffer();
    }

    public static IntBuffer memCallocInt(final int size) {
        return memAllocInt(size);
    }

    public static LongBuffer memAllocLong(final int size) {
        return memAlloc(size * Long.BYTES).asLongBuffer();
    }

    public static FloatBuffer memAllocFloat(final int size) {
        return memAlloc(size * Float.BYTES).asFloatBuffer();
    }

    public static FloatBuffer memCallocFloat(final int size) {
        return memAllocFloat(size);
    }

    public static DoubleBuffer memAllocDouble(final int size) {
        return memAlloc(size * Double.BYTES).asDoubleBuffer();
    }

    public static void memFree(final ByteBuffer buffer) {
        if (buffer == null) {
            return;
        }
        Long address = ADDRESSES.remove(buffer);
        if (address != null) {
            BLOCKS.remove(address);
            invalidateBlockCache();
        }
    }

    public static void memFree(final Buffer buffer) {
        if (buffer instanceof ByteBuffer byteBuffer) {
            memFree(byteBuffer);
        }
    }

    public static void memFree(final IntBuffer buffer) {
    }

    public static void memFree(final LongBuffer buffer) {
    }

    public static void memFree(final ShortBuffer buffer) {
    }

    public static void memFree(final FloatBuffer buffer) {
    }

    public static void memFree(final DoubleBuffer buffer) {
    }

    public static void memFree(final CharBuffer buffer) {
    }

    public static void nmemFree(final long address) {
        ByteBuffer removed = BLOCKS.remove(address);
        if (removed != null) {
            ADDRESSES.remove(removed);
        }
        invalidateBlockCache();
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

    public static long nmemRealloc(final long address, final long size) {
        if (address == 0L) {
            return nmemAllocChecked(size);
        }
        ByteBuffer old = blockAt(address);
        if (old == null) {
            return nmemAllocChecked(size);
        }
        long base = BLOCKS.floorKey(address);
        long offset = address - base;
        ByteBuffer replacement = ByteBuffer.allocate((int) Math.max(1L, size)).order(ByteOrder.LITTLE_ENDIAN);
        int copyLength = Math.min(old.capacity(), replacement.capacity());
        if (old.hasArray() && replacement.hasArray()) {
            System.arraycopy(old.array(), old.arrayOffset(), replacement.array(), replacement.arrayOffset(), copyLength);
        } else {
            for (int i = 0; i < copyLength; i++) {
                replacement.put(i, old.get(i));
            }
        }
        long newAddress = register(replacement);
        BLOCKS.remove(base);
        ADDRESSES.remove(old);
        invalidateBlockCache();
        return newAddress + offset;
    }

    public static ByteBuffer memRealloc(final ByteBuffer buffer, final int size) {
        ByteBuffer replacement = ByteBuffer.allocate(Math.max(1, size))
                .order(buffer != null ? buffer.order() : ByteOrder.LITTLE_ENDIAN);
        if (buffer != null) {
            int limit = Math.min(buffer.capacity(), replacement.capacity());
            if (buffer.hasArray() && replacement.hasArray()) {
                System.arraycopy(buffer.array(), buffer.arrayOffset(),
                        replacement.array(), replacement.arrayOffset(), limit);
            } else {
                for (int i = 0; i < limit; i++) {
                    replacement.put(i, buffer.get(i));
                }
            }
            replacement.position(Math.min(buffer.position(), replacement.capacity()));
            memFree(buffer);
        }
        register(replacement);
        return replacement;
    }

    public static ByteBuffer memSlice(final ByteBuffer buffer, final int offset, final int length) {
        return buffer.slice(offset, length).order(ByteOrder.LITTLE_ENDIAN);
    }

    public static ByteBuffer memSlice(final ByteBuffer buffer) {
        return buffer.slice().order(ByteOrder.LITTLE_ENDIAN);
    }

    public static String memASCII(final long address) {
        return readUtf8(address);
    }

    public static String memASCII(final long address, final int length) {
        return readString(address, length, StandardCharsets.ISO_8859_1);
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

    public static String memASCII(final ByteBuffer buffer) {
        return readBufferString(buffer, StandardCharsets.ISO_8859_1);
    }

    public static String memUTF8(final ByteBuffer buffer) {
        return readBufferString(buffer, StandardCharsets.UTF_8);
    }

    public static String memUTF8(final long address, final int length) {
        return readString(address, length, StandardCharsets.UTF_8);
    }

    public static String memUTF8Safe(final long address) {
        return readUtf8(address);
    }

    public static String memASCIISafe(final long address) {
        return readUtf8(address);
    }

    public static ByteBuffer memASCII(final CharSequence text, final boolean nullTerminate) {
        byte[] bytes = text.toString().getBytes(StandardCharsets.ISO_8859_1);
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

    private static String readString(final long address, final int length, final java.nio.charset.Charset charset) {
        ByteBuffer source = blockAt(address);
        if (source == null) {
            throw new IllegalStateException("Unknown string address 0x" + Long.toHexString(address));
        }
        int offset = offsetIn(address);
        int actual = Math.max(0, Math.min(length, source.capacity() - offset - 1));
        byte[] bytes = new byte[actual];
        for (int i = 0; i < actual; i++) {
            bytes[i] = source.get(offset + i);
        }
        return new String(bytes, charset);
    }

    private static String readBufferString(final ByteBuffer buffer, final java.nio.charset.Charset charset) {
        ByteBuffer duplicate = buffer.duplicate();
        duplicate.clear();
        int length = 0;
        while (length < duplicate.capacity() && duplicate.get(length) != 0) {
            length++;
        }
        byte[] bytes = new byte[length];
        for (int i = 0; i < length; i++) {
            bytes[i] = duplicate.get(i);
        }
        return new String(bytes, charset);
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

    public static long memAddress0(final Buffer buffer) {
        return memAddress(buffer);
    }

    public static ByteBuffer memByteBuffer(final long address, final int capacity) {
        return bufferAt(address, capacity);
    }

    public static ByteBuffer memByteBuffer(final IntBuffer buffer) {
        if (buffer == null) {
            return null;
        }
        ByteBuffer bytes = ByteBuffer.allocate(buffer.remaining() * Integer.BYTES).order(ByteOrder.LITTLE_ENDIAN);
        int position = buffer.position();
        for (int i = position; i < buffer.limit(); i++) {
            bytes.putInt(buffer.get(i));
        }
        bytes.flip();
        return bytes;
    }

    public static ShortBuffer memShortBuffer(final long address, final int capacity) {
        return bufferAt(address, capacity * Short.BYTES).asShortBuffer();
    }

    public static IntBuffer memIntBuffer(final long address, final int capacity) {
        return bufferAt(address, capacity * Integer.BYTES).asIntBuffer();
    }

    public static LongBuffer memLongBuffer(final long address, final int capacity) {
        return bufferAt(address, capacity * Long.BYTES).asLongBuffer();
    }

    public static FloatBuffer memFloatBuffer(final long address, final int capacity) {
        return bufferAt(address, capacity * Float.BYTES).asFloatBuffer();
    }

    public static byte memGetByte(final long address) {
        ByteBuffer buffer = lookup(address);
        return buffer.get((int) (address - cachedBase));
    }

    public static short memGetShort(final long address) {
        ByteBuffer buffer = lookup(address);
        int offset = (int) (address - cachedBase);
        if (offset + 2 <= buffer.capacity()) {
            return buffer.getShort(offset);
        }
        short value = 0;
        for (int i = 0; i < 2; i++) {
            if (offset + i < buffer.capacity()) {
                value = (short) (value | ((buffer.get(offset + i) & 0xFF) << (8 * i)));
            }
        }
        return value;
    }

    public static int memGetInt(final long address) {
        ByteBuffer buffer = lookup(address);
        int offset = (int) (address - cachedBase);
        if (offset + 4 <= buffer.capacity()) {
            return buffer.getInt(offset);
        }
        int value = 0;
        for (int i = 0; i < 4; i++) {
            if (offset + i < buffer.capacity()) {
                value |= (buffer.get(offset + i) & 0xFF) << (8 * i);
            }
        }
        return value;
    }

    public static long memGetLong(final long address) {
        ByteBuffer buffer = lookup(address);
        int offset = (int) (address - cachedBase);
        if (offset + 8 <= buffer.capacity()) {
            return buffer.getLong(offset);
        }
        long value = 0L;
        for (int i = 0; i < 8; i++) {
            if (offset + i < buffer.capacity()) {
                value |= ((long) buffer.get(offset + i) & 0xFFL) << (8 * i);
            }
        }
        return value;
    }

    public static float memGetFloat(final long address) {
        return Float.intBitsToFloat(memGetInt(address));
    }

    public static double memGetDouble(final long address) {
        return Double.longBitsToDouble(memGetLong(address));
    }

    public static long memGetAddress(final long address) {
        return memGetLong(address);
    }

    public static void memPutByte(final long address, final byte value) {
        ByteBuffer buffer = lookup(address);
        buffer.put((int) (address - cachedBase), value);
    }

    public static void memPutShort(final long address, final short value) {
        ByteBuffer buffer = lookup(address);
        int offset = (int) (address - cachedBase);
        if (offset + 2 <= buffer.capacity()) {
            buffer.putShort(offset, value);
            return;
        }
        for (int i = 0; i < 2; i++) {
            if (offset + i < buffer.capacity()) {
                buffer.put(offset + i, (byte) (value >>> (8 * i)));
            }
        }
    }

    public static void memPutInt(final long address, final int value) {
        ByteBuffer buffer = lookup(address);
        int offset = (int) (address - cachedBase);
        if (offset + 4 <= buffer.capacity()) {
            buffer.putInt(offset, value);
            return;
        }
        for (int i = 0; i < 4; i++) {
            if (offset + i < buffer.capacity()) {
                buffer.put(offset + i, (byte) (value >>> (8 * i)));
            }
        }
    }

    public static void memPutLong(final long address, final long value) {
        ByteBuffer buffer = lookup(address);
        int offset = (int) (address - cachedBase);
        if (offset + 8 <= buffer.capacity()) {
            buffer.putLong(offset, value);
            return;
        }
        for (int i = 0; i < 8; i++) {
            if (offset + i < buffer.capacity()) {
                buffer.put(offset + i, (byte) (value >>> (8 * i)));
            }
        }
    }

    public static void memPutFloat(final long address, final float value) {
        memPutInt(address, Float.floatToRawIntBits(value));
    }

    public static void memPutDouble(final long address, final double value) {
        memPutLong(address, Double.doubleToRawLongBits(value));
    }

    public static void memPutAddress(final long address, final long value) {
        memPutLong(address, value);
    }

    public static void memSet(final long address, final int value, final long length) {
        ByteBuffer buffer = blockAt(address);
        if (buffer == null) {
            return;
        }
        int offset = offsetIn(address);
        int count = (int) Math.min(Math.max(0L, length), Math.max(0, buffer.capacity() - offset));
        if (count <= 0) {
            return;
        }
        if (buffer.hasArray()) {
            Arrays.fill(buffer.array(), buffer.arrayOffset() + offset, buffer.arrayOffset() + offset + count, (byte) value);
        } else {
            for (int i = 0; i < count; i++) {
                buffer.put(offset + i, (byte) value);
            }
        }
    }

    public static void memSet(final ByteBuffer target, final int value) {
        int position = target.position();
        int count = target.remaining();
        if (count <= 0) {
            return;
        }
        if (target.hasArray()) {
            Arrays.fill(target.array(), target.arrayOffset() + position, target.arrayOffset() + position + count, (byte) value);
        } else {
            for (int i = 0; i < count; i++) {
                target.put(position + i, (byte) value);
            }
        }
    }

    public static void memCopy(final ByteBuffer source, final ByteBuffer destination) {
        int length = Math.min(source.remaining(), destination.remaining());
        if (length <= 0) {
            return;
        }
        int sourcePosition = source.position();
        int destinationPosition = destination.position();
        if (source.hasArray() && destination.hasArray()) {
            System.arraycopy(source.array(), source.arrayOffset() + sourcePosition,
                    destination.array(), destination.arrayOffset() + destinationPosition, length);
            return;
        }
        for (int i = 0; i < length; i++) {
            destination.put(destinationPosition + i, source.get(sourcePosition + i));
        }
    }

    public static void memCopy(long sourceAddress, long destinationAddress, final long bytes) {
        ByteBuffer source = blockAt(sourceAddress);
        if (source == null) {
            throw new IllegalStateException("memCopy on unknown address");
        }
        int sourceOffset = offsetIn(sourceAddress);
        ByteBuffer destination = blockAt(destinationAddress);
        if (destination == null) {
            throw new IllegalStateException("memCopy on unknown address");
        }
        int destinationOffset = offsetIn(destinationAddress);
        int count = (int) Math.min(Math.max(0L, bytes),
                Math.min(Math.max(0, source.capacity() - sourceOffset), Math.max(0, destination.capacity() - destinationOffset)));
        if (count <= 0) {
            return;
        }
        if (source.hasArray() && destination.hasArray()) {
            System.arraycopy(source.array(), source.arrayOffset() + sourceOffset,
                    destination.array(), destination.arrayOffset() + destinationOffset, count);
            return;
        }
        for (int i = 0; i < count; i++) {
            destination.put(destinationOffset + i, source.get(sourceOffset + i));
        }
    }

    public static MemoryUtil.MemoryAllocator getAllocator() {
        return getAllocator(false);
    }

    public static MemoryUtil.MemoryAllocator getAllocator(final boolean aligned) {
        return ALLOCATOR;
    }

    public interface MemoryAllocator {
        long getMalloc();

        long getCalloc();

        long getRealloc();

        long getFree();

        long getAlignedAlloc();

        long getAlignedFree();

        long malloc(long size);

        long calloc(long count, long size);

        long realloc(long address, long size);

        void free(long address);

        long aligned_alloc(long alignment, long size);

        void aligned_free(long address);
    }

    private static final MemoryAllocator ALLOCATOR = new MemoryAllocator() {
        @Override
        public long getMalloc() {
            return 1L;
        }

        @Override
        public long getCalloc() {
            return 2L;
        }

        @Override
        public long getRealloc() {
            return 3L;
        }

        @Override
        public long getFree() {
            return 4L;
        }

        @Override
        public long getAlignedAlloc() {
            return 5L;
        }

        @Override
        public long getAlignedFree() {
            return 6L;
        }

        @Override
        public long malloc(final long size) {
            return nmemAllocChecked(size);
        }

        @Override
        public long calloc(final long count, final long size) {
            return nmemCallocChecked(count, size);
        }

        @Override
        public long realloc(final long address, final long size) {
            return nmemRealloc(address, size);
        }

        @Override
        public void free(final long address) {
            nmemFree(address);
        }

        @Override
        public long aligned_alloc(final long alignment, final long size) {
            return nmemAllocChecked(size);
        }

        @Override
        public void aligned_free(final long address) {
            nmemFree(address);
        }
    };
}
