package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryUtil;

/** Browser-side stand-in for the SDL clipboard. */
public class SDLClipboard {
    protected SDLClipboard() {
    }

    public static String SDL_GetClipboardText() {
        return SdlState.clipboard;
    }

    public static boolean SDL_SetClipboardText(final CharSequence text) {
        SdlState.clipboard = text == null ? "" : text.toString();
        SdlState.pendingClipboardWrite = SdlState.clipboard;
        return true;
    }

    public static boolean SDL_SetClipboardText(final ByteBuffer text) {
        return SDL_SetClipboardText(text == null ? "" : MemoryUtil.memUTF8(text));
    }

    public static boolean SDL_HasClipboardText() {
        return !SdlState.clipboard.isEmpty();
    }
}
