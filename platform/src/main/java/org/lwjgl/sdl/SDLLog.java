package org.lwjgl.sdl;

/** Browser-side stand-in for SDL logging configuration. */
public class SDLLog {
    protected SDLLog() {
    }

    public static void SDL_SetLogPriorities(final int priority) {
    }

    public static void SDL_SetLogPriority(final int category, final int priority) {
    }

    public static int SDL_GetLogPriority(final int category) {
        return 4;
    }

    public static void SDL_ResetLogPriorities() {
    }

    public static void SDL_SetLogOutputFunction(final SDL_LogOutputFunctionI callback, final long userdata) {
    }

    public static void SDL_Log(final CharSequence message) {
    }

    public static void SDL_LogInfo(final int category, final CharSequence message) {
    }

    public static void SDL_LogWarn(final int category, final CharSequence message) {
    }

    public static void SDL_LogError(final int category, final CharSequence message) {
    }
}
