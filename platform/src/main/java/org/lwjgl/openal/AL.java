package org.lwjgl.openal;

import java.nio.ByteBuffer;

/** Browser-side stand-in for OpenAL device creation. */
public class AL {
    protected AL() {
    }

    public static ALCapabilities createCapabilities(final ALCCapabilities alcCapabilities) {
        return new ALCapabilities();
    }

    public static boolean alCall(final long function, final long device, final long context) {
        return false;
    }

    public static ByteBuffer getString(final int parameter) {
        return null;
    }
}
