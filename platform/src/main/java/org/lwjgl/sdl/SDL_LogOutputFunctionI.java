package org.lwjgl.sdl;

/** Browser-side stand-in for SDL's log output callback. */
public interface SDL_LogOutputFunctionI {
    void invoke(long userdata, int category, int priority, long message);
}
