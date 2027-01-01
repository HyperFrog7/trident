package org.lwjgl.sdl;

import java.nio.IntBuffer;
import java.nio.ByteBuffer;
import org.lwjgl.PointerBuffer;

/** Browser-side stand-in for SDL video and window management. */
public class SDLVideo {
    public static final long SDL_WINDOW_FULLSCREEN = 0x0000000000000001L;
    public static final long SDL_WINDOW_OPENGL = 0x0000000000000002L;
    public static final long SDL_WINDOW_HIDDEN = 0x0000000000000008L;
    public static final long SDL_WINDOW_BORDERLESS = 0x0000000000000010L;
    public static final long SDL_WINDOW_RESIZABLE = 0x0000000000000020L;
    public static final long SDL_WINDOW_HIGH_PIXEL_DENSITY = 0x0000000000002000L;

    protected SDLVideo() {
    }

    public static String SDL_GetCurrentVideoDriver() {
        return "emscripten";
    }

    public static IntBuffer SDL_GetDisplays() {
        return IntBuffer.wrap(new int[] {SdlState.PRIMARY_DISPLAY});
    }

    public static int SDL_GetPrimaryDisplay() {
        return SdlState.PRIMARY_DISPLAY;
    }

    public static String SDL_GetDisplayName(final int id) {
        return id == SdlState.PRIMARY_DISPLAY ? "Trident Display" : null;
    }

    public static boolean SDL_GetDisplayBounds(final int id, final SDL_Rect rect) {
        if (id != SdlState.PRIMARY_DISPLAY) {
            return false;
        }
        rect.x(0).y(0).w(SdlState.displayWidth).h(SdlState.displayHeight);
        return true;
    }

    public static PointerBuffer SDL_GetFullscreenDisplayModes(final int id) {
        if (id != SdlState.PRIMARY_DISPLAY) {
            return null;
        }
        SDL_DisplayMode mode = SdlState.defaultMode();
        PointerBuffer modes = PointerBuffer.create(1);
        modes.put(0, SdlState.registerMode(mode));
        return modes;
    }

    public static boolean SDL_GetClosestFullscreenDisplayMode(final int displayId, final int width, final int height,
        final float refreshRate, final boolean includeHighDensity, final SDL_DisplayMode mode) {
        mode.displayID(displayId).w(width).h(height).refresh_rate(refreshRate <= 0.0F ? 60.0F : refreshRate);
        return true;
    }

    public static SDL_DisplayMode SDL_GetDesktopDisplayMode(final int id) {
        return id == SdlState.PRIMARY_DISPLAY ? SdlState.defaultMode() : null;
    }

    public static SDL_DisplayMode SDL_GetCurrentDisplayMode(final int id) {
        return id == SdlState.PRIMARY_DISPLAY ? SdlState.defaultMode() : null;
    }

    public static int SDL_GetDisplayForWindow(final long window) {
        return SdlState.PRIMARY_DISPLAY;
    }

    public static float SDL_GetWindowPixelDensity(final long window) {
        return SdlState.pixelDensity;
    }

    public static int SDL_GetWindowProperties(final long window) {
        return 0;
    }

    public static boolean SDL_SetWindowFullscreenMode(final long window, final SDL_DisplayMode mode) {
        if (mode != null) {
            SdlState.displayWidth = mode.w();
            SdlState.displayHeight = mode.h();
        }
        return true;
    }

    public static SDL_DisplayMode SDL_GetWindowFullscreenMode(final long window) {
        return null;
    }

    public static long SDL_CreateWindow(final CharSequence title, final int width, final int height, final long flags) {
        SdlState.title = title == null ? "Minecraft" : title.toString();
        SdlState.windowWidth = width;
        SdlState.windowHeight = height;
        SdlState.windowedWidth = width;
        SdlState.windowedHeight = height;
        SdlState.windowFlags = flags;
        return SdlState.WINDOW_HANDLE;
    }

    public static long SDL_CreateWindow(final ByteBuffer title, final int width, final int height, final long flags) {
        return SDL_CreateWindow(org.lwjgl.system.MemoryUtil.memUTF8(title), width, height, flags);
    }

    public static long SDL_GetWindowFlags(final long window) {
        return SdlState.windowFlags;
    }

    public static boolean SDL_SetWindowTitle(final long window, final CharSequence title) {
        SdlState.title = title == null ? "" : title.toString();
        return true;
    }

