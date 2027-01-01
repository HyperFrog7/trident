package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import org.lwjgl.system.Struct;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** Browser-side stand-in for SDL message box button data. */
import org.lwjgl.system.Struct;

public class SDL_MessageBoxButtonData extends Struct {
    private int flags;
    private int buttonID;
    private ByteBuffer text;

    public int flags() {
        return flags;
    }

    public SDL_MessageBoxButtonData flags(final int value) {
        this.flags = value;
        return this;
    }

    public int buttonID() {
        return buttonID;
    }

    public SDL_MessageBoxButtonData buttonID(final int value) {
        this.buttonID = value;
        return this;
    }

    public ByteBuffer text() {
        return text;
    }

    public SDL_MessageBoxButtonData text(final ByteBuffer value) {
        this.text = value;
        return this;
    }

    public String textString() {
        return text == null ? "" : MemoryUtil.memUTF8(text);
    }

    public static SDL_MessageBoxButtonData.Buffer calloc(final int count, final MemoryStack stack) {
        return new SDL_MessageBoxButtonData.Buffer(count);
    }

    public static SDL_MessageBoxButtonData.Buffer malloc(final int count, final MemoryStack stack) {
        return new SDL_MessageBoxButtonData.Buffer(count);
    }

    public static class Buffer {
        private final List<SDL_MessageBoxButtonData> items = new ArrayList<>();

        public Buffer(final int count) {
            for (int i = 0; i < count; i++) {
                items.add(new SDL_MessageBoxButtonData());
            }
        }

        public Struct get(final int index) {
            return items.get(index);
        }

        public SDL_MessageBoxButtonData getButton(final int index) {
            return items.get(index);
        }

        public int limit() {
            return items.size();
        }

        public void free() {
        }

        public void close() {
        }
    }
}
