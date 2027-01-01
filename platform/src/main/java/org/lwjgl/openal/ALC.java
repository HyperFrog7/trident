package org.lwjgl.openal;

import java.nio.ByteBuffer;

/** Browser-side stand-in for OpenAL context creation. */
public class ALC {
    protected ALC() {
    }

    public static ALCCapabilities createCapabilities(final long device) {
        return new ALCCapabilities();
    }

    public static boolean alcCall(final long function, final long device, final long context) {
        return false;
    }

    public static long getFunctionProvider() {
        return 1L;
    }
}
