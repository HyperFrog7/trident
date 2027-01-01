package org.lwjgl.sdl;

/** Browser-side stand-in for SDL initialization. */
public class SDLInit {
    public static final int SDL_INIT_AUDIO = 0x10;
    public static final int SDL_INIT_VIDEO = 0x20;
    public static final int SDL_INIT_JOYSTICK = 0x200;
    public static final int SDL_INIT_HAPTIC = 0x1000;
    public static final int SDL_INIT_GAMEPAD = 0x2000;
    public static final int SDL_INIT_EVENTS = 0x4000;
    public static final int SDL_INIT_SENSOR = 0x8000;
    public static final int SDL_INIT_CAMERA = 0x10000;

    protected SDLInit() {
    }

    public static boolean SDL_Init(final int flags) {
        return true;
    }

    public static boolean SDL_InitSubSystem(final int flags) {
        return true;
    }

    public static void SDL_QuitSubSystem(final int flags) {
    }

    public static int SDL_WasInit(final int flags) {
        return flags;
    }

    public static void SDL_Quit() {
    }

    public static boolean SDL_IsMainThread() {
        return true;
    }

    public static boolean SDL_SetAppMetadata(final CharSequence name, final CharSequence version, final CharSequence identifier) {
        return true;
    }

    public static boolean SDL_SetAppMetadataProperty(final CharSequence name, final CharSequence value) {
        return true;
    }

    public static String SDL_GetAppMetadataProperty(final CharSequence name) {
        return null;
    }
}
