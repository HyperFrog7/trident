package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

/** Browser-side stand-in for SDL pixel format queries. */
public class SDLPixels {
    public static final float SDL_ALPHA_OPAQUE_FLOAT = 1.0F;
    public static final float SDL_ALPHA_TRANSPARENT_FLOAT = 0.0F;

    protected SDLPixels() {
    }

    public static String SDL_GetPixelFormatName(final int format) {
        return "SDL_PIXELFORMAT_RGBA8888";
    }

    public static SDL_PixelFormatDetails SDL_GetPixelFormatDetails(final int format) {
        SDL_PixelFormatDetails details = new SDL_PixelFormatDetails();
        details.format(format);
        details.bits_per_pixel((byte) 32);
        details.bytes_per_pixel((byte) 4);
        details.Rbits((byte) 8);
        details.Gbits((byte) 8);
        details.Bbits((byte) 8);
        details.Abits((byte) 8);
        return details;
    }

    public static boolean SDL_GetMasksForPixelFormat(final int format, final IntBuffer bpp, final IntBuffer rmask,
        final IntBuffer gmask, final IntBuffer bmask, final IntBuffer amask) {
        if (bpp != null && bpp.capacity() > 0) {
            bpp.put(0, 32);
        }
        if (rmask != null && rmask.capacity() > 0) {
            rmask.put(0, 0x000000FF);
        }
        if (gmask != null && gmask.capacity() > 0) {
            gmask.put(0, 0x0000FF00);
        }
        if (bmask != null && bmask.capacity() > 0) {
            bmask.put(0, 0x00FF0000);
        }
        if (amask != null && amask.capacity() > 0) {
            amask.put(0, 0xFF000000);
        }
        return true;
    }

    public static int SDL_MapRGBA(final SDL_PixelFormatDetails format, final SDL_Palette palette, final byte r, final byte g,
        final byte b, final byte a) {
        return (r & 0xFF) | ((g & 0xFF) << 8) | ((b & 0xFF) << 16) | ((a & 0xFF) << 24);
    }

    public static int SDL_MapRGB(final SDL_PixelFormatDetails format, final SDL_Palette palette, final byte r, final byte g,
        final byte b) {
        return SDL_MapRGBA(format, palette, r, g, b, (byte) 0xFF);
    }

    public static void SDL_GetRGBA(final int pixel, final SDL_PixelFormatDetails format, final SDL_Palette palette,
        final ByteBuffer r, final ByteBuffer g, final ByteBuffer b, final ByteBuffer a) {
        r.put(0, (byte) (pixel & 0xFF));
        g.put(0, (byte) ((pixel >>> 8) & 0xFF));
        b.put(0, (byte) ((pixel >>> 16) & 0xFF));
        a.put(0, (byte) ((pixel >>> 24) & 0xFF));
    }

    public static void SDL_GetRGB(final int pixel, final SDL_PixelFormatDetails format, final SDL_Palette palette,
        final ByteBuffer r, final ByteBuffer g, final ByteBuffer b) {
        r.put(0, (byte) (pixel & 0xFF));
        g.put(0, (byte) ((pixel >>> 8) & 0xFF));
        b.put(0, (byte) ((pixel >>> 16) & 0xFF));
    }
}
