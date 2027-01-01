package org.lwjgl.sdl;

import java.nio.IntBuffer;

/** Browser-side stand-in for SDL message boxes; the last message is kept for inspection. */
public class SDLMessageBox {
    public static String lastMessage = "";
    public static String lastTitle = "";

    protected SDLMessageBox() {
    }

    public static boolean SDL_ShowSimpleMessageBox(final int flags, final CharSequence title, final CharSequence message,
        final long window) {
        lastTitle = title == null ? "" : title.toString();
        lastMessage = message == null ? "" : message.toString();
        return true;
    }

    public static boolean SDL_ShowMessageBox(final SDL_MessageBoxData data, final IntBuffer buttonID) {
        lastTitle = data.title() == null ? "" : org.lwjgl.system.MemoryUtil.memUTF8(data.title());
        lastMessage = data.message() == null ? "" : org.lwjgl.system.MemoryUtil.memUTF8(data.message());
        if (buttonID != null && buttonID.capacity() > 0 && data.buttons() != null && data.buttons().limit() > 0) {
            buttonID.put(0, ((SDL_MessageBoxButtonData) data.buttons().get(0)).buttonID());
        }
        return true;
    }
}
