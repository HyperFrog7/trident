package org.lwjgl.stb;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;
import org.lwjgl.system.MemoryUtil;

/**
 * Browser-side PNG decode for stb_image's load entry point. Supports non-interlaced
 * PNG images at 1/2/4/8/16 bit depth in all standard colour types.
 */
public class STBImage {
    private static String failure = "no image";

    protected STBImage() {
    }

    private static void fail(final String message) {
        failure = message;
    }

    public static String stbi_failure_reason() {
        return failure;
    }

    public static ByteBuffer stbi_load_from_memory(final ByteBuffer buffer, final IntBuffer x, final IntBuffer y,
            final IntBuffer channelsInFile, final int desiredChannels) {
        if (buffer == null || desiredChannels < 1 || desiredChannels > 4) {
            fail("invalid arguments");
            return null;
        }
        byte[] bytes = new byte[buffer.remaining()];
        ByteBuffer source = buffer.duplicate();
        source.get(bytes);
        try {
            if (isRawPanorama(bytes)) {
                return decodeRawPanorama(bytes, x, y, channelsInFile, desiredChannels);
            }
            return decodePng(bytes, x, y, channelsInFile, desiredChannels);
        } catch (RuntimeException | DataFormatException error) {
            fail(error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage());
            return null;
        }
    }

    private static int u32(final byte[] b, final int off) {
        return ((b[off] & 0xff) << 24) | ((b[off + 1] & 0xff) << 16)
            | ((b[off + 2] & 0xff) << 8) | (b[off + 3] & 0xff);
    }

    private static int paeth(final int a, final int b, final int c) {
        int p = a + b - c;
        int pa = Math.abs(p - a);
        int pb = Math.abs(p - b);
        int pc = Math.abs(p - c);
        if (pa <= pb && pa <= pc) {
            return a;
        }
        return pb <= pc ? b : c;
    }