    public static boolean SDL_SetWindowTitle(final long window, final ByteBuffer title) {
        return SDL_SetWindowTitle(window, org.lwjgl.system.MemoryUtil.memUTF8(title));
    }

    public static String SDL_GetWindowTitle(final long window) {
        return SdlState.title;
    }

    public static boolean SDL_SetWindowIcon(final long window, final SDL_Surface icon) {
        return true;
    }

    public static boolean SDL_SetWindowPosition(final long window, final int x, final int y) {
        if (x != -1 && x != 0x1FFF0000) {
            SdlState.windowX = x;
        }
        if (y != -1 && y != 0x1FFF0000) {
            SdlState.windowY = y;
        }
        return true;
    }

    public static boolean SDL_GetWindowPosition(final long window, final IntBuffer x, final IntBuffer y) {
        if (x != null && x.capacity() > 0) {
            x.put(0, SdlState.windowX);
        }
        if (y != null && y.capacity() > 0) {
            y.put(0, SdlState.windowY);
        }
        return true;
    }

    public static boolean SDL_SetWindowSize(final long window, final int width, final int height) {
        SdlState.windowWidth = Math.max(1, width);
        SdlState.windowHeight = Math.max(1, height);
        return true;
    }

    public static boolean SDL_GetWindowSize(final long window, final IntBuffer width, final IntBuffer height) {
        if (width != null && width.capacity() > 0) {
            width.put(0, SdlState.windowWidth);
        }
        if (height != null && height.capacity() > 0) {
            height.put(0, SdlState.windowHeight);
        }
        return true;
    }

    public static boolean SDL_GetWindowSizeInPixels(final long window, final IntBuffer width, final IntBuffer height) {
        if (width != null && width.capacity() > 0) {
            width.put(0, Math.max(1, SdlState.windowWidth));
        }
        if (height != null && height.capacity() > 0) {
            height.put(0, Math.max(1, SdlState.windowHeight));
        }
        return true;
    }

    public static boolean SDL_SetWindowMinimumSize(final long window, final int width, final int height) {
        return true;
    }

    public static boolean SDL_SetWindowMaximumSize(final long window, final int width, final int height) {
        return true;
    }

    public static boolean SDL_SetWindowBordered(final long window, final boolean bordered) {
        return true;
    }

    public static boolean SDL_SetWindowResizable(final long window, final boolean resizable) {
        return true;
    }

    public static boolean SDL_ShowWindow(final long window) {
        SdlState.windowFlags |= 0x0000000000000020L;
        return true;
    }

    public static boolean SDL_RestoreWindow(final long window) {
        return true;
    }

    public static boolean SDL_SetWindowFullscreen(final long window, final boolean fullscreen) {
        if (fullscreen) {
            SdlState.windowedWidth = SdlState.windowWidth;
            SdlState.windowedHeight = SdlState.windowHeight;
            SdlState.windowWidth = SdlState.displayWidth;
            SdlState.windowHeight = SdlState.displayHeight;
            SdlState.windowFlags |= SDL_WINDOW_FULLSCREEN;
        } else {
            SdlState.windowWidth = SdlState.windowedWidth;
            SdlState.windowHeight = SdlState.windowedHeight;
            SdlState.windowFlags &= ~SDL_WINDOW_FULLSCREEN;
        }
        SdlState.fullscreen = fullscreen;
        return true;
    }

    public static boolean SDL_SyncWindow(final long window) {
        return true;
    }

    public static boolean SDL_SetWindowMouseGrab(final long window, final boolean grabbed) {
        return true;
    }

    public static boolean SDL_DestroyWindowSurface(final long window) {
        return true;
    }

    public static void SDL_DestroyWindow(final long window) {
    }

    public static boolean SDL_WindowHasSurface(final long window) {
        return true;
    }

    public static boolean SDL_GL_LoadLibrary(final CharSequence path) {
        return true;
    }

    public static long SDL_GL_CreateContext(final long window) {
        return 1L;
    }

    public static boolean SDL_GL_MakeCurrent(final long window, final long context) {
        return true;
    }

    public static boolean SDL_GL_SetSwapInterval(final int interval) {
        return true;
    }

    public static boolean SDL_GL_SwapWindow(final long window) {
        return true;
    }

    public static boolean SDL_GL_DestroyContext(final long context) {
        return true;
    }

    public static void SDL_GL_UnloadLibrary() {
    }
}
