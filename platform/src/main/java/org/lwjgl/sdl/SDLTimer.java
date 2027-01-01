package org.lwjgl.sdl;

/** Browser-side stand-in for SDL timers. */
public class SDLTimer {
    private static final long START = System.nanoTime();

    protected SDLTimer() {
    }

    public static long SDL_GetTicks() {
        return (System.nanoTime() - START) / 1_000_000L;
    }

    public static long SDL_GetTicksNS() {
        return System.nanoTime() - START;
    }

    public static long SDL_GetPerformanceCounter() {
        return System.nanoTime();
    }

    public static long SDL_GetPerformanceFrequency() {
        return 1_000_000_000L;
    }

    public static void SDL_Delay(final int milliseconds) {
    }

    public static void SDL_DelayNS(final long nanoseconds) {
    }

    public static long SDL_SECONDS_TO_NS(final long seconds) {
        return seconds * 1_000_000_000L;
    }
}
