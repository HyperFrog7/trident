package org.lwjgl.stb;

/** Browser-side stand-in for stb_image_resize. */
public class STBImageResize {
    protected STBImageResize() {
    }

    public static int nstbir_resize_uint8_linear(final long input, final int inputWidth, final int inputHeight,
        final int inputStride, final long output, final int outputWidth, final int outputHeight, final int outputStride,
        final int channels) {
        return 1;
    }
}
