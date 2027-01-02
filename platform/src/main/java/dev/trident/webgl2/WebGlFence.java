package dev.trident.webgl2;

import com.mojang.renderpearl.api.commands.GpuFence;
import org.teavm.jso.webgl.WebGLSync;

final class WebGlFence implements GpuFence {
    private final WebGlDevice device;
    private final WebGLSync sync;
    private boolean completed;
    private boolean closed;

    WebGlFence(final WebGlDevice device) {
        this.device = device;
        this.sync = device.gl.fenceSync(GlConst.SYNC_GPU_COMMANDS_COMPLETE, 0);
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            if (sync != null) {
                device.gl.deleteSync(sync);
            }
        }
    }

    private static boolean signalled(final int result) {
        return result == GlConst.ALREADY_SIGNALED || result == GlConst.CONDITION_SATISFIED;
    }

    @Override
    public boolean awaitCompletion(final long timeoutNS) {
        if (closed || sync == null || completed) {
            return true;
        }
        device.encoder().flushCommands();
        if (timeoutNS == 0L) {
            completed = signalled(GlExt.clientWaitSync(device.gl, sync, 0, 0L));
            return completed;
        }
        if (timeoutNS < 0L) {
            // Buffers are updated with bufferSubData, so WebGL orders the
            // previous frame's draws against the next upload without a wait.
            completed = true;
            return true;
        }
        int maxWait = device.maxClientWaitTimeoutNanos;
        if (maxWait > 0) {
            long deadline = timeoutNS < 0L ? Long.MAX_VALUE : System.nanoTime() + timeoutNS;
            while (true) {
                long slice = timeoutNS < 0L ? maxWait : Math.min(maxWait, Math.max(0L, deadline - System.nanoTime()));
                int result = GlExt.clientWaitSync(device.gl, sync, GlConst.SYNC_FLUSH_COMMANDS_BIT, slice);
                if (signalled(result)) {
                    completed = true;
                    return true;
                }
                if (result == GlConst.TIMEOUT_EXPIRED && timeoutNS >= 0L && System.nanoTime() >= deadline) {
                    return false;
                }
                if (result != GlConst.TIMEOUT_EXPIRED) {
                    break;
                }
            }
        }
        // Some WebGL2 implementations report a zero maximum wait timeout, which
        // leaves clientWaitSync unable to block. finish() still waits for the
        // command stream to drain, so completion is observed at the next poll.
        device.gl.finish();
        int result = GlExt.clientWaitSync(device.gl, sync, 0, 0L);
        if (signalled(result)) {
            completed = true;
            return true;
        }
        completed = device.gl.getError() == 0;
        return completed;
    }
}
