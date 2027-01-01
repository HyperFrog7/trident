package org.lwjgl.sdl;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

/**
 * Browser-side SDL state shared by the org.lwjgl.sdl stand-ins.
 * The JavaScript input bridge feeds events and sizes into this class.
 */
final class SdlState {
    static final int PRIMARY_DISPLAY = 1;
    static final long WINDOW_HANDLE = 1L;

    static int displayWidth = 1280;
    static int displayHeight = 720;
    static int windowX;
    static int windowY;
    static int windowWidth = 1280;
    static int windowHeight = 720;
    static int windowedX;
    static int windowedY;
    static int windowedWidth = 1280;
    static int windowedHeight = 720;
    static boolean fullscreen;
    static long windowFlags;
    static float pixelDensity = 1.0F;
    static String title = "Minecraft";

    static String error = "";
    static final Map<Long, SDL_DisplayMode> MODES = new HashMap<>();
    static long nextModeAddress = 0x700000L;

    static final ArrayDeque<Event> EVENTS = new ArrayDeque<>();
    static final byte[] KEYBOARD_STATE = new byte[512];
    static short modState;
    static float mouseX;
    static float mouseY;
    static float globalMouseX;
    static float globalMouseY;
    static boolean relativeMouse;
    static boolean cursorVisible = true;
    static long currentCursor = 1L;
    static long defaultCursor = 1L;
    static long nextCursor = 2L;
    static final Map<Long, Integer> cursorShapes = new HashMap<>();
    static String clipboard = "";
    static String pendingClipboardWrite;
    static int mouseButtons;
    static float relativeMouseX;
    static float relativeMouseY;

    private SdlState() {
    }

    static long registerMode(final SDL_DisplayMode mode) {
        long address = nextModeAddress;
        nextModeAddress += 64L;
        MODES.put(address, mode);
        return address;
    }

    static SDL_DisplayMode modeAt(final long address) {
        SDL_DisplayMode mode = MODES.get(address);
        if (mode == null) {
            mode = defaultMode();
            MODES.put(address, mode);
        }
        return mode;
    }

    static SDL_DisplayMode defaultMode() {
        SDL_DisplayMode mode = new SDL_DisplayMode();
        mode.displayID(PRIMARY_DISPLAY);
        mode.format(0x16710);
        mode.w(displayWidth);
        mode.h(displayHeight);
        mode.pixel_density(pixelDensity);
        mode.refresh_rate(60.0F);
        mode.refresh_rate_numerator(60);
        mode.refresh_rate_denominator(1);
        return mode;
    }

    static void setError(final String message) {
        error = message == null ? "" : message;
    }

    static final class Event {
        int type;
        int windowId = (int) WINDOW_HANDLE;
        long timestamp;
        int scancode;
        int key;
        short mod;
        boolean repeat;
        String text;
        int start;
        int length;
        float x;
        float y;
        float xrel;
        float yrel;
        byte button;
        int wheelX;
        int wheelY;
        int data1;
        int data2;
        int displayId = PRIMARY_DISPLAY;
    }

    static void push(final Event event) {
        synchronized (EVENTS) {
            EVENTS.addLast(event);
        }
    }

    static Event poll() {
        synchronized (EVENTS) {
            return EVENTS.pollFirst();
        }
    }

    static void flush(final int minType, final int maxType) {
        synchronized (EVENTS) {
            EVENTS.removeIf(e -> e.type >= minType && e.type <= maxType);
        }
    }

    static void clear() {
        synchronized (EVENTS) {
            EVENTS.clear();
        }
    }

