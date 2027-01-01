package org.lwjgl.sdl;

/** Browser-side stand-in for SDL's log output callback wrapper. */
public abstract class SDL_LogOutputFunction implements SDL_LogOutputFunctionI {
    public static SDL_LogOutputFunction create(final SDL_LogOutputFunctionI implementation) {
        if (implementation instanceof SDL_LogOutputFunction function) {
            return function;
        }
        return new SDL_LogOutputFunction() {
            @Override
            public void invoke(final long userdata, final int category, final int priority, final long message) {
                implementation.invoke(userdata, category, priority, message);
            }
        };
    }

    public void free() {
    }

    public void close() {
    }
}
