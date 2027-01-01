package org.lwjgl.stb;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

/** Browser-side stand-in for stb_image_write. */
public class STBImageWrite {
    protected STBImageWrite() {
    }

    public static int nstbi_write_png_to_func(final long callback, final long user, final int width, final int height,
        final int comp, final long data, final int stride) {
        return 0;
    }

    public static boolean stbi_write_png_to_func(final STBIWriteCallbackI callback, final long user, final int width,
        final int height, final int comp, final ByteBuffer data, final int stride) {
        return false;
    }
}
