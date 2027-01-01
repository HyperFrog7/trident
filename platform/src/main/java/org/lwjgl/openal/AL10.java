package org.lwjgl.openal;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/** Browser-side stand-in for OpenAL 1.0 calls. Sources are tracked as handles only. */
public class AL10 {
    protected AL10() {
    }

    public static int alGetError() {
        return 0;
    }

    public static void alEnable(final int capability) {
    }

    public static void alListener3f(final int parameter, final float x, final float y, final float z) {
    }

    public static void alListenerfv(final int parameter, final float[] values) {
    }

    public static void alListenerfv(final int parameter, final FloatBuffer values) {
    }

    public static void alGenSources(final int[] sources) {
        for (int i = 0; i < sources.length; i++) {
            sources[i] = ALState.nextSource++;
        }
    }

    public static void alGenSources(final IntBuffer sources) {
        for (int i = 0; i < sources.remaining(); i++) {
            sources.put(i, ALState.nextSource++);
        }
    }

    public static void alDeleteSources(final int[] sources) {
    }

    public static void alDeleteSources(final IntBuffer sources) {
    }

    public static void alSourcePlay(final int source) {
    }

    public static void alSourcePause(final int source) {
    }

    public static void alSourceStop(final int source) {
    }

    public static void alSourcei(final int source, final int parameter, final int value) {
    }

    public static void alSourcef(final int source, final int parameter, final float value) {
    }

    public static void alSourcefv(final int source, final int parameter, final float[] values) {
    }

    public static void alSourcefv(final int source, final int parameter, final FloatBuffer values) {
    }

    public static void alSourceQueueBuffers(final int source, final int[] buffers) {
    }

    public static void alSourceQueueBuffers(final int source, final IntBuffer buffers) {
    }

    public static void alSourceUnqueueBuffers(final int source, final int[] buffers) {
    }

    public static void alSourceUnqueueBuffers(final int source, final IntBuffer buffers) {
    }

    public static int alGetSourcei(final int source, final int parameter) {
        return parameter == 4112 ? 4116 : 0;
    }

    public static void alGenBuffers(final int[] buffers) {
        for (int i = 0; i < buffers.length; i++) {
            buffers[i] = ALState.nextBuffer++;
        }
    }

    public static void alGenBuffers(final IntBuffer buffers) {
        for (int i = 0; i < buffers.remaining(); i++) {
            buffers.put(i, ALState.nextBuffer++);
        }
    }

    public static void alDeleteBuffers(final int[] buffers) {
    }

    public static void alDeleteBuffers(final IntBuffer buffers) {
    }

    public static void alBufferData(final int buffer, final int format, final ByteBuffer data, final int frequency) {
    }

    public static void alBufferData(final int buffer, final int format, final float[] data, final int frequency) {
    }
}
