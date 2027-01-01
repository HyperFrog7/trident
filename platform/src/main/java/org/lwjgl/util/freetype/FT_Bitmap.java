package org.lwjgl.util.freetype;

import java.nio.ByteBuffer;

/** Browser-side stand-in for a FreeType glyph bitmap. */
public class FT_Bitmap {
    public int width() {
        return 0;
    }

    public int rows() {
        return 0;
    }

    public byte pixel_mode() {
        return 2;
    }

    public ByteBuffer buffer(final long size) {
        return ByteBuffer.allocate((int) Math.max(0L, Math.min(size, Integer.MAX_VALUE)));
    }

    public ByteBuffer buffer(final int size) {
        return buffer((long) size);
    }
}
