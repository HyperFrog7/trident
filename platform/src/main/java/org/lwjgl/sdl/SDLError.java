package org.lwjgl.sdl;

import java.nio.ByteBuffer;

/** Browser-side stand-in for SDL error reporting. */
public class SDLError {
    protected SDLError() {
    }

    public static boolean SDL_SetError(final CharSequence message) {
        SdlState.setError(message == null ? "" : message.toString());
        return true;
    }

    public static boolean SDL_SetError(final ByteBuffer message) {
        SdlState.setError(message == null ? "" : org.lwjgl.system.MemoryUtil.memUTF8(message));
        return true;
    }

    public static boolean SDL_OutOfMemory() {
        SdlState.setError("Out of memory");
        return true;
    }

    public static String SDL_GetError() {
        return SdlState.error;
    }

    public static boolean SDL_ClearError() {
        SdlState.error = "";
        return true;
    }
}