    static int keyFromScancode(final int scancode, final short mod) {
        if (scancode >= 4 && scancode <= 29) {
            char letter = (char) ('a' + (scancode - 4));
            if ((mod & 0x0003) != 0) {
                letter = Character.toUpperCase(letter);
            }
            return letter;
        }
        if (scancode >= 30 && scancode <= 39) {
            return scancode == 39 ? '0' : (char) ('1' + (scancode - 30));
        }
        return switch (scancode) {
            case 40 -> 13;
            case 41 -> 27;
            case 42 -> 8;
            case 43 -> 9;
            case 44 -> 32;
            case 45 -> '-';
            case 46 -> '=';
            case 47 -> '[';
            case 48 -> ']';
            case 49 -> '\\';
            case 50 -> '#';
            case 51 -> ';';
            case 52 -> '\'';
            case 53 -> '`';
            case 54 -> ',';
            case 55 -> '.';
            case 56 -> '/';
            case 57 -> 0x40000039;
            case 58 -> 0x4000003A;
            case 59 -> 0x4000003B;
            case 60 -> 0x4000003C;
            case 61 -> 0x4000003D;
            case 62 -> 0x4000003E;
            case 63 -> 0x4000003F;
            case 64 -> 0x40000040;
            case 65 -> 0x40000041;
            case 66 -> 0x40000042;
            case 67 -> 0x40000043;
            case 68 -> 0x40000044;
            case 69 -> 0x40000045;
            case 70 -> 0x40000046;
            case 71 -> 0x40000047;
            case 72 -> 0x40000048;
            case 73 -> 0x40000049;
            case 74 -> 0x4000004A;
            case 75 -> 0x4000004B;
            case 76 -> 127;
            case 77 -> 0x4000004D;
            case 78 -> 0x4000004E;
            case 79 -> 0x4000004F;
            case 80 -> 0x40000050;
            case 81 -> 0x40000051;
            case 82 -> 0x40000052;
            case 83 -> 0x40000053;
            case 84 -> 0x40000054;
            case 85 -> 0x40000055;
            case 86 -> 0x40000056;
            case 87 -> 0x40000057;
            case 88 -> 0x40000058;
            case 89 -> 0x40000059;
            case 90 -> 0x4000005A;
            case 91 -> 0x4000005B;
            case 92 -> 0x4000005C;
            case 93 -> 0x4000005D;
            case 94 -> 0x4000005E;
            case 95 -> 0x4000005F;
            case 96 -> 0x40000060;
            case 97 -> 0x40000061;
            case 98 -> 0x40000062;
            case 99 -> 0x40000063;
            case 100 -> 0x40000064;
            case 101 -> 0x40000065;
            case 102 -> 0x40000066;
            case 103 -> 0x40000067;
            case 224 -> 0x400000E0;
            case 225 -> 0x400000E1;
            case 226 -> 0x400000E2;
            case 227 -> 0x400000E3;
            case 228 -> 0x400000E4;
            case 229 -> 0x400000E5;
            case 230 -> 0x400000E6;
            case 231 -> 0x400000E7;
            default -> 0;
        };
    }

    static int scancodeFromKey(final int keycode) {
        if (keycode >= 'a' && keycode <= 'z') {
            return 4 + (keycode - 'a');
        }
        if (keycode >= 'A' && keycode <= 'Z') {
            return 4 + (keycode - 'A');
        }
        if (keycode >= '1' && keycode <= '9') {
            return 30 + (keycode - '1');
        }
        if (keycode == '0') {
            return 39;
        }
        for (int scancode = 0; scancode < 256; scancode++) {
            if (keyFromScancode(scancode, (short) 0) == keycode) {
                return scancode;
            }
        }
        return 0;
    }

    static String keyName(final int keycode) {
        if (keycode >= 32 && keycode < 127) {
            return String.valueOf((char) keycode);
        }
        return switch (keycode) {
            case 8 -> "Backspace";
            case 9 -> "Tab";
            case 13 -> "Return";
            case 27 -> "Escape";
            case 127 -> "Delete";
            case 0x4000003A -> "F1";
            case 0x4000003B -> "F2";
            case 0x4000003C -> "F3";
            case 0x4000003D -> "F4";
            case 0x4000003E -> "F5";
            case 0x4000003F -> "F6";
            case 0x40000040 -> "F7";
            case 0x40000041 -> "F8";
            case 0x40000042 -> "F9";
            case 0x40000043 -> "F10";
            case 0x40000044 -> "F11";
            case 0x40000045 -> "F12";
            case 0x4000004F -> "Right";
            case 0x40000050 -> "Left";
            case 0x40000051 -> "Down";
            case 0x40000052 -> "Up";
            case 0x400000E0 -> "Left Ctrl";
            case 0x400000E1 -> "Left Shift";
            case 0x400000E2 -> "Left Alt";
            case 0x400000E3 -> "Left Meta";
            case 0x400000E4 -> "Right Ctrl";
            case 0x400000E5 -> "Right Shift";
            case 0x400000E6 -> "Right Alt";
            case 0x400000E7 -> "Right Meta";
            default -> String.valueOf((char) 0);
        };
    }

    static int keyFromName(final String name) {
        if (name == null || name.isEmpty()) {
            return 0;
        }
        if (name.length() == 1) {
            return name.charAt(0);
        }
        return switch (name) {
            case "Backspace" -> 8;
            case "Tab" -> 9;
            case "Return" -> 13;
            case "Escape" -> 27;
            case "Delete" -> 127;
            case "Space" -> 32;
            default -> 0;
        };
    }
}
