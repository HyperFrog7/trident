package org.lwjgl.openal;

/** Browser-side stand-in for OpenAL 1.1 device queries. */
public class ALC11 {
    protected ALC11() {
    }

    public static int alcGetInteger(final long device, final int parameter) {
        return 0;
    }
}
