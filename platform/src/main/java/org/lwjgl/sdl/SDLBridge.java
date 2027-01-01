package org.lwjgl.sdl;

import org.teavm.jso.JSExport;

/**
 * Entry points the browser input bridge calls to feed SDL state.
 * All coordinates are in canvas pixels; scancodes follow SDL's USB usage numbering.
 */
public final class SDLBridge {
    private SDLBridge() {
    }

    private static long now() {
        return System.nanoTime() / 1_000_000L;
    }

    private static SdlState.Event event(final int type) {
        SdlState.Event event = new SdlState.Event();
        event.type = type;
        event.timestamp = now();
        return event;
    }

    private static short modifierBits(final boolean shift, final boolean ctrl, final boolean alt, final boolean meta) {
        int mod = 0;
        if (shift) {
            mod |= 0x0003;
        }
        if (ctrl) {
            mod |= 0x00C0;
        }
        if (alt) {
            mod |= 0x0300;
        }
        if (meta) {
            mod |= 0x0C00;
        }
        return (short) mod;
    }

    /** Pushes a key event; type 768 is down, 769 is up. */
    @JSExport
    public static void key(final int down, final int scancode, final int keycode, final boolean repeat,
            final boolean shift, final boolean ctrl, final boolean alt, final boolean meta) {
        short mod = modifierBits(shift, ctrl, alt, meta);
        SdlState.modState = mod;
        if (scancode >= 0 && scancode < SdlState.KEYBOARD_STATE.length) {
            SdlState.KEYBOARD_STATE[scancode] = (byte) (down != 0 ? 1 : 0);
        }
        SdlState.Event event = event(down != 0 ? 768 : 769);
        event.scancode = scancode;
        event.key = keycode;
        event.mod = mod;
        event.repeat = repeat;
        SdlState.push(event);
    }

    /** Pushes a text input event (type 771). */
    @JSExport
    public static void text(final String value) {
        if (value == null || value.isEmpty()) {
            return;
        }
        SdlState.Event event = event(771);
        event.text = value;
        SdlState.push(event);
    }

    @JSExport
    public static void mouseMove(final float x, final float y, final float xrel, final float yrel) {
        SdlState.mouseX = x;
        SdlState.mouseY = y;
        SdlState.globalMouseX = SdlState.windowX + x;
        SdlState.globalMouseY = SdlState.windowY + y;
        SdlState.relativeMouseX += xrel;
        SdlState.relativeMouseY += yrel;
        SdlState.Event event = event(1024);
        event.x = x;
        event.y = y;
        event.xrel = xrel;
        event.yrel = yrel;
        SdlState.push(event);
    }

    @JSExport
    public static void mouseButton(final int button, final int down, final boolean shift, final boolean ctrl,
            final boolean alt, final boolean meta) {
        int mask = 1 << Math.max(0, button - 1);
        if (down != 0) {
            SdlState.mouseButtons |= mask;
        } else {
            SdlState.mouseButtons &= ~mask;
        }
        SdlState.Event event = event(down != 0 ? 1025 : 1026);
        event.button = (byte) button;
        event.mod = modifierBits(shift, ctrl, alt, meta);
        event.x = SdlState.mouseX;
        event.y = SdlState.mouseY;
        SdlState.push(event);
    }

    @JSExport
    public static void mouseWheel(final float wheelX, final float wheelY) {
        SdlState.Event event = event(1027);
        event.wheelX = Math.round(wheelX);
        event.wheelY = Math.round(wheelY);
        event.x = SdlState.mouseX;
        event.y = SdlState.mouseY;
        SdlState.push(event);
    }

    @JSExport
    public static void resize(final int width, final int height) {
        int w = Math.max(1, width);
        int h = Math.max(1, height);
        SdlState.windowWidth = w;
        SdlState.windowHeight = h;
        SdlState.displayWidth = w;
        SdlState.displayHeight = h;
        SdlState.Event event = event(518);
        event.data1 = w;
        event.data2 = h;
        SdlState.push(event);
        SdlState.Event pixels = event(519);
        pixels.data1 = w;
        pixels.data2 = h;
        SdlState.push(pixels);
    }

    @JSExport
    public static void focus(final boolean focused) {
        SdlState.Event event = event(focused ? 526 : 527);
        SdlState.push(event);
    }

    @JSExport
    public static void cursorEnter(final boolean entered) {
        SdlState.Event event = event(entered ? 524 : 525);
        SdlState.push(event);
    }

    @JSExport
    public static void closeRequested() {
        SdlState.push(event(257));
    }

    @JSExport
    public static boolean relativeMouse() {
        return SdlState.relativeMouse;
    }

    @JSExport
    public static String takeClipboardWrite() {
        String pending = SdlState.pendingClipboardWrite;
        SdlState.pendingClipboardWrite = null;
        return pending;
    }

    @JSExport
    public static void setClipboard(final String value) {
        SdlState.clipboard = value == null ? "" : value;
    }
}
