package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

/** Browser-side stand-in for SDL hint storage. */
public class SDLHints {
    private static final Map<String, String> VALUES = new HashMap<>();

    protected SDLHints() {
    }

    public static boolean SDL_SetHint(final CharSequence name, final CharSequence value) {
        VALUES.put(name.toString(), value == null ? "" : value.toString());
        return true;
    }

    public static boolean SDL_SetHint(final ByteBuffer name, final ByteBuffer value) {
        return SDL_SetHint(org.lwjgl.system.MemoryUtil.memUTF8(name), org.lwjgl.system.MemoryUtil.memUTF8(value));
    }

    public static String SDL_GetHint(final CharSequence name) {
        return VALUES.get(name.toString());
    }

    public static boolean SDL_GetHintBoolean(final CharSequence name, final boolean defaultValue) {
        String value = VALUES.get(name.toString());
        if (value == null) {
            return defaultValue;
        }
        return !value.equals("0") && !value.equalsIgnoreCase("false");
    }

    public static void SDL_ResetHints() {
        VALUES.clear();
    }
}
