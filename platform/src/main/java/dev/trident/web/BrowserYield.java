package dev.trident.web;

import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.runtime.EventQueue;

/**
 * Hands control back to the browser event loop from a cooperative wasm-gc fiber.
 * A Java thread cannot preempt another fiber, so long-running client frames must
 * suspend here for timers, input events and the integrated server thread to run.
 */
public final class BrowserYield {
    private BrowserYield() {
    }

    private static long lastLog;

    public static void yieldNow() {
        long now = System.currentTimeMillis();
        if (now - lastLog >= 1000L) {
            lastLog = now;
            System.out.println("TRIDENT-DEBUG yield " + now);
        }
        yieldAsync();
    }

    @Async
    private static native void yieldAsync();

    private static void yieldAsync(final AsyncCallback<Void> callback) {
        EventQueue.offer(() -> callback.complete(null));
    }
}
