package org.lwjgl.sdl;

import java.util.ArrayList;
import java.util.List;
import org.lwjgl.system.MemoryStack;

/** Browser-side stand-in for SDL's rectangle structure. */
public class SDL_Rect {
    private int x;
    private int y;
    private int w;
    private int h;

    public SDL_Rect() {
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }

    public int w() {
        return w;
    }

    public int h() {
        return h;
    }

    public SDL_Rect x(final int value) {
        this.x = value;
        return this;
    }

    public SDL_Rect y(final int value) {
        this.y = value;
        return this;
    }

    public SDL_Rect w(final int value) {
        this.w = value;
        return this;
    }

    public SDL_Rect h(final int value) {
        this.h = value;
        return this;
    }

    public SDL_Rect set(final int x, final int y, final int w, final int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        return this;
    }

    public SDL_Rect set(final SDL_Rect other) {
        return set(other.x, other.y, other.w, other.h);
    }

    public static SDL_Rect malloc() {
        return new SDL_Rect();
    }

    public static SDL_Rect calloc() {
        return new SDL_Rect();
    }

    public static SDL_Rect malloc(final MemoryStack stack) {
        return new SDL_Rect();
    }

    public static SDL_Rect calloc(final MemoryStack stack) {
        return new SDL_Rect();
    }

    public static SDL_Rect.Buffer malloc(final int count) {
        return new SDL_Rect.Buffer(count);
    }

    public static SDL_Rect.Buffer calloc(final int count) {
        return new SDL_Rect.Buffer(count);
    }

    public static SDL_Rect.Buffer malloc(final int count, final MemoryStack stack) {
        return new SDL_Rect.Buffer(count);
    }

    public static SDL_Rect.Buffer calloc(final int count, final MemoryStack stack) {
        return new SDL_Rect.Buffer(count);
    }

    public void free() {
    }

    public void close() {
    }

    public static class Buffer {
        private final List<SDL_Rect> rects = new ArrayList<>();

        public Buffer(final int count) {
            for (int i = 0; i < count; i++) {
                rects.add(new SDL_Rect());
            }
        }

        public int x() {
            return get(0).x();
        }

        public int y() {
            return get(0).y();
        }

        public int w() {
            return get(0).w();
        }

        public int h() {
            return get(0).h();
        }

        public Buffer x(final int value) {
            get(0).x(value);
            return this;
        }

        public Buffer y(final int value) {
            get(0).y(value);
            return this;
        }

        public Buffer w(final int value) {
            get(0).w(value);
            return this;
        }

        public Buffer h(final int value) {
            get(0).h(value);
            return this;
        }

        public SDL_Rect get(final int index) {
            return rects.get(index);
        }

        public int remaining() {
            return rects.size();
        }

        public int limit() {
            return rects.size();
        }

        public void free() {
        }

        public void close() {
        }
    }
}
