package org.lwjgl.util.freetype;

/** Browser-side stand-in for a FreeType face handle. */
public class FT_Face {
    private static long nextHandle = 1L;
    private final long address;
    private final FT_GlyphSlot glyphSlot = new FT_GlyphSlot();

    private FT_Face(final long address) {
        this.address = address;
    }

    static long allocate() {
        return nextHandle++;
    }

    public static FT_Face create(final long address) {
        return new FT_Face(address);
    }

    public long address() {
        return address;
    }

    public FT_GlyphSlot glyph() {
        return glyphSlot;
    }

    public int num_glyphs() {
        return 0;
    }

    public int face_flags() {
        return 0;
    }
}
