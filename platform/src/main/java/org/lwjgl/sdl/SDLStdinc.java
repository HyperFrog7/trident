package org.lwjgl.sdl;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryUtil;

/** Browser-side stand-in for SDL allocations. */
public class SDLStdinc {
    public static final float SDL_FLT_EPSILON = 1.1920929E-7F;
    public static final int SDL_INVALID_UNICODE_CODEPOINT = 0xFFFD;

    protected SDLStdinc() {
    }

    public static ByteBuffer SDL_malloc(final long size) {
        return MemoryUtil.memAlloc((int) Math.min(size, Integer.MAX_VALUE));
    }

    public static ByteBuffer SDL_calloc(final long count, final long size) {
        return MemoryUtil.memCalloc((int) Math.min(count, Integer.MAX_VALUE), (int) Math.min(size, Integer.MAX_VALUE));
    }

    public static ByteBuffer SDL_realloc(final ByteBuffer memory, final long size) {
        return MemoryUtil.memRealloc(memory, (int) Math.min(size, Integer.MAX_VALUE));
    }

    public static void SDL_free(final ByteBuffer memory) {
        MemoryUtil.memFree(memory);
    }

    public static void SDL_free(final IntBuffer memory) {
        MemoryUtil.memFree(memory);
    }

    public static void SDL_free(final LongBuffer memory) {
        MemoryUtil.memFree(memory);
    }

    public static void SDL_free(final PointerBuffer memory) {
    }

    public static void nSDL_free(final long address) {
        MemoryUtil.nmemFree(address);
    }
}
