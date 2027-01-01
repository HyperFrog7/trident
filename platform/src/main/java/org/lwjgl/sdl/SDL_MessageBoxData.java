package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryStack;

/** Browser-side stand-in for SDL message box data. */
public class SDL_MessageBoxData {
    private int flags;
    private ByteBuffer title;
    private ByteBuffer message;
    private SDL_MessageBoxButtonData.Buffer buttons;

    public int flags() {
        return flags;
    }

    public SDL_MessageBoxData flags(final int value) {
        this.flags = value;
        return this;
    }

    public ByteBuffer title() {
        return title;
    }

    public SDL_MessageBoxData title(final ByteBuffer value) {
        this.title = value;
        return this;
    }

    public ByteBuffer message() {
        return message;
    }

    public SDL_MessageBoxData message(final ByteBuffer value) {
        this.message = value;
        return this;
    }

    public SDL_MessageBoxButtonData.Buffer buttons() {
        return buttons;
    }

    public SDL_MessageBoxData buttons(final SDL_MessageBoxButtonData.Buffer value) {
        this.buttons = value;
        return this;
    }

    public static SDL_MessageBoxData calloc(final MemoryStack stack) {
        return new SDL_MessageBoxData();
    }

    public static SDL_MessageBoxData malloc(final MemoryStack stack) {
        return new SDL_MessageBoxData();
    }
}
