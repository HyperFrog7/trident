package com.mojang.jtracy;

import java.nio.ByteBuffer;
import java.util.function.Supplier;

/**
 * Browser stub for the native Tracy profiler client. Every entry point is a
 * no-op so instrumented Mojang code runs unchanged in TeaVM with no profiler
 * thread and no native library.
 */
public final class TracyClient {
    private TracyClient() {
    }

    public static boolean isAvailable() {
        return false;
    }

    public static synchronized void load() throws UnsatisfiedLinkError {
    }

    public static void markFrame() {
    }

    public static void frameImage(final ByteBuffer image, final int width, final int height, final int offset,
        final boolean flip) {
    }

    public static Zone beginZone(final String name, final boolean continuous) {
        return new Zone();
    }

    public static Zone beginZone(final String name, final String function, final String file, final int line) {
        return new Zone();
    }

    public static void setThreadName(final String name, final int id) {
    }

    public static Plot createPlot(final String name) {
        return new Plot();
    }

    public static DiscontinuousFrame createDiscontinuousFrame(final String name) {
        return new DiscontinuousFrame();
    }

    public static ContinuousFrame createContinuousFrame(final String name) {
        return new ContinuousFrame();
    }

    public static MemoryPool createMemoryPool(final String name) {
        return new MemoryPool();
    }

    public static void reportAppInfo(final String info) {
    }

    public static void message(final String message) {
    }

    public static void message(final String message, final int id) {
    }

    public static void message(final Supplier<String> message) {
    }

    public static void message(final Supplier<String> message, final int id) {
    }

    public static GpuContext createGpuContext(final GpuApi api, final long context, final float period) {
        return new GpuContext();
    }

    public static SectionCategory createSectionCategory(final String name) {
        return new SectionCategory();
    }
}
