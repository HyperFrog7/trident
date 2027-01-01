package org.lwjgl.sdl;

import org.lwjgl.system.MemoryStack;

/** Browser-side stand-in for the SDL event queue. */
public class SDLEvents {
    protected SDLEvents() {
    }

    public static void SDL_PumpEvents() {
    }

    public static boolean SDL_PollEvent(final SDL_Event event) {
        SdlState.Event next = SdlState.poll();
        if (next == null) {
            return false;
        }
        event.fill(next);
        return true;
    }

    public static void SDL_FlushEvents(final int minType, final int maxType) {
        SdlState.flush(minType, maxType);
    }

    public static void SDL_FlushEvent(final int type) {
        SdlState.flush(type, type);
    }

    public static long SDL_GetWindowFromEvent(final SDL_Event event) {
        return SdlState.WINDOW_HANDLE;
    }

    public static boolean SDL_PushEvent(final SDL_Event event) {
        return true;
    }

    public static boolean SDL_WaitEvent(final SDL_Event event) {
        return SDL_PollEvent(event);
    }

    public static boolean SDL_WaitEventTimeout(final SDL_Event event, final int timeout) {
        return SDL_PollEvent(event);
    }

    public static boolean SDL_HasEvent(final int type) {
        return false;
    }

    public static boolean SDL_HasEvents(final int minType, final int maxType) {
        return false;
    }

    public static void SDL_SetEventEnabled(final int type, final boolean enabled) {
    }

    public static boolean SDL_EventEnabled(final int type) {
        return true;
    }

    public static int SDL_RegisterEvents(final int count) {
        return 0x8000;
    }
}