    private static ByteBuffer decodePng(final byte[] data, final IntBuffer x, final IntBuffer y,
            final IntBuffer channelsInFile, final int desiredChannels) throws DataFormatException {
        byte[] signature = {(byte) 137, 80, 78, 71, 13, 10, 26, 10};
        if (data.length < 33) {
            throw new IllegalArgumentException("image too short");
        }
        for (int i = 0; i < signature.length; i++) {
            if (data[i] != signature[i]) {
                throw new IllegalArgumentException("not a PNG file");
            }
        }
        int width = 0;
        int height = 0;
        int bitDepth = 0;
        int colorType = -1;
        int interlace = 0;
        byte[] palette = null;
        byte[] transparency = null;
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        int pos = 8;
        boolean sawHeader = false;
        boolean sawEnd = false;
        while (pos + 12 <= data.length) {
            int length = u32(data, pos);
            int type = u32(data, pos + 4);
            int start = pos + 8;
            if (length < 0 || start + length + 4 > data.length) {
                throw new IllegalArgumentException("truncated PNG chunk");
            }
            if (type == 0x49484452) {
                if (length != 13) {
                    throw new IllegalArgumentException("bad IHDR");
                }
                width = u32(data, start);
                height = u32(data, start + 4);
                bitDepth = data[start + 8] & 0xff;
                colorType = data[start + 9] & 0xff;
                int compression = data[start + 10] & 0xff;
                int filter = data[start + 11] & 0xff;
                interlace = data[start + 12] & 0xff;
                if (compression != 0 || filter != 0) {
                    throw new IllegalArgumentException("unsupported PNG compression");
                }
                if (interlace != 0) {
                    throw new IllegalArgumentException("interlaced PNG is not supported");
                }
                sawHeader = true;
            } else if (type == 0x504c5445) {
                palette = new byte[length];
                System.arraycopy(data, start, palette, 0, length);
            } else if (type == 0x74524e53) {
                transparency = new byte[length];
                System.arraycopy(data, start, transparency, 0, length);
            } else if (type == 0x49444154) {
                compressed.write(data, start, length);
            } else if (type == 0x49454e44) {
                sawEnd = true;
                break;
            }
            pos = start + length + 4;
        }
        if (!sawHeader || width <= 0 || height <= 0) {
            throw new IllegalArgumentException("missing IHDR");
        }
        if (!sawEnd && compressed.size() == 0) {
            throw new IllegalArgumentException("missing image data");
        }
        int channels;
        switch (colorType) {
            case 0 -> channels = 1;
            case 2 -> channels = 3;
            case 3 -> channels = 1;
            case 4 -> channels = 2;
            case 6 -> channels = 4;
            default -> throw new IllegalArgumentException("unsupported colour type " + colorType);
        }
        if (bitDepth != 1 && bitDepth != 2 && bitDepth != 4 && bitDepth != 8 && bitDepth != 16) {
            throw new IllegalArgumentException("unsupported bit depth " + bitDepth);
        }
        if (colorType == 3 && palette == null) {
            throw new IllegalArgumentException("palette colour type without PLTE");
        }
        int bitsPerPixel = channels * bitDepth;
        int bytesPerRow = (width * bitsPerPixel + 7) / 8;
        int filterStride = Math.max(1, (bitsPerPixel + 7) / 8);
        byte[] compressedBytes = compressed.toByteArray();
        byte[] raw = new byte[(bytesPerRow + 1) * height];
        Inflater inflater = new Inflater();
        inflater.setInput(compressedBytes);
        int produced = 0;
        try {
            while (produced < raw.length && !inflater.finished()) {
                int n = inflater.inflate(raw, produced, raw.length - produced);
                if (n == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) {
                        break;
                    }
                }
                produced += n;
            }
        } finally {
            inflater.end();
        }
        if (produced < raw.length) {
            throw new IllegalArgumentException("short PNG image data: " + produced + "/" + raw.length);
        }
        if (bitDepth == 8 && desiredChannels == 4
                && (colorType == 0 || colorType == 2 || colorType == 3 || colorType == 4 || colorType == 6)) {
            ByteBuffer decoded = decode8ToRgba(raw, width, height, bytesPerRow, channels, colorType, palette,
                transparency);
            if (x != null && x.capacity() > 0) {
                x.put(0, width);
            }
            if (y != null && y.capacity() > 0) {
                y.put(0, height);
            }
            if (channelsInFile != null && channelsInFile.capacity() > 0) {
                channelsInFile.put(0, channels);
            }
            return decoded;
        }
        byte[] pixels = new byte[height * bytesPerRow];
        int srcRow = 0;
        for (int row = 0; row < height; row++) {
            int filter = raw[srcRow] & 0xff;
            int src = srcRow + 1;
            int dst = row * bytesPerRow;
            int prev = dst - bytesPerRow;
            for (int i = 0; i < bytesPerRow; i++) {
                int value = raw[src + i] & 0xff;
                int left = i >= filterStride ? pixels[dst + i - filterStride] & 0xff : 0;
                int up = row > 0 ? pixels[prev + i] & 0xff : 0;
                int upLeft = row > 0 && i >= filterStride ? pixels[prev + i - filterStride] & 0xff : 0;
                int out;
                switch (filter) {
                    case 0 -> out = value;
                    case 1 -> out = value + left;
                    case 2 -> out = value + up;
                    case 3 -> out = value + ((left + up) >>> 1);
                    case 4 -> out = value + paeth(left, up, upLeft);
                    default -> throw new IllegalArgumentException("bad PNG filter " + filter);
                }
                pixels[dst + i] = (byte) out;
            }
            srcRow += bytesPerRow + 1;
        }

