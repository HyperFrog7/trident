package org.lwjgl.sdl;

import java.nio.FloatBuffer;

/** Browser-side stand-in for SDL mouse state. */
public class SDLMouse {
    protected SDLMouse() {
    }

    public static boolean SDL_HasMouse() {
        return true;
    }

    public static long SDL_GetMouseFocus() {
        return SdlState.WINDOW_HANDLE;
    }

    public static int SDL_GetMouseState(final FloatBuffer x, final FloatBuffer y) {
        if (x != null && x.capacity() > 0) {
            x.put(0, SdlState.mouseX);
        }
        if (y != null && y.capacity() > 0) {
            y.put(0, SdlState.mouseY);
        }
        return SdlState.mouseButtons;
    }

    public static int SDL_GetGlobalMouseState(final FloatBuffer x, final FloatBuffer y) {
        if (x != null && x.capacity() > 0) {
            x.put(0, SdlState.globalMouseX);
        }
        if (y != null && y.capacity() > 0) {
            y.put(0, SdlState.globalMouseY);
        }
        return SdlState.mouseButtons;
    }

    public static int SDL_GetRelativeMouseState(final FloatBuffer x, final FloatBuffer y) {
        if (x != null && x.capacity() > 0) {
            x.put(0, SdlState.relativeMouseX);
        }
        if (y != null && y.capacity() > 0) {
            y.put(0, SdlState.relativeMouseY);
        }
        SdlState.relativeMouseX = 0.0F;
        SdlState.relativeMouseY = 0.0F;
        return SdlState.mouseButtons;
    }

    public static void SDL_WarpMouseInWindow(final long window, final float x, final float y) {
        SdlState.mouseX = x;
        SdlState.mouseY = y;
        SdlState.globalMouseX = SdlState.windowX + x;
        SdlState.globalMouseY = SdlState.windowY + y;
    }

    public static boolean SDL_SetWindowRelativeMouseMode(final long window, final boolean enabled) {
        SdlState.relativeMouse = enabled;
        return true;
    }

    public static boolean SDL_GetWindowRelativeMouseMode(final long window) {
        return SdlState.relativeMouse;
    }

    public static boolean SDL_CaptureMouse(final boolean enabled) {
        return true;
    }

    public static long SDL_CreateSystemCursor(final int shape) {
        long cursor = SdlState.nextCursor++;
        SdlState.cursorShapes.put(cursor, shape);
        return cursor;
    }

    public static boolean SDL_SetCursor(final long cursor) {
        SdlState.currentCursor = cursor;
        return true;
    }

    public static long SDL_GetCursor() {
        return SdlState.currentCursor;
    }

    public static long SDL_GetDefaultCursor() {
        return SdlState.defaultCursor;
    }

    public static void SDL_DestroyCursor(final long cursor) {
        SdlState.cursorShapes.remove(cursor);
    }

    public static boolean SDL_ShowCursor() {
        SdlState.cursorVisible = true;
        return true;
    }

    public static boolean SDL_HideCursor() {
        SdlState.cursorVisible = false;
        return true;
    }

    public static boolean SDL_CursorVisible() {
        return SdlState.cursorVisible;
    }
}
