package org.lwjgl.sdl;

import org.lwjgl.system.SharedLibrary;

/** Browser-side stand-in for the SDL library handle. */
public final class SDL {
    private static final SharedLibrary LIBRARY = new SharedLibrary() {
    };

    private SDL() {
    }

    public static SharedLibrary getLibrary() {
        return LIBRARY;
    }
}