        ByteBuffer output = MemoryUtil.memAlloc(width * height * desiredChannels);
        for (int row = 0; row < height; row++) {
            int rowStart = row * bytesPerRow;
            for (int col = 0; col < width; col++) {
                int r;
                int g;
                int b;
                int a = 255;
                if (bitDepth == 16) {
                    int sampleBytes = channels * 2;
                    int index = rowStart + col * sampleBytes;
                    if (colorType == 0) {
                        r = g = b = pixels[index] & 0xff;
                        if (transparency != null && transparency.length >= 2) {
                            int key = ((transparency[0] & 0xff) << 8) | (transparency[1] & 0xff);
                            int rawSample = ((pixels[index] & 0xff) << 8) | (pixels[index + 1] & 0xff);
                            if (rawSample == key) {
                                a = 0;
                            }
                        }
                    } else if (colorType == 2) {
                        r = pixels[index] & 0xff;
                        g = pixels[index + 2] & 0xff;
                        b = pixels[index + 4] & 0xff;
                        if (transparency != null && transparency.length >= 6) {
                            int kr = ((transparency[0] & 0xff) << 8) | (transparency[1] & 0xff);
                            int kg = ((transparency[2] & 0xff) << 8) | (transparency[3] & 0xff);
                            int kb = ((transparency[4] & 0xff) << 8) | (transparency[5] & 0xff);
                            int rr = ((pixels[index] & 0xff) << 8) | (pixels[index + 1] & 0xff);
                            int gg = ((pixels[index + 2] & 0xff) << 8) | (pixels[index + 3] & 0xff);
                            int bb = ((pixels[index + 4] & 0xff) << 8) | (pixels[index + 5] & 0xff);
                            if (rr == kr && gg == kg && bb == kb) {
                                a = 0;
                            }
                        }
                    } else if (colorType == 4) {
                        r = g = b = pixels[index] & 0xff;
                        a = pixels[index + 2] & 0xff;
                    } else {
                        r = pixels[index] & 0xff;
                        g = pixels[index + 2] & 0xff;
                        b = pixels[index + 4] & 0xff;
                        a = pixels[index + 6] & 0xff;
                    }
                } else {
                    int max = (1 << bitDepth) - 1;
                    if (colorType == 0) {
                        int rawGray = bitDepth == 8 ? (pixels[rowStart + col] & 0xff)
                            : bitDepth == 16 ? sampleComponent(pixels, rowStart, col, channels, 0) : sampleAt(pixels, rowStart, col, bitDepth, channels, colorType);
                        int gray = bitDepth == 16 ? rawGray : (rawGray * 255) / max;
                        r = g = b = gray;
                        if (transparency != null && transparency.length >= 2) {
                            int key = ((transparency[0] & 0xff) << 8) | (transparency[1] & 0xff);
                            if (rawGray == key) {
                                a = 0;
                            }
                        }
                    } else if (colorType == 2) {
                        int rr = bitDepth == 8 ? (pixels[rowStart + col * 3] & 0xff)
                            : sampleComponent(pixels, rowStart, col, channels, 0);
                        int gg = bitDepth == 8 ? (pixels[rowStart + col * 3 + 1] & 0xff)
                            : sampleComponent(pixels, rowStart, col, channels, 1);
                        int bb = bitDepth == 8 ? (pixels[rowStart + col * 3 + 2] & 0xff)
                            : sampleComponent(pixels, rowStart, col, channels, 2);
                        r = rr;
                        g = gg;
                        b = bb;
                        if (transparency != null && transparency.length >= 6) {
                            int kr = ((transparency[0] & 0xff) << 8) | (transparency[1] & 0xff);
                            int kg = ((transparency[2] & 0xff) << 8) | (transparency[3] & 0xff);
                            int kb = ((transparency[4] & 0xff) << 8) | (transparency[5] & 0xff);
                            if (rr == kr && gg == kg && bb == kb) {
                                a = 0;
                            }
                        }
                    } else if (colorType == 4) {
                        int gray = bitDepth == 8 ? (pixels[rowStart + col * 2] & 0xff)
                            : sampleComponent(pixels, rowStart, col, channels, 0);
                        int alpha = bitDepth == 8 ? (pixels[rowStart + col * 2 + 1] & 0xff)
                            : sampleComponent(pixels, rowStart, col, channels, 1);
                        r = g = b = gray;
                        a = alpha;
                    } else if (colorType == 6) {
                        if (bitDepth == 8) {
                            int base = rowStart + col * 4;
                            r = pixels[base] & 0xff;
                            g = pixels[base + 1] & 0xff;
                            b = pixels[base + 2] & 0xff;
                            a = pixels[base + 3] & 0xff;
                        } else {
                            r = sampleComponent(pixels, rowStart, col, channels, 0);
                            g = sampleComponent(pixels, rowStart, col, channels, 1);
                            b = sampleComponent(pixels, rowStart, col, channels, 2);
                            a = sampleComponent(pixels, rowStart, col, channels, 3);
                        }
                    } else {
                        int index = bitDepth == 8 ? (pixels[rowStart + col] & 0xff)
                            : sampleAt(pixels, rowStart, col, bitDepth, channels, colorType);
                        if (index * 3 + 2 < palette.length) {
                            r = palette[index * 3] & 0xff;
                            g = palette[index * 3 + 1] & 0xff;
                            b = palette[index * 3 + 2] & 0xff;
                        } else {
                            r = g = b = 0;
                        }
                        if (transparency != null && index < transparency.length) {
                            a = transparency[index] & 0xff;
                        }
                    }
                }
                int outIndex = (row * width + col) * desiredChannels;
                if (desiredChannels == 1) {
                    output.put(outIndex, (byte) ((r * 77 + g * 150 + b * 29) >>> 8));
                } else if (desiredChannels == 2) {
                    output.put(outIndex, (byte) ((r * 77 + g * 150 + b * 29) >>> 8));
                    output.put(outIndex + 1, (byte) a);
                } else if (desiredChannels == 3) {
                    output.put(outIndex, (byte) r);
                    output.put(outIndex + 1, (byte) g);
                    output.put(outIndex + 2, (byte) b);
                } else {
                    output.put(outIndex, (byte) r);
                    output.put(outIndex + 1, (byte) g);
                    output.put(outIndex + 2, (byte) b);
                    output.put(outIndex + 3, (byte) a);
                }
            }
        }
        if (x != null && x.capacity() > 0) {
            x.put(0, width);
        }
        if (y != null && y.capacity() > 0) {
            y.put(0, height);
        }
        if (channelsInFile != null && channelsInFile.capacity() > 0) {
            channelsInFile.put(0, channels);
        }
        output.limit(width * height * desiredChannels);
        return output;
    }

    private static ByteBuffer decode8ToRgba(final byte[] raw, final int width, final int height,
            final int bytesPerRow, final int channels, final int colorType, final byte[] palette,
            final byte[] transparency) {
        final int rowBytes = width * 4;
        final int total = rowBytes * height;
        final byte[] output = new byte[total];
        final int filterStride = channels;
        if (colorType == 6) {
            for (int row = 0; row < height; row++) {
                int src = row * (bytesPerRow + 1);
                int dst = row * rowBytes;
                unfilterRow(raw, src + 1, raw[src] & 0xff, filterStride, output, dst,
                    row > 0 ? output : null, dst - rowBytes, bytesPerRow);
            }
        } else {
            byte[] previous = new byte[bytesPerRow];
            byte[] current = new byte[bytesPerRow];
            boolean hasPrevious = false;
            for (int row = 0; row < height; row++) {
                int src = row * (bytesPerRow + 1);
                unfilterRow(raw, src + 1, raw[src] & 0xff, filterStride, current, 0,
                    hasPrevious ? previous : null, 0, bytesPerRow);
                int out = row * rowBytes;
                if (colorType == 2) {
                    expandRgb(current, output, out, width, transparency);
                } else if (colorType == 4) {
                    expandGrayAlpha(current, output, out, width);
                } else if (colorType == 0) {
                    expandGray(current, output, out, width, transparency);
                } else {
                    expandPalette(current, output, out, width, palette, transparency);
                }
                byte[] swap = previous;
                previous = current;
                current = swap;
                hasPrevious = true;
            }
        }
        ByteBuffer result = MemoryUtil.memAlloc(total);
        result.put(output, 0, total);
        result.position(0);
        result.limit(total);
        return result;
    }

    private static void unfilterRow(final byte[] raw, final int src, final int filter, final int stride,
            final byte[] dst, final int dstOffset, final byte[] previous, final int prevOffset, final int length) {
        switch (filter) {
            case 0 -> System.arraycopy(raw, src, dst, dstOffset, length);
            case 1 -> {
                int first = Math.min(stride, length);
                for (int i = 0; i < first; i++) {
                    dst[dstOffset + i] = raw[src + i];
                }
                for (int i = first; i < length; i++) {
                    dst[dstOffset + i] = (byte) ((raw[src + i] & 0xff) + (dst[dstOffset + i - stride] & 0xff));
                }
            }
            case 2 -> {
                if (previous == null) {
                    System.arraycopy(raw, src, dst, dstOffset, length);
                } else {
                    for (int i = 0; i < length; i++) {
                        dst[dstOffset + i] = (byte) ((raw[src + i] & 0xff) + (previous[prevOffset + i] & 0xff));
                    }
                }
            }
            case 3 -> {
                int first = Math.min(stride, length);
                if (previous == null) {
                    for (int i = 0; i < first; i++) {
                        dst[dstOffset + i] = raw[src + i];
                    }
                    for (int i = first; i < length; i++) {
                        dst[dstOffset + i] = (byte) ((raw[src + i] & 0xff)
                            + ((dst[dstOffset + i - stride] & 0xff) >>> 1));
                    }
                } else {
                    for (int i = 0; i < first; i++) {
                        dst[dstOffset + i] = (byte) ((raw[src + i] & 0xff)
                            + ((previous[prevOffset + i] & 0xff) >>> 1));
                    }
                    for (int i = first; i < length; i++) {
                        int left = dst[dstOffset + i - stride] & 0xff;
                        int up = previous[prevOffset + i] & 0xff;
                        dst[dstOffset + i] = (byte) ((raw[src + i] & 0xff) + ((left + up) >>> 1));
                    }
                }
            }
            case 4 -> {
                int first = Math.min(stride, length);
                if (previous == null) {
                    for (int i = 0; i < first; i++) {
                        dst[dstOffset + i] = raw[src + i];
                    }
                    for (int i = first; i < length; i++) {
                        dst[dstOffset + i] = (byte) ((raw[src + i] & 0xff)
                            + (dst[dstOffset + i - stride] & 0xff));
                    }
                } else {
                    for (int i = 0; i < first; i++) {
                        dst[dstOffset + i] = (byte) ((raw[src + i] & 0xff)
                            + (previous[prevOffset + i] & 0xff));
                    }
                    for (int i = first; i < length; i++) {
                        int left = dst[dstOffset + i - stride] & 0xff;
                        int up = previous[prevOffset + i] & 0xff;
                        int upLeft = previous[prevOffset + i - stride] & 0xff;
                        dst[dstOffset + i] = (byte) ((raw[src + i] & 0xff) + paeth(left, up, upLeft));
                    }
                }
            }
            default -> throw new IllegalArgumentException("bad PNG filter " + filter);
        }
    }

    private static void expandRgb(final byte[] row, final byte[] output, final int offset, final int width,
            final byte[] transparency) {
        if (transparency != null && transparency.length >= 6) {
            int kr = ((transparency[0] & 0xff) << 8) | (transparency[1] & 0xff);
            int kg = ((transparency[2] & 0xff) << 8) | (transparency[3] & 0xff);
            int kb = ((transparency[4] & 0xff) << 8) | (transparency[5] & 0xff);
            for (int col = 0, src = 0, dst = offset; col < width; col++, src += 3, dst += 4) {
                int r = row[src] & 0xff;
                int g = row[src + 1] & 0xff;
                int b = row[src + 2] & 0xff;
                output[dst] = (byte) r;
                output[dst + 1] = (byte) g;
                output[dst + 2] = (byte) b;
                output[dst + 3] = (byte) (r == kr && g == kg && b == kb ? 0 : 255);
            }
        } else {
            for (int col = 0, src = 0, dst = offset; col < width; col++, src += 3, dst += 4) {
                output[dst] = row[src];
                output[dst + 1] = row[src + 1];
                output[dst + 2] = row[src + 2];
                output[dst + 3] = (byte) 255;
            }
        }
    }

    private static void expandGrayAlpha(final byte[] row, final byte[] output, final int offset, final int width) {
        for (int col = 0, src = 0, dst = offset; col < width; col++, src += 2, dst += 4) {
            byte gray = row[src];
            output[dst] = gray;
            output[dst + 1] = gray;
            output[dst + 2] = gray;
            output[dst + 3] = row[src + 1];
        }
    }

    private static void expandGray(final byte[] row, final byte[] output, final int offset, final int width,
            final byte[] transparency) {
        if (transparency != null && transparency.length >= 2) {
            int key = ((transparency[0] & 0xff) << 8) | (transparency[1] & 0xff);
            for (int col = 0, dst = offset; col < width; col++, dst += 4) {
                int gray = row[col] & 0xff;
                output[dst] = (byte) gray;
                output[dst + 1] = (byte) gray;
                output[dst + 2] = (byte) gray;
                output[dst + 3] = (byte) (gray == key ? 0 : 255);
            }
        } else {
            for (int col = 0, dst = offset; col < width; col++, dst += 4) {
                byte gray = row[col];
                output[dst] = gray;
                output[dst + 1] = gray;
                output[dst + 2] = gray;
                output[dst + 3] = (byte) 255;
            }
        }
    }

    private static void expandPalette(final byte[] row, final byte[] output, final int offset, final int width,
            final byte[] palette, final byte[] transparency) {
        for (int col = 0, dst = offset; col < width; col++, dst += 4) {
            int index = row[col] & 0xff;
            if (index * 3 + 2 < palette.length) {
                output[dst] = palette[index * 3];
                output[dst + 1] = palette[index * 3 + 1];
                output[dst + 2] = palette[index * 3 + 2];
            } else {
                output[dst] = 0;
                output[dst + 1] = 0;
                output[dst + 2] = 0;
            }
            output[dst + 3] = (byte) (transparency != null && index < transparency.length
                ? transparency[index] & 0xff : 255);
        }
    }

    private static boolean isRawPanorama(final byte[] data) {
        if (data.length < 16) {
            return false;
        }
        return data[0] == 'T' && data[1] == 'R' && data[2] == 'I' && data[3] == 'D'
                && data[4] == 'R' && data[5] == 'G' && data[6] == 'B' && data[7] == 'U';
    }

    private static ByteBuffer decodeRawPanorama(final byte[] data, final IntBuffer x, final IntBuffer y,
            final IntBuffer channelsInFile, final int desiredChannels) {
        int width = (data[8] & 0xff) | ((data[9] & 0xff) << 8) | ((data[10] & 0xff) << 16) | ((data[11] & 0xff) << 24);
        int height = (data[12] & 0xff) | ((data[13] & 0xff) << 8) | ((data[14] & 0xff) << 16) | ((data[15] & 0xff) << 24);
        long rowBytes = (long) width * 3L;
        if (width <= 0 || height <= 0 || 16L + rowBytes * height != data.length) {
            throw new IllegalArgumentException("invalid raw panorama");
        }
        int pixels = width * height;
        ByteBuffer output = MemoryUtil.memAlloc(pixels * desiredChannels);
        if (desiredChannels == 4) {
            for (int row = 0; row < height; row++) {
                int src = 16 + row * (int) rowBytes;
                int dst = row * width * 4;
                if (row == 0) {
                    for (int px = 0; px < width; px++, src += 3) {
                        int di = px * 4;
                        output.put(di, data[src]);
                        output.put(di + 1, data[src + 1]);
                        output.put(di + 2, data[src + 2]);
                        output.put(di + 3, (byte) 255);
                    }
                } else {
                    int prev = dst - width * 4;
                    for (int px = 0; px < width; px++, src += 3) {
                        int di = dst + px * 4;
                        int pi = prev + px * 4;
                        output.put(di, (byte) (data[src] + output.get(pi)));
                        output.put(di + 1, (byte) (data[src + 1] + output.get(pi + 1)));
                        output.put(di + 2, (byte) (data[src + 2] + output.get(pi + 2)));
                        output.put(di + 3, (byte) 255);
                    }
                }
            }
        } else {
            byte[] rgba = new byte[pixels * 4];
            for (int row = 0; row < height; row++) {
                int src = 16 + row * (int) rowBytes;
                int dst = row * width * 4;
                int prev = dst - width * 4;
                for (int px = 0; px < width; px++) {
                    int si = src + px * 3;
                    int di = dst + px * 4;
                    for (int channel = 0; channel < 3; channel++) {
                        int value = data[si + channel] & 0xff;
                        if (row > 0) {
                            value += rgba[prev + px * 4 + channel] & 0xff;
                        }
                        rgba[di + channel] = (byte) value;
                    }
                    rgba[di + 3] = (byte) 255;
                }
            }
            for (int i = 0, src = 0, dst = 0; i < pixels; i++, src += 4) {
                int r = rgba[src] & 0xff;
                int g = rgba[src + 1] & 0xff;
                int b = rgba[src + 2] & 0xff;
                if (desiredChannels == 1) {
                    output.put(dst++, (byte) ((r * 77 + g * 150 + b * 29) >>> 8));
                } else if (desiredChannels == 2) {
                    output.put(dst++, (byte) ((r * 77 + g * 150 + b * 29) >>> 8));
                    output.put(dst++, (byte) 255);
                } else {
                    output.put(dst++, (byte) r);
                    output.put(dst++, (byte) g);
                    output.put(dst++, (byte) b);
                }
            }
        }
        output.position(0);
        output.limit(pixels * desiredChannels);
        if (x != null && x.capacity() > 0) {
            x.put(0, width);
        }
        if (y != null && y.capacity() > 0) {
            y.put(0, height);
        }
        if (channelsInFile != null && channelsInFile.capacity() > 0) {
            channelsInFile.put(0, 3);
        }
        return output;
    }

    private static int dataAt(final byte[] b, final int i) {
        return i < b.length ? b[i] & 0xff : 0;
    }

    private static int sampleComponent(final byte[] pixels, final int rowStart, final int col, final int channels,
            final int component) {
        int index = rowStart + (col * channels + component) * 2;
        return ((pixels[index] & 0xff) << 8) | (pixels[index + 1] & 0xff);
    }

    private static int sampleAt(final byte[] pixels, final int rowStart, final int col, final int bitDepth,
            final int channels, final int colorType) {
        int bitIndex = col * channels * bitDepth;
        int byteIndex = rowStart + (bitIndex >> 3);
        int shift = bitIndex & 7;
        int value = 0;
        if (bitDepth == 8) {
            return pixels[byteIndex] & 0xff;
        }
        int mask = (1 << bitDepth) - 1;
        int bits = 8 - shift;
        value = (pixels[byteIndex] & 0xff) >> (8 - bitDepth - shift);
        if (shift + bitDepth > 8) {
            value = ((pixels[byteIndex] & 0xff) << (shift + bitDepth - 8))
                | ((pixels[byteIndex + 1] & 0xff) >> (16 - shift - bitDepth));
        }
        return value & mask;
    }

    public static void stbi_image_free(final ByteBuffer buffer) {
        MemoryUtil.memFree(buffer);
    }

    public static void nstbi_image_free(final long address) {
        MemoryUtil.nmemFree(address);
    }
}
