package org.lwjgl.util.freetype;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import org.lwjgl.PointerBuffer;

/** Browser-side stand-in for FreeType; font outlines are not rasterised yet. */
public class FreeType {
    public static final int FT_ENCODING_UNICODE = 1970170211;
    public static final int FT_FACE_FLAG_SCALABLE = 1;
    public static final int FT_FACE_FLAG_FIXED_SIZES = 2;
    public static final int FT_FACE_FLAG_SFNT = 8;
    public static final int FT_LOAD_DEFAULT = 0;
    public static final int FT_LOAD_NO_SCALE = 1;
    public static final int FT_LOAD_RENDER = 4;

    protected FreeType() {
    }

    public static int FT_Init_FreeType(final PointerBuffer library) {
        if (library != null && library.capacity() > 0) {
            library.put(0, 1L);
        }
        return 0;
    }

    public static int FT_Done_Library(final long library) {
        return 0;
    }

    public static int FT_New_Memory_Face(final long library, final ByteBuffer file, final long faceIndex,
        final PointerBuffer face) {
        if (face != null && face.capacity() > 0) {
            face.put(0, FT_Face.allocate());
        }
        return 0;
    }

    public static int FT_Done_Face(final FT_Face face) {
        return 0;
    }

    public static String FT_Get_Font_Format(final FT_Face face) {
        return "TrueType";
    }

    public static int FT_Select_Charmap(final FT_Face face, final int encoding) {
        return 0;
    }

    public static int FT_Set_Pixel_Sizes(final FT_Face face, final int width, final int height) {
        return 0;
    }

    public static int FT_Set_Transform(final FT_Face face, final Object matrix, final FT_Vector delta) {
        return 0;
    }

    public static long FT_Get_First_Char(final FT_Face face, final IntBuffer agindex) {
        if (agindex != null && agindex.capacity() > 0) {
            agindex.put(0, 0);
        }
        return 0L;
    }

    public static long FT_Get_Next_Char(final FT_Face face, final long charCode, final IntBuffer agindex) {
        if (agindex != null && agindex.capacity() > 0) {
            agindex.put(0, 0);
        }
        return 0L;
    }

    public static int FT_Load_Glyph(final FT_Face face, final int glyphIndex, final int loadFlags) {
        return 0;
    }

    public static String FT_Error_String(final int errorCode) {
        return errorCode == 0 ? "no error" : "FreeType error " + errorCode;
    }

    public static long getLibrary() {
        return 1L;
    }
}
