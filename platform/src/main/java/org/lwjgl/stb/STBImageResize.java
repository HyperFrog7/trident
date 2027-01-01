package org.lwjgl.stb;

import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryUtil;

/** Browser-side linear resize for stb_image_resize's uint8 entry point. */
public class STBImageResize {
    protected STBImageResize() {
    }

    public static long nstbir_resize_uint8_linear(final long input, final int inputWidth, final int inputHeight,
        final int inputStride, final long output, final int outputWidth, final int outputHeight, final int outputStride,
        final int channels) {
        if (inputWidth <= 0 || inputHeight <= 0 || outputWidth <= 0 || outputHeight <= 0
            || channels <= 0 || channels > 4) {
            return 0L;
        }
        int inStride = inputStride > 0 ? inputStride : inputWidth * channels;
        int outStride = outputStride > 0 ? outputStride : outputWidth * channels;
        ByteBuffer source = MemoryUtil.memByteBuffer(input, inputHeight * inStride);
        ByteBuffer target = MemoryUtil.memByteBuffer(output, outputHeight * outStride);
        if (source == null || target == null) {
            return 0L;
        }
        for (int y = 0; y < outputHeight; y++) {
            float sy = ((y + 0.5F) * inputHeight / outputHeight) - 0.5F;
            int y0 = (int) Math.floor(sy);
            float fy = sy - y0;
            int y1 = y0 + 1;
            if (y0 < 0) {
                y0 = 0;
                y1 = 0;
                fy = 0;
            }
            if (y1 >= inputHeight) {
                y1 = inputHeight - 1;
            }
            if (y0 >= inputHeight) {
                y0 = inputHeight - 1;
            }
            for (int x = 0; x < outputWidth; x++) {
                float sx = ((x + 0.5F) * inputWidth / outputWidth) - 0.5F;
                int x0 = (int) Math.floor(sx);
                float fx = sx - x0;
                int x1 = x0 + 1;
                if (x0 < 0) {
                    x0 = 0;
                    x1 = 0;
                    fx = 0;
                }
                if (x1 >= inputWidth) {
                    x1 = inputWidth - 1;
                }
                if (x0 >= inputWidth) {
                    x0 = inputWidth - 1;
                }
                int dstBase = y * outStride + x * channels;
                int i00 = y0 * inStride + x0 * channels;
                int i10 = y0 * inStride + x1 * channels;
                int i01 = y1 * inStride + x0 * channels;
                int i11 = y1 * inStride + x1 * channels;
                for (int c = 0; c < channels; c++) {
                    float top = (source.get(i00 + c) & 0xff) * (1.0F - fx) + (source.get(i10 + c) & 0xff) * fx;
                    float bottom = (source.get(i01 + c) & 0xff) * (1.0F - fx) + (source.get(i11 + c) & 0xff) * fx;
                    int value = Math.round(top * (1.0F - fy) + bottom * fy);
                    if (value < 0) {
                        value = 0;
                    } else if (value > 255) {
                        value = 255;
                    }
                    target.put(dstBase + c, (byte) value);
                }
            }
        }
        return 1L;
    }
}
