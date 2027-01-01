package org.lwjgl.sdl;

/** Browser-side stand-in for SDL miscellaneous calls. */
public class SDLMisc {
    protected SDLMisc() {
    }

    public static boolean SDL_OpenURL(final CharSequence url) {
        return false;
    }
}
