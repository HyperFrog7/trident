package org.lwjgl.stb;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.zip.Deflater;
import org.lwjgl.system.MemoryUtil;

/** Browser-side PNG encoder for stb_image_write's callback entry point. */
public class STBImageWrite {
    private static final byte[] SIGNATURE = {(byte) 137, 80, 78, 71, 13, 10, 26, 10};
    private static final int[] CRC_TABLE = new int[256];

    static {
        for (int i = 0; i < 256; i++) {
            int value = i;
            for (int bit = 0; bit < 8; bit++) {
                value = (value & 1) != 0 ? 0xEDB88320 ^ (value >>> 1) : value >>> 1;
            }
            CRC_TABLE[i] = value;
        }
    }

    protected STBImageWrite() {
    }

    public static int nstbi_write_png_to_func(final long callback, final long user, final int width, final int height,
        final int comp, final long data, final int stride) {
        byte[] png = encode(width, height, comp, data, stride);
        if (png == null) {
            return 0;
        }
        ByteBuffer buffer = MemoryUtil.memAlloc(png.length);
        try {
            buffer.put(png);
            STBIWriteCallback.dispatch(callback, MemoryUtil.memAddress(buffer), png.length);
        } finally {
            MemoryUtil.memFree(buffer);
        }
        return 1;
    }

    public static boolean stbi_write_png_to_func(final STBIWriteCallbackI callback, final long user, final int width,
        final int height, final int comp, final ByteBuffer data, final int stride) {
        if (callback == null || data == null) {
            return false;
        }
        byte[] png = encode(width, height, comp, MemoryUtil.memAddress(data), stride);
        if (png == null) {
            return false;
        }
        ByteBuffer buffer = MemoryUtil.memAlloc(png.length);
        try {
            buffer.put(png);
            callback.invoke(user, MemoryUtil.memAddress(buffer), png.length);
        } finally {
            MemoryUtil.memFree(buffer);
        }
        return true;
    }

    private static byte[] encode(final int width, final int height, final int comp, final long data, final int stride) {
        if (width <= 0 || height <= 0 || comp < 1 || comp > 4 || data == 0L) {
            return null;
        }
        long rawLength = (long) width * height * comp;
        if (rawLength > Integer.MAX_VALUE - 1024L) {
            return null;
        }
        ByteBuffer source;
        try {
            source = MemoryUtil.memByteBuffer(data, (int) rawLength);
        } catch (RuntimeException error) {
            return null;
        }
        int rowBytes = width * comp;
        int sourceStride = stride >= rowBytes ? stride : rowBytes;
        byte[] filtered = new byte[(rowBytes + 1) * height];
        int dst = 0;
        for (int y = 0; y < height; y++) {
            filtered[dst++] = 0;
            int rowStart = y * sourceStride;
            for (int i = 0; i < rowBytes; i++) {
                filtered[dst++] = source.get(rowStart + i);
            }
        }
        Deflater deflater = new Deflater();
        byte[] compressed;
        try {
            deflater.setInput(filtered);
            deflater.finish();
            ByteArrayOutputStream output = new ByteArrayOutputStream(Math.max(1024, filtered.length / 4));
            byte[] chunk = new byte[16384];
            while (!deflater.finished()) {
                int produced = deflater.deflate(chunk);
                if (produced > 0) {
                    output.write(chunk, 0, produced);
                } else if (deflater.needsInput()) {
                    break;
                }
            }
            compressed = output.toByteArray();
        } finally {
            deflater.end();
        }
        int colorType = switch (comp) {
            case 1 -> 0;
            case 2 -> 4;
            case 3 -> 2;
            default -> 6;
        };
        ByteArrayOutputStream png = new ByteArrayOutputStream(compressed.length + 64);
        png.write(SIGNATURE, 0, SIGNATURE.length);
        byte[] ihdr = new byte[13];
        putInt(ihdr, 0, width);
        putInt(ihdr, 4, height);
        ihdr[8] = 8;
        ihdr[9] = (byte) colorType;
        writeChunk(png, "IHDR", ihdr, 0, ihdr.length);
        writeChunk(png, "IDAT", compressed, 0, compressed.length);
        writeChunk(png, "IEND", new byte[0], 0, 0);
        return png.toByteArray();
    }

    private static void putInt(final byte[] target, final int offset, final int value) {
        target[offset] = (byte) (value >>> 24);
        target[offset + 1] = (byte) (value >>> 16);
        target[offset + 2] = (byte) (value >>> 8);
        target[offset + 3] = (byte) value;
    }

    private static void writeChunk(final ByteArrayOutputStream out, final String type, final byte[] data,
            final int offset, final int length) {
        byte[] header = new byte[4];
        putInt(header, 0, length);
        out.write(header, 0, 4);
        byte[] typeBytes = type.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        out.write(typeBytes, 0, 4);
        out.write(data, offset, length);
        int crc = 0xFFFFFFFF;
        for (byte value : typeBytes) {
            crc = CRC_TABLE[(crc ^ value) & 0xFF] ^ (crc >>> 8);
        }
        for (int i = offset; i < offset + length; i++) {
            crc = CRC_TABLE[(crc ^ data[i]) & 0xFF] ^ (crc >>> 8);
        }
        crc ^= 0xFFFFFFFF;
        putInt(header, 0, crc);
        out.write(header, 0, 4);
    }
}
