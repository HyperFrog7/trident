package org.lwjgl.util.freetype;

/** Browser-side stand-in for a FreeType transform matrix. */
public class FT_Matrix {
    public long xx;
    public long xy;
    public long yx;
    public long yy;

    public FT_Matrix set(final long xx, final long xy, final long yx, final long yy) {
        this.xx = xx;
        this.xy = xy;
        this.yx = yx;
        this.yy = yy;
        return this;
    }
}
