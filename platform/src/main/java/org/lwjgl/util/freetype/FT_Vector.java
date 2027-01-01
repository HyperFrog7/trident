package org.lwjgl.util.freetype;

import org.lwjgl.system.MemoryStack;

/** Browser-side stand-in for a FreeType vector. */
public class FT_Vector {
    private long x;
    private long y;

    public FT_Vector set(final long x, final long y) {
        this.x = x;
        this.y = y;
        return this;
    }

    public long x() {
        return x;
    }

    public long y() {
        return y;
    }

    public static FT_Vector malloc(final MemoryStack stack) {
        return new FT_Vector();
    }
}
