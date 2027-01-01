package org.lwjgl.sdl;

import java.nio.ByteBuffer;

/** Browser-side stand-in for SDL surface management. */
public class SDLSurface {
    protected SDLSurface() {
    }

    public static SDL_Surface SDL_CreateSurfaceFrom(final int width, final int height, final int format, final ByteBuffer pixels,
        final int pitch) {
        SDL_Surface surface = new SDL_Surface();
        surface.w(width).h(height).format(format).pixels(pixels).pitch(pitch);
        return surface;
    }

    public static boolean SDL_AddSurfaceAlternateImage(final SDL_Surface surface, final SDL_Surface image) {
        return true;
    }

    public static void SDL_DestroySurface(final SDL_Surface surface) {
    }
}
