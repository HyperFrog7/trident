package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import java.nio.ShortBuffer;

/** Browser-side stand-in for SDL keyboard queries. */
public class SDLKeyboard {
    protected SDLKeyboard() {
    }

    public static boolean SDL_HasKeyboard() {
        return true;
    }

    public static long SDL_GetKeyboardFocus() {
        return SdlState.WINDOW_HANDLE;
    }

    public static ByteBuffer SDL_GetKeyboardState() {
        return ByteBuffer.wrap(SdlState.KEYBOARD_STATE);
    }

    public static void SDL_ResetKeyboard() {
        for (int i = 0; i < SdlState.KEYBOARD_STATE.length; i++) {
            SdlState.KEYBOARD_STATE[i] = 0;
        }
        SdlState.modState = 0;
    }

    public static short SDL_GetModState() {
        return SdlState.modState;
    }

    public static void SDL_SetModState(final short modState) {
        SdlState.modState = modState;
    }

    public static int SDL_GetKeyFromScancode(final int scancode, final short keymod, final boolean raw) {
        return SdlState.keyFromScancode(scancode, keymod);
    }

    public static int SDL_GetScancodeFromKey(final int key, final ShortBuffer keymod) {
        return SdlState.scancodeFromKey(key);
    }

    public static String SDL_GetKeyName(final int keycode) {
        return SdlState.keyName(keycode);
    }

    public static int SDL_GetKeyFromName(final CharSequence name) {
        return SdlState.keyFromName(name.toString());
    }

    public static int SDL_GetKeyFromName(final ByteBuffer name) {
        return SDL_GetKeyFromName(org.lwjgl.system.MemoryUtil.memUTF8(name));
    }

    public static int SDL_GetScancodeFromName(final CharSequence name) {
        int key = SdlState.keyFromName(name.toString());
        return SdlState.scancodeFromKey(key);
    }

    public static String SDL_GetScancodeName(final int scancode) {
        return SDL_GetKeyName(SDL_GetKeyFromScancode(scancode, (short) 0, false));
    }

    public static boolean SDL_StartTextInput(final long window) {
        TextInputBridge.setActive(true);
        return true;
    }

    public static boolean SDL_StopTextInput(final long window) {
        TextInputBridge.setActive(false);
        return true;
    }

    public static boolean SDL_ClearComposition(final long window) {
        return true;
    }

    public static boolean SDL_TextInputActive(final long window) {
        return true;
    }

    public static boolean SDL_SetTextInputArea(final long window, final SDL_Rect.Buffer rect, final int cursor) {
        return true;
    }

    public static boolean SDL_HasScreenKeyboardSupport() {
        return false;
    }

    public static boolean SDL_ScreenKeyboardShown(final long window) {
        return false;
    }
}
