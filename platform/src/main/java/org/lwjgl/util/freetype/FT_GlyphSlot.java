package org.lwjgl.util.freetype;

import java.nio.ByteBuffer;

/** Browser-side stand-in for a FreeType glyph slot. */
public class FT_GlyphSlot {
    private final FT_Bitmap bitmap = new FT_Bitmap();
    private final FT_Vector advance = new FT_Vector();

    public FT_Bitmap bitmap() {
        return bitmap;
    }

    public FT_Vector advance() {
        return advance;
    }

    public int bitmap_left() {
        return 0;
    }

    public int bitmap_top() {
        return 0;
    }
}
