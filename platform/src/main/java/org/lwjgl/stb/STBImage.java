package org.lwjgl.stb;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

/**
 * Browser-side stand-in for stb_image. Decoding is added when the resource
 * pipeline loads PNG textures; until then a load returns null with a reason.
 */
public class STBImage {
    private static String failure = "stb_image is not wired yet";

    protected STBImage() {
    }

    public static ByteBuffer stbi_load_from_memory(final ByteBuffer buffer, final IntBuffer x, final IntBuffer y,
        final IntBuffer channelsInFile, final int desiredChannels) {
        failure = "PNG decoding not implemented";
        return null;
    }

    public static String stbi_failure_reason() {
        return failure;
    }

    public static void stbi_image_free(final ByteBuffer buffer) {
        org.lwjgl.system.MemoryUtil.memFree(buffer);
    }

    public static void nstbi_image_free(final long address) {
        org.lwjgl.system.MemoryUtil.nmemFree(address);
    }
}
