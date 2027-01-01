package org.lwjgl.openal;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import org.lwjgl.system.MemoryUtil;

/** Browser-side stand-in for OpenAL device and context calls. */
public class ALC10 {
    protected ALC10() {
    }

    public static long alcOpenDevice(final CharSequence name) {
        return 0L;
    }

    public static long alcOpenDevice(final ByteBuffer name) {
        return 0L;
    }

    public static boolean alcCloseDevice(final long device) {
        return true;
    }

    public static long alcCreateContext(final long device, final IntBuffer attributes) {
        return 0L;
    }

    public static boolean alcMakeContextCurrent(final long context) {
        return true;
    }

    public static void alcDestroyContext(final long context) {
    }

    public static int alcGetError(final long device) {
        return 0;
    }

    public static int alcGetInteger(final long device, final int parameter) {
        return switch (parameter) {
            case 4098 -> 2;
            case 4099, 6548 -> 0;
            case 4112 -> 30;
            default -> 0;
        };
    }

    public static void alcGetIntegerv(final long device, final int parameter, final IntBuffer values) {
        if (parameter == 4099 && values != null && values.capacity() >= 2) {
            values.put(0, 4112);
            values.put(1, 30);
        }
    }

    public static String alcGetString(final long device, final int parameter) {
        return null;
    }

    public static ByteBuffer alcGetStringv(final long device, final int parameter) {
        return null;
    }

    public static boolean alcIsExtensionPresent(final long device, final CharSequence extname) {
        return false;
    }

    public static boolean alcIsExtensionPresent(final long device, final ByteBuffer extname) {
        return false;
    }

    public static long alcGetProcAddress(final long device, final CharSequence funcname) {
        return 0L;
    }
}
