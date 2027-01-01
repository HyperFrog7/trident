package org.lwjgl.sdl;

/** Browser-side stand-in for SDL platform detection. */
public class SDLPlatform {
    protected SDLPlatform() {
    }

    public static String SDL_GetPlatform() {
        return "Emscripten";
    }
}
