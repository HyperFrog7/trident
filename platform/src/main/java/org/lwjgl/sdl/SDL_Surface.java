package org.lwjgl.sdl;

import java.nio.ByteBuffer;

/** Browser-side stand-in for SDL's surface structure. */
public class SDL_Surface {
    private int flags;
    private int format;
    private int w;
    private int h;
    private int pitch;
    private ByteBuffer pixels;
    private int refcount = 1;

    public int flags() {
        return flags;
    }

    public SDL_Surface flags(final int value) {
        this.flags = value;
        return this;
    }

    public int format() {
        return format;
    }

    public SDL_Surface format(final int value) {
        this.format = value;
        return this;
    }

    public int w() {
        return w;
    }

    public SDL_Surface w(final int value) {
        this.w = value;
        return this;
    }

    public int h() {
        return h;
    }

    public SDL_Surface h(final int value) {
        this.h = value;
        return this;
    }

    public int pitch() {
        return pitch;
    }

    public SDL_Surface pitch(final int value) {
        this.pitch = value;
        return this;
    }

    public ByteBuffer pixels() {
        return pixels;
    }

    public SDL_Surface pixels(final ByteBuffer value) {
        this.pixels = value;
        return this;
    }

    public int refcount() {
        return refcount;
    }

    public void free() {
    }

    public void close() {
    }
}
