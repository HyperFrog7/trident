package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import org.lwjgl.system.MemoryUtil;

/** Minimal property store for SDL properties ids. */
public class SDLProperties {
    private static final Map<Integer, Map<String, Object>> STORES = new HashMap<>();
    private static int nextId = 1;
    private static final int GLOBAL_ID = 0;

    protected SDLProperties() {
    }

    public static int SDL_GetGlobalProperties() {
        return GLOBAL_ID;
    }

    public static int SDL_CreateProperties() {
        STORES.put(nextId, new HashMap<>());
        return nextId++;
    }

    public static void SDL_DestroyProperties(final int props) {
        STORES.remove(props);
    }

    private static Map<String, Object> store(final int props) {
        return STORES.computeIfAbsent(props, id -> new HashMap<>());
    }

    public static boolean SDL_SetPointerProperty(final int props, final CharSequence name, final long value) {
        store(props).put(name.toString(), value);
        return true;
    }

    public static boolean SDL_SetPointerProperty(final int props, final ByteBuffer name, final long value) {
        return SDL_SetPointerProperty(props, MemoryUtil.memUTF8(name), value);
    }

    public static long SDL_GetPointerProperty(final int props, final CharSequence name, final long defaultValue) {
        Object value = store(props).get(name.toString());
        return value instanceof Long l ? l : defaultValue;
    }

    public static long SDL_GetPointerProperty(final int props, final ByteBuffer name, final long defaultValue) {
        return SDL_GetPointerProperty(props, MemoryUtil.memUTF8(name), defaultValue);
    }
}
